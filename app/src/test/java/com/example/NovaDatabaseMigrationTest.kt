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
        listOf("id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL", "title TEXT NOT NULL", "content TEXT NOT NULL", "linkedUrl TEXT NOT NULL", "linkedTitle TEXT NOT NULL", "isClip INTEGER NOT NULL", "updatedAt INTEGER NOT NULL")
            .forEach { assertTrue("Missing $it", webNotesSql.contains(it)) }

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

        val tabSessionMetaSql = NovaDatabase.SQL_CREATE_TAB_SESSION_METADATA
        assertTrue(tabSessionMetaSql.contains("CREATE TABLE IF NOT EXISTS tab_session_metadata"))
        listOf(
            "sessionKey TEXT NOT NULL PRIMARY KEY",
            "activeTabId TEXT NOT NULL",
            "tabCount INTEGER NOT NULL",
            "savedAt INTEGER NOT NULL"
        ).forEach { assertTrue("Missing $it", tabSessionMetaSql.contains(it)) }
    }

    @Test
    fun `database builder never enables destructive migration wipe fallbacks`() {
        val dbSource = resolveProjectFile("src/main/java/com/example/data/db/NovaDatabase.kt").readText()
        assertFalse(dbSource.contains(".fallbackToDestructiveMigration("))
        assertFalse(dbSource.contains(".fallbackToDestructiveMigrationOnDowngrade("))
        assertTrue(dbSource.contains("version = 5"))
        assertTrue(dbSource.contains(".addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)"))
        assertTrue(dbSource.contains("Migration(4, 5)"))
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
