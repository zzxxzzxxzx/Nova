package com.example.automation

import com.example.browser.BrowserUrlUtils
import com.example.browser.SmartDesktopResolver
import org.json.JSONObject

object AutomationSafetyPolicy {

    private val SENSITIVE_SELECTOR_TOKENS = listOf(
        "password",
        "passwd",
        "passcode",
        "cvv",
        "cvc",
        "csc",
        "cardnumber",
        "card-number",
        "card_number",
        "cc-number",
        "cc-csc",
        "cc-exp",
        "credit-card",
        "creditcard",
        "auth_token",
        "access_token",
        "refresh_token",
        "id_token",
        "api_key",
        "apikey",
        "secret",
        "otp"
    )

    private val SENSITIVE_ACTION_KEYWORDS = listOf(
        "pay",
        "payment",
        "purchase",
        "checkout",
        "buy",
        "place-order",
        "place_order",
        "order",
        "transfer",
        "wire",
        "delete",
        "remove-account",
        "close-account",
        "authorize",
        "submit"
    )

    private val SENSITIVE_TEXT_PREFIXES = listOf(
        "bearer ",
        "ghp_",
        "github_pat_",
        "sk-",
        "aiza",
        "xoxb-",
        "xoxp-"
    )

    private val CARD_LIKE_DIGITS_REGEX = Regex("""^(?:\d[ -]?){13,19}$""")

    fun parseAllowedDomains(raw: String): List<String> {
        if (raw.isBlank()) return emptyList()
        return raw.split(',', '\n', ';', ' ')
            .mapNotNull { token ->
                val clean = SmartDesktopResolver.normalizeDomain(token)
                clean.takeIf { it.isNotBlank() && it.contains('.') }
            }
            .distinct()
    }

    fun isUrlApproved(url: String, allowedDomains: List<String>): Boolean {
        if (allowedDomains.isEmpty()) return false
        val trimmed = url.trim()
        if (!trimmed.startsWith("http://", ignoreCase = true) &&
            !trimmed.startsWith("https://", ignoreCase = true)
        ) {
            return false
        }
        if (!BrowserUrlUtils.isAllowedWebUrl(trimmed)) return false
        // Strict dual-parser check: reject malformed URIs, userinfo (@), or parser host disagreement
        val parsedUri = runCatching { java.net.URI(trimmed) }.getOrNull() ?: return false
        if (!parsedUri.userInfo.isNullOrBlank()) return false
        val authority = trimmed.substringAfter("://")
            .substringBefore('/')
            .substringBefore('?')
            .substringBefore('#')
        if (authority.contains('@')) return false
        val uriHost = parsedUri.host?.lowercase()?.removePrefix("www.").orEmpty()
        val androidHost = runCatching { android.net.Uri.parse(trimmed).host?.lowercase()?.removePrefix("www.") }
            .getOrNull()
            .orEmpty()
        if (uriHost.isBlank() || uriHost != androidHost) return false
        return allowedDomains.any { domain ->
            uriHost == domain || uriHost.endsWith(".$domain")
        }
    }

    fun validateWorkflow(
        name: String,
        allowedDomainsRaw: String,
        steps: List<AutomationStep>
    ): String? {
        if (name.trim().isBlank()) return "Workflow name is required."
        val domains = parseAllowedDomains(allowedDomainsRaw)
        if (domains.isEmpty()) {
            return "Specify at least one approved domain (e.g. example.com)."
        }
        if (steps.isEmpty()) {
            return "Add at least one action step to this workflow."
        }
        steps.forEachIndexed { idx, step ->
            val stepNum = idx + 1
            if (step.actionType.requiresUrl) {
                val url = step.targetUrl.trim()
                if (!url.startsWith("http://", ignoreCase = true) &&
                    !url.startsWith("https://", ignoreCase = true)
                ) {
                    return "Step $stepNum (Open URL) must start with http:// or https://."
                }
                if (!isUrlApproved(url, domains)) {
                    return "Step $stepNum URL is outside the workflow's approved domains."
                }
            }
            if (step.actionType.requiresSelector && step.selector.trim().isBlank()) {
                return "Step $stepNum (${step.actionType.label}) requires a CSS selector."
            }
            if (step.actionType.requiresText && step.inputText.isEmpty()) {
                return "Step $stepNum (Enter Text) requires input text."
            }
            if (containsSensitiveData(step)) {
                return "Step $stepNum cannot store passwords, payment details, or authentication tokens."
            }
        }
        return null
    }

    fun containsSensitiveData(step: AutomationStep): Boolean {
        val selLower = step.selector.lowercase()
        if (SENSITIVE_SELECTOR_TOKENS.any { selLower.contains(it) }) {
            return true
        }
        val textTrimmed = step.inputText.trim()
        val textLower = textTrimmed.lowercase()
        if (SENSITIVE_TEXT_PREFIXES.any { textLower.startsWith(it) }) {
            return true
        }
        if (textTrimmed.length in 13..25 && CARD_LIKE_DIGITS_REGEX.matches(textTrimmed)) {
            return true
        }
        return false
    }

    fun requiresUserConfirmation(step: AutomationStep): String? {
        return when (step.actionType) {
            AutomationActionType.CLICK_ELEMENT -> {
                val lower = step.selector.lowercase()
                val matched = SENSITIVE_ACTION_KEYWORDS.firstOrNull { lower.contains(it) }
                if (matched != null) {
                    "This step clicks an element matching \"$matched\" (${step.selector}). Confirm before NOVA triggers the click."
                } else {
                    null
                }
            }
            AutomationActionType.OPEN_URL -> {
                val lower = step.targetUrl.lowercase()
                val matched = SENSITIVE_ACTION_KEYWORDS.firstOrNull { lower.contains("/$it") || lower.contains("?$it") }
                if (matched != null) {
                    "This step navigates to a URL containing \"$matched\". Confirm to continue."
                } else {
                    null
                }
            }
            else -> null
        }
    }

    fun buildClickScript(selector: String): String {
        val quoted = JSONObject.quote(selector.trim())
        return """
            (function() {
                try {
                    var el = document.querySelector($quoted);
                    if (!el) return JSON.stringify({ status: 'NOT_FOUND' });
                    if (el.disabled) return JSON.stringify({ status: 'DISABLED' });
                    var style = window.getComputedStyle(el);
                    if (style && (style.display === 'none' || style.visibility === 'hidden')) {
                        return JSON.stringify({ status: 'NOT_VISIBLE' });
                    }
                    var typeAttr = (el.getAttribute('type') || '').toLowerCase();
                    var label = ((el.innerText || el.value || el.getAttribute('aria-label') || '') + '').trim().slice(0, 80);
                    var lowerLabel = label.toLowerCase();
                    var lowerName = ((el.getAttribute('name') || '') + ' ' + (el.getAttribute('id') || '')).toLowerCase();
                    var riskyWords = ['pay', 'purchase', 'checkout', 'buy now', 'place order', 'confirm order', 'transfer', 'delete account'];
                    var needsConfirm = riskyWords.some(function(w) { return lowerLabel.indexOf(w) !== -1 || lowerName.indexOf(w) !== -1; });
                    if (needsConfirm) {
                        return JSON.stringify({ status: 'NEEDS_CONFIRM', detail: label || $quoted });
                    }
                    if (typeAttr === 'submit' || el.tagName === 'BUTTON' || el.tagName === 'A' || el.tagName === 'INPUT') {
                        var form = el.closest && el.closest('form');
                        if (form && form.querySelector('input[type="password"], input[autocomplete*="cc-"]')) {
                            return JSON.stringify({ status: 'BLOCKED_SENSITIVE_FORM' });
                        }
                    }
                    el.scrollIntoView({ behavior: 'auto', block: 'center', inline: 'nearest' });
                    el.click();
                    return JSON.stringify({ status: 'OK', detail: label });
                } catch (e) {
                    return JSON.stringify({ status: 'ERROR', detail: String(e) });
                }
            })();
        """.trimIndent()
    }

    fun buildForceClickScript(selector: String): String {
        val quoted = JSONObject.quote(selector.trim())
        return """
            (function() {
                try {
                    var el = document.querySelector($quoted);
                    if (!el) return JSON.stringify({ status: 'NOT_FOUND' });
                    if (el.disabled) return JSON.stringify({ status: 'DISABLED' });
                    var form = el.closest && el.closest('form');
                    if (form && form.querySelector('input[type="password"], input[autocomplete*="cc-"]')) {
                        return JSON.stringify({ status: 'BLOCKED_SENSITIVE_FORM' });
                    }
                    el.scrollIntoView({ behavior: 'auto', block: 'center', inline: 'nearest' });
                    el.click();
                    return JSON.stringify({ status: 'OK' });
                } catch (e) {
                    return JSON.stringify({ status: 'ERROR', detail: String(e) });
                }
            })();
        """.trimIndent()
    }

    fun buildEnterTextScript(selector: String, value: String): String {
        val quotedSelector = JSONObject.quote(selector.trim())
        val quotedValue = JSONObject.quote(value)
        return """
            (function() {
                try {
                    var el = document.querySelector($quotedSelector);
                    if (!el) return JSON.stringify({ status: 'NOT_FOUND' });
                    if (el.disabled || el.readOnly) return JSON.stringify({ status: 'READ_ONLY' });
                    var typeAttr = (el.getAttribute('type') || '').toLowerCase();
                    var autoAttr = (el.getAttribute('autocomplete') || '').toLowerCase();
                    var nameAttr = ((el.getAttribute('name') || '') + ' ' + (el.getAttribute('id') || '')).toLowerCase();
                    if (typeAttr === 'password' || typeAttr === 'hidden' ||
                        autoAttr.indexOf('cc-') !== -1 || autoAttr.indexOf('password') !== -1 ||
                        nameAttr.indexOf('password') !== -1 || nameAttr.indexOf('cvv') !== -1 || nameAttr.indexOf('cvc') !== -1 || nameAttr.indexOf('card') !== -1) {
                        return JSON.stringify({ status: 'BLOCKED_SENSITIVE_FIELD' });
                    }
                    el.scrollIntoView({ behavior: 'auto', block: 'center', inline: 'nearest' });
                    el.focus();
                    if ('value' in el) {
                        el.value = $quotedValue;
                    } else if (el.isContentEditable) {
                        el.textContent = $quotedValue;
                    } else {
                        return JSON.stringify({ status: 'NOT_INPUT' });
                    }
                    el.dispatchEvent(new Event('input', { bubbles: true }));
                    el.dispatchEvent(new Event('change', { bubbles: true }));
                    return JSON.stringify({ status: 'OK' });
                } catch (e) {
                    return JSON.stringify({ status: 'ERROR', detail: String(e) });
                }
            })();
        """.trimIndent()
    }

    fun buildScrollScript(selector: String, scrollY: Int): String {
        val trimmed = selector.trim()
        if (trimmed.isNotEmpty()) {
            val quoted = JSONObject.quote(trimmed)
            return """
                (function() {
                    try {
                        var el = document.querySelector($quoted);
                        if (!el) return JSON.stringify({ status: 'NOT_FOUND' });
                        el.scrollIntoView({ behavior: 'smooth', block: 'center', inline: 'nearest' });
                        return JSON.stringify({ status: 'OK' });
                    } catch (e) {
                        return JSON.stringify({ status: 'ERROR', detail: String(e) });
                    }
                })();
            """.trimIndent()
        }
        val clampedY = scrollY.coerceIn(0, 50000)
        return """
            (function() {
                try {
                    window.scrollTo({ top: $clampedY, behavior: 'smooth' });
                    return JSON.stringify({ status: 'OK', detail: String($clampedY) });
                } catch (e) {
                    return JSON.stringify({ status: 'ERROR', detail: String(e) });
                }
            })();
        """.trimIndent()
    }

    fun buildReadTextScript(selector: String): String {
        val quoted = JSONObject.quote(selector.trim())
        return """
            (function() {
                try {
                    var el = document.querySelector($quoted);
                    if (!el) return JSON.stringify({ status: 'NOT_FOUND' });
                    var typeAttr = (el.getAttribute('type') || '').toLowerCase();
                    if (typeAttr === 'password') {
                        return JSON.stringify({ status: 'BLOCKED_SENSITIVE_FIELD' });
                    }
                    var txt = (el.innerText || el.textContent || el.value || '').trim().slice(0, 2000);
                    return JSON.stringify({ status: 'OK', text: txt });
                } catch (e) {
                    return JSON.stringify({ status: 'ERROR', detail: String(e) });
                }
            })();
        """.trimIndent()
    }

    fun buildCheckExistsScript(selector: String): String {
        val quoted = JSONObject.quote(selector.trim())
        return """
            (function() {
                try {
                    var el = document.querySelector($quoted);
                    if (!el) return JSON.stringify({ status: 'NOT_FOUND', exists: false });
                    var style = window.getComputedStyle(el);
                    var visible = !(style && (style.display === 'none' || style.visibility === 'hidden'));
                    return JSON.stringify({ status: 'OK', exists: true, visible: visible });
                } catch (e) {
                    return JSON.stringify({ status: 'ERROR', detail: String(e) });
                }
            })();
        """.trimIndent()
    }
}
