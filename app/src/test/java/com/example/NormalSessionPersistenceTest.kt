package com.example

import com.example.browser.NormalSessionCodec
import com.example.browser.TabSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NormalSessionPersistenceTest {

    private fun isWebUrl(url: String): Boolean =
        url.startsWith("https://", ignoreCase = true) || url.startsWith("http://", ignoreCase = true)

    @Test
    fun `round-trip preserves normal tab order active tab metadata and marks background tabs suspended`() {
        val tabs = listOf(
            TabSession(
                id = "tab-1",
                isIncognito = false,
                isHomePage = false,
                url = "https://developer.android.com",
                title = "Android Developers",
                isDesktopMode = true,
                topicGroup = "Work",
                lastActiveAt = 1_000L,
                updatedAt = 2_000L
            ),
            TabSession(
                id = "tab-2",
                isIncognito = false,
                isHomePage = false,
                url = "https://kotlinlang.org",
                title = "Kotlin",
                isDesktopMode = false,
                lastActiveAt = 3_000L,
                updatedAt = 4_000L
            ),
            TabSession(
                id = "tab-3",
                isIncognito = false,
                isHomePage = true,
                url = "",
                title = "New Tab",
                lastActiveAt = 5_000L,
                updatedAt = 6_000L
            )
        )

        val json = NormalSessionCodec.encode(tabs = tabs, activeTabId = "tab-2", nowMillis = 9_999L)
        val restored = NormalSessionCodec.decodeToTabSessions(json, isAllowedUrl = ::isWebUrl)

        assertNotNull(restored)
        restored!!
        assertEquals(3, restored.tabs.size)
        assertEquals(1, restored.activeIndex)
        assertEquals(listOf("tab-1", "tab-2", "tab-3"), restored.tabs.map { it.id })

        // Background web tab is marked suspended for lazy restoration; active tab loads eagerly
        assertTrue(restored.tabs[0].isSuspended)
        assertTrue(restored.tabs[0].isDesktopMode)
        assertEquals("Work", restored.tabs[0].topicGroup)
        assertEquals("Android Developers", restored.tabs[0].title)

        assertFalse(restored.tabs[1].isSuspended)
        assertEquals("https://kotlinlang.org", restored.tabs[1].url)
        assertEquals("Kotlin", restored.tabs[1].title)

        // Home tab stays home and is not marked suspended
        assertTrue(restored.tabs[2].isHomePage)
        assertFalse(restored.tabs[2].isSuspended)
    }

    @Test
    fun `encode and decode strictly exclude incognito tabs and never restore them as normal`() {
        val mixedTabs = listOf(
            TabSession(id = "norm-1", isIncognito = false, isHomePage = false, url = "https://example.com", title = "Example"),
            TabSession(id = "priv-1", isIncognito = true, isHomePage = false, url = "https://secret.example", title = "Secret")
        )

        val encoded = NormalSessionCodec.encode(mixedTabs, activeTabId = "priv-1")
        assertFalse(encoded.contains("priv-1"))
        assertFalse(encoded.contains("secret.example"))

        // Even if a tampered JSON file includes an incognito entry, decode drops it
        val tamperedJson = """
            {
              "version": 2,
              "activeTabId": "priv-raw",
              "activeIndex": 0,
              "tabs": [
                {"id":"priv-raw","url":"https://private.test","title":"Private","isHomePage":false,"isIncognito":true},
                {"id":"norm-raw","url":"https://public.test","title":"Public","isHomePage":false,"isIncognito":false}
              ]
            }
        """.trimIndent()
        val restored = NormalSessionCodec.decodeToTabSessions(tamperedJson, isAllowedUrl = ::isWebUrl)
        assertNotNull(restored)
        restored!!
        assertEquals(1, restored.tabs.size)
        assertEquals("norm-raw", restored.tabs.single().id)
        assertFalse(restored.tabs.single().isIncognito)
        assertEquals(0, restored.activeIndex)
    }

    @Test
    fun `decode handles corrupted json disallowed urls and duplicate ids safely`() {
        assertNull(NormalSessionCodec.decodeToTabSessions("", ::isWebUrl))
        assertNull(NormalSessionCodec.decodeToTabSessions("{not valid json", ::isWebUrl))
        assertNull(NormalSessionCodec.decodeToTabSessions("""{"version":2,"tabs":[]}""", ::isWebUrl))

        val dirtyJson = """
            {
              "version": 2,
              "activeTabId": "good-2",
              "activeIndex": 99,
              "tabs": [
                {"id":"bad-js","url":"javascript:alert(1)","title":"Bad","isHomePage":false},
                {"id":"bad-file","url":"file:///etc/passwd","title":"File","isHomePage":false},
                {"id":"dup-id","url":"https://one.example","title":"One","isHomePage":false},
                {"id":"dup-id","url":"https://two.example","title":"Two","isHomePage":false},
                {"id":"good-2","url":"https://active.example","title":"","isHomePage":false}
              ]
            }
        """.trimIndent()

        val restored = NormalSessionCodec.decodeToTabSessions(dirtyJson, isAllowedUrl = ::isWebUrl)
        assertNotNull(restored)
        restored!!
        assertEquals(3, restored.tabs.size)
        assertEquals(2, restored.activeIndex)
        assertEquals("good-2", restored.tabs[restored.activeIndex].id)
        assertEquals("https://active.example", restored.tabs[restored.activeIndex].title)
        assertEquals(3, restored.tabs.map { it.id }.toSet().size)
    }

    @Test
    fun `legacy v1 array json format restores cleanly`() {
        val legacyJson = """
            [
              {"id":"legacy-1","url":"https://news.ycombinator.com","title":"HN","isHomePage":false,"isDesktopMode":false},
              {"id":"legacy-2","url":"https://wikipedia.org","title":"Wiki","isHomePage":false,"isDesktopMode":true}
            ]
        """.trimIndent()

        val restored = NormalSessionCodec.decodeToTabSessions(legacyJson, isAllowedUrl = ::isWebUrl)
        assertNotNull(restored)
        restored!!
        assertEquals(2, restored.tabs.size)
        assertEquals(0, restored.activeIndex)
        assertFalse(restored.tabs[0].isSuspended)
        assertTrue(restored.tabs[1].isSuspended)
        assertTrue(restored.tabs[1].isDesktopMode)
    }
}
