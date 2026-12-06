package com.example.browser

import android.content.Context
import android.content.SharedPreferences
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
    val desktopOverride: Boolean? = null,
    val lastActiveAt: Long = 0L,
    val updatedAt: Long = 0L,
    val topicGroup: String? = null,
    val timeline: List<TabTimelineEntry> = emptyList(),
    val timelineIndex: Int = -1,
    val isIncognito: Boolean = false
)

@JsonClass(generateAdapter = true)
data class PersistedSessionPayload(
    val version: Int = 3,
    val profileId: String = "default",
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
                desktopOverride = tab.desktopOverride,
                lastActiveAt = tab.lastActiveAt,
                updatedAt = tab.updatedAt,
                topicGroup = tab.topicGroup,
                timeline = tab.timeline,
                timelineIndex = tab.timelineIndex,
                isIncognito = false
            )
        }

    fun encode(
        tabs: List<TabSession>,
        activeTabId: String,
        profileId: String = "default",
        nowMillis: Long = System.currentTimeMillis()
    ): String {
        val normalOnly = tabs.filter { !it.isIncognito }
        val activeIdx = normalOnly.indexOfFirst { it.id == activeTabId }.coerceAtLeast(0)
        val resolvedActiveId = normalOnly.getOrNull(activeIdx)?.id
        val payload = PersistedSessionPayload(
            version = 3,
            profileId = profileId,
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
        profileId: String = "default",
        nowMillis: Long = System.currentTimeMillis()
    ): RestoredNormalSession? = decodeToTabSessionsWithReport(
        rawJson = rawJson,
        isAllowedUrl = isAllowedUrl,
        source = "json",
        profileId = profileId,
        nowMillis = nowMillis
    ).session

    fun decodeToTabSessionsWithReport(
        rawJson: String,
        isAllowedUrl: (String) -> Boolean,
        source: String = "json",
        profileId: String = "default",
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
                    PersistedSessionPayload(version = 1, profileId = profileId, activeIndex = 0, tabs = list)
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
            profileId = profileId,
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
        profileId: String = "default",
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

            val validTimeline = record.timeline.filter { it.url.isNotBlank() }
            val resolvedTimeline = if (validTimeline.isEmpty() && !isHome && rawUrl.isNotBlank()) {
                listOf(
                    TabTimelineEntry(
                        url = rawUrl,
                        title = resolvedTitle,
                        visitedAt = if (record.updatedAt > 0L) record.updatedAt else nowMillis
                    )
                )
            } else {
                validTimeline
            }
            val resolvedTimelineIdx = when {
                resolvedTimeline.isEmpty() -> -1
                record.timelineIndex in resolvedTimeline.indices -> record.timelineIndex
                else -> resolvedTimeline.lastIndex
            }

            restored.add(
                TabSession(
                    id = sanitizedId,
                    profileId = profileId,
                    isIncognito = false,
                    isHomePage = isHome,
                    url = if (isHome) "" else rawUrl,
                    title = resolvedTitle,
                    progress = if (isHome) 0 else 100,
                    isLoading = false,
                    isDesktopMode = record.isDesktopMode,
                    desktopOverride = record.desktopOverride,
                    isSecureHttps = !isHome && rawUrl.startsWith("https://", ignoreCase = true),
                    topicGroup = record.topicGroup,
                    isSuspended = false,
                    timeline = resolvedTimeline,
                    timelineIndex = resolvedTimelineIdx,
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

interface NormalSessionBackend {
    suspend fun saveToRoom(
        tabs: List<TabSession>,
        activeTabId: String,
        savedAt: Long,
        profileId: String = "default"
    ): Result<Int>
    fun saveToFastBackupSync(
        tabs: List<TabSession>,
        activeTabId: String,
        savedAt: Long,
        profileId: String = "default"
    ): Boolean
    suspend fun clearRoom(profileId: String = "default"): Result<Unit>
    fun clearFastBackupSync(profileId: String = "default")
}

class NormalSessionPersistenceController(
    private val backend: NormalSessionBackend,
    private val scope: CoroutineScope,
    private val logInfo: (title: String, detail: String) -> Unit = { _, _ -> },
    private val logError: (title: String, detail: String, Throwable?) -> Unit = { _, _, _ -> }
) {
    private data class PendingSessionSnapshot(
        val tabs: List<TabSession>,
        val activeTabId: String,
        val savedAt: Long,
        val profileId: String
    )

    private val stateLock = Any()
    private val writeMutex = Mutex()

    @Volatile
    var restorationState: SessionRestorationState = SessionRestorationState.IDLE
        private set

    private var debounceJob: Job? = null
    private val pendingByProfile = LinkedHashMap<String, PendingSessionSnapshot>()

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
        nowMillis: Long = System.currentTimeMillis(),
        profileId: String = "default"
    ) {
        if (restorationState != SessionRestorationState.COMPLETED) return
        val normalOnly = tabs.filter { !it.isIncognito }
        if (normalOnly.isEmpty()) return
        val resolvedActive = normalOnly.firstOrNull { it.id == activeTabId }?.id ?: normalOnly.first().id
        val cleanProfileId = profileId.trim().ifBlank { "default" }
        synchronized(stateLock) {
            pendingByProfile[cleanProfileId] = PendingSessionSnapshot(
                tabs = normalOnly,
                activeTabId = resolvedActive,
                savedAt = nowMillis,
                profileId = cleanProfileId
            )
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
        nowMillis: Long = System.currentTimeMillis(),
        profileId: String = "default"
    ) {
        if (restorationState != SessionRestorationState.COMPLETED) return
        val normalOnly = tabs.filter { !it.isIncognito }
        if (normalOnly.isEmpty()) return
        val resolvedActive = normalOnly.firstOrNull { it.id == activeTabId }?.id ?: normalOnly.first().id
        val cleanProfileId = profileId.trim().ifBlank { "default" }
        logInfo(
            "Session save triggered ($reason)",
            "profileId=$cleanProfileId, normalTabCount=${normalOnly.size}, activeTabId=$resolvedActive"
        )
        synchronized(stateLock) {
            debounceJob?.cancel()
            debounceJob = null
            pendingByProfile[cleanProfileId] = PendingSessionSnapshot(
                tabs = normalOnly,
                activeTabId = resolvedActive,
                savedAt = nowMillis,
                profileId = cleanProfileId
            )
        }
        backend.saveToFastBackupSync(normalOnly, resolvedActive, nowMillis, cleanProfileId)
        scope.launch {
            drainLatestSnapshot(reason)
        }
    }

    fun flushSync(
        tabs: List<TabSession>,
        activeTabId: String,
        reason: String,
        nowMillis: Long = System.currentTimeMillis(),
        profileId: String = "default"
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
        val cleanProfileId = profileId.trim().ifBlank { "default" }
        logInfo(
            "Session flush triggered ($reason)",
            "profileId=$cleanProfileId, normalTabCount=${normalOnly.size}, activeTabId=$resolvedActive"
        )
        synchronized(stateLock) {
            debounceJob?.cancel()
            debounceJob = null
            pendingByProfile[cleanProfileId] = PendingSessionSnapshot(
                tabs = normalOnly,
                activeTabId = resolvedActive,
                savedAt = nowMillis,
                profileId = cleanProfileId
            )
        }
        val backupOk = backend.saveToFastBackupSync(normalOnly, resolvedActive, nowMillis, cleanProfileId)
        scope.launch {
            drainLatestSnapshot("$reason/flush")
        }
        return backupOk
    }

    private suspend fun drainLatestSnapshot(reason: String) {
        withContext(NonCancellable) {
            writeMutex.withLock {
                val pendingList = synchronized(stateLock) {
                    if (pendingByProfile.isEmpty()) return@synchronized emptyList()
                    val copy = pendingByProfile.values.toList()
                    pendingByProfile.clear()
                    copy
                }
                if (pendingList.isEmpty()) return@withLock

                pendingList.forEach { pending ->
                    backend.saveToFastBackupSync(
                        pending.tabs,
                        pending.activeTabId,
                        pending.savedAt,
                        pending.profileId
                    )
                    val roomRes = backend.saveToRoom(
                        pending.tabs,
                        pending.activeTabId,
                        pending.savedAt,
                        pending.profileId
                    )
                    roomRes.onSuccess { count ->
                        logInfo(
                            "Session save completed ($reason)",
                            "profileId=${pending.profileId}, Persisted $count normal tab(s), activeTabId=${pending.activeTabId}"
                        )
                    }.onFailure { err ->
                        logError(
                            "Session save failed ($reason)",
                            "Database transaction failed for profileId=${pending.profileId}, activeTabId=${pending.activeTabId}; backup retained.",
                            err
                        )
                    }
                }
            }
        }
    }
}

/**
 * Durable, crash-safe storage for Normal browsing session state (tab list, active tab, favicons,
 * scaled tab thumbnails, and serialized WebView navigation bundles), scoped per browser profile.
 * Never persists Private/Incognito tabs or data.
 */
class NormalTabSessionStore(context: Context) {

    private data class ProfileStoragePaths(
        val prefs: SharedPreferences,
        val sessionDir: File,
        val sessionFile: File,
        val tempSessionFile: File,
        val faviconsDir: File,
        val thumbnailsDir: File,
        val webStateDir: File
    )

    private val appContext = context.applicationContext
    private val rootSessionDir = File(appContext.filesDir, SESSION_DIR_NAME).apply { mkdirs() }
    private val ioLock = Any()

    private fun resolvePaths(profileId: String): ProfileStoragePaths {
        val cleanId = profileId.trim().ifBlank { "default" }
        return if (cleanId == "default") {
            ProfileStoragePaths(
                prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE),
                sessionDir = rootSessionDir.apply { mkdirs() },
                sessionFile = File(rootSessionDir, SESSION_FILE_NAME),
                tempSessionFile = File(rootSessionDir, "$SESSION_FILE_NAME.tmp"),
                faviconsDir = File(rootSessionDir, "favicons").apply { mkdirs() },
                thumbnailsDir = File(rootSessionDir, "thumbnails").apply { mkdirs() },
                webStateDir = File(rootSessionDir, "webstate").apply { mkdirs() }
            )
        } else {
            val safeId = sanitizeFileName(cleanId)
            val profileDir = File(File(rootSessionDir, "profiles"), safeId).apply { mkdirs() }
            ProfileStoragePaths(
                prefs = appContext.getSharedPreferences("${PREFS_NAME}_$safeId", Context.MODE_PRIVATE),
                sessionDir = profileDir,
                sessionFile = File(profileDir, SESSION_FILE_NAME),
                tempSessionFile = File(profileDir, "$SESSION_FILE_NAME.tmp"),
                faviconsDir = File(profileDir, "favicons").apply { mkdirs() },
                thumbnailsDir = File(profileDir, "thumbnails").apply { mkdirs() },
                webStateDir = File(profileDir, "webstate").apply { mkdirs() }
            )
        }
    }

    fun saveSessionSync(
        tabs: List<TabSession>,
        activeTabId: String,
        savedAt: Long = System.currentTimeMillis(),
        profileId: String = "default"
    ): Boolean {
        val normalOnly = tabs.filter { !it.isIncognito }
        if (normalOnly.isEmpty()) {
            NovaDiagnostics.log(
                category = DiagnosticCategory.SESSION,
                severity = DiagnosticSeverity.WARNING,
                title = "Skipped empty normal session write",
                detail = "Refusing to overwrite stored normal session with 0 normal tabs (profile=$profileId)."
            )
            return false
        }
        val json = runCatching {
            NormalSessionCodec.encode(
                tabs = normalOnly,
                activeTabId = activeTabId,
                profileId = profileId,
                nowMillis = savedAt
            )
        }.onFailure { err ->
            NovaDiagnostics.log(
                category = DiagnosticCategory.SESSION,
                severity = DiagnosticSeverity.ERROR,
                title = "Normal session encoding failed",
                detail = "Could not serialize active normal tabs.",
                throwable = err
            )
        }.getOrNull() ?: return false

        return saveRawJsonSync(json, profileId)
    }

    fun saveRawJsonSync(json: String, profileId: String = "default"): Boolean = synchronized(ioLock) {
        if (json.isBlank()) return@synchronized false
        val paths = resolvePaths(profileId)
        runCatching {
            paths.sessionDir.mkdirs()
            FileOutputStream(paths.tempSessionFile).use { fos ->
                fos.write(json.toByteArray(Charsets.UTF_8))
                fos.flush()
                runCatching { fos.fd.sync() }
            }
            if (paths.sessionFile.exists()) {
                paths.sessionFile.delete()
            }
            if (!paths.tempSessionFile.renameTo(paths.sessionFile)) {
                paths.sessionFile.writeText(json, Charsets.UTF_8)
                paths.tempSessionFile.delete()
            }
            paths.prefs.edit().putString(KEY_SESSION_JSON_BACKUP, json).commit()
            true
        }.onFailure { err ->
            NovaDiagnostics.log(
                category = DiagnosticCategory.SESSION,
                severity = DiagnosticSeverity.ERROR,
                title = "Normal session file write failed",
                detail = "Attempting SharedPreferences session backup.",
                throwable = err
            )
            runCatching { paths.prefs.edit().putString(KEY_SESSION_JSON_BACKUP, json).commit() }
        }.getOrDefault(false)
    }

    fun loadSessionReportSync(
        isAllowedUrl: (String) -> Boolean = BrowserUrlUtils::isAllowedWebUrl,
        profileId: String = "default"
    ): SessionDecodeReport = synchronized(ioLock) {
        val paths = resolvePaths(profileId)
        val primaryJson = runCatching {
            if (paths.sessionFile.exists() && paths.sessionFile.length() > 0L) {
                paths.sessionFile.readText(Charsets.UTF_8)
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
            NormalSessionCodec.decodeToTabSessionsWithReport(
                rawJson = it,
                isAllowedUrl = isAllowedUrl,
                source = "file",
                profileId = profileId
            )
        }
        if (primaryReport?.session != null) {
            val hydrated = primaryReport.session.tabs.map { tab ->
                if (tab.isHomePage) tab else tab.copy(
                    favicon = loadFaviconSync(tab.id, profileId)
                )
            }
            return@synchronized primaryReport.copy(session = primaryReport.session.copy(tabs = hydrated))
        }

        if (primaryReport?.failureReason != null && primaryJson.isNotBlank()) {
            NovaDiagnostics.log(
                category = DiagnosticCategory.SESSION,
                severity = DiagnosticSeverity.WARNING,
                title = "Primary session file decode fell back",
                detail = "Reason=${primaryReport.failureReason}"
            )
        }

        val backupJson = paths.prefs.getString(KEY_SESSION_JSON_BACKUP, null)
        val backupReport = backupJson?.let {
            NormalSessionCodec.decodeToTabSessionsWithReport(
                rawJson = it,
                isAllowedUrl = isAllowedUrl,
                source = "prefs_backup",
                profileId = profileId
            )
        }
        if (backupReport?.session != null) {
            val hydrated = backupReport.session.tabs.map { tab ->
                if (tab.isHomePage) tab else tab.copy(
                    favicon = loadFaviconSync(tab.id, profileId)
                )
            }
            return@synchronized backupReport.copy(session = backupReport.session.copy(tabs = hydrated))
        }

        backupReport ?: primaryReport ?: SessionDecodeReport(session = null, failureReason = "no_file_or_backup")
    }

    fun loadSessionSync(
        isAllowedUrl: (String) -> Boolean = BrowserUrlUtils::isAllowedWebUrl,
        profileId: String = "default"
    ): RestoredNormalSession? = loadSessionReportSync(isAllowedUrl, profileId).session

    fun clearSessionSync(profileId: String = "default") = synchronized(ioLock) {
        val paths = resolvePaths(profileId)
        runCatching {
            if (paths.sessionFile.exists()) paths.sessionFile.delete()
            if (paths.tempSessionFile.exists()) paths.tempSessionFile.delete()
            paths.prefs.edit().remove(KEY_SESSION_JSON_BACKUP).commit()
            paths.faviconsDir.listFiles()?.forEach { it.delete() }
            paths.thumbnailsDir.listFiles()?.forEach { it.delete() }
            paths.webStateDir.listFiles()?.forEach { it.delete() }
        }
    }

    fun deleteCustomProfileStorageSync(profileId: String) {
        val cleanId = profileId.trim()
        if (cleanId.isBlank() || cleanId == "default") return
        synchronized(ioLock) {
            val paths = resolvePaths(cleanId)
            runCatching {
                paths.prefs.edit().clear().commit()
                paths.sessionDir.deleteRecursively()
            }
        }
    }

    fun saveFaviconSync(tabId: String, bitmap: Bitmap, profileId: String = "default") {
        if (tabId.isBlank() || bitmap.isRecycled) return
        val paths = resolvePaths(profileId)
        synchronized(ioLock) {
            runCatching {
                paths.faviconsDir.mkdirs()
                val scaled = if (bitmap.width > MAX_FAVICON_PX || bitmap.height > MAX_FAVICON_PX) {
                    Bitmap.createScaledBitmap(bitmap, MAX_FAVICON_PX, MAX_FAVICON_PX, true)
                } else {
                    bitmap
                }
                val file = File(paths.faviconsDir, "${sanitizeFileName(tabId)}.png")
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

    fun loadFaviconSync(tabId: String, profileId: String = "default"): Bitmap? {
        if (tabId.isBlank()) return null
        val paths = resolvePaths(profileId)
        val file = File(paths.faviconsDir, "${sanitizeFileName(tabId)}.png")
        if (!file.exists() || file.length() <= 0L || file.length() > MAX_FAVICON_BYTES) return null
        return runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
    }

    /**
     * Persists a scaled JPEG preview thumbnail for Normal tabs only.
     * Callers must never invoke this for Private/Incognito tabs.
     */
    fun saveThumbnailSync(tabId: String, bitmap: Bitmap, profileId: String = "default") {
        if (tabId.isBlank() || bitmap.isRecycled) return
        val paths = resolvePaths(profileId)
        synchronized(ioLock) {
            runCatching {
                paths.thumbnailsDir.mkdirs()
                val scaled = if (bitmap.width > MAX_THUMBNAIL_WIDTH_PX) {
                    val ratio = MAX_THUMBNAIL_WIDTH_PX.toFloat() / bitmap.width.toFloat()
                    val targetH = (bitmap.height * ratio).toInt().coerceAtLeast(1)
                    Bitmap.createScaledBitmap(bitmap, MAX_THUMBNAIL_WIDTH_PX, targetH, true)
                } else {
                    bitmap
                }
                val target = File(paths.thumbnailsDir, "${sanitizeFileName(tabId)}.jpg")
                val tmp = File(paths.thumbnailsDir, "${sanitizeFileName(tabId)}.jpg.tmp")
                FileOutputStream(tmp).use { out ->
                    scaled.compress(Bitmap.CompressFormat.JPEG, 78, out)
                    out.flush()
                }
                if (target.exists()) target.delete()
                if (!tmp.renameTo(target)) {
                    tmp.delete()
                }
                if (scaled !== bitmap) {
                    scaled.recycle()
                }
            }
        }
    }

    fun loadThumbnailSync(tabId: String, profileId: String = "default"): Bitmap? {
        if (tabId.isBlank()) return null
        val paths = resolvePaths(profileId)
        val file = File(paths.thumbnailsDir, "${sanitizeFileName(tabId)}.jpg")
        if (!file.exists() || file.length() <= 0L || file.length() > MAX_THUMBNAIL_BYTES) return null
        return runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
    }

    fun saveWebStateBundleSync(tabId: String, bundle: Bundle, profileId: String = "default") {
        if (tabId.isBlank() || bundle.isEmpty) return
        val bytes = marshalBundle(bundle) ?: return
        if (bytes.size > MAX_WEBSTATE_BYTES) return
        val paths = resolvePaths(profileId)
        synchronized(ioLock) {
            runCatching {
                paths.webStateDir.mkdirs()
                val target = File(paths.webStateDir, "${sanitizeFileName(tabId)}.bin")
                val tmp = File(paths.webStateDir, "${sanitizeFileName(tabId)}.bin.tmp")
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

    fun loadWebStateBundleSync(tabId: String, profileId: String = "default"): Bundle? {
        if (tabId.isBlank()) return null
        val paths = resolvePaths(profileId)
        val file = File(paths.webStateDir, "${sanitizeFileName(tabId)}.bin")
        if (!file.exists() || file.length() <= 0L || file.length() > MAX_WEBSTATE_BYTES) return null
        val bytes = synchronized(ioLock) {
            runCatching { file.readBytes() }.getOrNull()
        } ?: return null
        return unmarshalBundle(bytes)
    }

    fun deleteTabArtifacts(tabId: String, profileId: String = "default") {
        if (tabId.isBlank()) return
        val safe = sanitizeFileName(tabId)
        val paths = resolvePaths(profileId)
        synchronized(ioLock) {
            runCatching { File(paths.faviconsDir, "$safe.png").delete() }
            runCatching { File(paths.thumbnailsDir, "$safe.jpg").delete() }
            runCatching { File(paths.thumbnailsDir, "$safe.jpg.tmp").delete() }
            runCatching { File(paths.webStateDir, "$safe.bin").delete() }
            runCatching { File(paths.webStateDir, "$safe.bin.tmp").delete() }
        }
    }

    fun pruneOrphanedArtifacts(activeNormalTabIds: Set<String>, profileId: String = "default") {
        val safeKeep = activeNormalTabIds.mapTo(HashSet()) { sanitizeFileName(it) }
        val paths = resolvePaths(profileId)
        synchronized(ioLock) {
            runCatching {
                paths.faviconsDir.listFiles()?.forEach { f ->
                    val base = f.nameWithoutExtension
                    if (base !in safeKeep) f.delete()
                }
                paths.thumbnailsDir.listFiles()?.forEach { f ->
                    val base = f.name.substringBefore('.')
                    if (base !in safeKeep) f.delete()
                }
                paths.webStateDir.listFiles()?.forEach { f ->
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
        private const val MAX_THUMBNAIL_WIDTH_PX = 320
        private const val MAX_THUMBNAIL_BYTES = 180 * 1024L
        private const val MAX_WEBSTATE_BYTES = 768 * 1024
    }
}
