package com.example

import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.net.Uri
import android.os.Build
import android.os.Looper
import android.webkit.RenderProcessGoneDetail
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.browser.BrowserUrlUtils
import com.example.data.db.FavoriteEntity
import com.example.ui.NovaScreen
import com.example.ui.SettingsCategory
import kotlin.math.abs
import com.example.browser.PageIntelligenceExtractor
import com.example.browser.TopicClassifier
import com.example.browser.WebViewEventCallbacks
import com.example.browser.WebViewPoolManager
import com.example.data.db.BrowserDataRepository
import com.example.data.db.CustomBlockRuleEntity
import com.example.data.db.DownloadCategory
import com.example.data.db.DownloadEntity
import com.example.data.db.DownloadStatus
import com.example.data.db.NovaDatabase
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import com.example.data.settings.BrowserSettings
import com.example.data.settings.DisplayRefreshMode
import com.example.data.settings.SearchEngine
import com.example.data.settings.SettingsRepository
import com.example.data.settings.TabOverviewLayout
import com.example.data.settings.ThemeMode
import com.example.data.settings.ToolbarAction
import com.example.data.settings.WallpaperAlignment
import com.example.data.settings.WallpaperScaleMode
import com.example.diagnostics.CheckHealthStatus
import com.example.diagnostics.DiagnosticCategory
import com.example.diagnostics.DiagnosticCheckItem
import com.example.media.WebMediaSnapshot
import com.example.diagnostics.DiagnosticDomain
import com.example.diagnostics.DiagnosticEntry
import com.example.diagnostics.DiagnosticSeverity
import com.example.diagnostics.DiagnosticsRunner
import com.example.diagnostics.FullDiagnosticReport
import com.example.diagnostics.NovaDiagnostics
import com.example.diagnostics.SystemHealthSnapshot
import com.example.downloads.NovaDownloadManager
import com.example.performance.DisplayPerformanceManager
import com.example.performance.DisplayTelemetry
import com.example.security.AdBlockerEngine
import com.example.security.AppLockManager
import com.example.security.BlockCategory
import com.example.security.SafeBrowsingChecker
import com.example.security.SecurityCheckStatus
import com.example.ui.NovaBrowserViewModel
import com.example.ui.screens.DiagnosticsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TabOverviewScreen
import com.example.ui.screens.WallpaperStudioScreen
import com.example.ui.theme.AccentPalette
import com.example.ui.theme.GlassCard
import com.example.ui.theme.LocalNovaGlass
import com.example.ui.theme.NovaBrowserTheme
import com.example.ui.theme.NovaGlassBackground
import com.example.ui.theme.contrastOn
import com.example.ui.theme.resolveAdaptiveAccent
import com.example.ui.wallpaper.WallpaperCatalog
import com.example.ui.wallpaper.WallpaperCategory
import com.example.voice.VoiceAction
import com.example.voice.VoiceCommandProcessor
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NovaBrowserRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `url resolution handles domains urls and search queries`() {
        assertEquals(
            "https://example.com",
            BrowserUrlUtils.resolveInputToUrl("example.com", SearchEngine.GOOGLE)
        )
        assertEquals(
            "http://insecure.example.org",
            BrowserUrlUtils.resolveInputToUrl("http://insecure.example.org", SearchEngine.GOOGLE)
        )
        assertEquals(
            "https://duckduckgo.com/?q=kotlin+compose",
            BrowserUrlUtils.resolveInputToUrl("kotlin compose", SearchEngine.DUCKDUCKGO)
        )
        assertTrue(
            BrowserUrlUtils.buildGoogleTranslateUrl("https://en.wikipedia.org", "es")
                .contains("tl=es")
        )
    }

    @Test
    fun `ad blocker blocks ads trackers records domain reports and honors exceptions`() {
        val engine = AdBlockerEngine()

        val adDecision = engine.evaluateRequest(
            requestUrl = "https://pagead2.googlesyndication.com/pagead/js/adsbygoogle.js",
            pageUrl = "https://news.example.com",
            adBlockerEnabled = true,
            trackerProtectionEnabled = true
        )
        assertTrue(adDecision.shouldBlock)
        assertEquals(BlockCategory.AD, adDecision.category)

        val trackerDecision = engine.evaluateRequest(
            requestUrl = "https://www.google-analytics.com/analytics.js",
            pageUrl = "https://news.example.com",
            adBlockerEnabled = true,
            trackerProtectionEnabled = true
        )
        assertTrue(trackerDecision.shouldBlock)
        assertEquals(BlockCategory.TRACKER, trackerDecision.category)

        val report = engine.domainReports.value["news.example.com"]
        assertNotNull(report)
        assertEquals(1, report?.adsBlocked)
        assertEquals(1, report?.trackersBlocked)

        // Add per-site exception
        engine.updateRules(listOf(CustomBlockRuleEntity(domain = "news.example.com", isException = true)))
        val excepted = engine.evaluateRequest(
            requestUrl = "https://pagead2.googlesyndication.com/pagead/js/adsbygoogle.js",
            pageUrl = "https://news.example.com",
            adBlockerEnabled = true,
            trackerProtectionEnabled = true
        )
        assertFalse(excepted.shouldBlock)

        engine.clearDomainReports()
        assertTrue(engine.domainReports.value.isEmpty())
    }

    @Test
    fun `safe browsing flags known test threats punycode and suspicious downloads`() {
        runBlocking {
            val checker = SafeBrowsingChecker()
            val testPhish = checker.checkUrl("https://testsafebrowsing.appspot.com/s/phishing.html", true)
            assertEquals(SecurityCheckStatus.WARNING_MALICIOUS, testPhish.status)

            val punycode = checker.checkUrl("https://xn--pple-43d.com/login", true)
            assertEquals(SecurityCheckStatus.WARNING_MALICIOUS, punycode.status)

            val disabled = checker.checkUrl("https://example.com", false)
            assertEquals(SecurityCheckStatus.IDLE, disabled.status)

            val apkWarning = checker.assessDownloadSafety("app.apk", "http://example.com/app.apk", "application/vnd.android.package-archive")
            assertNotNull(apkWarning)
            assertTrue(apkWarning!!.contains(".apk"))
            assertTrue(apkWarning.contains("HTTP"))

            val cleanPdf = checker.assessDownloadSafety("manual.pdf", "https://example.com/manual.pdf", "application/pdf")
            assertNull(cleanPdf)
        }
    }

    @Test
    fun `room persists bookmarks history downloads reading list notes and workspaces`() {
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val db = Room.inMemoryDatabaseBuilder(context, NovaDatabase::class.java)
                .allowMainThreadQueries()
                .build()
            val repo = BrowserDataRepository(db)

            repo.addBookmark("Kotlin", "https://kotlinlang.org")
            val bookmarks = repo.bookmarks.first()
            assertEquals(1, bookmarks.size)
            assertEquals("https://kotlinlang.org", bookmarks.first().url)

            repo.recordHistory("MDN", "https://developer.mozilla.org")
            val history = repo.history.first()
            assertEquals(1, history.size)
            assertEquals("MDN", history.first().title)

            val dlId = repo.insertDownload(
                DownloadEntity(
                    fileName = "spec.pdf",
                    url = "https://example.com/spec.pdf",
                    mimeType = "application/pdf",
                    totalBytes = 2048L,
                    downloadedBytes = 1024L,
                    status = DownloadStatus.RUNNING.name,
                    category = DownloadCategory.DOCUMENTS.name
                )
            )
            assertEquals("spec.pdf", repo.getDownloadById(dlId)?.fileName)

            repo.addReadingListItem("Deep Dive", "https://example.com/deep", "An excerpt")
            val readingList = repo.readingList.first()
            assertEquals(1, readingList.size)
            assertFalse(readingList.first().isRead)
            repo.setReadingListRead(readingList.first().id, true)
            assertTrue(repo.readingList.first().first().isRead)

            repo.saveNote("Design Notes", "Glassmorphism details", "https://example.com/deep", "Deep Dive", isClip = true)
            val notes = repo.webNotes.first()
            assertEquals(1, notes.size)
            assertTrue(notes.first().isClip)

            repo.saveWorkspace("Research", """[{"url":"https://kotlinlang.org","title":"Kotlin"}]""", 1)
            val workspaces = repo.workspaces.first()
            assertEquals(1, workspaces.size)
            assertEquals("Research", workspaces.first().name)

            db.close()
        }
    }

    @Test
    fun `page intelligence extracts reader content outline tables keywords and unit conversions`() {
        val readerRaw = """"{\"title\":\"Weather Guide\",\"content\":\"Today reaches 25 °C across 10 km.\"}""""
        val (title, content) = PageIntelligenceExtractor.parseReaderJson(readerRaw)
        assertEquals("Weather Guide", title)
        assertTrue(content.contains("25 °C"))

        val intelRaw = """"{\"headings\":[{\"level\":1,\"text\":\"Overview\"},{\"level\":2,\"text\":\"Metrics\"}],\"tables\":[{\"caption\":\"Stats\",\"headers\":[\"Metric\",\"Value\"],\"rows\":[[\"Temp\",\"25 °C\"]]}],\"sampleText\":\"Weather telemetry 25 °C across 10 km with weather telemetry sensors and telemetry calibration.\",\"domNodes\":120,\"heapMb\":4.25}""""
        val intel = PageIntelligenceExtractor.parseIntelligenceJson(intelRaw)
        assertEquals(2, intel.outline.size)
        assertEquals("Overview", intel.outline.first().text)
        assertEquals(1, intel.tables.size)
        assertEquals("Stats", intel.tables.first().caption)
        assertTrue(intel.keywords.any { it.equals("Telemetry", ignoreCase = true) })
        assertTrue(intel.unitConversions.any { it.sourceExpression.contains("25") && it.convertedExpression.contains("77") })
        assertTrue(intel.unitConversions.any { it.sourceExpression.contains("10.0 km") && it.convertedExpression.contains("mi") })
        assertEquals(120, intel.metrics.domNodes)
    }

    @Test
    fun `voice command processor parses navigation tab and reading commands`() {
        assertEquals(VoiceAction.NewTab(isIncognito = false), VoiceCommandProcessor.parseVoiceCommand("new tab"))
        assertEquals(VoiceAction.NewTab(isIncognito = true), VoiceCommandProcessor.parseVoiceCommand("open incognito"))
        assertEquals(VoiceAction.CloseCurrentTab, VoiceCommandProcessor.parseVoiceCommand("close tab"))
        assertEquals(VoiceAction.GoBack, VoiceCommandProcessor.parseVoiceCommand("go back"))
        assertEquals(VoiceAction.GoForward, VoiceCommandProcessor.parseVoiceCommand("forward"))
        assertEquals(VoiceAction.Reload, VoiceCommandProcessor.parseVoiceCommand("refresh"))
        assertEquals(VoiceAction.GoHome, VoiceCommandProcessor.parseVoiceCommand("go home"))
        assertEquals(VoiceAction.OpenBookmarks, VoiceCommandProcessor.parseVoiceCommand("open bookmarks"))
        assertEquals(VoiceAction.ReadPageAloud, VoiceCommandProcessor.parseVoiceCommand("read this page"))
        assertEquals(VoiceAction.StopReading, VoiceCommandProcessor.parseVoiceCommand("stop reading"))
        assertEquals(VoiceAction.NavigateOrSearch("kotlinlang.org"), VoiceCommandProcessor.parseVoiceCommand("open kotlinlang.org"))
        assertEquals(VoiceAction.NavigateOrSearch("espresso recipes"), VoiceCommandProcessor.parseVoiceCommand("espresso recipes"))
    }

    @Test
    fun `download manager categorizes files and topic classifier groups urls`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, NovaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val manager = NovaDownloadManager(context, BrowserDataRepository(db), SafeBrowsingChecker())

        assertEquals(DownloadCategory.DOCUMENTS, manager.categorizeFile("paper.pdf", "application/pdf"))
        assertEquals(DownloadCategory.IMAGES, manager.categorizeFile("banner.png", "image/png"))
        assertEquals(DownloadCategory.MEDIA, manager.categorizeFile("clip.mp4", "video/mp4"))
        assertEquals(DownloadCategory.ARCHIVES, manager.categorizeFile("bundle.zip", "application/zip"))
        assertEquals(DownloadCategory.APPLICATIONS, manager.categorizeFile("build.apk", "application/vnd.android.package-archive"))
        assertEquals(DownloadCategory.OTHER, manager.categorizeFile("data.bin", "application/octet-stream"))

        assertEquals("Developer & Docs", TopicClassifier.inferTopic("Kotlin Docs", "https://kotlinlang.org/docs"))
        assertEquals("Media & Video", TopicClassifier.inferTopic("Watch", "https://www.youtube.com/watch?v=1"))
        assertEquals("Research & Study", TopicClassifier.inferTopic("Encyclopedia", "https://en.wikipedia.org/wiki/AI"))
        assertEquals("General Browsing", TopicClassifier.inferTopic("Example", "https://example.com"))

        db.close()
    }

    @Test
    fun `app lock pin hashing verifies correctly`() {
        val hash = AppLockManager.hashPin("2468")
        assertTrue(AppLockManager.verifyPin("2468", hash))
        assertFalse(AppLockManager.verifyPin("0000", hash))
    }

    @Test
    fun `viewmodel tab creation switching and incognito isolation`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = NovaBrowserViewModel(app)

        val initialId = vm.activeTabId.value
        vm.createNewTab(isIncognito = true)
        assertEquals(2, vm.tabs.value.size)
        val incognitoId = vm.activeTabId.value
        assertNotEquals(initialId, incognitoId)
        assertTrue(vm.getActiveTab().isIncognito)

        vm.switchToTab(initialId)
        assertFalse(vm.getActiveTab().isIncognito)

        vm.closeTab(incognitoId)
        assertEquals(1, vm.tabs.value.size)
        assertFalse(vm.tabs.value.first().isIncognito)
    }

    @Test
    fun `compose home screen renders in light glass theme`() {
        composeTestRule.setContent {
            NovaBrowserTheme(themeMode = ThemeMode.LIGHT) {
                HomeScreen(
                    settings = BrowserSettings(),
                    favorites = emptyList(),
                    tabCount = 2,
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
                    onOpenTabOverview = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("NOVA").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_search_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_wallpaper_studio_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_incognito_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("bottom_nav_reading_list").assertIsDisplayed()
        composeTestRule.onNodeWithTag("bottom_nav_all_tabs").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w840dp-h1000dp")
    fun `compose tab overview switches between normal and incognito on tablet width`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = NovaBrowserViewModel(app)

        composeTestRule.setContent {
            NovaBrowserTheme(themeMode = ThemeMode.DARK_AMOLED) {
                TabOverviewScreen(
                    tabs = vm.tabs.value,
                    activeTabId = vm.activeTabId.value,
                    layout = TabOverviewLayout.GRID,
                    isTopicGroupingActive = false,
                    workspaces = emptyList(),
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
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("segment_normal_tabs").assertIsDisplayed()
        composeTestRule.onNodeWithTag("segment_incognito_tabs").performClick()
        composeTestRule.waitForIdle()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h915dp")
    fun `compose settings screen renders categories and navigates into subpages in dark amoled theme`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = NovaBrowserViewModel(app)

        composeTestRule.setContent {
            NovaBrowserTheme(themeMode = ThemeMode.DARK_AMOLED) {
                SettingsScreen(
                    settings = BrowserSettings(themeMode = ThemeMode.DARK_AMOLED),
                    webCacheBytes = 1024L,
                    downloadStorageBytes = 2048L,
                    viewModel = vm,
                    onOpenDownloads = {},
                    onOpenSecurityDashboard = {},
                    onOpenReadingList = {},
                    onOpenNotes = {},
                    onCustomizeFavorites = {},
                    onBack = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_back_button").assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Settings")[0].assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_search_input").assertIsDisplayed()

        // Verify all Settings category entries exist on main Settings homepage
        SettingsCategory.entries.forEach { category ->
            composeTestRule.onNodeWithTag("settings_category_${category.name.lowercase()}")
                .performScrollTo()
                .assertIsDisplayed()
        }

        // Navigate into Appearance & Personalization subpage
        composeTestRule.onNodeWithTag("settings_category_appearance").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Theme").assertIsDisplayed()
        composeTestRule.onNodeWithText("Accent Color").assertIsDisplayed()

        // Return to Settings homepage via top-left Back button
        composeTestRule.onNodeWithTag("settings_back_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_search_input").assertIsDisplayed()

        // Navigate into About NOVA subpage and verify NOVA Diagnostics
        composeTestRule.onNodeWithTag("settings_category_about").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("NOVA Diagnostics").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h915dp")
    fun `compose settings search filters across categories shows attribution and handles empty state`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = NovaBrowserViewModel(app)

        composeTestRule.setContent {
            NovaBrowserTheme(themeMode = ThemeMode.LIGHT) {
                SettingsScreen(
                    settings = BrowserSettings(themeMode = ThemeMode.LIGHT),
                    webCacheBytes = 1024L,
                    downloadStorageBytes = 2048L,
                    viewModel = vm,
                    onOpenDownloads = {},
                    onOpenSecurityDashboard = {},
                    onOpenReadingList = {},
                    onOpenNotes = {},
                    onCustomizeFavorites = {},
                    onBack = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // Partial keyword search matching Privacy & Security
        composeTestRule.onNodeWithTag("settings_search_input").performTextInput("cook")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_search_result_third_party_cookies").assertIsDisplayed()
        composeTestRule.onNodeWithText("Privacy & Security • Prevent cross-site cookie tracking").assertIsDisplayed()

        // Tapping a result navigates directly into that category subpage
        composeTestRule.onNodeWithTag("settings_search_result_third_party_cookies").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Block Third-Party Cookies").assertIsDisplayed()

        // Back returns to Settings main page (with previous search preserved) -> verify non-matching empty state
        composeTestRule.onNodeWithTag("settings_back_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_search_input").performTextReplacement("xyznonexistent")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_search_empty").assertIsDisplayed()
        composeTestRule.onNodeWithText("No matching settings").assertIsDisplayed()
    }

    @Test
    fun `viewmodel settings category backstack and desktop mode preference work correctly`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = NovaBrowserViewModel(app)

        vm.navigateToScreen(NovaScreen.SETTINGS)
        assertEquals(NovaScreen.SETTINGS, vm.uiState.value.currentScreen)

        vm.selectSettingsCategory(SettingsCategory.GENERAL, "desktop_mode")
        assertEquals(SettingsCategory.GENERAL, vm.uiState.value.selectedSettingsCategory)

        // First back pops subpage back to main Settings category list
        assertTrue(vm.navigateBackInApp())
        assertEquals(NovaScreen.SETTINGS, vm.uiState.value.currentScreen)
        assertNull(vm.uiState.value.selectedSettingsCategory)

        // Second back exits Settings back to Browser
        assertTrue(vm.navigateBackInApp())
        assertEquals(NovaScreen.BROWSER, vm.uiState.value.currentScreen)

        // Desktop mode preference persists through repository (pump main looper so viewModelScope runs)
        vm.updateDesktopModeDefault(true)
        val deadline = System.currentTimeMillis() + 5_000L
        while (!vm.settings.value.desktopModeDefault && System.currentTimeMillis() < deadline) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(25)
        }
        assertTrue(vm.settings.value.desktopModeDefault)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h640dp")
    fun `compose home screen maintains bottom nav symmetry and favorites grid on compact phone`() {
        var openedProfiles = false
        var openedPrivacySettings = false
        var openedPrivateTab = false
        var dismissedFeatureDiscovery = false
        val sampleFavorites = listOf(
            FavoriteEntity(id = 1L, title = "Wikipedia Documentation Portal", url = "https://wikipedia.org", sortOrder = 0),
            FavoriteEntity(id = 2L, title = "GitHub", url = "https://github.com", sortOrder = 1),
            FavoriteEntity(id = 3L, title = "Google", url = "https://google.com", sortOrder = 2),
            FavoriteEntity(id = 4L, title = "YouTube", url = "https://youtube.com", sortOrder = 3),
            FavoriteEntity(id = 5L, title = "DuckDuckGo", url = "https://duckduckgo.com", sortOrder = 4)
        )
        composeTestRule.setContent {
            NovaBrowserTheme(themeMode = ThemeMode.LIGHT) {
                HomeScreen(
                    settings = BrowserSettings(),
                    favorites = sampleFavorites,
                    tabCount = 3,
                    isIncognito = false,
                    isEditingFavorites = false,
                    onToggleEditFavorites = {},
                    onOpenSearchFocus = {},
                    onSelectSearchEngine = {},
                    onOpenQrScanner = {},
                    onOpenVoiceSearch = {},
                    onOpenWallpaperStudio = {},
                    onOpenIncognitoTab = { openedPrivateTab = true },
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
                    onOpenProfiles = { openedProfiles = true },
                    onOpenPrivacySettings = { openedPrivacySettings = true },
                    onDismissFeatureDiscovery = { dismissedFeatureDiscovery = true }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_feature_discovery_card")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_discover_profiles").performClick()
        assertTrue(openedProfiles)
        composeTestRule.onNodeWithTag("home_discover_privacy").performClick()
        assertTrue(openedPrivacySettings)
        composeTestRule.onNodeWithTag("home_discover_private").performClick()
        assertTrue(openedPrivateTab)
        composeTestRule.onNodeWithTag("home_feature_discovery_dismiss").performClick()
        assertTrue(dismissedFeatureDiscovery)
        composeTestRule.onNodeWithTag("home_edit_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_more_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_shield_badge").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_settings_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_favorites_customize").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("add_favorite_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_bottom_nav").assertIsDisplayed()
        composeTestRule.onNodeWithTag("bottom_nav_reading_list").assertIsDisplayed()
        composeTestRule.onNodeWithTag("bottom_nav_new_tab").assertIsDisplayed()
        composeTestRule.onNodeWithTag("bottom_nav_all_tabs").assertIsDisplayed()

        composeTestRule.onNodeWithTag("home_more_button").performClick()
        composeTestRule.onNodeWithText("Library").assertIsDisplayed()
        composeTestRule.onNodeWithText("Page tools").assertIsDisplayed()
        composeTestRule.onNodeWithText("Support").assertIsDisplayed()
        composeTestRule.onNodeWithTag("bottom_nav_bookmarks").assertIsDisplayed()

        // Verify center New Tab button is horizontally centered inside the bottom navigation bar
        val navBounds = composeTestRule.onNodeWithTag("home_bottom_nav").fetchSemanticsNode().boundsInRoot
        val newTabBounds = composeTestRule.onNodeWithTag("bottom_nav_new_tab").fetchSemanticsNode().boundsInRoot
        val navCenterX = (navBounds.left + navBounds.right) / 2f
        val newTabCenterX = (newTabBounds.left + newTabBounds.right) / 2f
        assertTrue(
            "Expected bottom_nav_new_tab ($newTabCenterX) to be centered within home_bottom_nav ($navCenterX)",
            abs(navCenterX - newTabCenterX) <= 2f
        )
    }

    @Test
    fun `search engines encode queries safely and block unsafe omnibox schemes`() {
        assertEquals(
            "https://www.google.com/search?q=android+webview+crash",
            BrowserUrlUtils.resolveInputToUrl("android webview crash", SearchEngine.GOOGLE)
        )
        assertEquals(
            "https://www.bing.com/search?q=nova+browser",
            BrowserUrlUtils.resolveInputToUrl("nova browser", SearchEngine.BING)
        )
        assertEquals(
            "https://duckduckgo.com/?q=privacy+test",
            BrowserUrlUtils.resolveInputToUrl("privacy test", SearchEngine.DUCKDUCKGO)
        )
        assertEquals(
            "https://developer.android.com",
            BrowserUrlUtils.resolveInputToUrl("developer.android.com", SearchEngine.GOOGLE)
        )
        // Unsafe direct schemes from omnibox are never passed directly to WebView
        val jsResolved = BrowserUrlUtils.resolveInputToUrl("javascript:alert(1)", SearchEngine.GOOGLE)
        assertTrue(jsResolved.startsWith("https://www.google.com/search?q="))

        assertTrue(BrowserUrlUtils.isAllowedWebUrl("https://www.google.com"))
        assertTrue(BrowserUrlUtils.isAllowedWebUrl("http://localhost:8080"))
        assertFalse(BrowserUrlUtils.isAllowedWebUrl("javascript:alert(1)"))
        assertFalse(BrowserUrlUtils.isAllowedWebUrl("file:///etc/passwd"))
        assertFalse(BrowserUrlUtils.isAllowedWebUrl("content://com.example/secret"))
    }

    @Test
    fun `webview pool shouldInterceptRequest runs safely on background IO thread and handles renderer termination`() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        NovaDiagnostics.clearLogs(context)

        var rendererCrashEvents = 0
        val callbacks = object : WebViewEventCallbacks {
            override fun onPageStarted(tabId: String, url: String) {}
            override fun onPageFinished(tabId: String, url: String, title: String) {}
            override fun onProgressChanged(tabId: String, progress: Int) {}
            override fun onTitleReceived(tabId: String, title: String) {}
            override fun onFaviconReceived(tabId: String, icon: android.graphics.Bitmap?) {}
            override fun onNavigationStateChanged(tabId: String, canGoBack: Boolean, canGoForward: Boolean) {}
            override fun onResourceBlocked(tabId: String, category: BlockCategory) {}
            override fun onSslErrorBlocked(tabId: String, url: String, message: String) {}
            override fun onSafeBrowsingBlocked(tabId: String, url: String, reason: String) {}
            override fun onHttpWarningRequired(tabId: String, url: String) {}
            override fun onNetworkError(tabId: String, description: String) {}
            override fun onWebViewInitFailed(tabId: String, reason: String) {}
            override fun onOpenNewTabRequest(url: String, isIncognito: Boolean) {}
            override fun onDownloadRequested(url: String, userAgent: String?, contentDisposition: String?, mimeType: String?, contentLength: Long) {}
            override fun onExternalIntent(intent: Intent) {}
            override fun onFindResult(tabId: String, activeIndex: Int, totalMatches: Int) {}
            override fun onMediaStateChanged(tabId: String, snapshot: WebMediaSnapshot, title: String, host: String) {}
            override fun onTlsCertificateInfo(tabId: String, issuedBy: String?, issuedTo: String?, validUntil: String?) {}
            override fun onRendererCrashed(tabId: String, didCrash: Boolean) { rendererCrashEvents++ }
            override fun onRendererResponsiveState(tabId: String, isUnresponsive: Boolean) {}
            override fun onEnterFullscreen(view: android.view.View, callback: android.webkit.WebChromeClient.CustomViewCallback) {}
            override fun onExitFullscreen() {}
            override fun onSelectedTextAction(tabId: String, action: com.example.browser.TextSelectionAction, selectedText: String) {}
            override fun onSnippetAndMetricsExtracted(tabId: String, snippet: String, domNodes: Int, heapMb: Double) {}
            override fun onPermissionRequested(tabId: String, request: android.webkit.PermissionRequest) {}
            override fun onGeolocationPromptRequested(tabId: String, origin: String, callback: android.webkit.GeolocationPermissions.Callback) {}
        }

        val pool = WebViewPoolManager(context, AdBlockerEngine(), callbacks)
        val firstWebView = pool.getOrCreateWebView("tab_1", isIncognito = false, isDesktopMode = false)
        assertNotNull(firstWebView)
        assertTrue(pool.safeLoadUrl("tab_1", "https://www.google.com/search?q=nova", false, false))

        val client = Shadows.shadowOf(firstWebView).webViewClient
        assertNotNull(client)

        // Simulate Chromium invoking shouldInterceptRequest on Chrome_IOThread
        val threadError = AtomicReference<Throwable?>(null)
        val latch = CountDownLatch(1)
        val fakeRequest = object : WebResourceRequest {
            override fun getUrl(): Uri = Uri.parse("https://www.google-analytics.com/analytics.js")
            override fun isForMainFrame(): Boolean = false
            override fun isRedirect(): Boolean = false
            override fun hasGesture(): Boolean = false
            override fun getMethod(): String = "GET"
            override fun getRequestHeaders(): MutableMap<String, String> = mutableMapOf()
        }
        val bgResult = AtomicReference<android.webkit.WebResourceResponse?>(null)
        Thread({
            try {
                bgResult.set(client.shouldInterceptRequest(firstWebView, fakeRequest))
            } catch (t: Throwable) {
                threadError.set(t)
            } finally {
                latch.countDown()
            }
        }, "Chrome_IOThread").start()

        assertTrue(latch.await(5, TimeUnit.SECONDS))
        assertNull("shouldInterceptRequest must never throw on background thread", threadError.get())
        assertNotNull("Tracker request should still be blocked cleanly", bgResult.get())

        // Simulate renderer termination via onRenderProcessGone
        val detail = object : RenderProcessGoneDetail() {
            override fun didCrash(): Boolean = true
            override fun rendererPriorityAtExit(): Int = 1
        }
        val handled = client.onRenderProcessGone(firstWebView, detail)
        assertTrue(handled)
        assertEquals(1, rendererCrashEvents)
        assertTrue(firstWebView!!.isTerminatedOrDestroyed)
        assertNull(pool.getExistingWebView("tab_1"))

        // Recreating WebView after renderer termination must produce a brand new instance (never reuse dead WebView)
        val recreated = pool.getOrCreateWebView("tab_1", isIncognito = false, isDesktopMode = false)
        assertNotNull(recreated)
        assertNotSame(firstWebView, recreated)
        assertFalse(recreated!!.isTerminatedOrDestroyed)
    }

    @Test
    fun `viewmodel handles search, direct url, reload, tabs, network error, and crash recovery`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = NovaBrowserViewModel(app)

        // Search query navigation
        vm.loadInputInActiveTab("kotlin multiplatform")
        val tabAfterSearch = vm.getActiveTab()
        assertFalse(tabAfterSearch.isHomePage)
        assertTrue(tabAfterSearch.url.contains("q=kotlin+multiplatform"))

        // Direct HTTPS navigation + reload
        vm.loadUrlInTab(tabAfterSearch.id, "https://example.com")
        assertEquals("https://example.com", vm.getActiveTab().url)
        vm.reloadOrStopActiveTab()

        // Invalid URL blocked gracefully with error interstitial state
        val tabId = vm.getActiveTab().id
        vm.loadUrlInTab(tabId, "file:///etc/passwd")
        assertEquals("Unsupported or malformed web address.", vm.getActiveTab().networkError)

        // Open multiple tabs & close
        vm.createNewTab(isIncognito = false, initialUrl = "https://kotlinlang.org", switchToTab = true)
        assertEquals(2, vm.tabs.value.size)
        val secondId = vm.activeTabId.value
        vm.closeTab(secondId)
        assertEquals(1, vm.tabs.value.size)
    }

    @Test
    fun `diagnostics sanitizes urls and manifest enables hardware acceleration`() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        NovaDiagnostics.clearLogs(context)

        val hwAccelerated = (context.applicationInfo.flags and ApplicationInfo.FLAG_HARDWARE_ACCELERATED) != 0
        assertTrue("Manifest must enable application hardware acceleration", hwAccelerated)

        NovaDiagnostics.log(
            category = DiagnosticCategory.NETWORK_ERROR,
            severity = DiagnosticSeverity.ERROR,
            title = "Failed https://user:pass@example.com/search?q=secret_token",
            detail = "Redirected from https://alice:hunter2@bank.example/auth?token=abc123"
        )
        val logged = NovaDiagnostics.entries.value.first()
        assertFalse(logged.title.contains("pass"))
        assertFalse(logged.title.contains("secret_token"))
        assertFalse(logged.detail.contains("hunter2"))
        assertFalse(logged.detail.contains("abc123"))
        assertTrue(logged.detail.contains("[redacted]"))
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h915dp")
    fun `diagnostics runner audits all 7 domains and diagnostics screen renders`() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val db = Room.inMemoryDatabaseBuilder(context, NovaDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        val runnerReport = runBlocking {
            DiagnosticsRunner.runFullDiagnostics(
                context = context,
                settings = BrowserSettings(),
                tabs = emptyList(),
                activeWebViewCount = 0,
                webCacheBytes = 0L,
                downloadStorageBytes = 0L,
                adBlockerEngine = AdBlockerEngine(),
                database = db
            )
        }
        assertEquals(
            DiagnosticDomain.entries.toSet(),
            runnerReport.checks.map { it.domain }.toSet()
        )
        db.close()

        val uiReport = FullDiagnosticReport(
            overallStatus = CheckHealthStatus.HEALTHY,
            snapshot = SystemHealthSnapshot(
                webViewPackageName = "com.google.android.webview",
                webViewVersionName = "126.0",
                manifestHardwareAccelerated = true,
                availableMemoryMb = 2048
            ),
            checks = listOf(
                DiagnosticCheckItem(
                    id = "check_browser_db",
                    domain = DiagnosticDomain.BROWSER_FUNCTIONALITY,
                    title = "Tab State, Storage & Room Repositories",
                    status = CheckHealthStatus.HEALTHY,
                    summary = "Open tabs: 1 normal, 0 private",
                    details = "Room operational"
                )
            ),
            eventCount = 1
        )
        val entries = listOf(
            DiagnosticEntry(
                category = DiagnosticCategory.RENDERER_CRASH,
                severity = DiagnosticSeverity.ERROR,
                title = "Simulated Renderer Exit",
                detail = "Tab=1 didCrash=true"
            )
        )

        composeTestRule.setContent {
            NovaBrowserTheme {
                DiagnosticsScreen(
                    report = uiReport,
                    isRunningDiagnostics = false,
                    entries = entries,
                    onRunDiagnostics = {},
                    onClearLogs = {},
                    onShowToast = {},
                    onBack = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("NOVA Diagnostics").assertIsDisplayed()
        composeTestRule.onNodeWithTag("diagnostics_list")
            .performScrollToNode(hasTestTag("diagnostics_run_button"))
        composeTestRule.onNodeWithTag("diagnostics_run_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("diagnostics_list")
            .performScrollToNode(hasText("Tab State, Storage & Room Repositories"))
        composeTestRule.onNodeWithText("Tab State, Storage & Room Repositories").assertIsDisplayed()
        composeTestRule.onNodeWithTag("diagnostics_list")
            .performScrollToNode(hasText("Simulated Renderer Exit"))
        composeTestRule.onNodeWithText("Simulated Renderer Exit").assertIsDisplayed()
    }

    @Test
    fun `room repository deduplicates bookmarks reading list rules and workspaces`() {
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val db = Room.inMemoryDatabaseBuilder(context, NovaDatabase::class.java)
                .allowMainThreadQueries()
                .build()
            val repo = BrowserDataRepository(db)

            repo.addBookmark("Kotlin One", "https://kotlinlang.org")
            repo.addBookmark("Kotlin Two", "https://kotlinlang.org")
            assertEquals(1, repo.bookmarks.first().size)
            assertEquals("Kotlin Two", repo.bookmarks.first().first().title)

            repo.addReadingListItem("Article", "https://example.com/a", "First")
            repo.addReadingListItem("Article Updated", "https://example.com/a", "Second")
            assertEquals(1, repo.readingList.first().size)
            assertEquals("Article Updated", repo.readingList.first().first().title)

            repo.addBlockRule("ads.example.com", isException = false)
            repo.addBlockRule("ads.example.com", isException = false)
            assertEquals(1, repo.blockRules.first().size)

            repo.saveWorkspace("Work", """[{"url":"https://a.com"}]""", 1)
            repo.saveWorkspace("Work", """[{"url":"https://a.com"},{"url":"https://b.com"}]""", 2)
            assertEquals(1, repo.workspaces.first().size)
            assertEquals(2, repo.workspaces.first().first().tabCount)

            db.close()
        }
    }

    @Test
    fun `settings repository enforces toolbar quick action bounds of 1 to 3`() {
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val settingsRepo = SettingsRepository(context)
            val initial = settingsRepo.settingsFlow.first()
            assertTrue(initial.toolbarActions.size in 1..3)

            // Adding beyond 3 should stay capped at 3
            ToolbarAction.entries.forEach { action ->
                val current = settingsRepo.settingsFlow.first().toolbarActions
                if (action !in current) {
                    settingsRepo.toggleToolbarAction(action)
                }
            }
            val afterAddingAll = settingsRepo.settingsFlow.first().toolbarActions
            assertTrue(afterAddingAll.size <= 3)

            // Removing all actions should never drop below 1
            ToolbarAction.entries.forEach { action ->
                val current = settingsRepo.settingsFlow.first().toolbarActions
                if (action in current) {
                    settingsRepo.toggleToolbarAction(action)
                }
            }
            val afterRemovingAll = settingsRepo.settingsFlow.first().toolbarActions
            assertEquals(1, afterRemovingAll.size)
        }
    }

    @Test
    fun `webview pool file chooser unhandled invokes null and swipe lock state works`() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val pool = WebViewPoolManager(context, AdBlockerEngine(), object : WebViewEventCallbacks {
            override fun onPageStarted(tabId: String, url: String) {}
            override fun onPageFinished(tabId: String, url: String, title: String) {}
            override fun onProgressChanged(tabId: String, progress: Int) {}
            override fun onTitleReceived(tabId: String, title: String) {}
            override fun onFaviconReceived(tabId: String, icon: android.graphics.Bitmap?) {}
            override fun onNavigationStateChanged(tabId: String, canGoBack: Boolean, canGoForward: Boolean) {}
            override fun onResourceBlocked(tabId: String, category: BlockCategory) {}
            override fun onSslErrorBlocked(tabId: String, url: String, message: String) {}
            override fun onSafeBrowsingBlocked(tabId: String, url: String, reason: String) {}
            override fun onHttpWarningRequired(tabId: String, url: String) {}
            override fun onNetworkError(tabId: String, description: String) {}
            override fun onWebViewInitFailed(tabId: String, reason: String) {}
            override fun onOpenNewTabRequest(url: String, isIncognito: Boolean) {}
            override fun onDownloadRequested(url: String, userAgent: String?, contentDisposition: String?, mimeType: String?, contentLength: Long) {}
            override fun onExternalIntent(intent: Intent) {}
            override fun onFindResult(tabId: String, activeIndex: Int, totalMatches: Int) {}
            override fun onMediaStateChanged(tabId: String, snapshot: WebMediaSnapshot, title: String, host: String) {}
            override fun onTlsCertificateInfo(tabId: String, issuedBy: String?, issuedTo: String?, validUntil: String?) {}
            override fun onRendererCrashed(tabId: String, didCrash: Boolean) {}
            override fun onRendererResponsiveState(tabId: String, isUnresponsive: Boolean) {}
            override fun onEnterFullscreen(view: android.view.View, callback: WebChromeClient.CustomViewCallback) {}
            override fun onExitFullscreen() {}
            override fun onSelectedTextAction(tabId: String, action: com.example.browser.TextSelectionAction, selectedText: String) {}
            override fun onSnippetAndMetricsExtracted(tabId: String, snippet: String, domNodes: Int, heapMb: Double) {}
            override fun onPermissionRequested(tabId: String, request: android.webkit.PermissionRequest) {}
            override fun onGeolocationPromptRequested(tabId: String, origin: String, callback: android.webkit.GeolocationPermissions.Callback) {}
        })

        val wv = pool.getOrCreateWebView("chooser_tab", isIncognito = false, isDesktopMode = false)
        assertNotNull(wv)
        val chrome = Shadows.shadowOf(wv).webChromeClient
        assertNotNull(chrome)

        var receivedNull = false
        val cb = ValueCallback<Array<Uri>> { uris ->
            if (uris == null) receivedNull = true
        }
        val handled = chrome.onShowFileChooser(wv, cb, null)
        assertFalse(handled)
        assertTrue("Unhandled onShowFileChooser must notify callback with null", receivedNull)

        // Verify ViewModel closeTab + undoCloseTab restores tab and active state
        val vm = NovaBrowserViewModel(context)
        vm.createNewTab(isIncognito = false, initialUrl = "https://example.org", switchToTab = true)
        val secondId = vm.activeTabId.value
        vm.closeTab(secondId)
        assertNotNull(vm.uiState.value.recentlyClosedTab)
        vm.undoCloseTab()
        assertEquals(secondId, vm.activeTabId.value)
        assertNull(vm.uiState.value.recentlyClosedTab)
    }

    @Test
    fun `wallpaper catalog covers all 18 categories and studio previews before applying`() {
        val categories = WallpaperCategory.entries.filter { it != WallpaperCategory.ALL }
        assertEquals(18, categories.size)
        assertTrue(WallpaperCatalog.presets.size >= 57)
        assertEquals(WallpaperCatalog.presets.size, WallpaperCatalog.presets.map { it.id }.distinct().size)
        categories.forEach { cat ->
            val count = WallpaperCatalog.presets.count { cat in it.categories }
            assertTrue("Category ${cat.label} should contain wallpapers", count >= 2)
        }

        val appliedDraft = AtomicReference<BrowserSettings?>(null)
        composeTestRule.setContent {
            NovaBrowserTheme {
                WallpaperStudioScreen(
                    settings = BrowserSettings(),
                    onSelectPreset = {},
                    onCustomWallpaperImported = {},
                    onUpdateAdjustments = { _, _, _, _, _, _, _ -> },
                    onApplyDraft = { appliedDraft.set(it) },
                    onApplyTransparencyPreset = {},
                    onUpdateTransparency = { _, _ -> },
                    onResetWallpaperDefaults = {},
                    onShowToast = {},
                    onBack = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("wallpaper_preset_alpine_dusk")
            .performScrollTo()
            .performClick()
        composeTestRule.onNodeWithTag("wallpaper_pending_banner")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("wallpaper_apply_button")
            .performClick()
        assertEquals("ALPINE_DUSK", appliedDraft.get()?.wallpaperPresetId)
    }

    @Test
    fun `display refresh telemetry filters available modes by hardware and persists settings`() {
        val panel60 = DisplayTelemetry(
            currentRefreshRateHz = 60f,
            maxSupportedRefreshRateHz = 60f,
            supportedRefreshRatesHz = listOf(60)
        )
        assertEquals(
            listOf(DisplayRefreshMode.SYSTEM_DEFAULT, DisplayRefreshMode.STANDARD_60),
            panel60.availableRefreshModes
        )

        val panel120 = DisplayTelemetry(
            currentRefreshRateHz = 60f,
            maxSupportedRefreshRateHz = 120f,
            supportedRefreshRatesHz = listOf(60, 90, 120)
        )
        assertTrue(DisplayRefreshMode.HIGH_90 in panel120.availableRefreshModes)
        assertTrue(DisplayRefreshMode.ULTRA_120 in panel120.availableRefreshModes)
        assertTrue(DisplayRefreshMode.MAXIMUM in panel120.availableRefreshModes)

        runBlocking {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val repo = SettingsRepository(context)
            repo.updateDisplayRefreshMode(DisplayRefreshMode.ULTRA_120)
            assertEquals(DisplayRefreshMode.ULTRA_120, repo.settingsFlow.first().displayRefreshMode)
            repo.updateDisplayRefreshMode(DisplayRefreshMode.SYSTEM_DEFAULT)
        }
    }

    @Test
    fun `display performance manager applies window attributes and bounds for refresh modes`() {
        val activityController = Robolectric.buildActivity(android.app.Activity::class.java).create()
        val activity = activityController.get()

        DisplayPerformanceManager.applyRefreshMode(activity, DisplayRefreshMode.STANDARD_60)
        val params60 = activity.window.attributes
        assertEquals(60f, params60.preferredRefreshRate)
        val telemetry60 = DisplayPerformanceManager.telemetry.value
        assertEquals(DisplayRefreshMode.STANDARD_60, telemetry60.selectedMode)
        assertEquals(60, telemetry60.appliedTargetHz)

        DisplayPerformanceManager.applyRefreshMode(activity, DisplayRefreshMode.SYSTEM_DEFAULT)
        val paramsDefault = activity.window.attributes
        assertEquals(0f, paramsDefault.preferredRefreshRate)
        val telemetryDefault = DisplayPerformanceManager.telemetry.value
        assertEquals(DisplayRefreshMode.SYSTEM_DEFAULT, telemetryDefault.selectedMode)
        assertEquals(0, telemetryDefault.appliedTargetHz)

        activityController.destroy()
    }

    @Test
    fun `download manager supports custom tree preference checks and record storage metrics`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, NovaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val manager = NovaDownloadManager(context, BrowserDataRepository(db))

        assertTrue(manager.getStagingDirectory().exists())
        assertTrue(manager.hasCustomFolderAccess())

        manager.updateStoragePreference("content://com.android.externalstorage.documents/tree/primary%3ADownloads", "MyFolder")
        assertEquals("Custom Folder: MyFolder", manager.currentLocationSummary())
        assertFalse(manager.hasCustomFolderAccess())

        manager.updateStoragePreference("", "Downloads (Public)")
        assertTrue(manager.hasCustomFolderAccess())

        val tempFile = java.io.File(manager.getDownloadsDirectory(), "test_payload.bin").apply {
            writeBytes(ByteArray(2048))
        }
        val usage = manager.calculateStorageUsageBytes(
            listOf(
                DownloadEntity(
                    id = 1L,
                    url = "https://example.com/a.bin",
                    fileName = "test_payload.bin",
                    filePath = tempFile.absolutePath,
                    mimeType = "application/octet-stream",
                    totalBytes = 2048L,
                    downloadedBytes = 2048L,
                    status = DownloadStatus.COMPLETED.name,
                    createdAt = System.currentTimeMillis()
                )
            )
        )
        assertEquals(2048L, usage)
        tempFile.delete()
        db.close()
    }

    @Test
    fun `private tab lock relocks every time leaving private context while keeping private tabs alive`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        runBlocking {
            val repo = SettingsRepository(app)
            repo.updateAppLock(false, AppLockManager.hashPin("2580"))
            repo.updatePrivateLockOnBackground(false)
        }

        val vm = NovaBrowserViewModel(app)
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        vm.requestTogglePrivateTabLock(true)
        val deadline = System.currentTimeMillis() + 2000L
        while (!vm.settings.value.privateTabLockEnabled && System.currentTimeMillis() < deadline) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(20)
        }
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertTrue(vm.settings.value.privateTabLockEnabled)
        assertFalse(vm.uiState.value.isPrivateSessionUnlocked)

        vm.createNewTab(isIncognito = true, initialUrl = "https://example.org/private", switchToTab = true)
        val privateTabId = vm.activeTabId.value

        assertFalse(vm.verifyPrivatePin("0000"))
        assertFalse(vm.uiState.value.isPrivateSessionUnlocked)
        assertTrue(vm.verifyPrivatePin("2580"))
        assertTrue(vm.uiState.value.isPrivateSessionUnlocked)

        // Switching/creating a normal tab immediately relocks private session while keeping private tab open
        vm.createNewTab(isIncognito = false, initialUrl = "https://example.com", switchToTab = true)
        assertFalse(vm.uiState.value.isPrivateSessionUnlocked)
        assertTrue(vm.tabs.value.any { it.id == privateTabId && it.isIncognito })

        // Re-unlock on private tab, then leave to another screen -> relocks immediately
        vm.switchToTab(privateTabId)
        assertTrue(vm.verifyPrivatePin("2580"))
        vm.navigateToScreen(NovaScreen.SETTINGS)
        assertFalse(vm.uiState.value.isPrivateSessionUnlocked)

        // Toggling Private -> Normal segment in Tab Overview relocks immediately
        vm.navigateToScreen(NovaScreen.TAB_OVERVIEW)
        vm.setViewingPrivateTabOverview(true)
        assertTrue(vm.verifyPrivatePin("2580"))
        vm.setViewingPrivateTabOverview(false)
        assertFalse(vm.uiState.value.isPrivateSessionUnlocked)

        // App backgrounding relocks immediately even if background toggle is off, unless mid-auth
        assertTrue(vm.verifyPrivatePin("2580"))
        vm.beginPrivateTabAuth()
        vm.onAppBackgrounded()
        assertTrue(vm.uiState.value.isPrivateSessionUnlocked)
        vm.finishPrivateTabAuth(true)
        vm.onAppBackgrounded()
        assertFalse(vm.uiState.value.isPrivateSessionUnlocked)
    }

    @Test
    fun `accent palette has 21 presets and dark theme provides high contrast text tokens`() {
        assertEquals(21, AccentPalette.entries.size)
        assertEquals(21, AccentPalette.entries.map { it.label }.distinct().size)
        assertEquals(Color(0xFF0F172A), contrastOn(Color(0xFFFACC15)))
        assertEquals(Color.White, contrastOn(Color(0xFF1D4ED8)))

        var darkSecondaryLuminance = 0f
        var dialogBgAlpha = 0f
        composeTestRule.setContent {
            NovaBrowserTheme(themeMode = ThemeMode.DARK_AMOLED) {
                darkSecondaryLuminance = MaterialTheme.colorScheme.onSurfaceVariant.luminance()
                dialogBgAlpha = LocalNovaGlass.current.solidDialogBg.alpha
            }
        }
        assertTrue("Dark theme secondary text must be bright and legible", darkSecondaryLuminance > 0.55f)
        assertEquals(1.0f, dialogBgAlpha, 0.001f)
    }

    private fun contrastRatio(fg: Color, bg: Color): Float {
        val l1 = fg.luminance()
        val l2 = bg.luminance()
        val lighter = maxOf(l1, l2)
        val darker = minOf(l1, l2)
        return (lighter + 0.05f) / (darker + 0.05f)
    }

    @Test
    fun `dark mode contrast audit passes WCAG AA across all 21 palettes custom accents incognito and glass surfaces`() {
        AccentPalette.entries.forEach { palette ->
            var onBg = Color.Unspecified
            var bg = Color.Unspecified
            var onSurf = Color.Unspecified
            var onSurfVar = Color.Unspecified
            var surf = Color.Unspecified
            var primary = Color.Unspecified
            var onPrimary = Color.Unspecified
            var primaryContainer = Color.Unspecified
            var onPrimaryContainer = Color.Unspecified
            var secContainer = Color.Unspecified
            var onSecContainer = Color.Unspecified
            var outline = Color.Unspecified
            var err = Color.Unspecified
            var glassContentColor = Color.Unspecified
            var bgContentColor = Color.Unspecified
            var dialogBg = Color.Unspecified
            var successColor = Color.Unspecified
            var warningColor = Color.Unspecified
            var errorColor = Color.Unspecified

            composeTestRule.setContent {
                NovaBrowserTheme(
                    themeMode = ThemeMode.DARK_AMOLED,
                    accentPalette = palette
                ) {
                    onBg = MaterialTheme.colorScheme.onBackground
                    bg = MaterialTheme.colorScheme.background
                    onSurf = MaterialTheme.colorScheme.onSurface
                    onSurfVar = MaterialTheme.colorScheme.onSurfaceVariant
                    surf = MaterialTheme.colorScheme.surface
                    primary = MaterialTheme.colorScheme.primary
                    onPrimary = MaterialTheme.colorScheme.onPrimary
                    primaryContainer = MaterialTheme.colorScheme.primaryContainer
                    onPrimaryContainer = MaterialTheme.colorScheme.onPrimaryContainer
                    secContainer = MaterialTheme.colorScheme.secondaryContainer
                    onSecContainer = MaterialTheme.colorScheme.onSecondaryContainer
                    outline = MaterialTheme.colorScheme.outline
                    err = MaterialTheme.colorScheme.error
                    val tokens = LocalNovaGlass.current
                    dialogBg = tokens.solidDialogBg
                    successColor = tokens.successColor
                    warningColor = tokens.warningColor
                    errorColor = tokens.errorColor
                    NovaGlassBackground {
                        bgContentColor = LocalContentColor.current
                        GlassCard {
                            glassContentColor = LocalContentColor.current
                        }
                    }
                }
            }

            assertTrue("${palette.name}: onBackground contrast", contrastRatio(onBg, bg) >= 12f)
            assertTrue("${palette.name}: onSurface contrast", contrastRatio(onSurf, surf) >= 12f)
            assertTrue("${palette.name}: onSurfaceVariant contrast", contrastRatio(onSurfVar, surf) >= 7f)
            assertTrue("${palette.name}: LocalContentColor on NovaGlassBackground must not be black", bgContentColor.luminance() > 0.8f)
            assertTrue("${palette.name}: LocalContentColor on GlassCard must not be black", glassContentColor.luminance() > 0.8f)
            assertTrue("${palette.name}: onPrimary contrast >= 4.5", contrastRatio(onPrimary, primary) >= 4.5f)
            assertTrue("${palette.name}: onPrimaryContainer contrast >= 4.5", contrastRatio(onPrimaryContainer, primaryContainer) >= 4.5f)
            assertTrue("${palette.name}: onSecondaryContainer contrast >= 4.5", contrastRatio(onSecContainer, secContainer) >= 4.5f)
            assertTrue("${palette.name}: accent on accentSoft >= 4.5", contrastRatio(primary, primaryContainer) >= 4.5f)
            assertTrue("${palette.name}: outline boundary >= 3.0", contrastRatio(outline, surf) >= 3.0f)
            assertTrue("${palette.name}: error contrast >= 4.5", contrastRatio(err, surf) >= 4.5f)
            assertTrue("${palette.name}: semantic success >= 4.5", contrastRatio(successColor, dialogBg) >= 4.5f)
            assertTrue("${palette.name}: semantic warning >= 4.5", contrastRatio(warningColor, dialogBg) >= 4.5f)
            assertTrue("${palette.name}: semantic error >= 4.5", contrastRatio(errorColor, dialogBg) >= 4.5f)
            assertEquals(1.0f, surf.alpha, 0.001f)
            assertEquals(1.0f, dialogBg.alpha, 0.001f)
        }

        // Custom dark color (#000000) resolves to accessible dark-mode accent (>= 4.5:1 against dark surface)
        val lifted = resolveAdaptiveAccent(Color(0xFF000000), isDark = true)
        assertTrue("Dark custom accent must lift to readable luminance", contrastRatio(lifted, Color(0xFF111827)) >= 4.5f)
        assertEquals(Color(0xFF0F172A), contrastOn(lifted))

        // Incognito mode preserves high contrast & opaque surfaces
        var incogOnPrimary = Color.Unspecified
        var incogPrimary = Color.Unspecified
        var incogCardText = Color.Unspecified
        var incogDialogAlpha = 0f
        composeTestRule.setContent {
            NovaBrowserTheme(
                themeMode = ThemeMode.LIGHT,
                isIncognito = true
            ) {
                incogPrimary = MaterialTheme.colorScheme.primary
                incogOnPrimary = MaterialTheme.colorScheme.onPrimary
                incogDialogAlpha = LocalNovaGlass.current.solidDialogBg.alpha
                GlassCard {
                    incogCardText = LocalContentColor.current
                }
            }
        }
        assertTrue("Incognito onPrimary contrast >= 4.5", contrastRatio(incogOnPrimary, incogPrimary) >= 4.5f)
        assertTrue("Incognito GlassCard LocalContentColor must be bright", incogCardText.luminance() > 0.8f)
        assertEquals(1.0f, incogDialogAlpha, 0.001f)
    }
}
