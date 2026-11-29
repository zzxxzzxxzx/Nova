package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BookmarkDao {
    @Query("SELECT * FROM bookmarks ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<BookmarkEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM bookmarks WHERE url = :url)")
    fun observeIsBookmarked(url: String): Flow<Boolean>

    @Query("SELECT * FROM bookmarks WHERE title LIKE '%' || :query || '%' OR url LIKE '%' || :query || '%' ORDER BY createdAt DESC LIMIT 8")
    suspend fun search(query: String): List<BookmarkEntity>

    @Query("SELECT * FROM bookmarks WHERE url = :url LIMIT 1")
    suspend fun getByUrl(url: String): BookmarkEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(bookmark: BookmarkEntity): Long

    @Query("DELETE FROM bookmarks WHERE url = :url")
    suspend fun deleteByUrl(url: String)

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM bookmarks")
    suspend fun clearAll()
}

@Dao
interface HistoryDao {
    @Query("SELECT * FROM history ORDER BY visitedAt DESC")
    fun observeAll(): Flow<List<HistoryEntity>>

    @Query("SELECT * FROM history WHERE title LIKE '%' || :query || '%' OR url LIKE '%' || :query || '%' ORDER BY visitedAt DESC LIMIT 8")
    suspend fun search(query: String): List<HistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: HistoryEntity)

    @Query("DELETE FROM history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM history")
    suspend fun clearAll()
}

@Dao
interface FavoriteDao {
    @Query("SELECT * FROM favorites ORDER BY sortOrder ASC, id ASC")
    fun observeAll(): Flow<List<FavoriteEntity>>

    @Query("SELECT COUNT(*) FROM favorites")
    suspend fun count(): Int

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
}

@Dao
interface DownloadDao {
    @Query("SELECT * FROM downloads ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM downloads WHERE id = :id")
    suspend fun getById(id: Long): DownloadEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(download: DownloadEntity): Long

    @Update
    suspend fun update(download: DownloadEntity)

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

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(note: WebNoteEntity): Long

    @Update
    suspend fun update(note: WebNoteEntity)

    @Query("DELETE FROM web_notes WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface WorkspaceDao {
    @Query("SELECT * FROM workspaces ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<WorkspaceEntity>>

    @Query("SELECT * FROM workspaces WHERE LOWER(name) = LOWER(:name) LIMIT 1")
    suspend fun getByName(name: String): WorkspaceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(workspace: WorkspaceEntity): Long

    @Query("DELETE FROM workspaces WHERE id = :id")
    suspend fun deleteById(id: Long)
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
    @Query("SELECT * FROM tab_sessions WHERE isIncognito = 0 ORDER BY sortOrder ASC")
    suspend fun getAllNormalTabs(): List<TabSessionEntity>

    @Query("SELECT * FROM tab_session_metadata WHERE sessionKey = 'normal' LIMIT 1")
    suspend fun getNormalMetadata(): TabSessionMetadataEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTabs(tabs: List<TabSessionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMetadata(metadata: TabSessionMetadataEntity)

    @Query("DELETE FROM tab_sessions")
    suspend fun clearAllTabs()

    @Query("DELETE FROM tab_session_metadata")
    suspend fun clearMetadata()

    @Transaction
    suspend fun replaceNormalSession(
        tabs: List<TabSessionEntity>,
        metadata: TabSessionMetadataEntity
    ) {
        clearAllTabs()
        if (tabs.isNotEmpty()) {
            insertTabs(tabs)
        }
        upsertMetadata(metadata)
    }

    @Transaction
    suspend fun clearNormalSession() {
        clearAllTabs()
        clearMetadata()
    }
}

