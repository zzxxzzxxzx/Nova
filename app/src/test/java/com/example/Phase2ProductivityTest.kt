package com.example

import com.example.browser.ClipboardFilterDecision
import com.example.browser.ClipboardPrivacyFilter
import com.example.browser.FullPageCaptureEngine
import com.example.browser.HighlightAnchorPayload
import com.example.browser.PrivateClipboardStore
import com.example.browser.RefreshEnvironmentSnapshot
import com.example.browser.ScheduledRefreshConfig
import com.example.browser.ScheduledRefreshPauseReason
import com.example.browser.ScheduledRefreshPolicy
import com.example.browser.TabSession
import com.example.browser.WebHighlightEngine
import com.example.performance.MemoryPressureLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase2ProductivityTest {

    @Test
    fun `scheduled refresh clamps interval bounds and formats labels`() {
        assertEquals(ScheduledRefreshConfig.MIN_INTERVAL_SECONDS, ScheduledRefreshConfig.clampInterval(1))
        assertEquals(ScheduledRefreshConfig.MAX_INTERVAL_SECONDS, ScheduledRefreshConfig.clampInterval(99_999))
        assertEquals(120, ScheduledRefreshConfig.clampInterval(120))
        assertEquals("15s", ScheduledRefreshConfig.formatIntervalLabel(15))
        assertEquals("5m", ScheduledRefreshConfig.formatIntervalLabel(300))
        assertEquals("1h", ScheduledRefreshConfig.formatIntervalLabel(3600))
    }

    @Test
    fun `scheduled refresh pauses on background, inactive tab, memory pressure, loading, and active form input`() {
        val activeTab = TabSession(
            id = "tab-1",
            url = "https://example.com/live",
            isHomePage = false,
            isLoading = false
        )
        val baseEnv = RefreshEnvironmentSnapshot(
            activeTabId = "tab-1",
            isBrowserScreenVisible = true,
            isAppInBackground = false,
            isUserTypingInChrome = false,
            memoryPressure = MemoryPressureLevel.NORMAL
        )

        assertEquals(
            ScheduledRefreshPauseReason.NONE,
            ScheduledRefreshPolicy.evaluatePauseReason("tab-1", activeTab, baseEnv, isFormDirtyOrFocused = false)
        )
        assertEquals(
            ScheduledRefreshPauseReason.APP_BACKGROUND,
            ScheduledRefreshPolicy.evaluatePauseReason("tab-1", activeTab, baseEnv.copy(isAppInBackground = true))
        )
        assertEquals(
            ScheduledRefreshPauseReason.MEMORY_PRESSURE,
            ScheduledRefreshPolicy.evaluatePauseReason("tab-1", activeTab, baseEnv.copy(memoryPressure = MemoryPressureLevel.MODERATE))
        )
        assertEquals(
            ScheduledRefreshPauseReason.TAB_INACTIVE,
            ScheduledRefreshPolicy.evaluatePauseReason("tab-1", activeTab, baseEnv.copy(activeTabId = "tab-2"))
        )
        assertEquals(
            ScheduledRefreshPauseReason.TAB_INACTIVE,
            ScheduledRefreshPolicy.evaluatePauseReason("tab-1", activeTab, baseEnv.copy(isBrowserScreenVisible = false))
        )
        assertEquals(
            ScheduledRefreshPauseReason.USER_INPUT_OR_FORM,
            ScheduledRefreshPolicy.evaluatePauseReason("tab-1", activeTab, baseEnv.copy(isUserTypingInChrome = true))
        )
        assertEquals(
            ScheduledRefreshPauseReason.USER_INPUT_OR_FORM,
            ScheduledRefreshPolicy.evaluatePauseReason("tab-1", activeTab, baseEnv, isFormDirtyOrFocused = true)
        )
        assertEquals(
            ScheduledRefreshPauseReason.PAGE_LOADING,
            ScheduledRefreshPolicy.evaluatePauseReason("tab-1", activeTab.copy(isLoading = true), baseEnv)
        )
        assertEquals(
            ScheduledRefreshPauseReason.UNSUPPORTED_PAGE,
            ScheduledRefreshPolicy.evaluatePauseReason("tab-1", activeTab.copy(isHomePage = true), baseEnv)
        )
    }

    @Test
    fun `web highlight engine normalizes URLs, validates payload, and omits private annotations from webpage JS`() {
        assertEquals(
            "https://example.com/article",
            WebHighlightEngine.normalizeUrlForHighlight("https://example.com/article/#section-2")
        )
        assertNull(WebHighlightEngine.validateHighlightPayload("javascript:alert(1)", "secret"))
        assertNull(WebHighlightEngine.validateHighlightPayload("https://example.com/post", "   "))

        val validated = WebHighlightEngine.validateHighlightPayload(
            rawUrl = "https://example.com/post#top",
            rawSelectedText = "  Key finding\n\tfrom article  ",
            rawContextSnippet = "  ...context around finding...  "
        )
        assertNotNull(validated)
        assertEquals("https://example.com/post", validated!!.normalizedUrl)
        assertEquals("Key finding from article", validated.selectedText)
        assertEquals("...context around finding...", validated.contextSnippet)

        val js = WebHighlightEngine.buildHighlightInjectionJs(
            highlights = listOf(
                HighlightAnchorPayload(
                    id = 42L,
                    text = "Key finding from article",
                    contextSnippet = "context",
                    cssBg = "rgba(245, 158, 11, 0.34)"
                )
            ),
            scrollToId = 42L
        )
        assertTrue(js.contains("Key finding from article"))
        assertTrue(js.contains("data-nova-hl"))
        assertFalse(js.contains("annotation"))
        assertFalse(js.contains("tags"))
    }

    @Test
    fun `full page capture budget adapts to normal, moderate, critical pressure and viewport-only pages`() {
        val shortPlan = FullPageCaptureEngine.planCaptureBudget(
            viewportWidthPx = 1080,
            viewportHeightPx = 2000,
            scrollHeightPx = 1950,
            memoryPressure = MemoryPressureLevel.NORMAL
        )
        assertTrue(shortPlan.useViewportOnly)
        assertEquals(1, shortPlan.stepCount)
        assertFalse(shortPlan.isPartialTruncated)

        val criticalPlan = FullPageCaptureEngine.planCaptureBudget(
            viewportWidthPx = 1080,
            viewportHeightPx = 2000,
            scrollHeightPx = 8000,
            memoryPressure = MemoryPressureLevel.CRITICAL
        )
        assertTrue(criticalPlan.useViewportOnly)
        assertTrue(criticalPlan.isPartialTruncated)
        assertNotNull(criticalPlan.fallbackReason)

        val normalLongPlan = FullPageCaptureEngine.planCaptureBudget(
            viewportWidthPx = 1080,
            viewportHeightPx = 2000,
            scrollHeightPx = 10000,
            memoryPressure = MemoryPressureLevel.NORMAL
        )
        assertFalse(normalLongPlan.useViewportOnly)
        assertTrue(normalLongPlan.stepCount >= 5)
        assertTrue(normalLongPlan.targetWidth.toLong() * normalLongPlan.targetHeight.toLong() * 4L <= 25L * 1024L * 1024L)

        val moderatePlan = FullPageCaptureEngine.planCaptureBudget(
            viewportWidthPx = 1080,
            viewportHeightPx = 2000,
            scrollHeightPx = 14000,
            memoryPressure = MemoryPressureLevel.MODERATE
        )
        assertFalse(moderatePlan.useViewportOnly)
        assertTrue(moderatePlan.isPartialTruncated)
        assertTrue(moderatePlan.targetWidth.toLong() * moderatePlan.targetHeight.toLong() * 4L <= 15L * 1024L * 1024L)
    }

    @Test
    fun `clipboard privacy filter rejects sensitive secrets and allows safe URLs and text`() {
        val sensitiveSamples = listOf(
            "482910",
            "Your OTP verification code is 918273",
            "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiIxMjM0NTY3ODkwIn0.SflKxwRJSMeKKF2QT4fwpMeJf36POk6yJV_adQssw5c",
            "sk-abcdef1234567890abcdef",
            "AIzaSyDummyApiKeyValue1234567890",
            "ghp_1234567890abcdefghij1234567890",
            "password: SuperSecretPassword1!",
            "123-45-6789",
            "4111 1111 1111 1111"
        )
        sensitiveSamples.forEach { sample ->
            val decision = ClipboardPrivacyFilter.evaluateText(sample)
            assertTrue("Expected sensitive rejection for $sample", decision is ClipboardFilterDecision.Rejected)
        }

        val urlDecision = ClipboardPrivacyFilter.evaluateText("https://developer.android.com/jetpack")
        assertTrue(urlDecision is ClipboardFilterDecision.Allowed)
        urlDecision as ClipboardFilterDecision.Allowed
        assertTrue(urlDecision.isUrl)
        assertEquals("developer.android.com", urlDecision.host)

        val textDecision = ClipboardPrivacyFilter.evaluateText("Remember to review the architecture notes.")
        assertTrue(textDecision is ClipboardFilterDecision.Allowed)
        assertFalse((textDecision as ClipboardFilterDecision.Allowed).isUrl)
    }

    @Test
    fun `private clipboard store isolates entries in memory and wipes cleanly`() {
        val store = PrivateClipboardStore()
        store.save("https://example.org", isUrl = true, sourceTitle = "Example", sourceHost = "example.org")
        store.save("Private note clip", isUrl = false, sourceTitle = "Example", sourceHost = "example.org")
        assertEquals(2, store.entries.value.size)
        val firstId = store.entries.value.first().id
        assertTrue(firstId < 0L)
        store.setPinned(firstId, true)
        store.clear(includePinned = false)
        assertEquals(1, store.entries.value.size)
        store.wipeAll()
        assertTrue(store.entries.value.isEmpty())
    }
}
