package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.diagnostics.DiagnosticCategory
import com.example.diagnostics.DiagnosticSeverity
import com.example.diagnostics.NovaDiagnostics
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        BrowserProfileEntity::class,
        SiteDesktopPreferenceEntity::class,
        BookmarkEntity::class,
        HistoryEntity::class,
        FavoriteEntity::class,
        DownloadEntity::class,
        CustomBlockRuleEntity::class,
        ReadingListEntity::class,
        WebNoteEntity::class,
        ClipboardEntryEntity::class,
        WorkspaceEntity::class,
        SitePermissionEntity::class,
        TabSessionEntity::class,
        TabSessionMetadataEntity::class,
        AutomationWorkflowEntity::class
    ],
    version = 11,
    exportSchema = false
)
abstract class NovaDatabase : RoomDatabase() {
    abstract fun browserProfileDao(): BrowserProfileDao
    abstract fun siteDesktopPreferenceDao(): SiteDesktopPreferenceDao
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun historyDao(): HistoryDao
    abstract fun favoriteDao(): FavoriteDao
    abstract fun downloadDao(): DownloadDao
    abstract fun blockRuleDao(): BlockRuleDao
    abstract fun readingListDao(): ReadingListDao
    abstract fun webNoteDao(): WebNoteDao
    abstract fun clipboardDao(): ClipboardDao
    abstract fun workspaceDao(): WorkspaceDao
    abstract fun sitePermissionDao(): SitePermissionDao
    abstract fun tabSessionDao(): TabSessionDao
    abstract fun automationWorkflowDao(): AutomationWorkflowDao

    companion object {
        @Volatile
        private var INSTANCE: NovaDatabase? = null

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                runLoggedMigration(1, 2) {
                    reconcileDownloadsTable(db)
                    ensureAuxiliaryTables(db)
                }
            }
        }

        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                runLoggedMigration(2, 3) {
                    reconcileDownloadsTable(db)
                    ensureAuxiliaryTables(db)
                }
            }
        }

        val MIGRATION_3_4: Migration = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                runLoggedMigration(3, 4) {
                    reconcileDownloadsTable(db)
                    ensureAuxiliaryTables(db)
                }
            }
        }

        val MIGRATION_4_5: Migration = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                runLoggedMigration(4, 5) {
                    ensureTabSessionTables(db)
                }
            }
        }

        val MIGRATION_5_6: Migration = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                runLoggedMigration(5, 6) {
                    ensurePhase1TablesAndProfileColumns(db)
                }
            }
        }

        val MIGRATION_6_7: Migration = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                runLoggedMigration(6, 7) {
                    ensurePhase2TablesAndHighlightColumns(db)
                }
            }
        }

        val MIGRATION_7_8: Migration = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                runLoggedMigration(7, 8) {
                    ensurePhase4DownloadQueueColumns(db)
                }
            }
        }

        val MIGRATION_8_9: Migration = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                runLoggedMigration(8, 9) {
                    ensurePhase5CompatibilityColumns(db)
                }
            }
        }

        val MIGRATION_9_10: Migration = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                runLoggedMigration(9, 10) {
                    ensurePhase3AntiFingerprintColumn(db)
                }
            }
        }

        val MIGRATION_10_11: Migration = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                runLoggedMigration(10, 11) {
                    ensurePhase6AutomationTable(db)
                }
            }
        }

        internal const val SQL_CREATE_BROWSER_PROFILES = """
            CREATE TABLE IF NOT EXISTS browser_profiles (
                id TEXT NOT NULL PRIMARY KEY,
                name TEXT NOT NULL,
                iconKey TEXT NOT NULL,
                accentHex INTEGER NOT NULL,
                isDefault INTEGER NOT NULL,
                searchEngine TEXT NOT NULL,
                desktopModeDefault INTEGER NOT NULL,
                createdAt INTEGER NOT NULL
            )
        """

        internal const val SQL_CREATE_SITE_DESKTOP_PREFS = """
            CREATE TABLE IF NOT EXISTS site_desktop_prefs (
                domain TEXT NOT NULL PRIMARY KEY,
                desktopEnabled INTEGER NOT NULL,
                updatedAt INTEGER NOT NULL,
                compatProfile TEXT NOT NULL DEFAULT 'DEFAULT',
                forceZoom INTEGER NOT NULL DEFAULT 0,
                applyViewportShim INTEGER NOT NULL DEFAULT 0,
                antiFingerprintException INTEGER NOT NULL DEFAULT 0
            )
        """

        internal const val SQL_CREATE_AUTOMATION_WORKFLOWS = """
            CREATE TABLE IF NOT EXISTS automation_workflows (
                id TEXT NOT NULL PRIMARY KEY,
                profileId TEXT NOT NULL DEFAULT 'default',
                name TEXT NOT NULL,
                description TEXT NOT NULL,
                enabled INTEGER NOT NULL,
                allowedDomains TEXT NOT NULL,
                stepsJson TEXT NOT NULL,
                createdAt INTEGER NOT NULL,
                updatedAt INTEGER NOT NULL
            )
        """

        internal const val SQL_CREATE_AUTOMATION_WORKFLOWS_PROFILE_INDEX =
            "CREATE INDEX IF NOT EXISTS index_automation_workflows_profileId ON automation_workflows(profileId)"

        internal const val SQL_CREATE_DOWNLOADS = """
            CREATE TABLE IF NOT EXISTS downloads (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                fileName TEXT NOT NULL,
                url TEXT NOT NULL,
                mimeType TEXT NOT NULL,
                totalBytes INTEGER NOT NULL,
                downloadedBytes INTEGER NOT NULL,
                status TEXT NOT NULL,
                filePath TEXT NOT NULL,
                errorMessage TEXT,
                createdAt INTEGER NOT NULL,
                category TEXT NOT NULL,
                supportsResume INTEGER NOT NULL,
                sha256 TEXT,
                safetyWarning TEXT,
                etag TEXT,
                lastModified TEXT,
                priority INTEGER NOT NULL DEFAULT 1,
                retryCount INTEGER NOT NULL DEFAULT 0
            )
        """

        internal const val SQL_CREATE_BLOCK_RULES = """
            CREATE TABLE IF NOT EXISTS block_rules (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                domain TEXT NOT NULL,
                isException INTEGER NOT NULL
            )
        """

        internal const val SQL_CREATE_READING_LIST = """
            CREATE TABLE IF NOT EXISTS reading_list (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                title TEXT NOT NULL,
                url TEXT NOT NULL,
                excerpt TEXT NOT NULL,
                isRead INTEGER NOT NULL,
                savedAt INTEGER NOT NULL
            )
        """

        internal const val SQL_CREATE_WEB_NOTES = """
            CREATE TABLE IF NOT EXISTS web_notes (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                title TEXT NOT NULL,
                content TEXT NOT NULL,
                linkedUrl TEXT NOT NULL,
                linkedTitle TEXT NOT NULL,
                isClip INTEGER NOT NULL,
                updatedAt INTEGER NOT NULL,
                isHighlight INTEGER NOT NULL DEFAULT 0,
                highlightColor TEXT NOT NULL DEFAULT '',
                annotation TEXT NOT NULL DEFAULT '',
                contextSnippet TEXT NOT NULL DEFAULT '',
                tags TEXT NOT NULL DEFAULT '',
                profileId TEXT NOT NULL DEFAULT 'default'
            )
        """

        internal const val SQL_CREATE_WEB_NOTES_PROFILE_INDEX =
            "CREATE INDEX IF NOT EXISTS index_web_notes_profileId ON web_notes(profileId)"

        internal const val SQL_CREATE_WEB_NOTES_URL_INDEX =
            "CREATE INDEX IF NOT EXISTS index_web_notes_linkedUrl ON web_notes(linkedUrl)"

        internal const val SQL_CREATE_CLIPBOARD_ENTRIES = """
            CREATE TABLE IF NOT EXISTS clipboard_entries (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                content TEXT NOT NULL,
                isUrl INTEGER NOT NULL,
                isPinned INTEGER NOT NULL,
                sourceTitle TEXT NOT NULL,
                sourceHost TEXT NOT NULL,
                profileId TEXT NOT NULL DEFAULT 'default',
                createdAt INTEGER NOT NULL,
                updatedAt INTEGER NOT NULL
            )
        """

        internal const val SQL_CREATE_CLIPBOARD_PROFILE_INDEX =
            "CREATE INDEX IF NOT EXISTS index_clipboard_entries_profileId ON clipboard_entries(profileId)"

        internal const val SQL_CREATE_CLIPBOARD_CREATED_INDEX =
            "CREATE INDEX IF NOT EXISTS index_clipboard_entries_createdAt ON clipboard_entries(createdAt)"

        internal const val SQL_CREATE_WORKSPACES = """
            CREATE TABLE IF NOT EXISTS workspaces (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                name TEXT NOT NULL,
                tabsJson TEXT NOT NULL,
                tabCount INTEGER NOT NULL,
                updatedAt INTEGER NOT NULL,
                profileId TEXT NOT NULL DEFAULT 'default'
            )
        """

        internal const val SQL_CREATE_WORKSPACES_PROFILE_INDEX =
            "CREATE INDEX IF NOT EXISTS index_workspaces_profileId ON workspaces(profileId)"

        internal const val SQL_CREATE_SITE_PERMISSIONS = """
            CREATE TABLE IF NOT EXISTS site_permissions (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                domain TEXT NOT NULL,
                permissionType TEXT NOT NULL,
                policy TEXT NOT NULL,
                updatedAt INTEGER NOT NULL
            )
        """

        internal const val SQL_CREATE_SITE_PERMISSIONS_INDEX =
            "CREATE INDEX IF NOT EXISTS index_site_permissions_domain ON site_permissions(domain)"

        internal const val SQL_CREATE_TAB_SESSIONS = """
            CREATE TABLE IF NOT EXISTS tab_sessions (
                id TEXT NOT NULL PRIMARY KEY,
                sortOrder INTEGER NOT NULL,
                url TEXT NOT NULL,
                title TEXT NOT NULL,
                isHomePage INTEGER NOT NULL,
                isDesktopMode INTEGER NOT NULL,
                topicGroup TEXT,
                isIncognito INTEGER NOT NULL,
                lastActiveAt INTEGER NOT NULL,
                updatedAt INTEGER NOT NULL,
                profileId TEXT NOT NULL DEFAULT 'default',
                desktopOverride INTEGER,
                timelineJson TEXT NOT NULL DEFAULT '[]'
            )
        """

        internal const val SQL_CREATE_TAB_SESSIONS_INDEX =
            "CREATE INDEX IF NOT EXISTS index_tab_sessions_sortOrder ON tab_sessions(sortOrder)"

        internal const val SQL_CREATE_TAB_SESSIONS_PROFILE_INDEX =
            "CREATE INDEX IF NOT EXISTS index_tab_sessions_profileId ON tab_sessions(profileId)"

        internal const val SQL_CREATE_TAB_SESSION_METADATA = """
            CREATE TABLE IF NOT EXISTS tab_session_metadata (
                sessionKey TEXT NOT NULL PRIMARY KEY,
                activeTabId TEXT NOT NULL,
                tabCount INTEGER NOT NULL,
                savedAt INTEGER NOT NULL,
                profileId TEXT NOT NULL DEFAULT 'default'
            )
        """

        internal const val SQL_CREATE_TAB_SESSION_METADATA_PROFILE_INDEX =
            "CREATE INDEX IF NOT EXISTS index_tab_session_metadata_profileId ON tab_session_metadata(profileId)"

        private data class ExpectedColumnSpec(
            val type: String,
            val notNull: Boolean,
            val primaryKey: Int,
            val defaultValue: String? = null
        )

        private val EXPECTED_DOWNLOAD_SCHEMA = mapOf(
            "id" to ExpectedColumnSpec("INTEGER", notNull = true, primaryKey = 1),
            "fileName" to ExpectedColumnSpec("TEXT", notNull = true, primaryKey = 0),
            "url" to ExpectedColumnSpec("TEXT", notNull = true, primaryKey = 0),
            "mimeType" to ExpectedColumnSpec("TEXT", notNull = true, primaryKey = 0),
            "totalBytes" to ExpectedColumnSpec("INTEGER", notNull = true, primaryKey = 0),
            "downloadedBytes" to ExpectedColumnSpec("INTEGER", notNull = true, primaryKey = 0),
            "status" to ExpectedColumnSpec("TEXT", notNull = true, primaryKey = 0),
            "filePath" to ExpectedColumnSpec("TEXT", notNull = true, primaryKey = 0),
            "errorMessage" to ExpectedColumnSpec("TEXT", notNull = false, primaryKey = 0),
            "createdAt" to ExpectedColumnSpec("INTEGER", notNull = true, primaryKey = 0),
            "category" to ExpectedColumnSpec("TEXT", notNull = true, primaryKey = 0),
            "supportsResume" to ExpectedColumnSpec("INTEGER", notNull = true, primaryKey = 0),
            "sha256" to ExpectedColumnSpec("TEXT", notNull = false, primaryKey = 0),
            "safetyWarning" to ExpectedColumnSpec("TEXT", notNull = false, primaryKey = 0),
            "etag" to ExpectedColumnSpec("TEXT", notNull = false, primaryKey = 0),
            "lastModified" to ExpectedColumnSpec("TEXT", notNull = false, primaryKey = 0),
            "priority" to ExpectedColumnSpec("INTEGER", notNull = true, primaryKey = 0, defaultValue = "1"),
            "retryCount" to ExpectedColumnSpec("INTEGER", notNull = true, primaryKey = 0, defaultValue = "0")
        )

        private fun reconcileDownloadsTable(db: SupportSQLiteDatabase) {
            val cols = readTableColumns(db, "downloads")
            if (cols.isEmpty()) {
                db.execSQL(SQL_CREATE_DOWNLOADS)
                return
            }
            if (hasExactDownloadsSchema(db)) {
                return
            }

            db.execSQL("DROP TABLE IF EXISTS downloads_reconciled")
            db.execSQL(
                """
                CREATE TABLE downloads_reconciled (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    fileName TEXT NOT NULL,
                    url TEXT NOT NULL,
                    mimeType TEXT NOT NULL,
                    totalBytes INTEGER NOT NULL,
                    downloadedBytes INTEGER NOT NULL,
                    status TEXT NOT NULL,
                    filePath TEXT NOT NULL,
                    errorMessage TEXT,
                    createdAt INTEGER NOT NULL,
                    category TEXT NOT NULL,
                    supportsResume INTEGER NOT NULL,
                    sha256 TEXT,
                    safetyWarning TEXT,
                    etag TEXT,
                    lastModified TEXT,
                    priority INTEGER NOT NULL DEFAULT 1,
                    retryCount INTEGER NOT NULL DEFAULT 0
                )
                """.trimIndent()
            )

            val totalExpr = when {
                "totalBytes" in cols -> "COALESCE(totalBytes, -1)"
                "bytesSize" in cols -> "COALESCE(bytesSize, -1)"
                else -> "-1"
            }
            val downloadedExpr = when {
                "downloadedBytes" in cols -> "COALESCE(downloadedBytes, 0)"
                "bytesSize" in cols -> "COALESCE(bytesSize, 0)"
                else -> "0"
            }
            val filePathExpr = when {
                "filePath" in cols -> "COALESCE(filePath, '')"
                "localUri" in cols -> "COALESCE(localUri, '')"
                else -> "''"
            }
            val errorExpr = if ("errorMessage" in cols) "errorMessage" else "NULL"
            val createdAtExpr = if ("createdAt" in cols) "COALESCE(createdAt, 0)" else "0"
            val categoryExpr = if ("category" in cols) "COALESCE(category, 'OTHER')" else "'OTHER'"
            val resumeExpr = if ("supportsResume" in cols) "COALESCE(supportsResume, 0)" else "0"
            val shaExpr = if ("sha256" in cols) "sha256" else "NULL"
            val warningExpr = if ("safetyWarning" in cols) "safetyWarning" else "NULL"
            val fileNameExpr = if ("fileName" in cols) "COALESCE(fileName, 'download')" else "'download'"
            val urlExpr = if ("url" in cols) "COALESCE(url, '')" else "''"
            val mimeExpr = if ("mimeType" in cols) "COALESCE(mimeType, 'application/octet-stream')" else "'application/octet-stream'"
            val statusExpr = if ("status" in cols) "COALESCE(status, 'PENDING')" else "'PENDING'"
            val etagExpr = if ("etag" in cols) "etag" else "NULL"
            val lastModifiedExpr = if ("lastModified" in cols) "lastModified" else "NULL"
            val priorityExpr = if ("priority" in cols) "COALESCE(priority, 1)" else "1"
            val retryCountExpr = if ("retryCount" in cols) "COALESCE(retryCount, 0)" else "0"

            db.execSQL(
                """
                INSERT INTO downloads_reconciled (
                    id, fileName, url, mimeType, totalBytes, downloadedBytes,
                    status, filePath, errorMessage, createdAt, category,
                    supportsResume, sha256, safetyWarning, etag, lastModified,
                    priority, retryCount
                )
                SELECT
                    id,
                    $fileNameExpr,
                    $urlExpr,
                    $mimeExpr,
                    $totalExpr,
                    $downloadedExpr,
                    $statusExpr,
                    $filePathExpr,
                    $errorExpr,
                    $createdAtExpr,
                    $categoryExpr,
                    $resumeExpr,
                    $shaExpr,
                    $warningExpr,
                    $etagExpr,
                    $lastModifiedExpr,
                    $priorityExpr,
                    $retryCountExpr
                FROM downloads
                """.trimIndent()
            )
            db.execSQL("DROP TABLE downloads")
            db.execSQL("ALTER TABLE downloads_reconciled RENAME TO downloads")
        }

        private fun ensureAuxiliaryTables(db: SupportSQLiteDatabase) {
            db.execSQL(SQL_CREATE_BLOCK_RULES)
            db.execSQL(SQL_CREATE_READING_LIST)
            db.execSQL(SQL_CREATE_WEB_NOTES)
            db.execSQL(SQL_CREATE_WEB_NOTES_PROFILE_INDEX)
            db.execSQL(SQL_CREATE_WEB_NOTES_URL_INDEX)
            db.execSQL(SQL_CREATE_CLIPBOARD_ENTRIES)
            db.execSQL(SQL_CREATE_CLIPBOARD_PROFILE_INDEX)
            db.execSQL(SQL_CREATE_CLIPBOARD_CREATED_INDEX)
            db.execSQL(SQL_CREATE_WORKSPACES)
            db.execSQL(SQL_CREATE_SITE_PERMISSIONS)
            db.execSQL(SQL_CREATE_SITE_PERMISSIONS_INDEX)

            if (readTableColumns(db, "notes").isNotEmpty()) {
                db.execSQL(
                    """
                    INSERT INTO web_notes (title, content, linkedUrl, linkedTitle, isClip, updatedAt)
                    SELECT COALESCE(title, 'Note'), COALESCE(content, ''), COALESCE(sourceUrl, ''), '', 0, COALESCE(updatedAt, 0)
                    FROM notes
                    WHERE NOT EXISTS (SELECT 1 FROM web_notes)
                    """.trimIndent()
                )
            }
            if (readTableColumns(db, "site_exceptions").isNotEmpty()) {
                db.execSQL(
                    """
                    INSERT INTO block_rules (domain, isException)
                    SELECT host, COALESCE(adBlockDisabled, 1)
                    FROM site_exceptions
                    WHERE NOT EXISTS (SELECT 1 FROM block_rules WHERE domain = site_exceptions.host)
                    """.trimIndent()
                )
            }
        }

        private fun ensureTabSessionTables(db: SupportSQLiteDatabase) {
            db.execSQL(SQL_CREATE_TAB_SESSIONS)
            db.execSQL(SQL_CREATE_TAB_SESSIONS_INDEX)
            db.execSQL(SQL_CREATE_TAB_SESSION_METADATA)
        }

        private fun ensurePhase1TablesAndProfileColumns(db: SupportSQLiteDatabase) {
            db.execSQL(SQL_CREATE_BROWSER_PROFILES)
            db.execSQL(SQL_CREATE_SITE_DESKTOP_PREFS)
            seedDefaultProfileRow(db)

            ensureColumn(db, "bookmarks", "profileId", "TEXT NOT NULL DEFAULT 'default'")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_bookmarks_profileId ON bookmarks(profileId)")

            ensureColumn(db, "history", "profileId", "TEXT NOT NULL DEFAULT 'default'")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_history_profileId ON history(profileId)")

            ensureColumn(db, "favorites", "profileId", "TEXT NOT NULL DEFAULT 'default'")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_favorites_profileId ON favorites(profileId)")

            ensureColumn(db, "workspaces", "profileId", "TEXT NOT NULL DEFAULT 'default'")
            db.execSQL(SQL_CREATE_WORKSPACES_PROFILE_INDEX)

            ensureTabSessionTables(db)
            ensureColumn(db, "tab_sessions", "profileId", "TEXT NOT NULL DEFAULT 'default'")
            ensureColumn(db, "tab_sessions", "desktopOverride", "INTEGER")
            ensureColumn(db, "tab_sessions", "timelineJson", "TEXT NOT NULL DEFAULT '[]'")
            db.execSQL(SQL_CREATE_TAB_SESSIONS_PROFILE_INDEX)

            ensureColumn(db, "tab_session_metadata", "profileId", "TEXT NOT NULL DEFAULT 'default'")
            db.execSQL(SQL_CREATE_TAB_SESSION_METADATA_PROFILE_INDEX)
        }

        private fun ensurePhase2TablesAndHighlightColumns(db: SupportSQLiteDatabase) {
            if (readTableColumns(db, "web_notes").isEmpty()) {
                db.execSQL(SQL_CREATE_WEB_NOTES)
            } else {
                ensureColumn(db, "web_notes", "isHighlight", "INTEGER NOT NULL DEFAULT 0")
                ensureColumn(db, "web_notes", "highlightColor", "TEXT NOT NULL DEFAULT ''")
                ensureColumn(db, "web_notes", "annotation", "TEXT NOT NULL DEFAULT ''")
                ensureColumn(db, "web_notes", "contextSnippet", "TEXT NOT NULL DEFAULT ''")
                ensureColumn(db, "web_notes", "tags", "TEXT NOT NULL DEFAULT ''")
                ensureColumn(db, "web_notes", "profileId", "TEXT NOT NULL DEFAULT 'default'")
            }
            db.execSQL(SQL_CREATE_WEB_NOTES_PROFILE_INDEX)
            db.execSQL(SQL_CREATE_WEB_NOTES_URL_INDEX)

            db.execSQL(SQL_CREATE_CLIPBOARD_ENTRIES)
            db.execSQL(SQL_CREATE_CLIPBOARD_PROFILE_INDEX)
            db.execSQL(SQL_CREATE_CLIPBOARD_CREATED_INDEX)
        }

        private fun ensurePhase4DownloadQueueColumns(db: SupportSQLiteDatabase) {
            if (readTableColumns(db, "downloads").isEmpty()) {
                db.execSQL(SQL_CREATE_DOWNLOADS)
            } else {
                ensureColumn(db, "downloads", "etag", "TEXT")
                ensureColumn(db, "downloads", "lastModified", "TEXT")
                ensureColumn(db, "downloads", "priority", "INTEGER NOT NULL DEFAULT 1")
                ensureColumn(db, "downloads", "retryCount", "INTEGER NOT NULL DEFAULT 0")
            }
        }

        private fun ensurePhase5CompatibilityColumns(db: SupportSQLiteDatabase) {
            if (readTableColumns(db, "site_desktop_prefs").isEmpty()) {
                db.execSQL(SQL_CREATE_SITE_DESKTOP_PREFS)
            } else {
                ensureColumn(db, "site_desktop_prefs", "compatProfile", "TEXT NOT NULL DEFAULT 'DEFAULT'")
                ensureColumn(db, "site_desktop_prefs", "forceZoom", "INTEGER NOT NULL DEFAULT 0")
                ensureColumn(db, "site_desktop_prefs", "applyViewportShim", "INTEGER NOT NULL DEFAULT 0")
            }
        }

        private fun ensurePhase3AntiFingerprintColumn(db: SupportSQLiteDatabase) {
            if (readTableColumns(db, "site_desktop_prefs").isEmpty()) {
                db.execSQL(SQL_CREATE_SITE_DESKTOP_PREFS)
            } else {
                ensureColumn(db, "site_desktop_prefs", "antiFingerprintException", "INTEGER NOT NULL DEFAULT 0")
            }
        }

        private fun ensurePhase6AutomationTable(db: SupportSQLiteDatabase) {
            db.execSQL(SQL_CREATE_AUTOMATION_WORKFLOWS)
            db.execSQL(SQL_CREATE_AUTOMATION_WORKFLOWS_PROFILE_INDEX)
        }

        private fun seedDefaultProfileRow(db: SupportSQLiteDatabase) {
            val now = System.currentTimeMillis()
            db.execSQL(
                """
                INSERT OR IGNORE INTO browser_profiles (
                    id, name, iconKey, accentHex, isDefault, searchEngine, desktopModeDefault, createdAt
                ) VALUES (
                    'default', 'Personal', 'person', ${0xFF0EA5E9L}, 1, 'GOOGLE', 0, $now
                )
                """.trimIndent()
            )
        }

        private fun ensureColumn(
            db: SupportSQLiteDatabase,
            tableName: String,
            columnName: String,
            columnDefinition: String
        ) {
            val cols = readTableColumns(db, tableName)
            if (cols.isNotEmpty() && columnName !in cols) {
                db.execSQL("ALTER TABLE $tableName ADD COLUMN $columnName $columnDefinition")
            }
        }

        private fun hasExactDownloadsSchema(db: SupportSQLiteDatabase): Boolean {
            val found = HashSet<String>()
            db.query("PRAGMA table_info(downloads)").use { cursor ->
                val nameIndex = cursor.getColumnIndex("name")
                val typeIndex = cursor.getColumnIndex("type")
                val notNullIndex = cursor.getColumnIndex("notnull")
                val dfltIndex = cursor.getColumnIndex("dflt_value")
                val pkIndex = cursor.getColumnIndex("pk")
                while (cursor.moveToNext()) {
                    if (nameIndex < 0 || typeIndex < 0 || notNullIndex < 0 || dfltIndex < 0 || pkIndex < 0) {
                        return false
                    }
                    val name = cursor.getString(nameIndex)
                    val expected = EXPECTED_DOWNLOAD_SCHEMA[name] ?: return false
                    val type = cursor.getString(typeIndex)?.uppercase() ?: ""
                    val notNull = cursor.getInt(notNullIndex) != 0
                    val defaultValue = if (cursor.isNull(dfltIndex)) null else cursor.getString(dfltIndex)?.trim('\'')
                    val expectedDefault = expected.defaultValue
                    val defaultMatches = if (expectedDefault == null) {
                        defaultValue == null
                    } else {
                        defaultValue == expectedDefault
                    }
                    val pk = cursor.getInt(pkIndex)
                    if (type != expected.type || notNull != expected.notNull || !defaultMatches || pk != expected.primaryKey) {
                        return false
                    }
                    found.add(name)
                }
            }
            return found.size == EXPECTED_DOWNLOAD_SCHEMA.size
        }

        private fun readTableColumns(db: SupportSQLiteDatabase, tableName: String): Set<String> {
            val cols = HashSet<String>()
            db.query("PRAGMA table_info($tableName)").use { cursor ->
                val nameIndex = cursor.getColumnIndex("name")
                while (cursor.moveToNext()) {
                    if (nameIndex >= 0) {
                        cols.add(cursor.getString(nameIndex))
                    }
                }
            }
            return cols
        }

        private inline fun runLoggedMigration(from: Int, to: Int, block: () -> Unit) {
            try {
                block()
                NovaDiagnostics.log(
                    category = DiagnosticCategory.DATABASE,
                    severity = DiagnosticSeverity.INFO,
                    title = "Database migration $from->$to succeeded",
                    detail = "Preserved existing user records across schema upgrade."
                )
            } catch (t: Throwable) {
                NovaDiagnostics.log(
                    category = DiagnosticCategory.FATAL_EXCEPTION,
                    severity = DiagnosticSeverity.ERROR,
                    title = "Database migration $from->$to failed",
                    detail = "Aborted migration without wiping user data.",
                    throwable = t
                )
                throw t
            }
        }

        fun getInstance(context: Context): NovaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context.applicationContext).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(appContext: Context): NovaDatabase {
            // NOTE: Intentionally omit fallbackToDestructiveMigration() and
            // fallbackToDestructiveMigrationOnDowngrade() so bookmarks, history, notes,
            // reading list, workspaces, downloads, and permissions are never silently wiped.
            return Room.databaseBuilder(
                appContext,
                NovaDatabase::class.java,
                "nova_browser.db"
            )
                .addMigrations(
                    MIGRATION_1_2,
                    MIGRATION_2_3,
                    MIGRATION_3_4,
                    MIGRATION_4_5,
                    MIGRATION_5_6,
                    MIGRATION_6_7,
                    MIGRATION_7_8,
                    MIGRATION_8_9,
                    MIGRATION_9_10,
                    MIGRATION_10_11
                )
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        seedDefaultProfileRow(db)
                        CoroutineScope(Dispatchers.IO).launch {
                            runCatching {
                                seedStarterFavorites(getInstance(appContext).favoriteDao(), "default")
                            }.onFailure { err ->
                                NovaDiagnostics.log(
                                    category = DiagnosticCategory.DATABASE,
                                    severity = DiagnosticSeverity.WARNING,
                                    title = "Starter favorites seed skipped",
                                    detail = "Database remained intact; starter favorites did not insert.",
                                    throwable = err
                                )
                            }
                        }
                    }

                    override fun onOpen(db: SupportSQLiteDatabase) {
                        super.onOpen(db)
                        runCatching { seedDefaultProfileRow(db) }
                    }

                    override fun onDestructiveMigration(db: SupportSQLiteDatabase) {
                        super.onDestructiveMigration(db)
                        NovaDiagnostics.log(
                            category = DiagnosticCategory.FATAL_EXCEPTION,
                            severity = DiagnosticSeverity.ERROR,
                            title = "Database destructive migration invoked",
                            detail = "Unexpected schema reset occurred."
                        )
                    }
                })
                .build()
        }

        internal suspend fun seedStarterFavorites(dao: FavoriteDao, profileId: String = "default") {
            if (dao.count(profileId) == 0) {
                dao.insertAll(
                    listOf(
                        FavoriteEntity(
                            title = "Wikipedia",
                            url = "https://en.m.wikipedia.org",
                            colorHex = 0xFF0284C7,
                            sortOrder = 0,
                            profileId = profileId
                        ),
                        FavoriteEntity(
                            title = "GitHub",
                            url = "https://github.com",
                            colorHex = 0xFF1E293B,
                            sortOrder = 1,
                            profileId = profileId
                        ),
                        FavoriteEntity(
                            title = "Hacker News",
                            url = "https://news.ycombinator.com",
                            colorHex = 0xFFEA580C,
                            sortOrder = 2,
                            profileId = profileId
                        ),
                        FavoriteEntity(
                            title = "MDN Docs",
                            url = "https://developer.mozilla.org",
                            colorHex = 0xFF4F46E5,
                            sortOrder = 3,
                            profileId = profileId
                        ),
                        FavoriteEntity(
                            title = "DuckDuckGo",
                            url = "https://duckduckgo.com",
                            colorHex = 0xFF0D9488,
                            sortOrder = 4,
                            profileId = profileId
                        )
                    )
                )
            }
        }
    }
}
