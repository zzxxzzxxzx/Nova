package com.example.browser

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import android.os.Parcel
import com.example.diagnostics.DiagnosticCategory
import com.example.diagnostics.DiagnosticSeverity
import com.example.diagnostics.NovaDiagnostics
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

@JsonClass(generateAdapter = true)
data class PersistedTabRecord(
    val id: String = "",
    val url: String = "",
    val title: String = "New Tab",
    val isHomePage: Boolean = true,
    val isDesktopMode: Boolean = false,
    val lastActiveAt: Long = 0L,
    val updatedAt: Long = 0L,
    val topicGroup: String? = null,
    val isIncognito: Boolean = false
)

@JsonClass(generateAdapter = true)
data class PersistedSessionPayload(
    val version: Int = 2,
    val activeTabId: String? = null,
    val activeIndex: Int = 0,
    val savedAt: Long = 0L,
    val tabs: List<PersistedTabRecord> = emptyList()
)

data class RestoredNormalSession(
    val tabs: List<TabSession>,
    val activeIndex: Int
)

/**
 * Pure-Kotlin codec for Normal browsing session persistence and validation.
 * Runs identically in Android runtime and pure JVM unit tests without org.json stubs.
 */
object NormalSessionCodec {

    private val moshi: Moshi by lazy { Moshi.Builder().build() }
    private val payloadAdapter by lazy { moshi.adapter(PersistedSessionPayload::class.java) }
    private val tabListAdapter by lazy {
        val type = Types.newParameterizedType(List::class.java, PersistedTabRecord::class.java)
        moshi.adapter<List<PersistedTabRecord>>(type)
    }

    fun encode(
        tabs: List<TabSession>,
        activeTabId: String,
        nowMillis: Long = System.currentTimeMillis()
    ): String {
        val normalOnly = tabs.filter { !it.isIncognito }
        val activeIdx = normalOnly.indexOfFirst { it.id == activeTabId }.coerceAtLeast(0)
        val resolvedActiveId = normalOnly.getOrNull(activeIdx)?.id
        val payload = PersistedSessionPayload(
            version = 2,
            activeTabId = resolvedActiveId,
            activeIndex = activeIdx,
            savedAt = nowMillis,
            tabs = normalOnly.map { tab ->
                val cleanUrl = if (tab.isHomePage) "" else tab.url.trim()
                PersistedTabRecord(
                    id = tab.id,
                    url = cleanUrl,
                    title = tab.title.ifBlank { if (tab.isHomePage) "New Tab" else cleanUrl },
                    isHomePage = tab.isHomePage || cleanUrl.isBlank(),
                    isDesktopMode = tab.isDesktopMode,
                    lastActiveAt = tab.lastActiveAt,
                    updatedAt = tab.updatedAt,
                    topicGroup = tab.topicGroup,
                    isIncognito = false
                )
            }
        )
        return payloadAdapter.toJson(payload)
    }

    fun decodeToTabSessions(
        rawJson: String,
        isAllowedUrl: (String) -> Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ): RestoredNormalSession? {
        val trimmed = rawJson.trim()
        if (trimmed.isBlank()) return null

        val payload: PersistedSessionPayload = runCatching {
            when {
                trimmed.startsWith("{") -> payloadAdapter.fromJson(trimmed)
                trimmed.startsWith("[") -> {
                    val list = tabListAdapter.fromJson(trimmed).orEmpty()
                    PersistedSessionPayload(version = 1, activeIndex = 0, tabs = list)
                }
                else -> null
            }
        }.getOrNull() ?: return null

        if (payload.tabs.isEmpty()) return null

        val seenIds = HashSet<String>()
        val restored = ArrayList<TabSession>(payload.tabs.size)
        var matchedActiveIndex = -1
        var originalValidIndexMapTarget = -1

        payload.tabs.forEachIndexed { rawIdx, record ->
            // Strict private browsing invariant: never restore any private/incognito entry
            if (record.isIncognito) return@forEachIndexed

            val rawUrl = record.url.trim()
            val isHome = record.isHomePage || rawUrl.isBlank()
            if (!isHome && !isAllowedUrl(rawUrl)) {
                // Skip corrupted or disallowed URL records cleanly
                return@forEachIndexed
            }

            val sanitizedId = record.id.trim()
                .takeIf { it.isNotBlank() && seenIds.add(it) }
                ?: generateUniqueId(seenIds)

            val resolvedTitle = record.title.trim().ifBlank {
                if (isHome) "New Tab" else rawUrl
            }

            val currentOutputIndex = restored.size
            if (!payload.activeTabId.isNullOrBlank() && payload.activeTabId == record.id) {
                matchedActiveIndex = currentOutputIndex
            }
            if (rawIdx == payload.activeIndex) {
                originalValidIndexMapTarget = currentOutputIndex
            }

            restored.add(
                TabSession(
                    id = sanitizedId,
                    isIncognito = false,
                    isHomePage = isHome,
                    url = if (isHome) "" else rawUrl,
                    title = resolvedTitle,
                    progress = if (isHome) 0 else 100,
                    isLoading = false,
                    isDesktopMode = record.isDesktopMode,
                    isSecureHttps = !isHome && rawUrl.startsWith("https://", ignoreCase = true),
                    topicGroup = record.topicGroup,
                    isSuspended = false, // Assigned below once active index is resolved
                    lastActiveAt = if (record.lastActiveAt > 0L) record.lastActiveAt else nowMillis,
                    updatedAt = if (record.updatedAt > 0L) record.updatedAt else nowMillis
                )
            )
        }

        if (restored.isEmpty()) return null

        val resolvedActiveIdx = when {
            matchedActiveIndex in restored.indices -> matchedActiveIndex
            originalValidIndexMapTarget in restored.indices -> originalValidIndexMapTarget
            else -> payload.activeIndex.coerceIn(0, restored.lastIndex)
        }

        // Lazy background restoration: mark inactive web tabs as suspended so only active tab loads eagerly
        val finalized = restored.mapIndexed { idx, tab ->
            val shouldSuspend = !tab.isHomePage && tab.url.isNotBlank() && idx != resolvedActiveIdx
            tab.copy(isSuspended = shouldSuspend)
        }

        return RestoredNormalSession(tabs = finalized, activeIndex = resolvedActiveIdx)
    }

    private fun generateUniqueId(seen: MutableSet<String>): String {
        var candidate = UUID.randomUUID().toString()
        while (!seen.add(candidate)) {
            candidate = UUID.randomUUID().toString()
        }
        return candidate
    }
}

/**
 * Durable, crash-safe storage for Normal browsing session state (tab list, active tab, favicons,
 * and serialized WebView navigation bundles). Never persists Private/Incognito tabs or data.
 */
class NormalTabSessionStore(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val sessionDir = File(appContext.filesDir, SESSION_DIR_NAME).apply { mkdirs() }
    private val sessionFile = File(sessionDir, SESSION_FILE_NAME)
    private val tempSessionFile = File(sessionDir, "$SESSION_FILE_NAME.tmp")
    private val faviconsDir = File(sessionDir, "favicons").apply { mkdirs() }
    private val webStateDir = File(sessionDir, "webstate").apply { mkdirs() }
    private val ioLock = Any()

    fun isRestoreEnabledSync(): Boolean = prefs.getBoolean(KEY_RESTORE_ENABLED, true)

    fun setRestoreEnabledSync(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_RESTORE_ENABLED, enabled).commit()
        if (!enabled) {
            clearSessionSync()
        }
    }

    fun saveSessionSync(tabs: List<TabSession>, activeTabId: String): Boolean {
        val json = runCatching {
            NormalSessionCodec.encode(tabs, activeTabId)
        }.onFailure { err ->
            NovaDiagnostics.log(
                category = DiagnosticCategory.DATABASE,
                severity = DiagnosticSeverity.WARNING,
                title = "Normal session encoding failed",
                detail = "Could not serialize active normal tabs.",
                throwable = err
            )
        }.getOrNull() ?: return false

        return saveRawJsonSync(json)
    }

    fun saveRawJsonSync(json: String): Boolean = synchronized(ioLock) {
        runCatching {
            sessionDir.mkdirs()
            FileOutputStream(tempSessionFile).use { fos ->
                fos.write(json.toByteArray(Charsets.UTF_8))
                fos.flush()
                runCatching { fos.fd.sync() }
            }
            if (sessionFile.exists()) {
                sessionFile.delete()
            }
            if (!tempSessionFile.renameTo(sessionFile)) {
                sessionFile.writeText(json, Charsets.UTF_8)
                tempSessionFile.delete()
            }
            prefs.edit().putString(KEY_SESSION_JSON_BACKUP, json).commit()
            true
        }.onFailure { err ->
            NovaDiagnostics.log(
                category = DiagnosticCategory.DATABASE,
                severity = DiagnosticSeverity.WARNING,
                title = "Normal session write failed",
                detail = "Falling back to SharedPreferences session backup.",
                throwable = err
            )
            runCatching { prefs.edit().putString(KEY_SESSION_JSON_BACKUP, json).commit() }
        }.getOrDefault(false)
    }

    fun loadSessionSync(
        isAllowedUrl: (String) -> Boolean = BrowserUrlUtils::isAllowedWebUrl
    ): RestoredNormalSession? = synchronized(ioLock) {
        val primaryJson = runCatching {
            if (sessionFile.exists() && sessionFile.length() > 0L) {
                sessionFile.readText(Charsets.UTF_8)
            } else null
        }.getOrNull()

        val backupJson = prefs.getString(KEY_SESSION_JSON_BACKUP, null)

        val decoded = primaryJson?.let { NormalSessionCodec.decodeToTabSessions(it, isAllowedUrl) }
            ?: backupJson?.let { NormalSessionCodec.decodeToTabSessions(it, isAllowedUrl) }
            ?: return@synchronized null

        val withFavicons = decoded.tabs.map { tab ->
            if (tab.isHomePage) tab else tab.copy(favicon = loadFaviconSync(tab.id))
        }
        decoded.copy(tabs = withFavicons)
    }

    fun clearSessionSync() = synchronized(ioLock) {
        runCatching {
            if (sessionFile.exists()) sessionFile.delete()
            if (tempSessionFile.exists()) tempSessionFile.delete()
            prefs.edit().remove(KEY_SESSION_JSON_BACKUP).commit()
            faviconsDir.listFiles()?.forEach { it.delete() }
            webStateDir.listFiles()?.forEach { it.delete() }
        }
    }

    fun saveFaviconSync(tabId: String, bitmap: Bitmap) {
        if (tabId.isBlank() || bitmap.isRecycled) return
        synchronized(ioLock) {
            runCatching {
                faviconsDir.mkdirs()
                val scaled = if (bitmap.width > MAX_FAVICON_PX || bitmap.height > MAX_FAVICON_PX) {
                    Bitmap.createScaledBitmap(bitmap, MAX_FAVICON_PX, MAX_FAVICON_PX, true)
                } else {
                    bitmap
                }
                val file = File(faviconsDir, "${sanitizeFileName(tabId)}.png")
                FileOutputStream(file).use { out ->
                    scaled.compress(Bitmap.CompressFormat.PNG, 90, out)
                    out.flush()
                }
                if (scaled !== bitmap) {
                    scaled.recycle()
                }
            }
        }
    }

    fun loadFaviconSync(tabId: String): Bitmap? {
        if (tabId.isBlank()) return null
        val file = File(faviconsDir, "${sanitizeFileName(tabId)}.png")
        if (!file.exists() || file.length() <= 0L || file.length() > MAX_FAVICON_BYTES) return null
        return runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
    }

    fun saveWebStateBundleSync(tabId: String, bundle: Bundle) {
        if (tabId.isBlank() || bundle.isEmpty) return
        val bytes = marshalBundle(bundle) ?: return
        if (bytes.size > MAX_WEBSTATE_BYTES) return
        synchronized(ioLock) {
            runCatching {
                webStateDir.mkdirs()
                val target = File(webStateDir, "${sanitizeFileName(tabId)}.bin")
                val tmp = File(webStateDir, "${sanitizeFileName(tabId)}.bin.tmp")
                FileOutputStream(tmp).use { fos ->
                    fos.write(bytes)
                    fos.flush()
                }
                if (target.exists()) target.delete()
                if (!tmp.renameTo(target)) {
                    target.writeBytes(bytes)
                    tmp.delete()
                }
            }
        }
    }

    fun loadWebStateBundleSync(tabId: String): Bundle? {
        if (tabId.isBlank()) return null
        val file = File(webStateDir, "${sanitizeFileName(tabId)}.bin")
        if (!file.exists() || file.length() <= 0L || file.length() > MAX_WEBSTATE_BYTES) return null
        val bytes = synchronized(ioLock) {
            runCatching { file.readBytes() }.getOrNull()
        } ?: return null
        return unmarshalBundle(bytes)
    }

    fun deleteTabArtifacts(tabId: String) {
        if (tabId.isBlank()) return
        val safe = sanitizeFileName(tabId)
        synchronized(ioLock) {
            runCatching { File(faviconsDir, "$safe.png").delete() }
            runCatching { File(webStateDir, "$safe.bin").delete() }
            runCatching { File(webStateDir, "$safe.bin.tmp").delete() }
        }
    }

    fun pruneOrphanedArtifacts(activeNormalTabIds: Set<String>) {
        val safeKeep = activeNormalTabIds.mapTo(HashSet()) { sanitizeFileName(it) }
        synchronized(ioLock) {
            runCatching {
                faviconsDir.listFiles()?.forEach { f ->
                    val base = f.nameWithoutExtension
                    if (base !in safeKeep) f.delete()
                }
                webStateDir.listFiles()?.forEach { f ->
                    val base = f.name.substringBefore('.')
                    if (base !in safeKeep) f.delete()
                }
            }
        }
    }

    private fun marshalBundle(bundle: Bundle): ByteArray? {
        val parcel = Parcel.obtain()
        return try {
            parcel.writeBundle(bundle)
            parcel.marshall()
        } catch (_: Throwable) {
            null
        } finally {
            parcel.recycle()
        }
    }

    private fun unmarshalBundle(bytes: ByteArray): Bundle? {
        val parcel = Parcel.obtain()
        return try {
            parcel.unmarshall(bytes, 0, bytes.size)
            parcel.setDataPosition(0)
            parcel.readBundle(android.webkit.WebView::class.java.classLoader)
        } catch (_: Throwable) {
            null
        } finally {
            parcel.recycle()
        }
    }

    private fun sanitizeFileName(id: String): String =
        id.replace(Regex("[^a-zA-Z0-9._-]"), "_")

    companion object {
        private const val PREFS_NAME = "nova_session_prefs"
        private const val KEY_RESTORE_ENABLED = "restore_enabled"
        private const val KEY_SESSION_JSON_BACKUP = "session_json_backup"
        private const val SESSION_DIR_NAME = "nova_session"
        private const val SESSION_FILE_NAME = "normal_session.json"
        private const val MAX_FAVICON_PX = 64
        private const val MAX_FAVICON_BYTES = 256 * 1024L
        private const val MAX_WEBSTATE_BYTES = 768 * 1024
    }
}
