package com.example

import com.example.browser.BrowserUrlUtils
import com.example.browser.NormalSessionCodec
import com.example.browser.SmartDesktopResolver
import com.example.browser.TabSession
import com.example.browser.TabSessionCoordinator
import com.example.browser.TabTimelineHelper
import com.example.data.settings.SearchEngine
import com.example.data.settings.SearchShortcut
import com.example.data.settings.SearchShortcutRegistry
import com.example.data.settings.ToolbarAction
import com.example.data.settings.ToolbarConfigDefaults
import com.example.data.settings.ToolbarLayoutStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase1ExpansionTest {

    // A. Multiple Browser Profiles & Session Isolation
    @Test
    fun `profile switch isolates normal tab sessions and never merges profiles or private tabs`() {
        val personalTab = TabSession(
            id = "tab-personal-1",
            profileId = "default",
            isIncognito = false,
            isHomePage = false,
            url = "https://kotlinlang.org",
            title = "Kotlin"
        )
        val coordinator = TabSessionCoordinator(personalTab)
        val (_, privateSnap) = coordinator.createTab(isIncognito = true, isDesktopMode = false, switchToTab = false)
        assertEquals(1, privateSnap.privateSession.tabs.size)

        val workTab = TabSession(
            id = "tab-work-1",
            profileId = "prof_work",
            isIncognito = false,
            isHomePage = false,
            url = "https://github.com",
            title = "GitHub"
        )
        val (evicted, workSnap) = coordinator.resetNormalSessionForProfileSwitch(
            profileId = "prof_work",
            restoredTabs = listOf(workTab),
            activeIndex = 0,
            defaultDesktopMode = true,
            switchToNormalMode = true
        )

        assertEquals(1, evicted.size)
        assertEquals("tab-personal-1", evicted.first().id)
        assertEquals("prof_work", workSnap.normal.profileId)
        assertEquals(listOf("tab-work-1"), workSnap.normal.tabs.map { it.id })
        assertEquals("prof_work", workSnap.normal.activeTab.profileId)
        // Private session remains isolated from normal profile switches
        assertEquals(1, workSnap.privateSession.tabs.size)

        // Switching to a brand-new profile with no saved tabs initializes a clean tab with its default desktop flag
        val (_, freshSnap) = coordinator.resetNormalSessionForProfileSwitch(
            profileId = "prof_study",
            restoredTabs = null,
            defaultDesktopMode = true
        )
        assertEquals("prof_study", freshSnap.normal.profileId)
        assertEquals(1, freshSnap.normal.tabs.size)
        assertTrue(freshSnap.normal.activeTab.isHomePage)
        assertTrue(freshSnap.normal.activeTab.isDesktopMode)
    }

    // B. Custom Toolbar Defaults, Bounds & Layout Styles
    @Test
    fun `toolbar configuration enforces defaults and layout limits`() {
        assertEquals(1, ToolbarConfigDefaults.MIN_QUICK_ACTIONS)
        assertEquals(3, ToolbarConfigDefaults.MAX_QUICK_ACTIONS)
        assertTrue(ToolbarConfigDefaults.DEFAULT_ORDER.size in ToolbarConfigDefaults.MIN_QUICK_ACTIONS..ToolbarConfigDefaults.MAX_QUICK_ACTIONS)
        assertEquals(2, ToolbarLayoutStyle.COMPACT.maxQuickActions)
        assertEquals(3, ToolbarLayoutStyle.STANDARD.maxQuickActions)
        assertEquals(3, ToolbarLayoutStyle.SPLIT_BAR.maxQuickActions)
        assertTrue(ToolbarAction.entries.containsAll(listOf(ToolbarAction.TAB_HISTORY, ToolbarAction.DESKTOP_MODE, ToolbarAction.TRANSLATE)))
    }

    // C. Search Engine Shortcuts
    @Test
    fun `search shortcuts validate keywords templates and resolve encoded URLs`() {
        val shortcuts = SearchShortcutRegistry.DEFAULT_SHORTCUTS

        val ytUrl = BrowserUrlUtils.resolveInputToUrl("yt: compose multiplatform", SearchEngine.GOOGLE, shortcuts)
        assertEquals("https://www.youtube.com/results?search_query=compose+multiplatform", ytUrl)

        val wikiUrl = BrowserUrlUtils.resolveInputToUrl("wiki: Android WebView", SearchEngine.GOOGLE, shortcuts)
        assertEquals("https://en.wikipedia.org/wiki/Special:Search?search=Android+WebView", wikiUrl)

        // Reserved URL schemes must never be hijacked by shortcuts
        val httpsUrl = BrowserUrlUtils.resolveInputToUrl("https://example.com/path", SearchEngine.GOOGLE, shortcuts)
        assertEquals("https://example.com/path", httpsUrl)

        val invalidScheme = SearchShortcutRegistry.validateShortcut(
            rawKeyword = "https",
            rawLabel = "Bad",
            rawUrlTemplate = "https://example.com/?q=%s",
            existingShortcuts = shortcuts
        )
        assertFalse(invalidScheme.isValid)

        val missingPlaceholder = SearchShortcutRegistry.validateShortcut(
            rawKeyword = "mdn",
            rawLabel = "MDN",
            rawUrlTemplate = "https://developer.mozilla.org/search",
            existingShortcuts = shortcuts
        )
        assertFalse(missingPlaceholder.isValid)

        val duplicateKeyword = SearchShortcutRegistry.validateShortcut(
            rawKeyword = "yt",
            rawLabel = "Duplicate",
            rawUrlTemplate = "https://example.com/?q=%s",
            existingShortcuts = shortcuts
        )
        assertFalse(duplicateKeyword.isValid)

        val validCustom = SearchShortcutRegistry.validateShortcut(
            rawKeyword = "mdn:",
            rawLabel = "MDN Docs",
            rawUrlTemplate = "https://developer.mozilla.org/en-US/search?q=%s",
            existingShortcuts = shortcuts
        )
        assertTrue(validCustom.isValid)
        assertEquals("mdn", validCustom.normalizedKeyword)

        val customShortcut = SearchShortcut(
            id = "custom_mdn",
            keyword = validCustom.normalizedKeyword,
            label = "MDN Docs",
            urlTemplate = "https://developer.mozilla.org/en-US/search?q=%s"
        )
        val json = SearchShortcutRegistry.encodeShortcuts(shortcuts + customShortcut)
        val decoded = SearchShortcutRegistry.decodeShortcuts(json)
        assertTrue(decoded.any { it.keyword == "mdn" && !it.isBuiltIn })
    }

    // D. Tab History Timeline
    @Test
    fun `tab timeline records dedups preserves back-forward and serializes for normal tabs only`() {
        var timeline = emptyList<com.example.browser.TabTimelineEntry>()
        var idx = -1

        // 1. Visit page A
        val r1 = TabTimelineHelper.recordNavigation(timeline, idx, "https://example.com/a", "Page A", 1000L)
        timeline = r1.first; idx = r1.second
        assertEquals(1, timeline.size)
        assertEquals(0, idx)

        // Duplicate consecutive callback should update title without adding duplicate entry
        val r1Dup = TabTimelineHelper.recordNavigation(timeline, idx, "https://example.com/a/", "Page A Full", 1050L)
        timeline = r1Dup.first; idx = r1Dup.second
        assertEquals(1, timeline.size)
        assertEquals("Page A Full", timeline[0].title)

        // 2. Visit page B
        val r2 = TabTimelineHelper.recordNavigation(timeline, idx, "https://example.com/b", "Page B", 2000L)
        timeline = r2.first; idx = r2.second
        assertEquals(2, timeline.size)
        assertEquals(1, idx)

        // 3. Navigate back to A -> preserves forward entry B
        val rBack = TabTimelineHelper.recordNavigation(timeline, idx, "https://example.com/a", "Page A Full", 3000L)
        timeline = rBack.first; idx = rBack.second
        assertEquals(2, timeline.size)
        assertEquals(0, idx)

        // 4. Branch to C from A -> truncates stale forward entry B
        val rBranch = TabTimelineHelper.recordNavigation(timeline, idx, "https://example.com/c", "Page C", 4000L)
        timeline = rBranch.first; idx = rBranch.second
        assertEquals(listOf("https://example.com/a/", "https://example.com/c"), timeline.map { it.url })
        assertEquals(1, idx)

        // Persists timeline for normal tab and excludes incognito tabs
        val normalTab = TabSession(
            id = "normal-t1",
            profileId = "prof_work",
            isIncognito = false,
            isHomePage = false,
            url = "https://example.com/c",
            title = "Page C",
            desktopOverride = true,
            timeline = timeline,
            timelineIndex = idx
        )
        val incognitoTab = normalTab.copy(id = "priv-t1", isIncognito = true)

        val encoded = NormalSessionCodec.encode(listOf(normalTab, incognitoTab), normalTab.id, profileId = "prof_work")
        val decoded = NormalSessionCodec.decodeToTabSessions(
            rawJson = encoded,
            isAllowedUrl = { it.startsWith("https://") },
            profileId = "prof_work"
        )
        assertNotNull(decoded)
        assertEquals(1, decoded!!.tabs.size)
        assertEquals("normal-t1", decoded.tabs.first().id)
        assertEquals(true, decoded.tabs.first().desktopOverride)
        assertEquals(2, decoded.tabs.first().timeline.size)
        assertEquals(1, decoded.tabs.first().timelineIndex)
    }

    // F. Smart Desktop Mode 3-Tier Precedence
    @Test
    fun `smart desktop resolver enforces tab override then site rule then default`() {
        assertEquals("docs.github.com", SmartDesktopResolver.normalizeDomain("https://www.docs.github.com/en/get-started"))
        assertEquals("", SmartDesktopResolver.normalizeDomain("about:blank"))

        val sitePrefs = mapOf(
            "github.com" to true,
            "m.news.example" to false
        )

        // Tier 1: Manual tab override wins over site preference & global default
        assertFalse(
            SmartDesktopResolver.resolveDesktopMode(
                url = "https://github.com/explore",
                tabOverride = false,
                sitePrefs = sitePrefs,
                defaultDesktopMode = true
            )
        )
        assertTrue(
            SmartDesktopResolver.resolveDesktopMode(
                url = "https://m.news.example/article",
                tabOverride = true,
                sitePrefs = sitePrefs,
                defaultDesktopMode = false
            )
        )

        // Tier 2: Site preference wins over global/profile default when tabOverride == null
        assertTrue(
            SmartDesktopResolver.resolveDesktopMode(
                url = "https://www.github.com/trending",
                tabOverride = null,
                sitePrefs = sitePrefs,
                defaultDesktopMode = false
            )
        )
        assertFalse(
            SmartDesktopResolver.resolveDesktopMode(
                url = "https://m.news.example/top",
                tabOverride = null,
                sitePrefs = sitePrefs,
                defaultDesktopMode = true
            )
        )

        // Tier 3: Global / Profile default applies when neither override nor site rule exists
        assertTrue(
            SmartDesktopResolver.resolveDesktopMode(
                url = "https://wikipedia.org",
                tabOverride = null,
                sitePrefs = sitePrefs,
                defaultDesktopMode = true
            )
        )
        assertNull(TabSession().desktopOverride)
    }
}
