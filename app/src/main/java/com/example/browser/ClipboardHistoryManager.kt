package com.example.browser

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import com.example.data.db.ClipboardEntryEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.atomic.AtomicLong

sealed interface ClipboardFilterDecision {
    data class Allowed(
        val sanitizedText: String,
        val isUrl: Boolean,
        val host: String
    ) : ClipboardFilterDecision

    data class Rejected(val reason: String) : ClipboardFilterDecision
}

object ClipboardPrivacyFilter {

    const val MAX_ENTRY_LENGTH = 2000

    private val JWT_REGEX = Regex("""\beyJ[A-Za-z0-9_-]{10,}\.[A-Za-z0-9_-]{10,}\.[A-Za-z0-9_-]{8,}\b""")
    private val API_TOKEN_PREFIX_REGEX = Regex("""\b(?:sk-[A-Za-z0-9]{16,}|sk_live_[A-Za-z0-9]{12,}|pk_live_[A-Za-z0-9]{12,}|AIza[0-9A-Za-z_-]{20,}|ghp_[A-Za-z0-9]{20,}|gho_[A-Za-z0-9]{20,}|xox[baprs]-[A-Za-z0-9-]{12,}|AKIA[0-9A-Z]{16})\b""")
    private val PASSWORD_PAIR_REGEX = Regex("""(?i)\b(password|passwd|passcode|pin\s*code|secret\s*key|cvv|cvc)\s*[:=]\s*\S+""")
    private val OTP_CONTEXT_REGEX = Regex("""(?i)\b(otp|verification\s*code|one[-\s]?time|2fa|auth\s*code|security\s*code)\b.*\b\d{4,8}\b|\b\d{4,8}\b.*\b(otp|verification\s*code|one[-\s]?time|2fa)\b""")
    private val PURE_OTP_DIGITS_REGEX = Regex("""^\d{4,8}$""")
    private val SSN_REGEX = Regex("""^\d{3}-\d{2}-\d{4}$""")
    private val CARD_CANDIDATE_REGEX = Regex("""(?:\d[ -]*?){13,19}""")

    fun evaluateClipData(clipData: ClipData?): ClipboardFilterDecision {
        if (clipData == null || clipData.itemCount <= 0) {
            return ClipboardFilterDecision.Rejected("Clipboard is empty")
        }
        val desc = clipData.description
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val isSensitive = desc?.extras?.getBoolean(ClipDescription.EXTRA_IS_SENSITIVE, false) == true
            if (isSensitive) {
                return ClipboardFilterDecision.Rejected("Sensitive OS clipboard item was not saved")
            }
        }
        val raw = clipData.getItemAt(0)?.text?.toString().orEmpty()
        return evaluateText(raw)
    }

    fun evaluateText(rawText: String): ClipboardFilterDecision {
        val trimmed = rawText.trim().take(MAX_ENTRY_LENGTH)
        if (trimmed.isBlank()) {
            return ClipboardFilterDecision.Rejected("Nothing to save")
        }
        if (PURE_OTP_DIGITS_REGEX.matches(trimmed) || OTP_CONTEXT_REGEX.containsMatchIn(trimmed)) {
            return ClipboardFilterDecision.Rejected("Verification codes / OTPs are blocked from Clipboard History")
        }
        if (SSN_REGEX.matches(trimmed)) {
            return ClipboardFilterDecision.Rejected("Sensitive ID pattern blocked from Clipboard History")
        }
        if (JWT_REGEX.containsMatchIn(trimmed) || API_TOKEN_PREFIX_REGEX.containsMatchIn(trimmed)) {
            return ClipboardFilterDecision.Rejected("Tokens and API keys are blocked from Clipboard History")
        }
        if (PASSWORD_PAIR_REGEX.containsMatchIn(trimmed)) {
            return ClipboardFilterDecision.Rejected("Password / PIN pattern blocked from Clipboard History")
        }
        if (containsLikelyPaymentCard(trimmed)) {
            return ClipboardFilterDecision.Rejected("Payment card numbers are blocked from Clipboard History")
        }

        val isUrl = BrowserUrlUtils.isAllowedWebUrl(trimmed) && !trimmed.contains('\n') && !trimmed.contains(' ')
        val host = if (isUrl) BrowserUrlUtils.extractDisplayHost(trimmed) else ""
        return ClipboardFilterDecision.Allowed(
            sanitizedText = trimmed,
            isUrl = isUrl,
            host = host
        )
    }

    private fun containsLikelyPaymentCard(text: String): Boolean {
        CARD_CANDIDATE_REGEX.findAll(text).forEach { match ->
            val digits = match.value.filter { it.isDigit() }
            if (digits.length in 13..19 && passesLuhnCheck(digits)) {
                return true
            }
        }
        return false
    }

    internal fun passesLuhnCheck(digits: String): Boolean {
        if (digits.any { !it.isDigit() }) return false
        var sum = 0
        var alternate = false
        for (i in digits.length - 1 downTo 0) {
            var n = digits[i] - '0'
            if (alternate) {
                n *= 2
                if (n > 9) n -= 9
            }
            sum += n
            alternate = !alternate
        }
        return sum % 10 == 0
    }
}

/**
 * Coordinates explicit user-triggered clipboard captures & in-app NOVA copy events.
 * Strictly avoids background OnPrimaryClipChangedListener polling and isolates Private
 * browsing entries in memory only.
 */
class PrivateClipboardStore {
    private val _entries = MutableStateFlow<List<ClipboardEntryEntity>>(emptyList())
    val entries: StateFlow<List<ClipboardEntryEntity>> = _entries.asStateFlow()

    private val nextTempId = AtomicLong(-1L)

    fun save(
        content: String,
        isUrl: Boolean,
        sourceTitle: String,
        sourceHost: String
    ) {
        val now = System.currentTimeMillis()
        _entries.update { current ->
            val existing = current.firstOrNull { it.content == content }
            val updatedList = if (existing != null) {
                current.map {
                    if (it.id == existing.id) {
                        it.copy(
                            isUrl = isUrl,
                            sourceTitle = sourceTitle.ifBlank { it.sourceTitle },
                            sourceHost = sourceHost.ifBlank { it.sourceHost },
                            updatedAt = now
                        )
                    } else it
                }
            } else {
                val created = ClipboardEntryEntity(
                    id = nextTempId.getAndDecrement(),
                    content = content,
                    isUrl = isUrl,
                    isPinned = false,
                    sourceTitle = sourceTitle,
                    sourceHost = sourceHost,
                    profileId = "incognito",
                    createdAt = now,
                    updatedAt = now
                )
                listOf(created) + current
            }
            sortAndCap(updatedList)
        }
    }

    fun setPinned(id: Long, pinned: Boolean) {
        val now = System.currentTimeMillis()
        _entries.update { current ->
            sortAndCap(
                current.map { if (it.id == id) it.copy(isPinned = pinned, updatedAt = now) else it }
            )
        }
    }

    fun deleteById(id: Long) {
        _entries.update { current -> current.filterNot { it.id == id } }
    }

    fun clear(includePinned: Boolean = false) {
        _entries.update { current ->
            if (includePinned) emptyList() else current.filter { it.isPinned }
        }
    }

    fun wipeAll() {
        _entries.value = emptyList()
    }

    private fun sortAndCap(list: List<ClipboardEntryEntity>): List<ClipboardEntryEntity> {
        val sorted = list.sortedWith(
            compareByDescending<ClipboardEntryEntity> { it.isPinned }
                .thenByDescending { it.updatedAt }
                .thenByDescending { it.createdAt }
        )
        if (sorted.size <= MAX_PRIVATE_ENTRIES) return sorted
        val pinned = sorted.filter { it.isPinned }
        val remainingSlots = (MAX_PRIVATE_ENTRIES - pinned.size).coerceAtLeast(0)
        val unpinned = sorted.filterNot { it.isPinned }.take(remainingSlots)
        return (pinned + unpinned).sortedWith(
            compareByDescending<ClipboardEntryEntity> { it.isPinned }
                .thenByDescending { it.updatedAt }
        )
    }

    companion object {
        const val MAX_PRIVATE_ENTRIES = 30

        fun readSystemClipboardExplicitly(context: Context): ClipboardFilterDecision {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                ?: return ClipboardFilterDecision.Rejected("Clipboard service unavailable")
            return ClipboardPrivacyFilter.evaluateClipData(cm.primaryClip)
        }

        fun copyTextToSystemClipboard(context: Context, label: String, text: String) {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
            cm.setPrimaryClip(ClipData.newPlainText(label, text))
        }
    }
}
