package com.example.data.db

import com.example.security.SitePermissionPolicyStore
import kotlinx.coroutines.flow.Flow

class BrowserDataRepository(private val db: NovaDatabase) : SitePermissionPolicyStore {
    val bookmarks: Flow<List<BookmarkEntity>> = db.bookmarkDao().observeAll()
    val history: Flow<List<HistoryEntity>> = db.historyDao().observeAll()
    val favorites: Flow<List<FavoriteEntity>> = db.favoriteDao().observeAll()
    val downloads: Flow<List<DownloadEntity>> = db.downloadDao().observeAll()
    val blockRules: Flow<List<CustomBlockRuleEntity>> = db.blockRuleDao().observeAll()
    val readingList: Flow<List<ReadingListEntity>> = db.readingListDao().observeAll()
    val webNotes: Flow<List<WebNoteEntity>> = db.webNoteDao().observeAll()
    val workspaces: Flow<List<WorkspaceEntity>> = db.workspaceDao().observeAll()

    fun observeIsBookmarked(url: String): Flow<Boolean> =
        db.bookmarkDao().observeIsBookmarked(url)

    suspend fun toggleBookmark(title: String, url: String, currentlyBookmarked: Boolean) {
        val cleanUrl = url.trim()
        if (cleanUrl.isBlank()) return
        if (currentlyBookmarked) {
            db.bookmarkDao().deleteByUrl(cleanUrl)
        } else {
            addBookmark(title, cleanUrl)
        }
    }

    suspend fun addBookmark(title: String, url: String, folder: String = "General") {
        val cleanUrl = url.trim()
        if (cleanUrl.isBlank()) return
        val existing = db.bookmarkDao().getByUrl(cleanUrl)
        if (existing != null) {
            db.bookmarkDao().insert(
                existing.copy(
                    title = title.trim().ifBlank { existing.title },
                    folder = folder
                )
            )
        } else {
            db.bookmarkDao().insert(
                BookmarkEntity(title = title.trim().ifBlank { cleanUrl }, url = cleanUrl, folder = folder)
            )
        }
    }

    suspend fun deleteBookmark(id: Long) = db.bookmarkDao().deleteById(id)

    suspend fun recordHistory(title: String, url: String) {
        if (url.isBlank() || url.startsWith("about:") || url.startsWith("data:")) return
        db.historyDao().insert(
            HistoryEntity(
                title = title.ifBlank { url },
                url = url,
                visitedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteHistoryItem(id: Long) = db.historyDao().deleteById(id)

    suspend fun clearHistory() = db.historyDao().clearAll()

    suspend fun clearBookmarks() = db.bookmarkDao().clearAll()

    suspend fun searchLocalSuggestions(query: String): List<Pair<String, String>> {
        if (query.isBlank()) return emptyList()
        val bookmarkHits = db.bookmarkDao().search(query).map { it.title to it.url }
        val historyHits = db.historyDao().search(query).map { it.title to it.url }
        return (bookmarkHits + historyHits).distinctBy { it.second }.take(6)
    }

    suspend fun addFavorite(title: String, url: String, colorHex: Long = 0xFF0284C7) {
        val currentCount = db.favoriteDao().count()
        db.favoriteDao().insert(
            FavoriteEntity(
                title = title.trim().ifBlank { url },
                url = url.trim(),
                colorHex = colorHex,
                sortOrder = currentCount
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

    // Web Notes & Clips
    suspend fun saveNote(
        title: String,
        content: String,
        linkedUrl: String = "",
        linkedTitle: String = "",
        isClip: Boolean = false
    ): Long {
        return db.webNoteDao().insert(
            WebNoteEntity(
                title = title.trim().ifBlank { "Untitled Note" },
                content = content.trim(),
                linkedUrl = linkedUrl,
                linkedTitle = linkedTitle,
                isClip = isClip
            )
        )
    }

    suspend fun updateNote(note: WebNoteEntity) =
        db.webNoteDao().update(note.copy(updatedAt = System.currentTimeMillis()))

    suspend fun deleteNote(id: Long) = db.webNoteDao().deleteById(id)

    // Workspaces
    suspend fun saveWorkspace(name: String, tabsJson: String, tabCount: Int): Long {
        val cleanName = name.trim().ifBlank { "Workspace" }
        val existing = db.workspaceDao().getByName(cleanName)
        return db.workspaceDao().insert(
            WorkspaceEntity(
                id = existing?.id ?: 0L,
                name = cleanName,
                tabsJson = tabsJson,
                tabCount = tabCount,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteWorkspace(id: Long) = db.workspaceDao().deleteById(id)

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
}
