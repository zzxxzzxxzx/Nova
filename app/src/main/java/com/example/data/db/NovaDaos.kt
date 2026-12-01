package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BrowserProfileDao {
    @Query("SELECT * FROM browser_profiles ORDER BY isDefault DESC, createdAt ASC")
    fun observeAll(): Flow<List<BrowserProfileEntity>>

    @Query("SELECT * FROM browser_profiles WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): BrowserProfileEntity?

    @Query("SELECT COUNT(*) FROM browser_profiles")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(profile: BrowserProfileEntity)

    @Update
    suspend fun update(profile: BrowserProfileEntity)

    @Query("DELETE FROM browser_profiles WHERE id = :id AND isDefault = 0")
    suspend fun deleteCustomProfile(id: String)
}

@Dao
interface SiteDesktopPreferenceDao {
    @Query("SELECT * FROM site_desktop_prefs ORDER BY domain ASC")
    fun observeAll(): Flow<List<SiteDesktopPreferenceEntity>>

    @Query("SELECT * FROM site_desktop_prefs WHERE LOWER(domain) = LOWER(:domain) LIMIT 1")
    suspend fun getByDomain(domain: String): SiteDesktopPreferenceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(pref: SiteDesktopPreferenceEntity)

    @Query("DELETE FROM site_desktop_prefs WHERE LOWER(domain) = LOWER(:domain)")
    suspend fun deleteByDomain(domain: String)

    @Query("DELETE FROM site_desktop_prefs")
    suspend fun clearAll()
}

@Dao
interface BookmarkDao {
    @Query("SELECT * FROM bookmarks WHERE profileId = :profileId ORDER BY createdAt DESC")
    fun observeAllForProfile(profileId: String = "default"): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<BookmarkEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM bookmarks WHERE url = :url AND profileId = :profileId)")
    fun observeIsBookmarked(url: String, profileId: String = "default"): Flow<Boolean>

    @Query("SELECT * FROM bookmarks WHERE profileId = :profileId AND (title LIKE '%' || :query || '%' OR url LIKE '%' || :query || '%') ORDER BY createdAt DESC LIMIT 8")
    suspend fun search(query: String, profileId: String = "default"): List<BookmarkEntity>

    @Query("SELECT * FROM bookmarks WHERE url = :url AND profileId = :profileId LIMIT 1")
    suspend fun getByUrl(url: String, profileId: String = "default"): BookmarkEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(bookmark: BookmarkEntity): Long

    @Query("DELETE FROM bookmarks WHERE url = :url AND profileId = :profileId")
    suspend fun deleteByUrl(url: String, profileId: String = "default")

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM bookmarks WHERE profileId = :profileId")
    suspend fun clearForProfile(profileId: String = "default")

    @Query("DELETE FROM bookmarks")
    suspend fun clearAll()
}

@Dao
interface HistoryDao {
    @Query("SELECT * FROM history WHERE profileId = :profileId ORDER BY visitedAt DESC")
    fun observeAllForProfile(profileId: String = "default"): Flow<List<HistoryEntity>>

    @Query("SELECT * FROM history ORDER BY visitedAt DESC")
    fun observeAll(): Flow<List<HistoryEntity>>

    @Query("SELECT * FROM history WHERE profileId = :profileId AND (title LIKE '%' || :query || '%' OR url LIKE '%' || :query || '%') ORDER BY visitedAt DESC LIMIT 8")
    suspend fun search(query: String, profileId: String = "default"): List<HistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: HistoryEntity)

    @Query("DELETE FROM history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM history WHERE profileId = :profileId")
    suspend fun clearForProfile(profileId: String = "default")

    @Query("DELETE FROM history")
    suspend fun clearAll()
}

@Dao
interface FavoriteDao {
    @Query("SELECT * FROM favorites WHERE profileId = :profileId ORDER BY sortOrder ASC, id ASC")
    fun observeAllForProfile(profileId: String = "default"): Flow<List<FavoriteEntity>>

    @Query("SELECT * FROM favorites ORDER BY sortOrder ASC, id ASC")
    fun observeAll(): Flow<List<FavoriteEntity>>

    @Query("SELECT COUNT(*) FROM favorites WHERE profileId = :profileId")
    suspend fun count(profileId: String = "default"): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(favorite: FavoriteEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(favorites: List<FavoriteEntity>)

    @Update
    suspend fun update(favorite: FavoriteEntity)

    @Update
    suspend fun updateAll(favorites: List<FavoriteEntity>)

    @Query("DELETE FROM favorites WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM favorites WHERE profileId = :profileId")
    suspend fun clearForProfile(profileId: String = "default")
}

@Dao
interface DownloadDao {
    @Query("SELECT * FROM downloads ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM downloads WHERE id = :id")
    suspend fun getById(id: Long): DownloadEntity?

    @Query("SELECT * FROM downloads WHERE status = :status ORDER BY priority DESC, createdAt ASC")
    suspend fun getByStatus(status: String): List<DownloadEntity>

    @Query("SELECT * FROM downloads WHERE url = :url AND status != 'CANCELLED' LIMIT 1")
    suspend fun findExistingByUrl(url: String): DownloadEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(download: DownloadEntity): Long

    @Update
    suspend fun update(download: DownloadEntity)

    @Query("UPDATE downloads SET priority = :priority WHERE id = :id")
    suspend fun updatePriority(id: Long, priority: Int)

    @Query("UPDATE downloads SET status = :status, errorMessage = :errorMessage WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String, errorMessage: String? = null)

    @Query("DELETE FROM downloads WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM downloads")
    suspend fun clearAll()
}

@Dao
interface BlockRuleDao {
    @Query("SELECT * FROM block_rules ORDER BY domain ASC")
    fun observeAll(): Flow<List<CustomBlockRuleEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM block_rules WHERE domain = :domain AND isException = :isException)")
    suspend fun exists(domain: String, isException: Boolean): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(rule: CustomBlockRuleEntity)

    @Query("DELETE FROM block_rules WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM block_rules WHERE domain = :domain AND isException = :isException")
    suspend fun deleteByDomain(domain: String, isException: Boolean)
}

@Dao
interface ReadingListDao {
    @Query("SELECT * FROM reading_list ORDER BY isRead ASC, savedAt DESC")
    fun observeAll(): Flow<List<ReadingListEntity>>

    @Query("SELECT * FROM reading_list WHERE url = :url LIMIT 1")
    suspend fun getByUrl(url: String): ReadingListEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: ReadingListEntity): Long

    @Query("UPDATE reading_list SET isRead = :isRead WHERE id = :id")
    suspend fun setRead(id: Long, isRead: Boolean)

    @Query("DELETE FROM reading_list WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface WebNoteDao {
    @Query("SELECT * FROM web_notes ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<WebNoteEntity>>

    @Query("SELECT * FROM web_notes WHERE profileId = :profileId ORDER BY updatedAt DESC")
    fun observeAllForProfile(profileId: String = "default"): Flow<List<WebNoteEntity>>

    @Query("SELECT * FROM web_notes WHERE isHighlight = 1 AND profileId = :profileId ORDER BY updatedAt DESC")
    suspend fun getHighlightsForProfile(profileId: String = "default"): List<WebNoteEntity>

    @Query("SELECT * FROM web_notes WHERE isHighlight = 1 AND linkedUrl = :normalizedUrl AND content = :content AND profileId = :profileId LIMIT 1")
    suspend fun findDuplicateHighlight(
        normalizedUrl: String,
        content: String,
        profileId: String = "default"
    ): WebNoteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(note: WebNoteEntity): Long

    @Update
    suspend fun update(note: WebNoteEntity)

    @Query("DELETE FROM web_notes WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM web_notes WHERE profileId = :profileId")
    suspend fun clearForProfile(profileId: String = "default")
}

@Dao
interface ClipboardDao {
    @Query("SELECT * FROM clipboard_entries WHERE profileId = :profileId ORDER BY isPinned DESC, updatedAt DESC, createdAt DESC")
    fun observeAllForProfile(profileId: String = "default"): Flow<List<ClipboardEntryEntity>>

    @Query("SELECT * FROM clipboard_entries WHERE profileId = :profileId ORDER BY isPinned DESC, updatedAt DESC, createdAt DESC")
    suspend fun getAllForProfileSync(profileId: String = "default"): List<ClipboardEntryEntity>

    @Query("SELECT * FROM clipboard_entries WHERE content = :content AND profileId = :profileId LIMIT 1")
    suspend fun findByContent(content: String, profileId: String = "default"): ClipboardEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: ClipboardEntryEntity): Long

    @Update
    suspend fun update(entry: ClipboardEntryEntity)

    @Query("UPDATE clipboard_entries SET isPinned = :pinned, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setPinned(id: Long, pinned: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM clipboard_entries WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM clipboard_entries WHERE profileId = :profileId AND isPinned = 0")
    suspend fun clearUnpinnedForProfile(profileId: String = "default")

    @Query("DELETE FROM clipboard_entries WHERE profileId = :profileId")
    suspend fun clearAllForProfile(profileId: String = "default")
}

@Dao
interface WorkspaceDao {
    @Query("SELECT * FROM workspaces WHERE profileId = :profileId ORDER BY updatedAt DESC")
    fun observeAllForProfile(profileId: String = "default"): Flow<List<WorkspaceEntity>>

    @Query("SELECT * FROM workspaces ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<WorkspaceEntity>>

    @Query("SELECT * FROM workspaces WHERE profileId = :profileId AND LOWER(name) = LOWER(:name) LIMIT 1")
    suspend fun getByName(name: String, profileId: String = "default"): WorkspaceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(workspace: WorkspaceEntity): Long

    @Query("DELETE FROM workspaces WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM workspaces WHERE profileId = :profileId")
    suspend fun clearForProfile(profileId: String = "default")
}

@Dao
interface SitePermissionDao {
    @Query("SELECT * FROM site_permissions ORDER BY domain ASC, permissionType ASC")
    fun observeAll(): Flow<List<SitePermissionEntity>>

    @Query("SELECT * FROM site_permissions WHERE LOWER(domain) = LOWER(:domain)")
    suspend fun getForDomain(domain: String): List<SitePermissionEntity>

    @Query("SELECT * FROM site_permissions WHERE LOWER(domain) = LOWER(:domain) AND permissionType = :type LIMIT 1")
    suspend fun getPolicy(domain: String, type: String): SitePermissionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(permission: SitePermissionEntity): Long

    @Query("DELETE FROM site_permissions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM site_permissions WHERE LOWER(domain) = LOWER(:domain)")
    suspend fun deleteByDomain(domain: String)

    @Query("DELETE FROM site_permissions")
    suspend fun clearAll()
}

@Dao
interface TabSessionDao {
    @Query("SELECT * FROM tab_sessions WHERE isIncognito = 0 AND profileId = :profileId ORDER BY sortOrder ASC")
    suspend fun getAllNormalTabs(profileId: String = "default"): List<TabSessionEntity>

    @Query("SELECT * FROM tab_session_metadata WHERE profileId = :profileId LIMIT 1")
    suspend fun getNormalMetadata(profileId: String = "default"): TabSessionMetadataEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTabs(tabs: List<TabSessionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMetadata(metadata: TabSessionMetadataEntity)

    @Query("DELETE FROM tab_sessions WHERE profileId = :profileId")
    suspend fun clearTabsForProfile(profileId: String = "default")

    @Query("DELETE FROM tab_session_metadata WHERE profileId = :profileId")
    suspend fun clearMetadataForProfile(profileId: String = "default")

    @Query("DELETE FROM tab_sessions")
    suspend fun clearAllTabs()

    @Query("DELETE FROM tab_session_metadata")
    suspend fun clearMetadata()

    @Transaction
    suspend fun replaceNormalSession(
        tabs: List<TabSessionEntity>,
        metadata: TabSessionMetadataEntity,
        profileId: String = "default"
    ) {
        clearTabsForProfile(profileId)
        if (tabs.isNotEmpty()) {
            insertTabs(tabs)
        }
        upsertMetadata(metadata)
    }

    @Transaction
    suspend fun clearNormalSession(profileId: String = "default") {
        clearTabsForProfile(profileId)
        clearMetadataForProfile(profileId)
    }
}

@Dao
interface AutomationWorkflowDao {
    @Query("SELECT * FROM automation_workflows WHERE profileId = :profileId ORDER BY updatedAt DESC")
    fun observeAllForProfile(profileId: String = "default"): Flow<List<AutomationWorkflowEntity>>

    @Query("SELECT * FROM automation_workflows WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): AutomationWorkflowEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(workflow: AutomationWorkflowEntity)

    @Query("UPDATE automation_workflows SET enabled = :enabled, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setEnabled(id: String, enabled: Boolean, updatedAt: Long)

    @Query("DELETE FROM automation_workflows WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM automation_workflows WHERE profileId = :profileId")
    suspend fun clearForProfile(profileId: String)
}
