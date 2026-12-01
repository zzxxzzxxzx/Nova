package com.example.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "browser_profiles")
data class BrowserProfileEntity(
    @PrimaryKey val id: String,
    val name: String,
    val iconKey: String = "person",
    val accentHex: Long = 0xFF0EA5E9,
    val isDefault: Boolean = false,
    val searchEngine: String = "GOOGLE",
    val desktopModeDefault: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "site_desktop_prefs")
data class SiteDesktopPreferenceEntity(
    @PrimaryKey val domain: String,
    val desktopEnabled: Boolean,
    val updatedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "'DEFAULT'") val compatProfile: String = "DEFAULT",
    @ColumnInfo(defaultValue = "0") val forceZoom: Boolean = false,
    @ColumnInfo(defaultValue = "0") val applyViewportShim: Boolean = false,
    @ColumnInfo(defaultValue = "0") val antiFingerprintException: Boolean = false
)

@Entity(
    tableName = "bookmarks",
    indices = [Index(value = ["profileId"])]
)
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val url: String,
    val folder: String = "General",
    val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "'default'") val profileId: String = "default"
)

@Entity(
    tableName = "history",
    indices = [Index(value = ["profileId"])]
)
data class HistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val url: String,
    val visitedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "'default'") val profileId: String = "default"
)

@Entity(
    tableName = "favorites",
    indices = [Index(value = ["profileId"])]
)
data class FavoriteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val url: String,
    val colorHex: Long = 0xFF0284C7,
    val sortOrder: Int = 0,
    @ColumnInfo(defaultValue = "'default'") val profileId: String = "default"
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

enum class DownloadPriority(val value: Int, val label: String) {
    LOW(0, "Low"),
    NORMAL(1, "Normal"),
    HIGH(2, "High");

    companion object {
        fun fromValue(value: Int): DownloadPriority = entries.firstOrNull { it.value == value } ?: NORMAL
    }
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
    val safetyWarning: String? = null,
    val etag: String? = null,
    val lastModified: String? = null,
    @ColumnInfo(defaultValue = "1") val priority: Int = 1,
    @ColumnInfo(defaultValue = "0") val retryCount: Int = 0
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

enum class HighlightColor(
    val label: String,
    val swatchHex: Long,
    val cssRgba: String
) {
    AMBER("Amber", 0xFFF59E0B, "rgba(245, 158, 11, 0.36)"),
    BLUE("Blue", 0xFF38BDF8, "rgba(56, 189, 248, 0.34)"),
    GREEN("Green", 0xFF10B981, "rgba(16, 185, 129, 0.32)"),
    PINK("Rose", 0xFFF472B6, "rgba(244, 114, 182, 0.32)"),
    PURPLE("Violet", 0xFFA78BFA, "rgba(167, 139, 250, 0.34)")
}

@Entity(
    tableName = "web_notes",
    indices = [Index(value = ["profileId"]), Index(value = ["linkedUrl"])]
)
data class WebNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val content: String,
    val linkedUrl: String = "",
    val linkedTitle: String = "",
    val isClip: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "0") val isHighlight: Boolean = false,
    @ColumnInfo(defaultValue = "''") val highlightColor: String = "",
    @ColumnInfo(defaultValue = "''") val annotation: String = "",
    @ColumnInfo(defaultValue = "''") val contextSnippet: String = "",
    @ColumnInfo(defaultValue = "''") val tags: String = "",
    @ColumnInfo(defaultValue = "'default'") val profileId: String = "default"
)

@Entity(
    tableName = "clipboard_entries",
    indices = [Index(value = ["profileId"]), Index(value = ["createdAt"])]
)
data class ClipboardEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val content: String,
    val isUrl: Boolean = false,
    val isPinned: Boolean = false,
    val sourceTitle: String = "",
    val sourceHost: String = "",
    @ColumnInfo(defaultValue = "'default'") val profileId: String = "default",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "workspaces",
    indices = [Index(value = ["profileId"])]
)
data class WorkspaceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val tabsJson: String,
    val tabCount: Int = 1,
    val updatedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "'default'") val profileId: String = "default"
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
    indices = [Index(value = ["sortOrder"]), Index(value = ["profileId"])]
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
    val updatedAt: Long,
    @ColumnInfo(defaultValue = "'default'") val profileId: String = "default",
    val desktopOverride: Boolean? = null,
    @ColumnInfo(defaultValue = "'[]'") val timelineJson: String = "[]"
)

@Entity(
    tableName = "tab_session_metadata",
    indices = [Index(value = ["profileId"])]
)
data class TabSessionMetadataEntity(
    @PrimaryKey val sessionKey: String = "normal",
    val activeTabId: String,
    val tabCount: Int,
    val savedAt: Long,
    @ColumnInfo(defaultValue = "'default'") val profileId: String = "default"
)

@Entity(
    tableName = "automation_workflows",
    indices = [Index(value = ["profileId"])]
)
data class AutomationWorkflowEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(defaultValue = "'default'") val profileId: String = "default",
    val name: String,
    val description: String = "",
    val enabled: Boolean = true,
    val allowedDomains: String = "",
    val stepsJson: String = "[]",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
