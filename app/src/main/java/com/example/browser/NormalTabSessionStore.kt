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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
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
    val activeIndex: Int,
    val savedAt: Long = 0L,
    val source: String = "codec"
)

data class SessionDecodeReport(
    val session: RestoredNormalSession?,
    val failureReason: String? = null,
    val skippedIncognitoCount: Int = 0,
    val skippedInvalidUrlCount: Int = 0
)

data class ReconciledSessionResult(
    val session: RestoredNormalSession?,
    val needsRoomBackfill: Boolean = false,
    val summaryReason: String
)

enum class SessionRestorationState {
    IDLE,
    RESTORING,
    COMPLETED
}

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

    fun toPersistedRecords(tabs: List<TabSession>): List<PersistedTabRecord> =
        tabs.filter { !it.isIncognito }.map { tab ->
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
            tabs = toPersistedRecords(normalOnly)
        )
        return payloadAdapter.toJson(payload)
    }

    fun decodeToTabSessions(
        rawJson: String,
        isAllowedUrl: (String) -> Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ): RestoredNormalSession? = decodeToTabSessionsWithReport(
        rawJson = rawJson,
        isAllowedUrl = isAllowedUrl,
        source = "json",
        nowMillis = nowMillis
    ).session

    fun decodeToTabSessionsWithReport(
        rawJson: String,
        isAllowedUrl: (String) -> Boolean,
        source: String = "json",
        nowMillis: Long = System.currentTimeMillis()
    ): SessionDecodeReport {
        val trimmed = rawJson.trim()
        if (trimmed.isBlank()) {
            return SessionDecodeReport(session = null, failureReason = "empty_payload")
        }

        val payload: PersistedSessionPayload = runCatching {
            when {
                trimmed.startsWith("{") -> payloadAdapter.fromJson(trimmed)
                trimmed.startsWith("[") -> {
                    val list = tabListAdapter.fromJson(trimmed).orEmpty()
                    PersistedSessionPayload(version = 1, activeIndex = 0, tabs = list)
                }
                else -> null
            }
        }.getOrElse { err ->
            return SessionDecodeReport(
                session = null,
                failureReason = "json_parse_error:${err.javaClass.simpleName}"
            )
        } ?: return SessionDecodeReport(session = null, failureReason = "unrecognized_json_shape")

        return validateRecords(
            records = payload.tabs,
            activeTabId = payload.activeTabId,
            activeIndexHint = payload.activeIndex,
            savedAt = payload.savedAt,
            source = source,
            isAllowedUrl = isAllowedUrl,
            nowMillis = nowMillis
        )
    }

    fun validateRecords(
        records: List<PersistedTabRecord>,
        activeTabId: String?,
        activeIndexHint: Int = 0,
        savedAt: Long = 0L,
        source: String = "storage",
        isAllowedUrl: (String) -> Boolean,
        restorePages: Boolean = true,
        nowMillis: Long = System.currentTimeMillis()
    ): SessionDecodeReport {
        if (records.isEmpty()) {
            return SessionDecodeReport(session = null, failureReason = "empty_tabs_list")
        }

        val seenIds = HashSet<String>()
        val restored = ArrayList<TabSession>(records.size)
        var matchedActiveIndex = -1
        var originalValidIndexMapTarget = -1
        var skippedIncognito = 0
        var skippedInvalidUrl = 0

        records.forEachIndexed { rawIdx, record ->
            // Strict private browsing invariant: never restore any private/incognito entry
            if (record.isIncognito) {
                skippedIncognito++
                return@forEachIndexed
            }

            val rawUrl = record.url.trim()
            val isHome = record.isHomePage || rawUrl.isBlank()
            if (!isHome && !isAllowedUrl(rawUrl)) {
                skippedInvalidUrl++
                return@forEachIndexed
            }

            val sanitizedId = record.id.trim()
                .takeIf { it.isNotBlank() && seenIds.add(it) }
                ?: generateUniqueId(seenIds)

            val resolvedTitle = record.title.trim().ifBlank {
                if (isHome) "New Tab" else rawUrl
            }

            val currentOutputIndex = restored.size
            if (!activeTabId.isNullOrBlank() && activeTabId == record.id) {
                matchedActiveIndex = currentOutputIndex
            }
            if (rawIdx == activeIndexHint) {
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
                    isSuspended = false,
                    lastActiveAt = if (record.lastActiveAt > 0L) record.lastActiveAt else nowMillis,
                    updatedAt = if (record.updatedAt > 0L) record.updatedAt else nowMillis
                )
            )
        }

        if (restored.isEmpty()) {
            val reason = when {
                skippedIncognito > 0 && skippedInvalidUrl == 0 -> "only_incognito_entries"
                skippedInvalidUrl > 0 -> "all_urls_invalid"
                else -> "no_valid_tabs"
            }
            return SessionDecodeReport(
                session = null,
                failureReason = reason,
                skippedIncognitoCount = skippedIncognito,
                skippedInvalidUrlCount = skippedInvalidUrl
            )
        }

        val resolvedActiveIdx = when {
            matchedActiveIndex in restored.indices -> matchedActiveIndex
            originalValidIndexMapTarget in restored.indices -> originalValidIndexMapTarget
            else -> activeIndexHint.coerceIn(0, restored.lastIndex)
        }

        // Lazy background restoration when restorePages=true; defer all web tabs when restorePages=false
        val finalized = restored.mapIndexed { idx, tab ->
            val shouldSuspend = !tab.isHomePage && tab.url.isNotBlank() && (!restorePages || idx != resolvedActiveIdx)
            tab.copy(isSuspended = shouldSuspend)
        }

        return SessionDecodeReport(
            session = RestoredNormalSession(
                tabs = finalized,
                activeIndex = resolvedActiveIdx,
                savedAt = savedAt,
                source = source
            ),
            failureReason = null,
            skippedIncognitoCount = skippedIncognito,
            skippedInvalidUrlCount = skippedInvalidUrl
        )
    }

    private fun generateUniqueId(seen: MutableSet<String>): String {
        var candidate = UUID.randomUUID().toString()
        while (!seen.add(candidate)) {
            candidate = UUID.randomUUID().toString()
        }
        return candidate
    }
}

object NormalSessionReconciler {
    fun selectBestSession(
        roomReport: SessionDecodeReport?,
        fileReport: SessionDecodeReport?,
        legacyReport: SessionDecodeReport?
    ): ReconciledSessionResult {
        val roomSession = roomReport?.session?.takeIf { it.tabs.isNotEmpty() }
        val fileSession = fileReport?.session?.takeIf { it.tabs.isNotEmpty() }
        val legacySession = legacyReport?.session?.takeIf { it.tabs.isNotEmpty() }

        return when {
            roomSession != null && fileSession != null -> {
                if (fileSession.savedAt > roomSession.savedAt && fileSession.savedAt > 0L) {
                    ReconciledSessionResult(
                        session = fileSession,
                        needsRoomBackfill = true,
                        summaryReason = "Recovered newer synchronous pause backup (savedAt=${fileSession.savedAt} > room=${roomSession.savedAt})"
                    )
                } else {
                    ReconciledSessionResult(
                        session = roomSession,
                        needsRoomBackfill = false,
                        summaryReason = "Restored authoritative Room session"
                    )
                }
            }

            roomSession != null -> ReconciledSessionResult(
                session = roomSession,
                needsRoomBackfill = false,
                summaryReason = "Restored authoritative Room session"
            )

            fileSession != null -> ReconciledSessionResult(
                session = fileSession,
                needsRoomBackfill = true,
                summaryReason = "Recovered from file/prefs store (Room empty: ${roomReport?.failureReason ?: "none"}); syncing to Room"
            )

            legacySession != null -> ReconciledSessionResult(
                session = legacySession,
                needsRoomBackfill = true,
                summaryReason = "Migrated legacy DataStore session; syncing to Room"
            )

            else -> {
                val reasons = listOfNotNull(
                    roomReport?.failureReason?.let { "room=$it" },
                    fileReport?.failureReason?.let { "file=$it" },
                    legacyReport?.failureReason?.let { "legacy=$it" }
                ).joinToString(", ").ifBlank { "no_saved_session" }
                ReconciledSessionResult(
                    session = null,
                    needsRoomBackfill = false,
                    summaryReason = "No valid saved normal session ($reasons)"
                )
            }
        }
    }

    fun applyRestorePolicy(
        session: RestoredNormalSession,
        restorePages: Boolean
    ): RestoredNormalSession {
        val updatedTabs = session.tabs.mapIndexed { idx, tab ->
            val shouldSuspend = !tab.isHomePage && tab.url.isNotBlank() && (!restorePages || idx != session.activeIndex)
            tab.copy(isSuspended = shouldSuspend)
        }
        return session.copy(tabs = updatedTabs)
    }
}

/**
 * Pure-Kotlin abstraction over durable session persistence backends so lifecycle tests can
 * verify real save, coalescing, failure resilience, and restoration without Android Context.
 */
interface NormalSessionBackend {
    suspend fun saveToRoom(tabs: List<TabSession>, activeTabId: String, savedAt: Long): Result<Int>
    fun saveToFastBackupSync(tabs: List<TabSession>, activeTabId: String, savedAt: Long): Boolean
    suspend fun clearRoom(): Result<Unit>
    fun clearFastBackupSync()
}

/**
 * Serialized, non-cancellable persistence coordinator preventing write races, debounced write
 * loss on rapid termination, or empty default overwrites during startup restoration.
 */
class NormalSessionPersistenceController(
    private val backend: NormalSessionBackend,
    private val scope: CoroutineScope,
    private val logInfo: (title: String, detail: String) -> Unit = { _, _ -> },
    private val logError: (title: String, detail: String, Throwable?) -> Unit = { _, _, _ -> }
) {
    private val stateLock = Any()
    private val writeMutex = Mutex()

    @Volatile
    var restorationState: SessionRestorationState = SessionRestorationState.IDLE
        private set

    private var debounceJob: Job? = null
    private var latestSnapshot: Triple<List<TabSession>, String, Long>? = null

    fun markRestoring() {
        restorationState = SessionRestorationState.RESTORING
    }

    fun markRestorationCompleted() {
        restorationState = SessionRestorationState.COMPLETED
    }

    fun scheduleCoalescedSave(
        tabs: List<TabSession>,
        activeTabId: String,
        reason: String,
        delayMs: Long = 180L,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        if (restorationState != SessionRestorationState.COMPLETED) return
        val normalOnly = tabs.filter { !it.isIncognito }
        if (normalOnly.isEmpty()) return
        val resolvedActive = normalOnly.firstOrNull { it.id == activeTabId }?.id ?: normalOnly.first().id
        synchronized(stateLock) {
            latestSnapshot = Triple(normalOnly, resolvedActive, nowMillis)
            debounceJob?.cancel()
            debounceJob = scope.launch {
                delay(delayMs)
                drainLatestSnapshot(reason)
            }
        }
    }

    fun saveImmediate(
        tabs: List<TabSession>,
        activeTabId: String,
        reason: String,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        if (restorationState != SessionRestorationState.COMPLETED) return
        val normalOnly = tabs.filter { !it.isIncognito }
        if (normalOnly.isEmpty()) return
        val resolvedActive = normalOnly.firstOrNull { it.id == activeTabId }?.id ?: normalOnly.first().id
        logInfo(
            "Session save triggered ($reason)",
            "normalTabCount=${normalOnly.size}, activeTabId=$resolvedActive"
        )
        synchronized(stateLock) {
            debounceJob?.cancel()
            debounceJob = null
            latestSnapshot = Triple(normalOnly, resolvedActive, nowMillis)
        }
        backend.saveToFastBackupSync(normalOnly, resolvedActive, nowMillis)
        scope.launch {
            drainLatestSnapshot(reason)
        }
    }

    fun flushSync(
        tabs: List<TabSession>,
        activeTabId: String,
        reason: String,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        if (restorationState != SessionRestorationState.COMPLETED) {
            logInfo(
                "Session flush skipped ($reason)",
                "restorationState=$restorationState"
            )
            return false
        }
        val normalOnly = tabs.filter { !it.isIncognito }
        if (normalOnly.isEmpty()) return false
        val resolvedActive = normalOnly.firstOrNull { it.id == activeTabId }?.id ?: normalOnly.first().id
        logInfo(
            "Session flush triggered ($reason)",
            "normalTabCount=${normalOnly.size}, activeTabId=$resolvedActive"
        )
        synchronized(stateLock) {
            debounceJob?.cancel()
            debounceJob = null
            latestSnapshot = Triple(normalOnly, resolvedActive, nowMillis)
        }
        val backupOk = backend.saveToFastBackupSync(normalOnly, resolvedActive, nowMillis)
        scope.launch {
            drainLatestSnapshot("$reason/flush")
        }
        return backupOk
    }

    private suspend fun drainLatestSnapshot(reason: String) {
        withContext(NonCancellable) {
            writeMutex.withLock {
                val pending = synchronized(stateLock) {
                    val snap = latestSnapshot
                    latestSnapshot = null
                    snap
                } ?: return@withLock

                val (normalTabs, activeId, savedAt) = pending
                backend.saveToFastBackupSync(normalTabs, activeId, savedAt)
                val roomRes = backend.saveToRoom(normalTabs, activeId, savedAt)
                roomRes.onSuccess { count ->
                    logInfo(
                        "Session save completed ($reason)",
                        "Persisted $count normal tab(s), activeTabId=$activeId"
                    )
                }.onFailure { err ->
                    logError(
                        "Session save failed ($reason)",
                        "Database transaction failed for activeTabId=$activeId; backup retained.",
                        err
                    )
                }
            }
        }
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

    fun saveSessionSync(
        tabs: List<TabSession>,
        activeTabId: String,
        savedAt: Long = System.currentTimeMillis()
    ): Boolean {
        val normalOnly = tabs.filter { !it.isIncognito }
        if (normalOnly.isEmpty()) {
            NovaDiagnostics.log(
                category = DiagnosticCategory.SESSION,
                severity = DiagnosticSeverity.WARNING,
                title = "Skipped empty normal session write",
                detail = "Refusing to overwrite stored normal session with 0 normal tabs."
            )
            return false
        }
        val json = runCatching {
            NormalSessionCodec.encode(normalOnly, activeTabId, nowMillis = savedAt)
        }.onFailure { err ->
            NovaDiagnostics.log(
                category = DiagnosticCategory.SESSION,
                severity = DiagnosticSeverity.ERROR,
                title = "Normal session encoding failed",
                detail = "Could not serialize active normal tabs.",
                throwable = err
            )
        }.getOrNull() ?: return false

        return saveRawJsonSync(json)
    }

    fun saveRawJsonSync(json: String): Boolean = synchronized(ioLock) {
        if (json.isBlank()) return@synchronized false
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
                category = DiagnosticCategory.SESSION,
                severity = DiagnosticSeverity.ERROR,
                title = "Normal session file write failed",
                detail = "Attempting SharedPreferences session backup.",
                throwable = err
            )
            runCatching { prefs.edit().putString(KEY_SESSION_JSON_BACKUP, json).commit() }
        }.getOrDefault(false)
    }

    fun loadSessionReportSync(
        isAllowedUrl: (String) -> Boolean = BrowserUrlUtils::isAllowedWebUrl
    ): SessionDecodeReport = synchronized(ioLock) {
        val primaryJson = runCatching {
            if (sessionFile.exists() && sessionFile.length() > 0L) {
                sessionFile.readText(Charsets.UTF_8)
            } else null
        }.onFailure { err ->
            NovaDiagnostics.log(
                category = DiagnosticCategory.SESSION,
                severity = DiagnosticSeverity.WARNING,
                title = "Primary session file read failed",
                detail = "Checking SharedPreferences backup.",
                throwable = err
            )
        }.getOrNull()

        val primaryReport = primaryJson?.let {
            NormalSessionCodec.decodeToTabSessionsWithReport(it, isAllowedUrl, source = "file")
        }
        if (primaryReport?.session != null) {
            val withFavicons = primaryReport.session.tabs.map { tab ->
                if (tab.isHomePage) tab else tab.copy(favicon = loadFaviconSync(tab.id))
            }
            return@synchronized primaryReport.copy(session = primaryReport.session.copy(tabs = withFavicons))
        }

        if (primaryReport?.failureReason != null && primaryJson.isNotBlank()) {
            NovaDiagnostics.log(
                category = DiagnosticCategory.SESSION,
                severity = DiagnosticSeverity.WARNING,
                title = "Primary session file decode fell back",
                detail = "Reason=${primaryReport.failureReason}"
            )
        }

        val backupJson = prefs.getString(KEY_SESSION_JSON_BACKUP, null)
        val backupReport = backupJson?.let {
            NormalSessionCodec.decodeToTabSessionsWithReport(it, isAllowedUrl, source = "prefs_backup")
        }
        if (backupReport?.session != null) {
            val withFavicons = backupReport.session.tabs.map { tab ->
                if (tab.isHomePage) tab else tab.copy(favicon = loadFaviconSync(tab.id))
            }
            return@synchronized backupReport.copy(session = backupReport.session.copy(tabs = withFavicons))
        }

        backupReport ?: primaryReport ?: SessionDecodeReport(session = null, failureReason = "no_file_or_backup")
    }

    fun loadSessionSync(
        isAllowedUrl: (String) -> Boolean = BrowserUrlUtils::isAllowedWebUrl
    ): RestoredNormalSession? = loadSessionReportSync(isAllowedUrl).session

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
        private const val KEY_SESSION_JSON_BACKUP = "session_json_backup"
        private const val SESSION_DIR_NAME = "nova_session"
        private const val SESSION_FILE_NAME = "normal_session.json"
        private const val MAX_FAVICON_PX = 64
        private const val MAX_FAVICON_BYTES = 256 * 1024L
        private const val MAX_WEBSTATE_BYTES = 768 * 1024
    }
}
