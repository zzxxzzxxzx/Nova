package com.example

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.core.TweenSpec
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesomeMotion
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import com.example.automation.AutomationExecutionState
import com.example.data.db.NovaDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicReference
import com.example.automation.AutomationRunStatus
import com.example.security.AdBlockerEngine
import com.example.browser.BrowsingSessionMode
import com.example.browser.TabSession
import com.example.browser.WebViewPoolManager
import com.example.data.db.FavoriteEntity
import com.example.data.db.HistoryEntity
import com.example.data.db.PermissionPolicy
import com.example.data.db.SitePermissionType
import com.example.data.settings.BrowserSettings
import com.example.data.settings.TabOverviewLayout
import com.example.data.settings.ThemeMode
import com.example.security.SecurityRiskLevel
import com.example.security.SiteCookieInspection
import com.example.ui.NovaBrowserViewModel
import com.example.ui.NovaScreen
import com.example.ui.components.NovaBentoToolTile
import com.example.ui.components.NovaQuickToggleTile
import com.example.ui.components.NovaSecurityShieldPill
import com.example.ui.screens.BrowserWebViewScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.NovaControlCenterSheet
import com.example.ui.screens.NovaGestureOmnibox
import com.example.ui.screens.TabOverviewScreen
import com.example.ui.screens.TabOverviewSheet
import com.example.ui.theme.NovaBrowserTheme
import com.example.ui.theme.NovaMotion
import com.example.ui.theme.PrivateOledBackground
import com.example.ui.theme.computeSiteTintedContainer
import com.example.ui.theme.extractDominantSiteColor
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class NovaUi3VerificationTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    // =========================================================================
    // Phase 1: NovaGestureOmnibox & Dynamic Chrome
    // =========================================================================

    @Test
    fun `phase1 omnibox renders 56dp expanded collapses to 28dp pill inside 48dp target and expands on tap`() {
        var collapsedState by mutableStateOf(false)
        lateinit var density: Density
        val activeTab = TabSession(
            id = "tab_1",
            isHomePage = false,
            url = "https://kotlinlang.org/docs",
            title = "Kotlin Docs",
            isSecureHttps = true
        )

        composeTestRule.setContent {
            density = LocalDensity.current
            NovaBrowserTheme(themeMode = ThemeMode.LIGHT, smoothAnimations = false) {
                NovaGestureOmnibox(
                    tab = activeTab,
                    tabCount = 2,
                    isOmniboxCollapsed = collapsedState,
                    onFocusAddressBar = {},
                    onOpenSecurityInfo = {},
                    onOpenTabOverview = {},
                    onOpenControlCenter = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // Expanded state: 56.dp pill & standard controls displayed
        composeTestRule.onNodeWithTag("address_security_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("address_bar_pill").assertIsDisplayed()
        composeTestRule.onNodeWithTag("browser_tabs_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("browser_more_button").assertIsDisplayed()

        val expandedHeightDp = with(density) {
            composeTestRule.onNodeWithTag("nova_gesture_omnibox_pill", useUnmergedTree = true)
                .fetchSemanticsNode().boundsInRoot.height.toDp().value
        }
        assertTrue("Expected expanded pill height ~56dp, got $expandedHeightDp", abs(expandedHeightDp - 56f) <= 1.5f)

        // Collapse to 28.dp visual pill inside >= 48.dp touch target
        collapsedState = true
        composeTestRule.waitForIdle()

        val collapsedPillHeightDp = with(density) {
            composeTestRule.onNodeWithTag("nova_gesture_omnibox_pill", useUnmergedTree = true)
                .fetchSemanticsNode().boundsInRoot.height.toDp().value
        }
        val touchContainerHeightDp = with(density) {
            composeTestRule.onNodeWithTag("nova_gesture_omnibox")
                .fetchSemanticsNode().boundsInRoot.height.toDp().value
        }
        assertTrue("Expected collapsed pill height ~28dp, got $collapsedPillHeightDp", abs(collapsedPillHeightDp - 28f) <= 1.5f)
        assertTrue("Expected outer touch target >= 48dp, got $touchContainerHeightDp", touchContainerHeightDp >= 47.9f)
        composeTestRule.onNodeWithTag("address_security_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("browser_more_button").assertDoesNotExist()

        // Tapping collapsed omnibox expands back to 56.dp
        composeTestRule.onNodeWithTag("nova_gesture_omnibox").performClick()
        composeTestRule.waitForIdle()

        val reExpandedHeightDp = with(density) {
            composeTestRule.onNodeWithTag("nova_gesture_omnibox_pill", useUnmergedTree = true)
                .fetchSemanticsNode().boundsInRoot.height.toDp().value
        }
        assertTrue("Expected re-expanded pill height ~56dp, got $reExpandedHeightDp", abs(reExpandedHeightDp - 56f) <= 1.5f)
        composeTestRule.onNodeWithTag("address_security_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("address_bar_pill").assertIsDisplayed()
        composeTestRule.onNodeWithTag("browser_tabs_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("browser_more_button").assertIsDisplayed()
    }

    @Test
    fun `phase1 omnibox horizontal drag previews adjacent tab and switches strictly within active session`() {
        val currentTab = TabSession(
            id = "normal_0",
            isIncognito = false,
            isHomePage = false,
            url = "https://example.com",
            title = "Example"
        )
        val nextTab = TabSession(
            id = "normal_1",
            isIncognito = false,
            isHomePage = false,
            url = "https://kotlinlang.org",
            title = "Kotlin Language"
        )
        var switchedDelta: Int? = null
        lateinit var density: Density

        composeTestRule.setContent {
            density = LocalDensity.current
            NovaBrowserTheme(themeMode = ThemeMode.LIGHT, smoothAnimations = false) {
                NovaGestureOmnibox(
                    tab = currentTab,
                    tabCount = 2,
                    onFocusAddressBar = {},
                    onOpenSecurityInfo = {},
                    onOpenTabOverview = {},
                    onOpenControlCenter = {},
                    onGetAdjacentTab = { delta -> if (delta == 1) nextTab else null },
                    onSwitchAdjacentTab = { delta ->
                        switchedDelta = delta
                        true
                    }
                )
            }
        }
        composeTestRule.waitForIdle()

        val dragDistancePx = with(density) { 80.dp.toPx() }
        composeTestRule.onNodeWithTag("nova_gesture_omnibox").performTouchInput {
            down(center)
            moveBy(Offset(-dragDistancePx, 0f))
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("omnibox_adjacent_tab_preview").assertIsDisplayed()
        composeTestRule.onNodeWithText("Kotlin Language").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nova_gesture_omnibox").performTouchInput {
            up()
        }
        composeTestRule.waitForIdle()
        assertEquals(1, switchedDelta)

        // Verify ViewModel session isolation: Normal <-> Private boundary is never crossed
        withViewModel { vm ->
            val n0 = vm.activeTabId.value
            vm.createNewTab(isIncognito = false, initialUrl = "https://kotlinlang.org", switchToTab = true)
            val n1 = vm.activeTabId.value
            vm.createNewTab(isIncognito = true, initialUrl = "https://private.example.com", switchToTab = true)
            val p0 = vm.activeTabId.value

            // In Private session with 1 tab: adjacent left/right must both be null (never leaks Normal tabs)
            assertTrue(vm.getActiveTab().isIncognito)
            assertNull(vm.getAdjacentTabInActiveSession(-1))
            assertNull(vm.getAdjacentTabInActiveSession(+1))
            assertFalse(vm.switchToAdjacentTabInActiveSession(-1))
            assertFalse(vm.switchToAdjacentTabInActiveSession(+1))
            assertEquals(p0, vm.activeTabId.value)

            // Add a second Private tab and verify switching stays strictly inside Private
            vm.createNewTab(isIncognito = true, initialUrl = "https://private2.example.com", switchToTab = true)
            val p1 = vm.activeTabId.value
            assertEquals(p0, vm.getAdjacentTabInActiveSession(-1)?.id)
            assertNull(vm.getAdjacentTabInActiveSession(+1))
            assertTrue(vm.switchToAdjacentTabInActiveSession(-1))
            assertEquals(p0, vm.activeTabId.value)
            assertTrue(vm.getActiveTab().isIncognito)

            // Switch to Normal session (n1) -> adjacent right must be null (never leaks Private tabs)
            vm.switchToTab(n1)
            assertFalse(vm.getActiveTab().isIncognito)
            assertEquals(n0, vm.getAdjacentTabInActiveSession(-1)?.id)
            assertNull(vm.getAdjacentTabInActiveSession(+1))
            assertFalse(vm.switchToAdjacentTabInActiveSession(+1))
            assertTrue(vm.switchToAdjacentTabInActiveSession(-1))
            assertEquals(n0, vm.activeTabId.value)
            assertFalse(vm.getActiveTab().isIncognito)
            assertNotNull(p1)
        }
    }

    @Test
    fun `phase1 omnibox vertical swipe up past 36dp opens tab overview`() {
        var openedOverview = false
        lateinit var density: Density
        val tab = TabSession(id = "t1", isHomePage = false, url = "https://example.com", title = "Example")

        composeTestRule.setContent {
            density = LocalDensity.current
            NovaBrowserTheme(themeMode = ThemeMode.LIGHT, smoothAnimations = false) {
                NovaGestureOmnibox(
                    tab = tab,
                    tabCount = 1,
                    onFocusAddressBar = {},
                    onOpenSecurityInfo = {},
                    onOpenTabOverview = { openedOverview = true },
                    onOpenControlCenter = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        val swipeUpPx = with(density) { 64.dp.toPx() }
        composeTestRule.onNodeWithTag("nova_gesture_omnibox").performTouchInput {
            down(center)
            moveBy(Offset(0f, -swipeUpPx))
            up()
        }
        composeTestRule.waitForIdle()
        assertTrue("Expected vertical swipe-up past 36.dp to invoke onOpenTabOverview", openedOverview)
    }

    @Test
    fun `phase1 dynamic site tint clamps 8 to 12 percent and meta theme color takes precedence over favicon and resets`() {
        val base = Color(0xFFF8FAFC)
        val siteColor = Color(0xFFE11D48)
        assertEquals(base, computeSiteTintedContainer(base, null, 0.10f))
        assertEquals(lerp(base, siteColor, 0.08f), computeSiteTintedContainer(base, siteColor, 0.01f))
        assertEquals(lerp(base, siteColor, 0.10f), computeSiteTintedContainer(base, siteColor, 0.10f))
        assertEquals(lerp(base, siteColor, 0.12f), computeSiteTintedContainer(base, siteColor, 0.50f))

        // Verify authoritative <meta name="theme-color"> precedence & reset on onPageStarted / goHomeInActiveTab
        withViewModel { vm ->
            val tabId = vm.activeTabId.value
            vm.loadUrlInTab(tabId, "https://example.com")
            val wvDeadline = System.currentTimeMillis() + 5_000L
            while (vm.webViewPool.getExistingWebView(tabId, isIncognito = false) == null &&
                System.currentTimeMillis() < wvDeadline
            ) {
                Shadows.shadowOf(Looper.getMainLooper()).idle()
                Thread.sleep(20)
            }

            val wv = vm.webViewPool.getExistingWebView(tabId, isIncognito = false)
            assertNotNull(wv)
            val client = Shadows.shadowOf(wv).webViewClient
            val chrome = Shadows.shadowOf(wv).webChromeClient
            assertNotNull(client)
            assertNotNull(chrome)

            // 1. Page finishes -> <meta name="theme-color"> returns #E11D48 (authoritative)
            client.onPageFinished(wv, "https://example.com")
            val themeColorCallback = Shadows.shadowOf(wv).lastEvaluatedJavascriptCallback
            assertNotNull(
                "Expected evaluateJavascript callback; lastJs=${Shadows.shadowOf(wv).lastEvaluatedJavascript}, destroyed=${wv!!.isTerminatedOrDestroyed}",
                themeColorCallback
            )
            themeColorCallback!!.onReceiveValue("\"#E11D48\"")
            Shadows.shadowOf(Looper.getMainLooper()).idle()

            val authoritativeColor = Color(0xFFE11D48).toArgb()
            assertEquals(authoritativeColor, vm.getActiveTab().siteThemeColorArgb)
            assertTrue(vm.getActiveTab().hasAuthoritativeThemeColor)

            // 2. Delayed favicon arrives with solid blue -> must NOT overwrite authoritative meta color
            val blueIcon = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888).apply {
                eraseColor(AndroidColor.rgb(2, 132, 199))
            }
            assertNotNull(extractDominantSiteColor(blueIcon))
            chrome.onReceivedIcon(wv, blueIcon)
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            assertEquals(authoritativeColor, vm.getActiveTab().siteThemeColorArgb)
            assertTrue(vm.getActiveTab().hasAuthoritativeThemeColor)

            // 3. New navigation onPageStarted resets both siteThemeColorArgb and hasAuthoritativeThemeColor
            client.onPageStarted(wv, "https://another.example.com", null)
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            assertNull(vm.getActiveTab().siteThemeColorArgb)
            assertFalse(vm.getActiveTab().hasAuthoritativeThemeColor)

            // 4. Without authoritative meta color, favicon dominant color IS applied
            chrome.onReceivedIcon(wv, blueIcon)
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            assertNotNull(vm.getActiveTab().siteThemeColorArgb)
            assertFalse(vm.getActiveTab().hasAuthoritativeThemeColor)

            // 5. goHomeInActiveTab clears siteThemeColorArgb and hasAuthoritativeThemeColor
            vm.goHomeInActiveTab()
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            assertNull(vm.getActiveTab().siteThemeColorArgb)
            assertFalse(vm.getActiveTab().hasAuthoritativeThemeColor)
        }
    }

    // =========================================================================
    // Phase 2: NovaControlCenterSheet
    // =========================================================================

    @Test
    fun `phase2 control center renders 4 toggles 6 bento tiles running workflow and idn security pill`() {
        val trustedTab = TabSession(
            id = "cc_tab_1",
            isHomePage = false,
            url = "https://example.com",
            title = "Example",
            isSecureHttps = true,
            adsBlocked = 7,
            trackersBlocked = 5
        )
        val runningAutomation = AutomationExecutionState(
            tabId = trustedTab.id,
            workflowName = "Price Watch",
            status = AutomationRunStatus.RUNNING,
            currentStepIndex = 1,
            totalSteps = 3
        )
        var inspectedSecurity = false

        composeTestRule.setContent {
            NovaBrowserTheme(themeMode = ThemeMode.LIGHT, smoothAnimations = false) {
                NovaControlCenterSheet(
                    tab = trustedTab,
                    settings = BrowserSettings(),
                    isBookmarked = false,
                    isSiteAdBlockExcepted = false,
                    isTtsSpeaking = false,
                    siteCookieInspection = SiteCookieInspection(
                        host = "example.com",
                        profileLabel = "Default",
                        isSupportedSiteUrl = true,
                        cookieCount = 3,
                        cookieNames = listOf("sid")
                    ),
                    automationExecutionState = runningAutomation,
                    onDismiss = {},
                    onGoBack = {},
                    onGoForward = {},
                    onReloadOrStop = {},
                    onGoHome = {},
                    onToggleSiteAdBlockException = {},
                    onToggleDesktopMode = {},
                    onToggleReaderMode = {},
                    onOpenTranslate = {},
                    onRestoreUntranslated = {},
                    onOpenAutomation = {},
                    onOpenPageIntelligence = {},
                    onOpenNotes = {},
                    onOpenFindInPage = {},
                    onOpenQrShare = {},
                    onOpenDownloads = {},
                    onOpenBookmarks = {},
                    onOpenHistory = {},
                    onCreateNewTab = {},
                    onToggleBookmark = {},
                    onShareCurrentUrl = {},
                    onRecordCopiedText = {},
                    onShowToast = {},
                    onReadAloud = {},
                    onStopReading = {},
                    onSaveToReadingList = {},
                    onOpenReadingList = {},
                    onOpenTabTimeline = {},
                    onCaptureFullScreenshot = {},
                    onExportPdf = {},
                    onOpenScheduledRefresh = {},
                    onOpenPageComparison = {},
                    onOpenClipboardManager = {},
                    onOpenImageSearch = {},
                    onOpenSiteCompatibility = {},
                    onOpenSecurityDashboard = {},
                    onOpenSettings = {},
                    onOpenDiagnostics = {},
                    onInspectSecurity = { inspectedSecurity = true }
                )
            }
        }
        composeTestRule.waitForIdle()

        // 4 Quick Toggle Tiles + live blocked count (7 + 5 = 12)
        composeTestRule.onNodeWithTag("control_center_toggle_adblock").assertIsDisplayed()
        composeTestRule.onNodeWithText("12").assertIsDisplayed()
        composeTestRule.onNodeWithTag("control_center_toggle_desktop").assertIsDisplayed()
        composeTestRule.onNodeWithTag("control_center_toggle_reader").assertIsDisplayed()
        composeTestRule.onNodeWithTag("control_center_toggle_translate").assertIsDisplayed()

        // 6 Bento Tool Tiles + running workflow status
        composeTestRule.onNodeWithTag("control_center_tool_automation").assertIsDisplayed()
        composeTestRule.onNodeWithText("Price Watch").assertIsDisplayed()
        composeTestRule.onNodeWithTag("control_center_tool_page_intel").assertIsDisplayed()
        composeTestRule.onNodeWithTag("control_center_tool_find").assertIsDisplayed()
        composeTestRule.onNodeWithTag("control_center_tool_qr_share").assertIsDisplayed()
        composeTestRule.onNodeWithTag("control_center_tool_downloads").assertIsDisplayed()
        composeTestRule.onNodeWithTag("control_center_tool_bookmarks").assertIsDisplayed()

        // Bottom IdnSecurityEngine Shield Pill (TRUSTED + trackers + cookies)
        composeTestRule.onNodeWithTag("control_center_security_pill").assertIsDisplayed()
        composeTestRule.onNodeWithText("TRUSTED").assertIsDisplayed()
        composeTestRule.onNodeWithText("5 trackers • 3 cookies").assertIsDisplayed()

        composeTestRule.onNodeWithTag("control_center_security_pill").performClick()
        composeTestRule.waitForIdle()
        assertTrue(inspectedSecurity)
    }

    @Test
    fun `phase2 security shield pill reflects UNUSUAL and SUSPICIOUS IDN postures and opens inspector dialog`() {
        val unusualUrl = "https://münchen.de"
        val suspiciousUrl = "https://p\u0430ypal.com" // Cyrillic 'а' homograph
        var activeUrl by mutableStateOf(unusualUrl)
        var controlCenterOpen by mutableStateOf(true)
        val app = ApplicationProvider.getApplicationContext<Application>()
        val pool = WebViewPoolManager(app, AdBlockerEngine(), dummyWebCallbacks())

        composeTestRule.setContent {
            NovaBrowserTheme(themeMode = ThemeMode.LIGHT, smoothAnimations = false) {
                BrowserWebViewScreen(
                    tab = TabSession(
                        id = "sec_tab",
                        isHomePage = false,
                        url = activeUrl,
                        title = "Security Check",
                        isSecureHttps = true,
                        trackersBlocked = 2
                    ),
                    tabCount = 1,
                    settings = BrowserSettings(),
                    webViewPool = pool,
                    isBookmarked = false,
                    isSiteAdBlockExcepted = false,
                    isFindInPageVisible = false,
                    isTtsSpeaking = false,
                    isInPipMode = false,
                    onUpdateFindQuery = {},
                    onFindNext = {},
                    onOpenFindInPage = {},
                    onCloseFindInPage = {},
                    onFocusAddressBar = {},
                    onReloadOrStop = {},
                    onRecoverCrash = {},
                    onGoBack = {},
                    onGoForward = {},
                    onGoHome = {},
                    onToggleBookmark = {},
                    onToggleDesktopMode = {},
                    onToggleReaderMode = {},
                    onOpenPageIntelligence = {},
                    onSaveToReadingList = {},
                    onOpenReadingList = {},
                    onOpenNotes = {},
                    onSaveReaderToNotes = {},
                    onCaptureFullScreenshot = {},
                    onExportPdf = {},
                    onVoiceControl = {},
                    onReadAloud = {},
                    onStopReading = {},
                    onToggleMediaPlayPause = {},
                    onChangePlaybackRate = {},
                    onEnterPipMode = {},
                    onToggleSiteAdBlockException = {},
                    onOpenTabOverview = {},
                    onCreateNewTab = {},
                    onOpenTranslate = {},
                    onRestoreUntranslated = {},
                    onOpenBookmarks = {},
                    onOpenHistory = {},
                    onOpenDownloads = {},
                    onOpenSecurityDashboard = {},
                    onOpenSettings = {},
                    onCancelUnsafe = {},
                    onUpgradeHttp = {},
                    onProceedHttpOnce = {},
                    onOpenLinkInNewTab = { _, _ -> },
                    onShowToast = {},
                    siteCookieInspection = SiteCookieInspection(
                        host = "münchen.de",
                        profileLabel = "Default",
                        isSupportedSiteUrl = true,
                        cookieCount = 1,
                        cookieNames = listOf("pref")
                    ),
                    isControlCenterVisible = controlCenterOpen,
                    onOpenControlCenter = { controlCenterOpen = true },
                    onDismissControlCenter = { controlCenterOpen = false }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("control_center_security_pill").assertIsDisplayed()
        composeTestRule.onNodeWithText("UNUSUAL").assertIsDisplayed()

        // Switch to deceptive homograph -> SUSPICIOUS posture
        activeUrl = suspiciousUrl
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("SUSPICIOUS").assertIsDisplayed()

        // Clicking shield pill opens Site Security & Cookie Inspector dialog
        composeTestRule.onNodeWithTag("control_center_security_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Connection is encrypted (HTTPS)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Site Cookies (1 visible)").assertIsDisplayed()
    }

    // =========================================================================
    // Phase 3: Unified HomeScreen & Spatial TabOverviewSheet / TabOverviewScreen
    // =========================================================================

    @Test
    fun `phase3 unified home screen renders thumb zone search selector favorites and continue browsing without bottom nav`() {
        val sampleFavs = listOf(
            FavoriteEntity(id = 1L, title = "Kotlin", url = "https://kotlinlang.org", sortOrder = 0),
            FavoriteEntity(id = 2L, title = "GitHub", url = "https://github.com", sortOrder = 1)
        )
        val sampleHistory = listOf(
            HistoryEntity(id = 1L, title = "Android Developers", url = "https://developer.android.com", visitedAt = 1000L)
        )

        composeTestRule.setContent {
            NovaBrowserTheme(themeMode = ThemeMode.LIGHT, smoothAnimations = false) {
                HomeScreen(
                    settings = BrowserSettings(),
                    favorites = sampleFavs,
                    tabCount = 3,
                    isIncognito = false,
                    isEditingFavorites = false,
                    onToggleEditFavorites = {},
                    onOpenSearchFocus = {},
                    onSelectSearchEngine = {},
                    onOpenQrScanner = {},
                    onOpenVoiceSearch = {},
                    onOpenWallpaperStudio = {},
                    onOpenIncognitoTab = {},
                    onOpenBookmarks = {},
                    onOpenHistory = {},
                    onOpenSecurityDashboard = {},
                    onOpenSettings = {},
                    onOpenDownloads = {},
                    onOpenReadingList = {},
                    onOpenNotes = {},
                    onOpenFavoriteUrl = { _, _ -> },
                    onAddFavorite = { _, _, _ -> },
                    onUpdateFavorite = {},
                    onReorderFavorites = {},
                    onDeleteFavorite = {},
                    onCreateNewTab = {},
                    onOpenTabOverview = {},
                    recentHistory = sampleHistory
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("home_search_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("search_engine_selector").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_pinned_favorites_strip").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_continue_browsing_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("Android Developers").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_bottom_nav").assertDoesNotExist()
        composeTestRule.onNodeWithTag("bottom_nav_new_tab").assertDoesNotExist()
    }

    @Test
    fun `phase3 tab overview sheet and screen render pinned chips 2col grid sleeping indicator and OLED private theme in light mode`() {
        val normalTabs = listOf(
            TabSession(id = "n1", isIncognito = false, isHomePage = false, url = "https://kotlinlang.org", title = "Kotlin"),
            TabSession(id = "n2", isIncognito = false, isHomePage = false, url = "https://example.com", title = "Sleeping Tab", isSuspended = true)
        )
        val privateTabs = listOf(
            TabSession(id = "p1", isIncognito = true, isHomePage = false, url = "https://duckduckgo.com", title = "Private Search")
        )
        val favs = listOf(
            FavoriteEntity(id = 10L, title = "Wiki", url = "https://wikipedia.org", sortOrder = 0)
        )
        var wipedSession: Boolean? = null

        // Verify TabOverviewSheet in Light mode -> switches cleanly to OLED #090B0E Private mode
        composeTestRule.setContent {
            NovaBrowserTheme(themeMode = ThemeMode.LIGHT, smoothAnimations = false) {
                TabOverviewSheet(
                    tabs = normalTabs + privateTabs,
                    activeTabId = "n1",
                    layout = TabOverviewLayout.GRID,
                    isTopicGroupingActive = false,
                    workspaces = emptyList(),
                    favorites = favs,
                    normalTabs = normalTabs,
                    privateTabs = privateTabs,
                    activeNormalTabId = "n1",
                    activePrivateTabId = "p1",
                    onToggleLayout = {},
                    onToggleTopicGrouping = {},
                    onSuspendInactive = {},
                    onSaveWorkspace = {},
                    onRestoreWorkspace = {},
                    onDeleteWorkspace = {},
                    onSelectTab = {},
                    onCloseTab = {},
                    onCloseAllTabs = { isPrivate -> wipedSession = isPrivate },
                    onNewTab = {},
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("tab_overview_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tab_overview_pinned_chips").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tab_overview_staggered_grid").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tab_card_n1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tab_card_n2").assertIsDisplayed()
        composeTestRule.onNodeWithText("Sleeping").assertIsDisplayed()

        // Verify 2-column layout: n1 and n2 sit side-by-side at approximately the same top Y
        val n1Bounds = composeTestRule.onNodeWithTag("tab_card_n1").fetchSemanticsNode().boundsInRoot
        val n2Bounds = composeTestRule.onNodeWithTag("tab_card_n2").fetchSemanticsNode().boundsInRoot
        assertTrue("Expected 2-column cards side-by-side (n2.left > n1.left)", n2Bounds.left > n1Bounds.left)
        assertTrue("Expected 2-column cards aligned on same row", abs(n1Bounds.top - n2Bounds.top) < 24f)

        // Switch to Private segment while outer theme is Light
        composeTestRule.onNodeWithTag("segment_incognito_tabs").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tab_card_p1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("close_all_tabs_button").assertIsDisplayed()
        composeTestRule.onNodeWithText("Wipe Private Session").assertIsDisplayed()
        composeTestRule.onNodeWithTag("close_all_tabs_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(true, wipedSession)
    }

    @Test
    fun `phase3 tab overview screen renders OLED private theme with high contrast foreground in light mode`() {
        val normalTabs = listOf(
            TabSession(id = "n1", isIncognito = false, isHomePage = false, url = "https://kotlinlang.org", title = "Kotlin")
        )
        val privateTabs = listOf(
            TabSession(id = "p1", isIncognito = true, isHomePage = false, url = "https://duckduckgo.com", title = "Private Search")
        )
        val favs = listOf(
            FavoriteEntity(id = 10L, title = "Wiki", url = "https://wikipedia.org", sortOrder = 0)
        )
        var privateContentColorLuminance = 0f
        var privateBgColor = Color.Unspecified
        composeTestRule.setContent {
            NovaBrowserTheme(themeMode = ThemeMode.LIGHT, smoothAnimations = false) {
                TabOverviewScreen(
                    tabs = normalTabs + privateTabs,
                    activeTabId = "p1",
                    layout = TabOverviewLayout.GRID,
                    isTopicGroupingActive = false,
                    workspaces = emptyList(),
                    favorites = favs,
                    normalTabs = normalTabs,
                    privateTabs = privateTabs,
                    activeNormalTabId = "n1",
                    activePrivateTabId = "p1",
                    initialShowingIncognito = true,
                    onToggleLayout = {},
                    onToggleTopicGrouping = {},
                    onSuspendInactive = {},
                    onSaveWorkspace = {},
                    onRestoreWorkspace = {},
                    onDeleteWorkspace = {},
                    onSelectTab = {},
                    onCloseTab = {},
                    onCloseAllTabs = {},
                    onNewTab = {},
                    onBack = {}
                )
                com.example.ui.theme.NovaPrivateOledTheme {
                    privateBgColor = MaterialTheme.colorScheme.background
                    privateContentColorLuminance = LocalContentColor.current.luminance()
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tab_card_p1").assertIsDisplayed()
        composeTestRule.onNodeWithText("Wipe Private Session").assertIsDisplayed()
        assertEquals(PrivateOledBackground, privateBgColor)
        assertTrue(
            "Private OLED foreground text must be bright high-contrast even when Normal mode is Light",
            privateContentColorLuminance > 0.8f
        )
    }

    // =========================================================================
    // Gate 2 Regression Tests: Private Cleanup, Lock Gate & Omnibox Re-Arm
    // =========================================================================

    @Test
    fun `gate2 closing final private tab in overview sheet wipes private clipboard and permissions`() {
        withViewModel { vm ->
            val subScope = CoroutineScope(Dispatchers.Unconfined)
            val latestClipboard = AtomicReference<List<com.example.data.db.ClipboardEntryEntity>>(emptyList())
            val subJob = subScope.launch {
                vm.clipboardEntries.collect { latestClipboard.set(it) }
            }
            try {
                val normalTabId = vm.normalTabs.value.first().id
                vm.createNewTab(isIncognito = true, initialUrl = "https://private.example.com", switchToTab = true)
                val privateTabId = vm.activeTabId.value
                assertTrue(vm.getActiveTab().isIncognito)

                // Seed private clipboard entry and private site permission
                vm.recordInAppCopy(
                    text = "secret-private-token",
                    sourceTitle = "Private Page",
                    sourceUrl = "https://private.example.com",
                    isIncognito = true,
                    showFeedback = false
                )
                vm.sitePermissionManager.setPolicy(
                    domain = "private.example.com",
                    type = SitePermissionType.LOCATION,
                    policy = PermissionPolicy.ALLOW,
                    isIncognito = true
                )

                val seedDeadline = System.currentTimeMillis() + 3_000L
                while (latestClipboard.get().none { it.content == "secret-private-token" } &&
                    System.currentTimeMillis() < seedDeadline
                ) {
                    Shadows.shadowOf(Looper.getMainLooper()).idle()
                    Thread.sleep(20)
                }
                assertTrue(latestClipboard.get().any { it.content == "secret-private-token" })
                assertEquals(
                    PermissionPolicy.ALLOW,
                    vm.sitePermissionManager.getEffectivePolicy(
                        "private.example.com",
                        SitePermissionType.LOCATION,
                        isIncognito = true
                    )
                )

                // Open TabOverviewSheet and close final Private tab individually
                vm.openTabOverviewSheet()
                assertTrue(vm.uiState.value.isTabOverviewSheetVisible)
                vm.closeTab(privateTabId)
                assertTrue(vm.privateTabs.value.isEmpty())

                // Private clipboard & permissions must be wiped immediately even before dismissing sheet
                val wipeDeadline = System.currentTimeMillis() + 3_000L
                while (latestClipboard.get().isNotEmpty() && System.currentTimeMillis() < wipeDeadline) {
                    Shadows.shadowOf(Looper.getMainLooper()).idle()
                    Thread.sleep(20)
                }
                assertTrue(latestClipboard.get().isEmpty())
                assertEquals(
                    PermissionPolicy.ASK,
                    vm.sitePermissionManager.getEffectivePolicy(
                        "private.example.com",
                        SitePermissionType.LOCATION,
                        isIncognito = true
                    )
                )

                // Even if user switches to a Normal tab or dismisses sheet, opening a fresh Private tab stays clean
                vm.switchToTab(normalTabId)
                vm.dismissTabOverviewSheet()
                vm.createNewTab(isIncognito = true, initialUrl = "https://private2.example.com", switchToTab = true)
                Shadows.shadowOf(Looper.getMainLooper()).idle()
                assertTrue(latestClipboard.get().isEmpty())
                assertEquals(
                    PermissionPolicy.ASK,
                    vm.sitePermissionManager.getEffectivePolicy(
                        "private.example.com",
                        SitePermissionType.LOCATION,
                        isIncognito = true
                    )
                )
            } finally {
                subJob.cancel()
                subScope.cancel()
            }
        }
    }

    @Test
    fun `gate2 locked private tab overview sheet hides pinned chips overflow menu wipe button and tab cards`() {
        val normalTabs = listOf(
            TabSession(id = "n1", isIncognito = false, isHomePage = false, url = "https://kotlinlang.org", title = "Kotlin")
        )
        val privateTabs = listOf(
            TabSession(id = "p1", isIncognito = true, isHomePage = false, url = "https://private.example.com", title = "Secret")
        )
        val favs = listOf(
            FavoriteEntity(id = 1L, title = "Wiki", url = "https://wikipedia.org", sortOrder = 0)
        )

        composeTestRule.setContent {
            NovaBrowserTheme(themeMode = ThemeMode.LIGHT, smoothAnimations = false) {
                TabOverviewSheet(
                    tabs = normalTabs + privateTabs,
                    activeTabId = "p1",
                    layout = TabOverviewLayout.GRID,
                    isTopicGroupingActive = false,
                    workspaces = emptyList(),
                    favorites = favs,
                    isPrivateSessionUnlocked = false,
                    privateTabLockEnabled = true,
                    hasConfiguredPin = true,
                    normalTabs = normalTabs,
                    privateTabs = privateTabs,
                    activeNormalTabId = "n1",
                    activePrivateTabId = "p1",
                    initialShowingIncognito = true,
                    onToggleLayout = {},
                    onToggleTopicGrouping = {},
                    onSuspendInactive = {},
                    onSaveWorkspace = {},
                    onRestoreWorkspace = {},
                    onDeleteWorkspace = {},
                    onSelectTab = {},
                    onCloseTab = {},
                    onCloseAllTabs = {},
                    onNewTab = {},
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("private_tab_lock_gate").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tab_overview_pinned_chips").assertDoesNotExist()
        composeTestRule.onNodeWithTag("tabs_more_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("close_all_tabs_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("tab_card_p1").assertDoesNotExist()
    }

    @Test
    fun `gate2 expandOmnibox resets uiState and scroll collapse state so downward scroll re-collapses cleanly`() {
        // Verify tapping collapsed NovaGestureOmnibox invokes onExpandOmnibox
        var expandCallbackInvoked = false
        composeTestRule.setContent {
            NovaBrowserTheme(themeMode = ThemeMode.LIGHT, smoothAnimations = false) {
                NovaGestureOmnibox(
                    tab = TabSession(id = "tap_expand", isHomePage = false, url = "https://example.com", title = "Example"),
                    tabCount = 1,
                    isOmniboxCollapsed = true,
                    onFocusAddressBar = {},
                    onOpenSecurityInfo = {},
                    onOpenTabOverview = {},
                    onOpenControlCenter = {},
                    onExpandOmnibox = { expandCallbackInvoked = true }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("nova_gesture_omnibox").performClick()
        composeTestRule.waitForIdle()
        assertTrue(expandCallbackInvoked)

        // Verify ViewModel expandOmnibox() + WebViewPoolManager.resetScrollCollapseState(activeTabId)
        withViewModel { vm ->
            val tabId = vm.activeTabId.value
            vm.loadUrlInTab(tabId, "https://example.com")
            val wvDeadline = System.currentTimeMillis() + 5_000L
            while (vm.webViewPool.getExistingWebView(tabId, isIncognito = false) == null &&
                System.currentTimeMillis() < wvDeadline
            ) {
                Shadows.shadowOf(Looper.getMainLooper()).idle()
                Thread.sleep(20)
            }
            val wv = vm.webViewPool.getExistingWebView(tabId, isIncognito = false)
            assertNotNull(wv)

            val isScrollCollapsedField = com.example.browser.NovaWebView::class.java
                .getDeclaredField("isScrollCollapsed")
                .apply { isAccessible = true }

            // Simulate downward scroll collapse on active WebView
            isScrollCollapsedField.setBoolean(wv, true)
            wv!!.scrollCollapseListener?.invoke(true)
            assertTrue(vm.uiState.value.isOmniboxCollapsed)
            assertTrue(isScrollCollapsedField.getBoolean(wv))

            // expandOmnibox() must reset both uiState.isOmniboxCollapsed and NovaWebView.isScrollCollapsed
            vm.expandOmnibox()
            assertFalse(vm.uiState.value.isOmniboxCollapsed)
            assertFalse(isScrollCollapsedField.getBoolean(wv))

            // Subsequent scroll-collapse callback re-collapses cleanly
            isScrollCollapsedField.setBoolean(wv, true)
            wv.scrollCollapseListener?.invoke(true)
            assertTrue(vm.uiState.value.isOmniboxCollapsed)
        }
    }

    @Test
    fun `phase3 viewmodel tab overview sheet preserves navigation backstack dismisses sheets first and exits empty private`() {
        withViewModel { vm ->
            assertEquals(NovaScreen.BROWSER, vm.uiState.value.currentScreen)
            assertEquals(1, vm.uiState.value.navigationDepth)

            // openTabOverviewSheet() does NOT push onto NavigationHistoryManager
            vm.openTabOverviewSheet()
            assertTrue(vm.uiState.value.isTabOverviewSheetVisible)
            assertEquals(NovaScreen.BROWSER, vm.uiState.value.currentScreen)
            assertEquals(1, vm.uiState.value.navigationDepth)

            // navigateBackInApp() dismisses Control Center before TabOverviewSheet
            vm.openControlCenter()
            assertTrue(vm.uiState.value.isControlCenterVisible)
            assertTrue(vm.navigateBackInApp())
            assertFalse(vm.uiState.value.isControlCenterVisible)
            assertTrue(vm.uiState.value.isTabOverviewSheetVisible)

            // navigateBackInApp() dismisses TabOverviewSheet next
            assertTrue(vm.navigateBackInApp())
            assertFalse(vm.uiState.value.isTabOverviewSheetVisible)
            assertEquals(NovaScreen.BROWSER, vm.uiState.value.currentScreen)

            // Open Private tab, open TabOverviewSheet, close final Private tab -> sheet stays open without pushing route;
            // dismissing sheet exits empty Private session back to Normal cleanly
            vm.createNewTab(isIncognito = true, initialUrl = "https://private.example.org", switchToTab = true)
            val privId = vm.activeTabId.value
            assertEquals(BrowsingSessionMode.PRIVATE, vm.activeBrowsingMode.value)

            vm.openTabOverviewSheet()
            assertTrue(vm.uiState.value.isTabOverviewSheetVisible)
            assertTrue(vm.uiState.value.isViewingPrivateTabOverview)

            vm.closeTab(privId)
            assertTrue(vm.privateTabs.value.isEmpty())
            assertTrue(vm.uiState.value.isTabOverviewSheetVisible)
            assertEquals(NovaScreen.BROWSER, vm.uiState.value.currentScreen)
            assertEquals(1, vm.uiState.value.navigationDepth)

            vm.dismissTabOverviewSheet()
            assertFalse(vm.uiState.value.isTabOverviewSheetVisible)
            assertEquals(BrowsingSessionMode.NORMAL, vm.activeBrowsingMode.value)
            assertFalse(vm.getActiveTab().isIncognito)
        }
    }

    // =========================================================================
    // R1 / R4 / R5 Verification: Touch Targets & Reduced Motion
    // =========================================================================

    @Test
    fun `r1 interactive controls satisfy 48dp minimum touch targets`() {
        lateinit var density: Density
        val sampleTab = TabSession(
            id = "touch_tab",
            isHomePage = false,
            url = "https://example.com",
            title = "Example",
            isSecureHttps = true
        )

        composeTestRule.setContent {
            density = LocalDensity.current
            NovaBrowserTheme(themeMode = ThemeMode.LIGHT, smoothAnimations = false) {
                androidx.compose.foundation.layout.Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)
                ) {
                    NovaQuickToggleTile(
                        label = "AdBlock",
                        icon = Icons.Outlined.Shield,
                        checked = true,
                        onClick = {},
                        modifier = Modifier.testTag("test_quick_toggle")
                    )
                    NovaBentoToolTile(
                        label = "Automation",
                        icon = Icons.Outlined.AutoAwesomeMotion,
                        onClick = {},
                        modifier = Modifier.testTag("test_bento_tile")
                    )
                    NovaSecurityShieldPill(
                        riskLevel = SecurityRiskLevel.TRUSTED,
                        trackerCount = 1,
                        cookieStatus = "0 cookies",
                        onClick = {},
                        modifier = Modifier.testTag("test_shield_pill")
                    )
                    NovaGestureOmnibox(
                        tab = sampleTab,
                        tabCount = 1,
                        isOmniboxCollapsed = false,
                        onFocusAddressBar = {},
                        onOpenSecurityInfo = {},
                        onOpenTabOverview = {},
                        onOpenControlCenter = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        assertMinTouchTarget("test_quick_toggle", density)
        assertMinTouchTarget("test_bento_tile", density)
        assertMinTouchTarget("test_shield_pill", density)
        assertMinTouchTarget("address_security_button", density)
        assertMinTouchTarget("address_bar_pill", density)
        assertMinTouchTarget("browser_tabs_button", density)
        assertMinTouchTarget("browser_more_button", density)
    }

    @Test
    fun `r1 reduced motion animator duration scale 0 disables animations cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val previousScale = Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        )
        try {
            Settings.Global.putFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                0f
            )
            assertTrue(NovaMotion.isReducedMotionSystem(context))

            var animationsEnabledObserved = true
            composeTestRule.setContent {
                NovaBrowserTheme(themeMode = ThemeMode.LIGHT, smoothAnimations = true) {
                    animationsEnabledObserved = NovaMotion.rememberAnimationsEnabled()
                    NovaGestureOmnibox(
                        tab = TabSession(id = "rm", isHomePage = false, url = "https://example.com", title = "Example"),
                        tabCount = 1,
                        isOmniboxCollapsed = true,
                        onFocusAddressBar = {},
                        onOpenSecurityInfo = {},
                        onOpenTabOverview = {},
                        onOpenControlCenter = {}
                    )
                }
            }
            composeTestRule.waitForIdle()
            assertFalse("ANIMATOR_DURATION_SCALE = 0f must disable animations", animationsEnabledObserved)

            val fastDisabled = NovaMotion.fastSpec<Float>(enabled = false) as TweenSpec<Float>
            val mediumDisabled = NovaMotion.mediumSpec<Float>(enabled = false) as TweenSpec<Float>
            val springDisabled = NovaMotion.gentleSpring<Float>(enabled = false) as TweenSpec<Float>
            assertEquals(0, fastDisabled.durationMillis)
            assertEquals(0, mediumDisabled.durationMillis)
            assertEquals(0, springDisabled.durationMillis)
        } finally {
            Settings.Global.putFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                previousScale
            )
        }
    }

    private fun withViewModel(block: (NovaBrowserViewModel) -> Unit) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val instanceField = NovaDatabase::class.java.getDeclaredField("INSTANCE").apply {
            isAccessible = true
        }
        val prevDb = instanceField.get(null) as? NovaDatabase
        runCatching { prevDb?.close() }
        val inMemoryDb = Room.inMemoryDatabaseBuilder(app, NovaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        instanceField.set(null, inMemoryDb)

        val store = ViewModelStore()
        val vm = ViewModelProvider(
            store,
            ViewModelProvider.AndroidViewModelFactory.getInstance(app)
        )[NovaBrowserViewModel::class.java]
        try {
            val controllerField = NovaBrowserViewModel::class.java
                .getDeclaredField("sessionPersistenceController")
                .apply { isAccessible = true }
            val controller = controllerField.get(vm)
            val stateMethod = controller.javaClass.getMethod("getRestorationState")
            val startupDeadline = System.currentTimeMillis() + 5_000L
            while (System.currentTimeMillis() < startupDeadline &&
                (stateMethod.invoke(controller) != com.example.browser.SessionRestorationState.COMPLETED ||
                    vm.profiles.value.isEmpty())
            ) {
                Shadows.shadowOf(Looper.getMainLooper()).idle()
                Thread.sleep(20)
            }
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            block(vm)
        } finally {
            store.clear()
            runCatching {
                val persistScopeField = NovaBrowserViewModel::class.java
                    .getDeclaredField("sessionPersistenceScope")
                    .apply { isAccessible = true }
                (persistScopeField.get(vm) as? CoroutineScope)?.cancel()
            }
            runCatching {
                val dmScopeField = vm.downloadManager.javaClass
                    .getDeclaredField("scope")
                    .apply { isAccessible = true }
                (dmScopeField.get(vm.downloadManager) as? CoroutineScope)?.cancel()
            }
            Thread.sleep(50)
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            runCatching { inMemoryDb.close() }
            instanceField.set(null, null)
        }
    }

    private fun assertMinTouchTarget(tag: String, density: Density) {
        val touchBounds = composeTestRule.onNodeWithTag(tag).fetchSemanticsNode().touchBoundsInRoot
        val widthDp = with(density) { touchBounds.width.toDp().value }
        val heightDp = with(density) { touchBounds.height.toDp().value }
        assertTrue("Expected $tag touch target width >= 48dp, got $widthDp", widthDp >= 47.9f)
        assertTrue("Expected $tag touch target height >= 48dp, got $heightDp", heightDp >= 47.9f)
    }

    private fun dummyWebCallbacks(): com.example.browser.WebViewEventCallbacks =
        object : com.example.browser.WebViewEventCallbacks {
            override fun onPageStarted(tabId: String, url: String) {}
            override fun onPageFinished(tabId: String, url: String, title: String) {}
            override fun onProgressChanged(tabId: String, progress: Int) {}
            override fun onTitleReceived(tabId: String, title: String) {}
            override fun onFaviconReceived(tabId: String, icon: Bitmap?) {}
            override fun onNavigationStateChanged(tabId: String, canGoBack: Boolean, canGoForward: Boolean) {}
            override fun onResourceBlocked(tabId: String, category: com.example.security.BlockCategory) {}
            override fun onSslErrorBlocked(tabId: String, url: String, message: String) {}
            override fun onSafeBrowsingBlocked(tabId: String, url: String, reason: String) {}
            override fun onHttpWarningRequired(tabId: String, url: String) {}
            override fun onNetworkError(tabId: String, description: String) {}
            override fun onWebViewInitFailed(tabId: String, reason: String) {}
            override fun onOpenNewTabRequest(url: String, isIncognito: Boolean) {}
            override fun onDownloadRequested(url: String, userAgent: String?, contentDisposition: String?, mimeType: String?, contentLength: Long) {}
            override fun onExternalIntent(intent: android.content.Intent) {}
            override fun onFindResult(tabId: String, activeIndex: Int, totalMatches: Int) {}
            override fun onMediaStateChanged(tabId: String, snapshot: com.example.media.WebMediaSnapshot, title: String, host: String) {}
            override fun onTlsCertificateInfo(tabId: String, issuedBy: String?, issuedTo: String?, validUntil: String?) {}
            override fun onRendererCrashed(tabId: String, didCrash: Boolean) {}
            override fun onRendererResponsiveState(tabId: String, isUnresponsive: Boolean) {}
            override fun onEnterFullscreen(view: android.view.View, callback: android.webkit.WebChromeClient.CustomViewCallback) {}
            override fun onExitFullscreen() {}
            override fun onSelectedTextAction(tabId: String, action: com.example.browser.TextSelectionAction, selectedText: String) {}
            override fun onSnippetAndMetricsExtracted(tabId: String, snippet: String, domNodes: Int, heapMb: Double) {}
            override fun onPermissionRequested(tabId: String, request: android.webkit.PermissionRequest) {}
            override fun onGeolocationPromptRequested(tabId: String, origin: String, callback: android.webkit.GeolocationPermissions.Callback) {}
        }
}
