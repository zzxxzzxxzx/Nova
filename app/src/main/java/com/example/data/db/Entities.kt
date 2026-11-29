package com.example.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val url: String,
    val folder: String = "General",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "history")
data class HistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val url: String,
    val visitedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val url: String,
    val colorHex: Long = 0xFF0284C7,
    val sortOrder: Int = 0
)

enum class DownloadStatus {
    PENDING,
    RUNNING,
    PAUSED,
    COMPLETED,
    FAILED,
    CANCELLED
}

enum class DownloadCategory(val label: String) {
    ALL("All"),
    DOCUMENTS("Documents"),
    IMAGES("Images"),
    MEDIA("Media"),
    ARCHIVES("Archives"),
    APPLICATIONS("Apps"),
    OTHER("Other")
}

@Entity(tableName = "downloads")
data class DownloadEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fileName: String,
    val url: String,
    val mimeType: String,
    val totalBytes: Long = -1L,
    val downloadedBytes: Long = 0L,
    val status: String = DownloadStatus.PENDING.name,
    val filePath: String = "",
    val errorMessage: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val category: String = DownloadCategory.OTHER.name,
    val supportsResume: Boolean = false,
    val sha256: String? = null,
    val safetyWarning: String? = null
)

@Entity(tableName = "block_rules")
data class CustomBlockRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val domain: String,
    val isException: Boolean = false
)

@Entity(tableName = "reading_list")
data class ReadingListEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val url: String,
    val excerpt: String = "",
    val isRead: Boolean = false,
    val savedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "web_notes")
data class WebNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val content: String,
    val linkedUrl: String = "",
    val linkedTitle: String = "",
    val isClip: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "workspaces")
data class WorkspaceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val tabsJson: String,
    val tabCount: Int = 1,
    val updatedAt: Long = System.currentTimeMillis()
)

enum class SitePermissionType(val label: String, val androidPermission: String?) {
    CAMERA("Camera", android.Manifest.permission.CAMERA),
    MICROPHONE("Microphone", android.Manifest.permission.RECORD_AUDIO),
    LOCATION("Location", android.Manifest.permission.ACCESS_COARSE_LOCATION),
    NOTIFICATIONS("Notifications", if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) android.Manifest.permission.POST_NOTIFICATIONS else null)
}

enum class PermissionPolicy(val label: String) {
    ASK("Ask Every Time"),
    ALLOW("Always Allow"),
    BLOCK("Always Block")
}

@Entity(
    tableName = "site_permissions",
    indices = [Index(value = ["domain"])]
)
data class SitePermissionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val domain: String,
    val permissionType: String,
    val policy: String = PermissionPolicy.ASK.name,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "tab_sessions",
    indices = [Index(value = ["sortOrder"])]
)
data class TabSessionEntity(
    @PrimaryKey val id: String,
    val sortOrder: Int,
    val url: String,
    val title: String,
    val isHomePage: Boolean,
    val isDesktopMode: Boolean,
    val topicGroup: String? = null,
    val isIncognito: Boolean = false,
    val lastActiveAt: Long,
    val updatedAt: Long
)

@Entity(tableName = "tab_session_metadata")
data class TabSessionMetadataEntity(
    @PrimaryKey val sessionKey: String = "normal",
    val activeTabId: String,
    val tabCount: Int,
    val savedAt: Long
)

