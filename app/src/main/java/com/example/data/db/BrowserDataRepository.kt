package com.example.data.db

import androidx.room.withTransaction
import com.example.diagnostics.DiagnosticCategory
import com.example.diagnostics.DiagnosticSeverity
import com.example.diagnostics.NovaDiagnostics
import com.example.security.SitePermissionPolicyStore
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest

@OptIn(ExperimentalCoroutinesApi::class)
class BrowserDataRepository(private val db: NovaDatabase) : SitePermissionPolicyStore {

    private val _activeProfileId = MutableStateFlow("default")
    val activeProfileId: StateFlow<String> = _activeProfileId.asStateFlow()

    fun setActiveProfileId(profileId: String) {
        val normalized = profileId.trim().ifBlank { "default" }
        if (_activeProfileId.value != normalized) {
            _activeProfileId.value = normalized
        }
    }

    val profiles: Flow<List<BrowserProfileEntity>> = db.browserProfileDao().observeAll()
    val siteDesktopPreferences: Flow<List<SiteDesktopPreferenceEntity>> = db.siteDesktopPreferenceDao().observeAll()

    val bookmarks: Flow<List<BookmarkEntity>> = _activeProfileId.flatMapLatest { pid ->
        db.bookmarkDao().observeAllForProfile(pid)
    }
    val history: Flow<List<HistoryEntity>> = _activeProfileId.flatMapLatest { pid ->
        db.historyDao().observeAllForProfile(pid)
    }
    val favorites: Flow<List<FavoriteEntity>> = _activeProfileId.flatMapLatest { pid ->
        db.favoriteDao().observeAllForProfile(pid)
    }
    val downloads: Flow<List<DownloadEntity>> = db.downloadDao().observeAll()
    val blockRules: Flow<List<CustomBlockRuleEntity>> = db.blockRuleDao().observeAll()
    val readingList: Flow<List<ReadingListEntity>> = db.readingListDao().observeAll()
    val webNotes: Flow<List<WebNoteEntity>> = _activeProfileId.flatMapLatest { pid ->
        db.webNoteDao().observeAllForProfile(pid)
    }
    val clipboardEntries: Flow<List<ClipboardEntryEntity>> = _activeProfileId.flatMapLatest { pid ->
        db.clipboardDao().observeAllForProfile(pid)
    }
    val workspaces: Flow<List<WorkspaceEntity>> = _activeProfileId.flatMapLatest { pid ->
        db.workspaceDao().observeAllForProfile(pid)
    }
    val automationWorkflows: Flow<List<AutomationWorkflowEntity>> = _activeProfileId.flatMapLatest { pid ->
        db.automationWorkflowDao().observeAllForProfile(pid)
    }

    // Profiles
    suspend fun ensureDefaultProfile(): BrowserProfileEntity {
        val existing = db.browserProfileDao().getById("default")
        if (existing != null) return existing
        val defaultProfile = BrowserProfileEntity(
            id = "default",
            name = "Personal",
            iconKey = "person",
            accentHex = 0xFF0EA5E9,
            isDefault = true
        )
        db.browserProfileDao().insert(defaultProfile)
        return defaultProfile
    }

    suspend fun getProfileById(profileId: String): BrowserProfileEntity? =
        db.browserProfileDao().getById(profileId)

    suspend fun createProfile(
        id: String,
        name: String,
        iconKey: String,
        accentHex: Long,
        searchEngine: String = "GOOGLE",
        desktopModeDefault: Boolean = false
    ): BrowserProfileEntity {
        val profile = BrowserProfileEntity(
            id = id,
            name = name.trim().ifBlank { "Profile" },
            iconKey = iconKey,
            accentHex = accentHex,
            isDefault = false,
            searchEngine = searchEngine,
            desktopModeDefault = desktopModeDefault
        )
        db.browserProfileDao().insert(profile)
        NovaDatabase.seedStarterFavorites(db.favoriteDao(), id)
        return profile
    }

    suspend fun updateProfile(profile: BrowserProfileEntity) {
        db.browserProfileDao().update(profile)
    }

    suspend fun deleteCustomProfile(profileId: String) {
        if (profileId == "default") return
        db.withTransaction {
            db.bookmarkDao().clearForProfile(profileId)
            db.historyDao().clearForProfile(profileId)
            db.favoriteDao().clearForProfile(profileId)
            db.webNoteDao().clearForProfile(profileId)
            db.clipboardDao().clearAllForProfile(profileId)
            db.workspaceDao().clearForProfile(profileId)
            db.automationWorkflowDao().clearForProfile(profileId)
            db.tabSessionDao().clearNormalSession(profileId)
            db.browserProfileDao().deleteCustomProfile(profileId)
        }
    }

    // Per-site Smart Desktop & Website Compatibility Preferences
    suspend fun setSiteDesktopPreference(domain: String, enabled: Boolean?) {
        val clean = domain.trim().lowercase().removePrefix("www.")
        if (clean.isBlank()) return
        if (enabled == null) {
            db.siteDesktopPreferenceDao().deleteByDomain(clean)
        } else {
            val existing = db.siteDesktopPreferenceDao().getByDomain(clean)
            db.siteDesktopPreferenceDao().upsert(
                SiteDesktopPreferenceEntity(
                    domain = clean,
                    desktopEnabled = enabled,
                    updatedAt = System.currentTimeMillis(),
                    compatProfile = if (enabled) "DESKTOP" else "MOBILE",
                    forceZoom = existing?.forceZoom ?: false,
                    applyViewportShim = existing?.applyViewportShim ?: false,
                    antiFingerprintException = existing?.antiFingerprintException ?: false
                )
            )
        }
    }

    suspend fun setSiteCompatibilityPreference(
        domain: String,
        compatProfile: String,
        desktopEnabled: Boolean,
        forceZoom: Boolean,
        applyViewportShim: Boolean,
        antiFingerprintException: Boolean? = null
    ) {
        val clean = domain.trim().lowercase().removePrefix("www.")
        if (clean.isBlank()) return
        val existing = if (antiFingerprintException == null) {
            db.siteDesktopPreferenceDao().getByDomain(clean)
        } else null
        db.siteDesktopPreferenceDao().upsert(
            SiteDesktopPreferenceEntity(
                domain = clean,
                desktopEnabled = desktopEnabled,
                updatedAt = System.currentTimeMillis(),
                compatProfile = compatProfile,
                forceZoom = forceZoom,
                applyViewportShim = applyViewportShim,
                antiFingerprintException = antiFingerprintException ?: (existing?.antiFingerprintException ?: false)
            )
        )
    }

    suspend fun setSiteAntiFingerprintException(domain: String, exempt: Boolean) {
        val clean = domain.trim().lowercase().removePrefix("www.")
        if (clean.isBlank()) return
        val existing = db.siteDesktopPreferenceDao().getByDomain(clean)
        if (!exempt && existing == null) return
        if (!exempt && existing != null &&
            existing.compatProfile == "DEFAULT" &&
            !existing.desktopEnabled &&
            !existing.forceZoom &&
            !existing.applyViewportShim
        ) {
            db.siteDesktopPreferenceDao().deleteByDomain(clean)
            return
        }
        db.siteDesktopPreferenceDao().upsert(
            SiteDesktopPreferenceEntity(
                domain = clean,
                desktopEnabled = existing?.desktopEnabled ?: false,
                updatedAt = System.currentTimeMillis(),
                compatProfile = existing?.compatProfile ?: "DEFAULT",
                forceZoom = existing?.forceZoom ?: false,
                applyViewportShim = existing?.applyViewportShim ?: false,
                antiFingerprintException = exempt
            )
        )
    }

    suspend fun resetSiteCompatibilityPreference(domain: String) {
        val clean = domain.trim().lowercase().removePrefix("www.")
        if (clean.isBlank()) return
        db.siteDesktopPreferenceDao().deleteByDomain(clean)
    }

    suspend fun clearAllSiteDesktopPreferences() = db.siteDesktopPreferenceDao().clearAll()

    fun observeIsBookmarked(url: String, profileId: String? = null): Flow<Boolean> =
        _activeProfileId.flatMapLatest { pid ->
            val effectivePid = profileId ?: pid
            db.bookmarkDao().observeIsBookmarked(url, effectivePid)
        }

    suspend fun toggleBookmark(
        title: String,
        url: String,
        currentlyBookmarked: Boolean,
        profileId: String = _activeProfileId.value
    ) {
        val cleanUrl = url.trim()
        if (cleanUrl.isBlank()) return
        if (currentlyBookmarked) {
            db.bookmarkDao().deleteByUrl(cleanUrl, profileId)
        } else {
            addBookmark(title, cleanUrl, profileId = profileId)
        }
    }

    suspend fun addBookmark(
        title: String,
        url: String,
        folder: String = "General",
        profileId: String = _activeProfileId.value
    ) {
        val cleanUrl = url.trim()
        if (cleanUrl.isBlank()) return
        val existing = db.bookmarkDao().getByUrl(cleanUrl, profileId)
        if (existing != null) {
            db.bookmarkDao().insert(
                existing.copy(
                    title = title.trim().ifBlank { existing.title },
                    folder = folder,
                    profileId = profileId
                )
            )
        } else {
            db.bookmarkDao().insert(
                BookmarkEntity(
                    title = title.trim().ifBlank { cleanUrl },
                    url = cleanUrl,
                    folder = folder,
                    profileId = profileId
                )
            )
        }
    }

    suspend fun deleteBookmark(id: Long) = db.bookmarkDao().deleteById(id)

    suspend fun recordHistory(
        title: String,
        url: String,
        profileId: String = _activeProfileId.value
    ) {
        if (url.isBlank() || url.startsWith("about:") || url.startsWith("data:")) return
        db.historyDao().insert(
            HistoryEntity(
                title = title.ifBlank { url },
                url = url,
                visitedAt = System.currentTimeMillis(),
                profileId = profileId
            )
        )
    }

    suspend fun deleteHistoryItem(id: Long) = db.historyDao().deleteById(id)

    suspend fun clearHistory(profileId: String = _activeProfileId.value) =
        db.historyDao().clearForProfile(profileId)

    suspend fun clearBookmarks(profileId: String = _activeProfileId.value) =
        db.bookmarkDao().clearForProfile(profileId)

    suspend fun searchLocalSuggestions(
        query: String,
        profileId: String = _activeProfileId.value
    ): List<Pair<String, String>> {
        if (query.isBlank()) return emptyList()
        val bookmarkHits = db.bookmarkDao().search(query, profileId).map { it.title to it.url }
        val historyHits = db.historyDao().search(query, profileId).map { it.title to it.url }
        return (bookmarkHits + historyHits).distinctBy { it.second }.take(6)
    }

    suspend fun addFavorite(
        title: String,
        url: String,
        colorHex: Long = 0xFF0284C7,
        profileId: String = _activeProfileId.value
    ) {
        val currentCount = db.favoriteDao().count(profileId)
        db.favoriteDao().insert(
            FavoriteEntity(
                title = title.trim().ifBlank { url },
                url = url.trim(),
                colorHex = colorHex,
                sortOrder = currentCount,
                profileId = profileId
            )
        )
    }

    suspend fun updateFavorite(favorite: FavoriteEntity) = db.favoriteDao().update(favorite)

    suspend fun reorderFavorites(reordered: List<FavoriteEntity>) {
        val updated = reordered.mapIndexed { index, item -> item.copy(sortOrder = index) }
        db.favoriteDao().updateAll(updated)
    }

    suspend fun deleteFavorite(id: Long) = db.favoriteDao().deleteById(id)

    suspend fun insertDownload(download: DownloadEntity): Long = db.downloadDao().insert(download)

    suspend fun updateDownload(download: DownloadEntity) = db.downloadDao().update(download)

    suspend fun getDownloadById(id: Long): DownloadEntity? = db.downloadDao().getById(id)

    suspend fun getDownloadsByStatus(status: String): List<DownloadEntity> = db.downloadDao().getByStatus(status)

    suspend fun findExistingDownloadByUrl(url: String): DownloadEntity? = db.downloadDao().findExistingByUrl(url)

    suspend fun updateDownloadPriority(id: Long, priority: Int) = db.downloadDao().updatePriority(id, priority)

    suspend fun updateDownloadStatus(id: Long, status: String, errorMessage: String? = null) =
        db.downloadDao().updateStatus(id, status, errorMessage)

    suspend fun deleteDownload(id: Long) = db.downloadDao().deleteById(id)

    suspend fun clearDownloads() = db.downloadDao().clearAll()

    suspend fun addBlockRule(domain: String, isException: Boolean) {
        val clean = domain.trim().lowercase()
            .removePrefix("https://")
            .removePrefix("http://")
            .substringBefore("/")
        if (clean.isNotBlank() && !db.blockRuleDao().exists(clean, isException)) {
            db.blockRuleDao().insert(CustomBlockRuleEntity(domain = clean, isException = isException))
        }
    }

    suspend fun removeBlockRule(id: Long) = db.blockRuleDao().deleteById(id)

    suspend fun removeExceptionForDomain(domain: String) =
        db.blockRuleDao().deleteByDomain(domain.lowercase(), isException = true)

    // Reading List
    suspend fun addReadingListItem(title: String, url: String, excerpt: String = "") {
        val cleanUrl = url.trim()
        if (cleanUrl.isBlank()) return
        val existing = db.readingListDao().getByUrl(cleanUrl)
        if (existing != null) {
            db.readingListDao().insert(
                existing.copy(
                    title = title.trim().ifBlank { existing.title },
                    excerpt = excerpt.ifBlank { existing.excerpt }.take(260),
                    savedAt = System.currentTimeMillis()
                )
            )
        } else {
            db.readingListDao().insert(
                ReadingListEntity(
                    title = title.trim().ifBlank { cleanUrl },
                    url = cleanUrl,
                    excerpt = excerpt.take(260)
                )
            )
        }
    }

    suspend fun setReadingListRead(id: Long, isRead: Boolean) = db.readingListDao().setRead(id, isRead)

    suspend fun deleteReadingListItem(id: Long) = db.readingListDao().deleteById(id)

    // Web Notes, Clips & Highlights
    suspend fun saveNote(
        title: String,
        content: String,
        linkedUrl: String = "",
        linkedTitle: String = "",
        isClip: Boolean = false,
        tags: String = "",
        profileId: String = _activeProfileId.value
    ): Long {
        return db.webNoteDao().insert(
            WebNoteEntity(
                title = title.trim().ifBlank { "Untitled Note" },
                content = content.trim(),
                linkedUrl = linkedUrl.trim(),
                linkedTitle = linkedTitle.trim(),
                isClip = isClip,
                tags = tags.trim(),
                profileId = profileId
            )
        )
    }

    suspend fun saveHighlight(
        selectedText: String,
        normalizedUrl: String,
        pageTitle: String,
        highlightColor: HighlightColor,
        annotation: String = "",
        contextSnippet: String = "",
        tags: String = "",
        profileId: String = _activeProfileId.value
    ): Long {
        val cleanText = selectedText.trim()
        require(cleanText.isNotEmpty() && normalizedUrl.isNotBlank())
        val existing = db.webNoteDao().findDuplicateHighlight(
            normalizedUrl = normalizedUrl,
            content = cleanText,
            profileId = profileId
        )
        val cleanTitle = pageTitle.trim().ifBlank { "Web Highlight" }
        return if (existing != null) {
            val updated = existing.copy(
                title = cleanTitle.take(64),
                linkedTitle = cleanTitle,
                highlightColor = highlightColor.name,
                annotation = annotation.trim().ifBlank { existing.annotation },
                contextSnippet = contextSnippet.trim().ifBlank { existing.contextSnippet },
                tags = tags.trim().ifBlank { existing.tags },
                updatedAt = System.currentTimeMillis()
            )
            db.webNoteDao().update(updated)
            existing.id
        } else {
            db.webNoteDao().insert(
                WebNoteEntity(
                    title = cleanTitle.take(64),
                    content = cleanText,
                    linkedUrl = normalizedUrl,
                    linkedTitle = cleanTitle,
                    isClip = true,
                    isHighlight = true,
                    highlightColor = highlightColor.name,
                    annotation = annotation.trim(),
                    contextSnippet = contextSnippet.trim(),
                    tags = tags.trim(),
                    profileId = profileId,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun getHighlightsForProfileSync(profileId: String = _activeProfileId.value): List<WebNoteEntity> =
        db.webNoteDao().getHighlightsForProfile(profileId)

    suspend fun updateNote(note: WebNoteEntity) =
        db.webNoteDao().update(note.copy(updatedAt = System.currentTimeMillis()))

    suspend fun deleteNote(id: Long) = db.webNoteDao().deleteById(id)

    // Clipboard Manager (Normal Profile Persistent History, 50-item cap)
    suspend fun saveClipboardEntry(
        content: String,
        isUrl: Boolean,
        sourceTitle: String = "",
        sourceHost: String = "",
        profileId: String = _activeProfileId.value
    ): Long {
        val now = System.currentTimeMillis()
        val existing = db.clipboardDao().findByContent(content, profileId)
        val savedId = if (existing != null) {
            db.clipboardDao().update(
                existing.copy(
                    isUrl = isUrl,
                    sourceTitle = sourceTitle.ifBlank { existing.sourceTitle },
                    sourceHost = sourceHost.ifBlank { existing.sourceHost },
                    updatedAt = now
                )
            )
            existing.id
        } else {
            db.clipboardDao().insert(
                ClipboardEntryEntity(
                    content = content,
                    isUrl = isUrl,
                    isPinned = false,
                    sourceTitle = sourceTitle,
                    sourceHost = sourceHost,
                    profileId = profileId,
                    createdAt = now,
                    updatedAt = now
                )
            )
        }
        enforceClipboardRetentionCap(profileId)
        return savedId
    }

    private suspend fun enforceClipboardRetentionCap(profileId: String) {
        val all = db.clipboardDao().getAllForProfileSync(profileId)
        if (all.size <= MAX_CLIPBOARD_ENTRIES) return
        val unpinnedOldestFirst = all
            .filter { !it.isPinned }
            .sortedBy { it.updatedAt }
        val excess = all.size - MAX_CLIPBOARD_ENTRIES
        unpinnedOldestFirst.take(excess).forEach { entry ->
            db.clipboardDao().deleteById(entry.id)
        }
    }

    suspend fun setClipboardPinned(id: Long, pinned: Boolean) =
        db.clipboardDao().setPinned(id, pinned, System.currentTimeMillis())

    suspend fun deleteClipboardEntry(id: Long) = db.clipboardDao().deleteById(id)

    suspend fun clearClipboardHistory(
        includePinned: Boolean = false,
        profileId: String = _activeProfileId.value
    ) {
        if (includePinned) {
            db.clipboardDao().clearAllForProfile(profileId)
        } else {
            db.clipboardDao().clearUnpinnedForProfile(profileId)
        }
    }

    // Workspaces
    suspend fun saveWorkspace(
        name: String,
        tabsJson: String,
        tabCount: Int,
        profileId: String = _activeProfileId.value
    ): Long {
        val cleanName = name.trim().ifBlank { "Workspace" }
        val existing = db.workspaceDao().getByName(cleanName, profileId)
        return db.workspaceDao().insert(
            WorkspaceEntity(
                id = existing?.id ?: 0L,
                name = cleanName,
                tabsJson = tabsJson,
                tabCount = tabCount,
                updatedAt = System.currentTimeMillis(),
                profileId = profileId
            )
        )
    }

    suspend fun deleteWorkspace(id: Long) = db.workspaceDao().deleteById(id)

    // Phase 6 Stage 1: Web Automation Workflows
    suspend fun upsertAutomationWorkflow(workflow: AutomationWorkflowEntity) {
        db.automationWorkflowDao().upsert(workflow)
    }

    suspend fun setAutomationWorkflowEnabled(id: String, enabled: Boolean) {
        db.automationWorkflowDao().setEnabled(id, enabled, System.currentTimeMillis())
    }

    suspend fun duplicateAutomationWorkflow(
        source: AutomationWorkflowEntity,
        newId: String
    ): AutomationWorkflowEntity {
        val now = System.currentTimeMillis()
        val copy = source.copy(
            id = newId,
            name = "${source.name} (Copy)",
            createdAt = now,
            updatedAt = now
        )
        db.automationWorkflowDao().upsert(copy)
        return copy
    }

    suspend fun deleteAutomationWorkflow(id: String) = db.automationWorkflowDao().deleteById(id)

    // Website Permission Center
    override val sitePermissions: Flow<List<SitePermissionEntity>> = db.sitePermissionDao().observeAll()

    override suspend fun getSitePermissionsForDomain(domain: String): List<SitePermissionEntity> =
        db.sitePermissionDao().getForDomain(domain.trim().lowercase())

    suspend fun getSitePolicy(domain: String, type: String): PermissionPolicy {
        val cleanDomain = domain.trim().lowercase()
        val entry = db.sitePermissionDao().getPolicy(cleanDomain, type)
        return entry?.let { runCatching { PermissionPolicy.valueOf(it.policy) }.getOrNull() }
            ?: PermissionPolicy.ASK
    }

    override suspend fun setSitePermission(domain: String, type: String, policy: PermissionPolicy) {
        val cleanDomain = domain.trim().lowercase()
        val existing = db.sitePermissionDao().getPolicy(cleanDomain, type)
        db.sitePermissionDao().insertOrUpdate(
            SitePermissionEntity(
                id = existing?.id ?: 0L,
                domain = cleanDomain,
                permissionType = type,
                policy = policy.name,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    override suspend fun deleteSitePermission(id: Long) = db.sitePermissionDao().deleteById(id)

    override suspend fun deleteSitePermissionsForDomain(domain: String) =
        db.sitePermissionDao().deleteByDomain(domain.trim().lowercase())

    // Durable Normal Tab Session Persistence (Authoritative Room Source of Truth, Scoped per Profile)
    suspend fun saveNormalSession(
        tabs: List<TabSessionEntity>,
        activeTabId: String,
        savedAt: Long = System.currentTimeMillis(),
        profileId: String = _activeProfileId.value
    ): Result<Int> = runCatching {
        val sanitized = tabs
            .filter { !it.isIncognito }
            .mapIndexed { idx, row ->
                row.copy(
                    sortOrder = idx,
                    isIncognito = false,
                    profileId = profileId
                )
            }
        require(sanitized.isNotEmpty()) { "Refusing to overwrite normal session with empty tab list" }
        val resolvedActiveId = sanitized.firstOrNull { it.id == activeTabId }?.id ?: sanitized.first().id
        val sessionKey = if (profileId == "default") "normal" else "normal_$profileId"
        val meta = TabSessionMetadataEntity(
            sessionKey = sessionKey,
            activeTabId = resolvedActiveId,
            tabCount = sanitized.size,
            savedAt = savedAt,
            profileId = profileId
        )
        db.tabSessionDao().replaceNormalSession(sanitized, meta, profileId)
        NovaDiagnostics.logSessionDebug(
            title = "Room session transaction committed",
            detail = "Profile=$profileId saved ${sanitized.size} normal tab(s), activeTabId=$resolvedActiveId"
        )
        sanitized.size
    }.onFailure { err ->
        NovaDiagnostics.log(
            category = DiagnosticCategory.SESSION,
            severity = DiagnosticSeverity.ERROR,
            title = "Room session transaction failed",
            detail = "Preserved previous valid session in database (profile=$profileId).",
            throwable = err
        )
    }

    suspend fun loadNormalSession(
        profileId: String = _activeProfileId.value
    ): Result<Pair<TabSessionMetadataEntity?, List<TabSessionEntity>>> = runCatching {
        val meta = db.tabSessionDao().getNormalMetadata(profileId)
        val tabs = db.tabSessionDao().getAllNormalTabs(profileId).filter { !it.isIncognito }
        meta to tabs
    }.onFailure { err ->
        NovaDiagnostics.log(
            category = DiagnosticCategory.SESSION,
            severity = DiagnosticSeverity.ERROR,
            title = "Room session load failed",
            detail = "Falling back to secondary session store if available (profile=$profileId).",
            throwable = err
        )
    }

    suspend fun clearNormalSession(profileId: String = _activeProfileId.value): Result<Unit> = runCatching {
        db.tabSessionDao().clearNormalSession(profileId)
        NovaDiagnostics.logSessionDebug(
            title = "Room normal session cleared",
            detail = "Cleared tab_sessions and metadata for profile=$profileId."
        )
    }.onFailure { err ->
        NovaDiagnostics.log(
            category = DiagnosticCategory.SESSION,
            severity = DiagnosticSeverity.ERROR,
            title = "Room session clear failed",
            detail = "Could not clear tab_sessions for profile=$profileId.",
            throwable = err
        )
    }

    companion object {
        const val MAX_CLIPBOARD_ENTRIES = 50
    }
}
