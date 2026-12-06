package com.example

import com.example.data.db.NovaDatabase
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class NovaDatabaseMigrationTest {

    private fun resolveProjectFile(relativePath: String): File {
        val direct = File(relativePath)
        if (direct.exists()) return direct
        val fromAppModule = File("app/$relativePath")
        if (fromAppModule.exists()) return fromAppModule
        val fromParent = File("../$relativePath")
        if (fromParent.exists()) return fromParent
        throw AssertionError("Could not locate $relativePath from ${File(".").absolutePath}")
    }

    @Test
    fun `migration DDL defines all required columns and indexes matching Room entities`() {
        val readingListSql = NovaDatabase.SQL_CREATE_READING_LIST
        assertTrue(readingListSql.contains("CREATE TABLE IF NOT EXISTS reading_list"))
        listOf("id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL", "title TEXT NOT NULL", "url TEXT NOT NULL", "excerpt TEXT NOT NULL", "isRead INTEGER NOT NULL", "savedAt INTEGER NOT NULL")
            .forEach { assertTrue("Missing $it", readingListSql.contains(it)) }

        val webNotesSql = NovaDatabase.SQL_CREATE_WEB_NOTES
        assertTrue(webNotesSql.contains("CREATE TABLE IF NOT EXISTS web_notes"))
        listOf(
            "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL",
            "title TEXT NOT NULL",
            "content TEXT NOT NULL",
            "linkedUrl TEXT NOT NULL",
            "linkedTitle TEXT NOT NULL",
            "isClip INTEGER NOT NULL",
            "updatedAt INTEGER NOT NULL",
            "isHighlight INTEGER NOT NULL DEFAULT 0",
            "highlightColor TEXT NOT NULL DEFAULT ''",
            "annotation TEXT NOT NULL DEFAULT ''",
            "contextSnippet TEXT NOT NULL DEFAULT ''",
            "tags TEXT NOT NULL DEFAULT ''",
            "profileId TEXT NOT NULL DEFAULT 'default'"
        ).forEach { assertTrue("Missing $it", webNotesSql.contains(it)) }

        assertTrue(
            NovaDatabase.SQL_CREATE_WEB_NOTES_PROFILE_INDEX.contains(
                "CREATE INDEX IF NOT EXISTS index_web_notes_profileId ON web_notes(profileId)"
            )
        )
        assertTrue(
            NovaDatabase.SQL_CREATE_WEB_NOTES_URL_INDEX.contains(
                "CREATE INDEX IF NOT EXISTS index_web_notes_linkedUrl ON web_notes(linkedUrl)"
            )
        )

        val clipboardSql = NovaDatabase.SQL_CREATE_CLIPBOARD_ENTRIES
        assertTrue(clipboardSql.contains("CREATE TABLE IF NOT EXISTS clipboard_entries"))
        listOf(
            "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL",
            "content TEXT NOT NULL",
            "isUrl INTEGER NOT NULL",
            "isPinned INTEGER NOT NULL",
            "sourceTitle TEXT NOT NULL",
            "sourceHost TEXT NOT NULL",
            "profileId TEXT NOT NULL DEFAULT 'default'",
            "createdAt INTEGER NOT NULL",
            "updatedAt INTEGER NOT NULL"
        ).forEach { assertTrue("Missing $it", clipboardSql.contains(it)) }
        assertTrue(
            NovaDatabase.SQL_CREATE_CLIPBOARD_PROFILE_INDEX.contains(
                "CREATE INDEX IF NOT EXISTS index_clipboard_entries_profileId ON clipboard_entries(profileId)"
            )
        )
        assertTrue(
            NovaDatabase.SQL_CREATE_CLIPBOARD_CREATED_INDEX.contains(
                "CREATE INDEX IF NOT EXISTS index_clipboard_entries_createdAt ON clipboard_entries(createdAt)"
            )
        )

        val workspacesSql = NovaDatabase.SQL_CREATE_WORKSPACES
        assertTrue(workspacesSql.contains("CREATE TABLE IF NOT EXISTS workspaces"))
        listOf("id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL", "name TEXT NOT NULL", "tabsJson TEXT NOT NULL", "tabCount INTEGER NOT NULL", "updatedAt INTEGER NOT NULL")
            .forEach { assertTrue("Missing $it", workspacesSql.contains(it)) }

        val sitePermissionsSql = NovaDatabase.SQL_CREATE_SITE_PERMISSIONS
        assertTrue(sitePermissionsSql.contains("CREATE TABLE IF NOT EXISTS site_permissions"))
        listOf("id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL", "domain TEXT NOT NULL", "permissionType TEXT NOT NULL", "policy TEXT NOT NULL", "updatedAt INTEGER NOT NULL")
            .forEach { assertTrue("Missing $it", sitePermissionsSql.contains(it)) }

        assertTrue(
            NovaDatabase.SQL_CREATE_SITE_PERMISSIONS_INDEX.contains(
                "CREATE INDEX IF NOT EXISTS index_site_permissions_domain ON site_permissions(domain)"
            )
        )

        val tabSessionsSql = NovaDatabase.SQL_CREATE_TAB_SESSIONS
        assertTrue(tabSessionsSql.contains("CREATE TABLE IF NOT EXISTS tab_sessions"))
        listOf(
            "id TEXT NOT NULL PRIMARY KEY",
            "sortOrder INTEGER NOT NULL",
            "url TEXT NOT NULL",
            "title TEXT NOT NULL",
            "isHomePage INTEGER NOT NULL",
            "isDesktopMode INTEGER NOT NULL",
            "topicGroup TEXT",
            "isIncognito INTEGER NOT NULL",
            "lastActiveAt INTEGER NOT NULL",
            "updatedAt INTEGER NOT NULL"
        ).forEach { assertTrue("Missing $it", tabSessionsSql.contains(it)) }

        assertTrue(
            NovaDatabase.SQL_CREATE_TAB_SESSIONS_INDEX.contains(
                "CREATE INDEX IF NOT EXISTS index_tab_sessions_sortOrder ON tab_sessions(sortOrder)"
            )
        )
        assertTrue(
            NovaDatabase.SQL_CREATE_TAB_SESSIONS_PROFILE_INDEX.contains(
                "CREATE INDEX IF NOT EXISTS index_tab_sessions_profileId ON tab_sessions(profileId)"
            )
        )

        val tabSessionMetaSql = NovaDatabase.SQL_CREATE_TAB_SESSION_METADATA
        assertTrue(tabSessionMetaSql.contains("CREATE TABLE IF NOT EXISTS tab_session_metadata"))
        listOf(
            "sessionKey TEXT NOT NULL PRIMARY KEY",
            "activeTabId TEXT NOT NULL",
            "tabCount INTEGER NOT NULL",
            "savedAt INTEGER NOT NULL",
            "profileId TEXT NOT NULL DEFAULT 'default'"
        ).forEach { assertTrue("Missing $it", tabSessionMetaSql.contains(it)) }

        val profilesSql = NovaDatabase.SQL_CREATE_BROWSER_PROFILES
        assertTrue(profilesSql.contains("CREATE TABLE IF NOT EXISTS browser_profiles"))
        listOf(
            "id TEXT NOT NULL PRIMARY KEY",
            "name TEXT NOT NULL",
            "iconKey TEXT NOT NULL",
            "accentHex INTEGER NOT NULL",
            "isDefault INTEGER NOT NULL",
            "searchEngine TEXT NOT NULL",
            "desktopModeDefault INTEGER NOT NULL",
            "createdAt INTEGER NOT NULL"
        ).forEach { assertTrue("Missing $it", profilesSql.contains(it)) }

        val siteDesktopSql = NovaDatabase.SQL_CREATE_SITE_DESKTOP_PREFS
        assertTrue(siteDesktopSql.contains("CREATE TABLE IF NOT EXISTS site_desktop_prefs"))
        listOf(
            "domain TEXT NOT NULL PRIMARY KEY",
            "desktopEnabled INTEGER NOT NULL",
            "updatedAt INTEGER NOT NULL",
            "compatProfile TEXT NOT NULL DEFAULT 'DEFAULT'",
            "forceZoom INTEGER NOT NULL DEFAULT 0",
            "applyViewportShim INTEGER NOT NULL DEFAULT 0",
            "antiFingerprintException INTEGER NOT NULL DEFAULT 0"
        ).forEach { assertTrue("Missing $it", siteDesktopSql.contains(it)) }

        val automationSql = NovaDatabase.SQL_CREATE_AUTOMATION_WORKFLOWS
        assertTrue(automationSql.contains("CREATE TABLE IF NOT EXISTS automation_workflows"))
        listOf(
            "id TEXT NOT NULL PRIMARY KEY",
            "profileId TEXT NOT NULL DEFAULT 'default'",
            "name TEXT NOT NULL",
            "description TEXT NOT NULL",
            "enabled INTEGER NOT NULL",
            "allowedDomains TEXT NOT NULL",
            "stepsJson TEXT NOT NULL",
            "createdAt INTEGER NOT NULL",
            "updatedAt INTEGER NOT NULL"
        ).forEach { assertTrue("Missing $it", automationSql.contains(it)) }
        assertTrue(
            NovaDatabase.SQL_CREATE_AUTOMATION_WORKFLOWS_PROFILE_INDEX.contains(
                "CREATE INDEX IF NOT EXISTS index_automation_workflows_profileId ON automation_workflows(profileId)"
            )
        )
    }

    @Test
    fun `database builder never enables destructive migration wipe fallbacks`() {
        val dbSource = resolveProjectFile("src/main/java/com/example/data/db/NovaDatabase.kt")
            .readText()
            .replace("\r\n", "\n")
        assertFalse(dbSource.contains(".fallbackToDestructiveMigration("))
        assertFalse(dbSource.contains(".fallbackToDestructiveMigrationOnDowngrade("))
        assertTrue(dbSource.contains("version = 11"))
        assertTrue(dbSource.contains(".addMigrations(\n"))
        assertTrue(dbSource.contains("Migration(7, 8)"))
        assertTrue(dbSource.contains("Migration(8, 9)"))
        assertTrue(dbSource.contains("Migration(9, 10)"))
        assertTrue(dbSource.contains("Migration(10, 11)"))
    }

    @Test
    fun `manifest uses explicit network security config and locks down internal endpoints`() {
        val manifest = resolveProjectFile("src/main/AndroidManifest.xml").readText()
        assertFalse(manifest.contains("usesCleartextTraffic=\"true\""))
        assertTrue(manifest.contains("android:networkSecurityConfig=\"@xml/network_security_config\""))
        assertTrue(manifest.contains("android.permission.ACCESS_COARSE_LOCATION"))

        val netConfig = resolveProjectFile("src/main/res/xml/network_security_config.xml").readText()
        assertTrue(netConfig.contains("<domain-config cleartextTrafficPermitted=\"false\">"))
        assertTrue(netConfig.contains("urlhaus-api.abuse.ch"))
        assertTrue(netConfig.contains("suggestqueries.google.com"))
        assertTrue(netConfig.contains("connectivitycheck.gstatic.com"))
    }
}
