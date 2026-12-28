package com.example.ui

import android.app.Activity
import android.app.Application
import android.content.ComponentCallbacks2
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.view.View
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.automation.AutomationExecutionState
import com.example.automation.AutomationSafetyPolicy
import com.example.automation.AutomationStep
import com.example.automation.AutomationStepCodec
import com.example.automation.AutomationWebDriver
import com.example.automation.WebAutomationEngine
import com.example.browser.BrowserUrlUtils
import com.example.browser.BrowsingSessionMode
import com.example.browser.ClipboardFilterDecision
import com.example.browser.ClipboardPrivacyFilter
import com.example.browser.FullPageCaptureEngine
import com.example.browser.FullPageCaptureProgress
import com.example.browser.LinkPreviewFetcher
import com.example.browser.NormalSessionBackend
import com.example.browser.NormalSessionCodec
import com.example.browser.NormalSessionPersistenceController
import com.example.browser.NormalSessionReconciler
import com.example.browser.NormalTabSessionStore
import com.example.browser.OmniboxSuggestion
import com.example.browser.PageIntelligenceExtractor
import com.example.browser.PendingHighlightSelection
import com.example.browser.PersistedTabRecord
import com.example.browser.PrivateClipboardStore
import com.example.browser.QrCodeGenerator
import com.example.browser.QuickTranslationEngine
import com.example.browser.QuickTranslationState
import com.example.browser.RefreshEnvironmentSnapshot
import com.example.browser.ResolvedSiteCompatibility
import com.example.browser.RestoredNormalSession
import com.example.browser.ScheduledRefreshController
import com.example.browser.ScheduledRefreshTabState
import com.example.browser.SearchSuggestionsClient
import com.example.browser.SessionDecodeReport
import com.example.browser.SessionRestorationState
import com.example.browser.SmartDesktopResolver
import com.example.browser.SmartLinkPreviewState
import com.example.browser.TabSession
import com.example.browser.TabSessionCoordinator
import com.example.browser.TabSessionsSnapshot
import com.example.browser.TabTimelineHelper
import com.example.browser.TextSelectionAction
import com.example.browser.TopicClassifier
import com.example.browser.WebCompatibilityProfile
import com.example.browser.WebCompatibilityResolver
import com.example.browser.WebHighlightEngine
import com.example.browser.WebViewEventCallbacks
import com.example.browser.WebViewPoolManager
import com.example.data.db.AutomationWorkflowEntity
import com.example.data.db.BookmarkEntity
import com.example.data.db.BrowserDataRepository
import com.example.data.db.BrowserProfileEntity
import com.example.data.db.ClipboardEntryEntity
import com.example.data.db.CustomBlockRuleEntity
import com.example.data.db.DownloadEntity
import com.example.data.db.FavoriteEntity
import com.example.data.db.HighlightColor
import com.example.data.db.HistoryEntity
import com.example.data.db.NovaDatabase
import com.example.data.db.ReadingListEntity
import com.example.data.db.SiteDesktopPreferenceEntity
import com.example.data.db.TabSessionEntity
import com.example.data.db.WebNoteEntity
import com.example.data.db.WorkspaceEntity
import com.example.data.settings.BrowserSettings
import com.example.data.settings.DisplayRefreshMode
import com.example.data.settings.QuickLinkItem
import com.example.data.settings.SearchEngine
import com.example.data.settings.SearchShortcut
import com.example.data.settings.SearchShortcutRegistry
import com.example.data.settings.SearchShortcutValidationResult
import com.example.data.settings.SettingsRepository
import com.example.data.settings.TabOverviewLayout
import com.example.data.settings.ThemeMode
import com.example.data.settings.UiDensity
import com.example.data.settings.WallpaperOption
import com.example.diagnostics.DiagnosticCategory
import com.example.diagnostics.DiagnosticEntry
import com.example.diagnostics.DiagnosticSeverity
import com.example.diagnostics.DiagnosticsRunner
import com.example.diagnostics.FullDiagnosticReport
import com.example.diagnostics.NovaDiagnostics
import com.example.diagnostics.SystemHealthSnapshot
import com.example.downloads.NovaDownloadManager
import com.example.media.MediaLibraryManager
import com.example.media.MediaPlaybackPolicy
import com.example.media.MediaPlaybackService
import com.example.media.MediaTransitionEvent
import com.example.media.TabMediaStatus
import com.example.media.WebMediaSnapshot
import com.example.security.AdBlockFilterListRepository
import com.example.security.AdBlockerEngine
import com.example.security.ParsedAdBlockFilterList
import com.example.security.AppLockManager
import com.example.security.BlockCategory
import com.example.security.CookiePrivacyManager
import com.example.security.DomainPrivacyReport
import com.example.security.IdnSecurityEngine
import com.example.security.SafeBrowsingChecker
import com.example.security.SecurityCheckStatus
import com.example.security.SecurityEventItem
import com.example.security.SecurityRiskLevel
import com.example.security.SiteCookieInspection
import com.example.ui.theme.AccentPalette
import com.example.ui.wallpaper.CustomWallpaperStorage
import com.example.update.GitHubUpdateManager
import com.example.update.UpdateState
import com.example.voice.NovaTtsController
import com.example.voice.VoiceAction
import com.example.voice.VoiceCommandProcessor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.data.db.PermissionPolicy
import com.example.data.db.SitePermissionEntity
import com.example.data.db.SitePermissionType
import com.example.performance.AdaptiveMemoryManager
import com.example.security.PrivacyUrlCleaner
import com.example.security.SitePermissionManager
import java.io.File
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

data class AdBlockFilterUpdateState(
    val isRefreshing: Boolean = false,
    val statusMessage: String = "Using built-in protection; filter lists refresh when due.",
    val supportedRuleCount: Int = 0,
    val unsupportedLineCount: Int = 0,
    val lastSuccessfulUpdateAt: Long = 0L
)

class NovaBrowserViewModel(application: Application) : AndroidViewModel(application) {

    private val db = NovaDatabase.getInstance(application)
    val dataRepository = BrowserDataRepository(db)
    val settingsRepository = SettingsRepository(application)
    val adBlockerEngine = AdBlockerEngine()
    private val adBlockFilterListRepository = AdBlockFilterListRepository(application)
    private val adBlockFilterRefreshMutex = Mutex()
    private var loadedAdBlockCustomUrl: String? = null
    private var loadedAdBlockFilterLists: List<ParsedAdBlockFilterList> = emptyList()
    private var checkedAdBlockRefreshConfiguration: String? = null
    private var adBlockFilterRefreshScheduleJob: Job? = null
    private val _adBlockFilterUpdateState = MutableStateFlow(AdBlockFilterUpdateState())
    val adBlockFilterUpdateState: StateFlow<AdBlockFilterUpdateState> = _adBlockFilterUpdateState.asStateFlow()
    private val safeBrowsingChecker = SafeBrowsingChecker()
    private val suggestionsClient = SearchSuggestionsClient()
    val downloadManager = NovaDownloadManager(application, dataRepository, safeBrowsingChecker)
    val updateManager = GitHubUpdateManager(application)
    val updateState: StateFlow<UpdateState> = updateManager.state
    val sitePermissionManager = SitePermissionManager(application, dataRepository, viewModelScope)
    val mediaLibraryManager = MediaLibraryManager(application, dataRepository)

    val settings: StateFlow<BrowserSettings> = settingsRepository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, BrowserSettings())

    val bookmarks: StateFlow<List<BookmarkEntity>> = dataRepository.bookmarks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun observeIsBookmarked(url: String): Flow<Boolean> =
        dataRepository.observeIsBookmarked(url)

    val history: StateFlow<List<HistoryEntity>> = dataRepository.history
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favorites: StateFlow<List<FavoriteEntity>> = dataRepository.favorites
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloads: StateFlow<List<DownloadEntity>> = dataRepository.downloads
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloadLiveMetrics = downloadManager.liveMetrics
    private val _maxConcurrentDownloads = MutableStateFlow(downloadManager.maxConcurrentDownloads)
    val maxConcurrentDownloads: StateFlow<Int> = _maxConcurrentDownloads.asStateFlow()

    val blockRules: StateFlow<List<CustomBlockRuleEntity>> = dataRepository.blockRules
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sitePermissions: StateFlow<List<SitePermissionEntity>> = dataRepository.sitePermissions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val readingList: StateFlow<List<ReadingListEntity>> = dataRepository.readingList
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val webNotes: StateFlow<List<WebNoteEntity>> = dataRepository.webNotes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val profiles: StateFlow<List<BrowserProfileEntity>> = dataRepository.profiles
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val activeProfile: StateFlow<BrowserProfileEntity?> = combine(profiles, settings) { list, s ->
        list.firstOrNull { it.id == s.activeProfileId } ?: list.firstOrNull { it.isDefault }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val siteDesktopPreferences: StateFlow<List<SiteDesktopPreferenceEntity>> = dataRepository.siteDesktopPreferences
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val isMultiProfileIsolationSupported: Boolean
        get() = webViewPool.isMultiProfileIsolationSupported()

    val workspaces: StateFlow<List<WorkspaceEntity>> = dataRepository.workspaces
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val automationWorkflows: StateFlow<List<AutomationWorkflowEntity>> = dataRepository.automationWorkflows
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val domainReports: StateFlow<Map<String, DomainPrivacyReport>> = adBlockerEngine.domainReports

    private val _securityEvents = MutableStateFlow<List<SecurityEventItem>>(emptyList())
    val securityEvents: StateFlow<List<SecurityEventItem>> = _securityEvents.asStateFlow()

    private val _siteCookieInspection = MutableStateFlow<SiteCookieInspection?>(null)
    val siteCookieInspection: StateFlow<SiteCookieInspection?> = _siteCookieInspection.asStateFlow()

    val diagnosticsEntries: StateFlow<List<DiagnosticEntry>> = NovaDiagnostics.entries

    private val _diagnosticReport = MutableStateFlow<FullDiagnosticReport?>(null)
    val diagnosticReport: StateFlow<FullDiagnosticReport?> = _diagnosticReport.asStateFlow()

    private val _isRunningDiagnostics = MutableStateFlow(false)
    val isRunningDiagnostics: StateFlow<Boolean> = _isRunningDiagnostics.asStateFlow()

    private val sessionCoordinator = TabSessionCoordinator()
    val sessionSnapshot: StateFlow<TabSessionsSnapshot> = sessionCoordinator.snapshot

    private val _normalTabs = MutableStateFlow(sessionSnapshot.value.normal.tabs)
    val normalTabs: StateFlow<List<TabSession>> = _normalTabs.asStateFlow()

    private val _privateTabs = MutableStateFlow(sessionSnapshot.value.privateSession.tabs)
    val privateTabs: StateFlow<List<TabSession>> = _privateTabs.asStateFlow()

    private val _activeNormalTabId = MutableStateFlow(sessionSnapshot.value.normal.activeTabId)
    val activeNormalTabId: StateFlow<String> = _activeNormalTabId.asStateFlow()

    private val _activePrivateTabId = MutableStateFlow(sessionSnapshot.value.privateSession.activeTabId)
    val activePrivateTabId: StateFlow<String?> = _activePrivateTabId.asStateFlow()

    private val _activeBrowsingMode = MutableStateFlow(sessionSnapshot.value.activeMode)
    val activeBrowsingMode: StateFlow<BrowsingSessionMode> = _activeBrowsingMode.asStateFlow()

    private val _tabs = MutableStateFlow(sessionSnapshot.value.combinedTabs)
    val tabs: StateFlow<List<TabSession>> = _tabs.asStateFlow()

    private val _activeTabId = MutableStateFlow(sessionSnapshot.value.activeTabId)
    val activeTabId: StateFlow<String> = _activeTabId.asStateFlow()

    private val _uiState = MutableStateFlow(BrowserUiState())
    val uiState: StateFlow<BrowserUiState> = _uiState.asStateFlow()
    private val navigationHistory = NavigationHistoryManager()
    private val privateClipboardStore = PrivateClipboardStore()
    val clipboardEntries: StateFlow<List<ClipboardEntryEntity>> = combine(
        _activeBrowsingMode,
        dataRepository.clipboardEntries,
        privateClipboardStore.entries
    ) { mode, normalList, privateList ->
        if (mode == BrowsingSessionMode.PRIVATE) privateList else normalList
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var suggestionJob: Job? = null
    private var screenshotJob: Job? = null
    private var linkPreviewJob: Job? = null
    private var quickTranslateJob: Job? = null
    @Volatile
    private var lastQuickTranslateTargetLang: String = "en"
    private var normalUndoTabTimerJob: Job? = null
    private var privateUndoTabTimerJob: Job? = null
    @Volatile
    private var isAppInBackground: Boolean = false
    private var pendingLocateHighlight: Pair<String, Long>? = null
    private var externalIntentLauncher: ((Intent) -> Unit)? = null
    private var unknownSourcesPermissionLauncher: ((Intent) -> Unit)? = null
    private var updateCheckJob: Job? = null
    private var updateDownloadJob: Job? = null
    @Volatile
    private var pendingInstallAfterPermission: Boolean = false
    @Volatile
    private var hasTriggeredStartupUpdateCheck: Boolean = false
    private var fileChooserLauncher: ((acceptTypes: Array<String>, allowMultiple: Boolean) -> Unit)? = null
    private var osPermissionLauncher: ((permission: String) -> Unit)? = null
    private val osPermissionQueue = ArrayDeque<Pair<String, (Boolean) -> Unit>>()
    private var activeOsPermissionCallback: ((Boolean) -> Unit)? = null
    private var pendingFilePathCallback: ValueCallback<Array<Uri>>? = null
    private var customViewCallback: WebChromeClient.CustomViewCallback? = null
    private var ttsController: NovaTtsController? = null
    private val navSeqByTab = ConcurrentHashMap<String, Long>()
    private val userDismissedMediaByTab = ConcurrentHashMap<String, Boolean>()
    private val pendingAdsDelta = AtomicLong(0L)
    private val pendingTrackersDelta = AtomicLong(0L)
    private val pendingSubresourcesDelta = AtomicLong(0L)
    private val pendingTabBlockedCounts = ConcurrentHashMap<String, Pair<AtomicInteger, AtomicInteger>>()
    @Volatile
    private var pendingSecurityCheckTimestamp: Long? = null
    @Volatile
    private var lastPersistedSecurityCheckTimestamp: Long = 0L
    private var statsFlushJob: Job? = null
    private val normalSessionStore = NormalTabSessionStore(application)
    private val sessionPersistenceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val normalSessionBackend = object : NormalSessionBackend {
        override suspend fun saveToRoom(
            tabs: List<TabSession>,
            activeTabId: String,
            savedAt: Long,
            profileId: String
        ): Result<Int> {
            val pid = profileId.trim().ifBlank { "default" }
            val entities = tabs
                .filter { !it.isIncognito }
                .mapIndexed { idx, tab ->
                    val cleanUrl = if (tab.isHomePage) "" else tab.url.trim()
                    TabSessionEntity(
                        id = tab.id,
                        profileId = pid,
                        sortOrder = idx,
                        url = cleanUrl,
                        title = tab.title.ifBlank { if (tab.isHomePage) "New Tab" else cleanUrl },
                        isHomePage = tab.isHomePage || cleanUrl.isBlank(),
                        isDesktopMode = tab.isDesktopMode,
                        desktopOverride = tab.desktopOverride,
                        topicGroup = tab.topicGroup,
                        timelineJson = TabTimelineHelper.encodeTimeline(tab.timeline),
                        isIncognito = false,
                        lastActiveAt = tab.lastActiveAt,
                        updatedAt = tab.updatedAt
                    )
                }
            return dataRepository.saveNormalSession(entities, activeTabId, savedAt, profileId = pid)
        }

        override fun saveToFastBackupSync(
            tabs: List<TabSession>,
            activeTabId: String,
            savedAt: Long,
            profileId: String
        ): Boolean = normalSessionStore.saveSessionSync(
            tabs = tabs,
            activeTabId = activeTabId,
            savedAt = savedAt,
            profileId = profileId.trim().ifBlank { "default" }
        )

        override suspend fun clearRoom(profileId: String): Result<Unit> =
            dataRepository.clearNormalSession(profileId.trim().ifBlank { "default" })

        override fun clearFastBackupSync(profileId: String) {
            normalSessionStore.clearSessionSync(profileId.trim().ifBlank { "default" })
        }
    }
    private val sessionPersistenceController = NormalSessionPersistenceController(
        backend = normalSessionBackend,
        scope = sessionPersistenceScope,
        logInfo = NovaDiagnostics::logSessionDebug,
        logError = { title, detail, err ->
            NovaDiagnostics.log(
                category = DiagnosticCategory.SESSION,
                severity = DiagnosticSeverity.ERROR,
                title = title,
                detail = detail,
                throwable = err
            )
        }
    )
    private val pendingExternalViewUrls = mutableListOf<String>()
    @Volatile
    private var hasUserMutatedNormalSession = false

    private val webCallbacks: WebViewEventCallbacks = object : WebViewEventCallbacks {
        override fun onPageStarted(tabId: String, url: String) {
            val existing = sessionCoordinator.findTab(tabId)
            if ((url.isBlank() || url.equals("about:blank", ignoreCase = true)) &&
                existing != null && !existing.isHomePage && existing.url.isNotBlank()
            ) {
                return
            }
            userDismissedMediaByTab.remove(tabId)
            val reset = MediaPlaybackPolicy.applyLifecycleReset(MediaTransitionEvent.PAGE_STARTED)
            val compat = resolveCompatibilityForUrl(url, existing?.desktopOverride)
            val resolvedDesktop = compat.isDesktopLayout
            if (existing != null) {
                webViewPool.getExistingWebView(tabId, existing.isIncognito)?.let { wv ->
                    webViewPool.applyCompatibilityConfig(tabId, wv, compat)
                }
            }
            updateTab(tabId) {
                val (nextTimeline, nextIdx) = TabTimelineHelper.recordNavigation(
                    current = it.timeline,
                    currentIndex = it.timelineIndex,
                    url = url,
                    title = it.title
                )
                it.copy(
                    isHomePage = false,
                    url = url,
                    isLoading = true,
                    progress = 15,
                    isDesktopMode = resolvedDesktop,
                    isSecureHttps = url.startsWith("https://", ignoreCase = true),
                    sslErrorMessage = null,
                    networkError = null,
                    pendingSafeBrowsingUrl = null,
                    pendingHttpUrl = null,
                    isReaderMode = false,
                    isMediaPlaying = reset.isMediaPlaying,
                    hasActiveMediaSession = reset.hasActiveMediaSession,
                    hasVideoElement = reset.hasVideoElement,
                    playbackRate = reset.playbackRate,
                    isRendererCrashed = false,
                    rendererUnresponsive = false,
                    isSuspended = false,
                    siteThemeColorArgb = null,
                    hasAuthoritativeThemeColor = false,
                    timeline = nextTimeline,
                    timelineIndex = nextIdx,
                    lastActiveAt = System.currentTimeMillis()
                )
            }
            stopMediaServiceIfNothingPlaying()
            if (tabId == _activeTabId.value) {
                _uiState.update { it.copy(omniboxQuery = url, isOmniboxCollapsed = false) }
            }
            if (existing != null && !existing.isIncognito && !url.startsWith("about:") &&
                sessionPersistenceController.restorationState == SessionRestorationState.COMPLETED
            ) {
                hasUserMutatedNormalSession = true
                scheduleDebouncedSessionPersist("page_started")
            }
        }

        override fun onPageFinished(tabId: String, url: String, title: String) {
            val tab = sessionCoordinator.findTab(tabId)
            if ((url.isBlank() || url.equals("about:blank", ignoreCase = true)) &&
                tab != null && !tab.isHomePage && tab.url.isNotBlank()
            ) {
                updateTab(tabId) { it.copy(isLoading = false, progress = 100) }
                return
            }
            val resolvedTitle = title.ifBlank { BrowserUrlUtils.extractDisplayHost(url) }
            val snap = sessionCoordinator.currentSnapshot()
            val groupingForTabSession = if (tab?.isIncognito == true) {
                snap.privateSession.isTopicGroupingActive
            } else {
                snap.normal.isTopicGroupingActive
            }
            val (bufferedAds, bufferedTrackers) = consumeBufferedTabBlocks(tabId)
            val capturedThumb = webViewPool.captureThumbnail(tabId)
            updateTab(tabId) {
                val (nextTimeline, nextIdx) = TabTimelineHelper.recordNavigation(
                    current = it.timeline,
                    currentIndex = it.timelineIndex,
                    url = url,
                    title = resolvedTitle
                )
                it.copy(
                    url = url,
                    title = resolvedTitle,
                    isLoading = false,
                    progress = 100,
                    isSecureHttps = url.startsWith("https://", ignoreCase = true),
                    adsBlocked = it.adsBlocked + bufferedAds,
                    trackersBlocked = it.trackersBlocked + bufferedTrackers,
                    thumbnail = capturedThumb ?: it.thumbnail,
                    topicGroup = if (groupingForTabSession) {
                        TopicClassifier.inferTopic(resolvedTitle, url)
                    } else it.topicGroup,
                    timeline = nextTimeline,
                    timelineIndex = nextIdx,
                    updatedAt = System.currentTimeMillis()
                )
            }
            if (capturedThumb != null && tab != null && !tab.isIncognito) {
                persistAndTrimThumbnailIfNormal(tabId, false, tab.profileId, capturedThumb)
            }
            flushSecurityStatsAsync()
            if (tab != null && !tab.isIncognito && !url.startsWith("about:")) {
                if (sessionPersistenceController.restorationState == SessionRestorationState.COMPLETED) {
                    hasUserMutatedNormalSession = true
                    persistNormalSessionNow("page_finished")
                }
                viewModelScope.launch {
                    runCatching { dataRepository.recordHistory(resolvedTitle, url, profileId = tab.profileId) }
                }
                applySavedHighlightsIfNeeded(tabId, url)
            }
            scheduledRefreshController.onPageLoadFinished(tabId)
            automationEngine.onPageFinished(tabId, url)
            if (tabId == _activeTabId.value) {
                refreshActiveSiteCookieInspection()
            }
        }

        override fun onProgressChanged(tabId: String, progress: Int) {
            updateTab(tabId) { it.copy(progress = progress, isLoading = progress < 100) }
        }

        override fun onTitleReceived(tabId: String, title: String) {
            val tab = sessionCoordinator.findTab(tabId)
            updateTab(tabId) {
                it.copy(
                    title = title,
                    timeline = TabTimelineHelper.updateTitleForUrl(it.timeline, it.url, title)
                )
            }
            if (tab != null && !tab.isIncognito && !tab.isHomePage &&
                sessionPersistenceController.restorationState == SessionRestorationState.COMPLETED
            ) {
                scheduleDebouncedSessionPersist("title_received")
            }
        }

        override fun onFaviconReceived(tabId: String, icon: Bitmap?) {
            if (icon != null) {
                val tab = sessionCoordinator.findTab(tabId)
                updateTab(tabId) { it.copy(favicon = icon) }
                if (tab != null && !tab.isIncognito) {
                    sessionPersistenceScope.launch {
                        normalSessionStore.saveFaviconSync(tabId, icon, profileId = tab.profileId)
                    }
                }
            }
        }

        override fun onNavigationStateChanged(tabId: String, canGoBack: Boolean, canGoForward: Boolean) {
            updateTab(tabId) { it.copy(canGoBack = canGoBack, canGoForward = canGoForward) }
        }

        override fun onResourceBlocked(tabId: String, category: BlockCategory) {
            val counts = pendingTabBlockedCounts.getOrPut(tabId) { AtomicInteger(0) to AtomicInteger(0) }
            when (category) {
                BlockCategory.TRACKER -> {
                    counts.second.incrementAndGet()
                    pendingTrackersDelta.incrementAndGet()
                }
                BlockCategory.AD, BlockCategory.CUSTOM -> {
                    counts.first.incrementAndGet()
                    pendingAdsDelta.incrementAndGet()
                }
                BlockCategory.NONE -> Unit
            }
            if (category != BlockCategory.NONE) {
                scheduleCoalescedStatsFlush()
            }
        }

        override fun onSslErrorBlocked(tabId: String, url: String, message: String) {
            val reset = MediaPlaybackPolicy.applyLifecycleReset(MediaTransitionEvent.PAGE_ERROR)
            updateTab(tabId) {
                it.copy(
                    isLoading = false,
                    isSecureHttps = false,
                    sslErrorMessage = message,
                    isMediaPlaying = reset.isMediaPlaying,
                    hasActiveMediaSession = reset.hasActiveMediaSession,
                    hasVideoElement = reset.hasVideoElement,
                    securityCheckStatus = SecurityCheckStatus.WARNING_MALICIOUS,
                    securityReason = message
                )
            }
            stopMediaServiceIfNothingPlaying()
        }

        override fun onSafeBrowsingBlocked(tabId: String, url: String, reason: String) {
            val reset = MediaPlaybackPolicy.applyLifecycleReset(MediaTransitionEvent.PAGE_ERROR)
            updateTab(tabId) {
                it.copy(
                    isLoading = false,
                    pendingSafeBrowsingUrl = url,
                    pendingSafeBrowsingReason = reason,
                    pendingRiskLevel = SecurityRiskLevel.DANGEROUS,
                    isMediaPlaying = reset.isMediaPlaying,
                    hasActiveMediaSession = reset.hasActiveMediaSession,
                    hasVideoElement = reset.hasVideoElement,
                    securityCheckStatus = SecurityCheckStatus.WARNING_MALICIOUS,
                    securityReason = reason
                )
            }
            stopMediaServiceIfNothingPlaying()
            recordSecurityEvent(
                url = url,
                riskLevel = SecurityRiskLevel.DANGEROUS,
                isSubresource = false,
                reason = reason
            )
            viewModelScope.launch { settingsRepository.incrementDangerousUrlsBlocked() }
        }

        override fun onMainFrameSecurityRisk(
            tabId: String,
            url: String,
            reason: String,
            riskLevel: SecurityRiskLevel,
            decodedHost: String?,
            originalHost: String?
        ) {
            val reset = MediaPlaybackPolicy.applyLifecycleReset(MediaTransitionEvent.PAGE_ERROR)
            updateTab(tabId) {
                it.copy(
                    isLoading = false,
                    pendingSafeBrowsingUrl = url,
                    pendingSafeBrowsingReason = reason,
                    pendingRiskLevel = riskLevel,
                    pendingDecodedHost = decodedHost,
                    pendingOriginalHost = originalHost,
                    isMediaPlaying = reset.isMediaPlaying,
                    hasActiveMediaSession = reset.hasActiveMediaSession,
                    hasVideoElement = reset.hasVideoElement,
                    securityCheckStatus = SecurityCheckStatus.WARNING_MALICIOUS,
                    securityReason = reason
                )
            }
            stopMediaServiceIfNothingPlaying()
            recordSecurityEvent(
                url = url,
                riskLevel = riskLevel,
                isSubresource = false,
                reason = reason
            )
            if (riskLevel == SecurityRiskLevel.DANGEROUS) {
                viewModelScope.launch { settingsRepository.incrementDangerousUrlsBlocked() }
            }
        }

        override fun onSubresourceBlocked(
            tabId: String,
            url: String,
            reason: String,
            riskLevel: SecurityRiskLevel
        ) {
            recordSecurityEvent(
                url = url,
                riskLevel = riskLevel,
                isSubresource = true,
                reason = reason
            )
            pendingSubresourcesDelta.incrementAndGet()
            scheduleCoalescedStatsFlush()
        }

        override fun onHttpWarningRequired(tabId: String, url: String) {
            updateTab(tabId) {
                it.copy(
                    isLoading = false,
                    pendingHttpUrl = url,
                    securityCheckStatus = SecurityCheckStatus.WARNING_INSECURE_HTTP,
                    securityReason = "Connection to $url is not encrypted with HTTPS."
                )
            }
        }

        override fun onNetworkError(tabId: String, description: String) {
            val reset = MediaPlaybackPolicy.applyLifecycleReset(MediaTransitionEvent.PAGE_ERROR)
            updateTab(tabId) {
                it.copy(
                    isLoading = false,
                    networkError = description,
                    isMediaPlaying = reset.isMediaPlaying,
                    hasActiveMediaSession = reset.hasActiveMediaSession,
                    hasVideoElement = reset.hasVideoElement
                )
            }
            stopMediaServiceIfNothingPlaying()
        }

        override fun onWebViewInitFailed(tabId: String, reason: String) {
            updateTab(tabId) {
                it.copy(
                    isLoading = false,
                    networkError = "WebView engine could not initialize: $reason"
                )
            }
            showMessage("WebView initialization error. Check NOVA Diagnostics.")
        }

        override fun onOpenNewTabRequest(url: String, isIncognito: Boolean) {
            createNewTab(isIncognito = isIncognito, initialUrl = url, switchToTab = true)
        }

        override fun onDownloadRequested(
            url: String,
            userAgent: String?,
            contentDisposition: String?,
            mimeType: String?,
            contentLength: Long
        ) {
            if (settings.value.askBeforeDownloading) {
                _uiState.update {
                    it.copy(
                        pendingDownload = PendingDownloadRequest(
                            url, userAgent, contentDisposition, mimeType, contentLength
                        )
                    )
                }
            } else {
                downloadManager.enqueueDownload(url, userAgent, contentDisposition, mimeType, contentLength)
                showMessage("Download started")
            }
        }

        override fun onExternalIntent(intent: Intent) {
            externalIntentLauncher?.invoke(intent)
        }

        override fun onFindResult(tabId: String, activeIndex: Int, totalMatches: Int) {
            updateTab(tabId) {
                it.copy(findActiveIndex = activeIndex, findTotalMatches = totalMatches)
            }
        }

        override fun onMediaStateChanged(
            tabId: String,
            snapshot: WebMediaSnapshot,
            title: String,
            host: String
        ) {
            val existingTab = sessionCoordinator.findTab(tabId) ?: return
            if (existingTab.isHomePage || existingTab.isSuspended) return
            if (snapshot.isActivelyPlaying) {
                userDismissedMediaByTab.remove(tabId)
            }
            val evaluated = MediaPlaybackPolicy.evaluateMediaSession(
                snapshot = snapshot,
                previousHasActiveSession = existingTab.hasActiveMediaSession,
                userDismissedCurrentPage = userDismissedMediaByTab[tabId] == true
            )
            updateTab(tabId) {
                it.copy(
                    isMediaPlaying = evaluated.isMediaPlaying,
                    hasActiveMediaSession = evaluated.hasActiveMediaSession,
                    hasVideoElement = evaluated.hasVideoElement,
                    playbackRate = evaluated.playbackRate
                )
            }
            if (evaluated.isMediaPlaying && settings.value.backgroundMediaPlayback) {
                MediaPlaybackService.startOrUpdate(getApplication(), title, host, true)
            } else {
                stopMediaServiceIfNothingPlaying()
            }
        }

        override fun onTlsCertificateInfo(
            tabId: String,
            issuedBy: String?,
            issuedTo: String?,
            validUntil: String?
        ) {
            updateTab(tabId) {
                it.copy(tlsIssuedBy = issuedBy, tlsIssuedTo = issuedTo, tlsValidUntil = validUntil)
            }
        }

        override fun onRendererCrashed(tabId: String, didCrash: Boolean) {
            sitePermissionManager.cancelRequestsForTab(tabId)
            val reset = MediaPlaybackPolicy.applyLifecycleReset(MediaTransitionEvent.PAGE_ERROR)
            updateTab(tabId) {
                it.copy(
                    isLoading = false,
                    isRendererCrashed = true,
                    rendererUnresponsive = false,
                    isMediaPlaying = reset.isMediaPlaying,
                    hasActiveMediaSession = reset.hasActiveMediaSession,
                    hasVideoElement = reset.hasVideoElement
                )
            }
            stopMediaServiceIfNothingPlaying()
        }

        override fun onRendererResponsiveState(tabId: String, isUnresponsive: Boolean) {
            updateTab(tabId) { it.copy(rendererUnresponsive = isUnresponsive) }
        }

        override fun onEnterFullscreen(view: View, callback: WebChromeClient.CustomViewCallback) {
            customViewCallback = callback
            _uiState.update { it.copy(fullscreenCustomView = view) }
        }

        override fun onExitFullscreen() {
            customViewCallback = null
            _uiState.update { it.copy(fullscreenCustomView = null) }
        }

        override fun onFileChooserRequested(
            filePathCallback: ValueCallback<Array<Uri>>,
            acceptTypes: Array<String>,
            allowMultiple: Boolean
        ): Boolean {
            val launcher = fileChooserLauncher ?: return false
            pendingFilePathCallback?.onReceiveValue(null)
            pendingFilePathCallback = filePathCallback
            launcher(acceptTypes, allowMultiple)
            return true
        }

        override fun onSelectedTextAction(
            tabId: String,
            action: TextSelectionAction,
            selectedText: String
        ) {
            onSelectedTextWithContext(tabId, action, selectedText, "")
        }

        override fun onSelectedTextWithContext(
            tabId: String,
            action: TextSelectionAction,
            selectedText: String,
            contextSnippet: String
        ) {
            val tab = sessionCoordinator.findTab(tabId) ?: getActiveTab()
            when (action) {
                TextSelectionAction.HIGHLIGHT -> {
                    if (tab.isIncognito) {
                        showMessage("Highlights are disabled in Private mode")
                        return
                    }
                    if (!BrowserUrlUtils.isAllowedWebUrl(tab.url)) {
                        showMessage("Open an HTTP/HTTPS page to highlight text")
                        return
                    }
                    _uiState.update {
                        it.copy(
                            pendingHighlightSelection = PendingHighlightSelection(
                                tabId = tab.id,
                                pageUrl = tab.url,
                                pageTitle = tab.title,
                                selectedText = selectedText,
                                contextSnippet = contextSnippet
                            )
                        )
                    }
                }

                TextSelectionAction.CLIP_NOTE -> {
                    if (tab.isIncognito) {
                        showMessage("Notes and clips are disabled in Private mode")
                        return
                    }
                    viewModelScope.launch {
                        dataRepository.saveNote(
                            title = "Clip: ${tab.title.take(36)}",
                            content = selectedText,
                            linkedUrl = tab.url,
                            linkedTitle = tab.title,
                            isClip = true,
                            profileId = tab.profileId
                        )
                        showMessage("Clipped selection to Notes")
                    }
                }

                TextSelectionAction.COPY_TO_NOVA -> {
                    PrivateClipboardStore.copyTextToSystemClipboard(getApplication(), "NOVA Clip", selectedText)
                    recordInAppCopy(
                        text = selectedText,
                        sourceTitle = tab.title,
                        sourceUrl = tab.url,
                        isIncognito = tab.isIncognito,
                        showFeedback = true
                    )
                }

                TextSelectionAction.SEARCH -> {
                    loadInputInActiveTab(selectedText)
                }

                TextSelectionAction.TRANSLATE -> {
                    openQuickTranslation(selectedText)
                }
            }
        }

        override fun onQuickTranslateRequested(
            tabId: String,
            selectedText: String,
            isSensitiveField: Boolean,
            pageLang: String
        ) {
            if (isSensitiveField) {
                showMessage("Translation is blocked on password or payment fields")
                return
            }
            if (selectedText.isBlank()) {
                showMessage("Select webpage text to translate")
                return
            }
            openQuickTranslation(selectedText)
        }

        override fun onSnippetAndMetricsExtracted(
            tabId: String,
            snippet: String,
            domNodes: Int,
            heapMb: Double
        ) {
            updateTab(tabId) {
                it.copy(
                    extractedSnippet = snippet,
                    estimatedDomNodes = domNodes,
                    estimatedHeapMb = (heapMb * 10.0).toInt() / 10.0
                )
            }
        }

        override fun onPermissionRequested(tabId: String, request: android.webkit.PermissionRequest) {
            val tab = sessionCoordinator.findTab(tabId)
            if (tab == null) {
                runCatching { request.deny() }
                return
            }
            sitePermissionManager.handleWebPermissionRequest(
                request = request,
                isIncognito = tab.isIncognito,
                tabId = tabId,
                onRequireOsPermission = ::requestOsRuntimePermission
            )
        }

        override fun onPermissionRequestCanceled(tabId: String, request: android.webkit.PermissionRequest) {
            sitePermissionManager.cancelWebPermissionRequest(request)
        }

        override fun onGeolocationPromptRequested(
            tabId: String,
            origin: String,
            callback: android.webkit.GeolocationPermissions.Callback
        ) {
            val tab = sessionCoordinator.findTab(tabId)
            if (tab == null) {
                runCatching { callback.invoke(origin, false, false) }
                return
            }
            sitePermissionManager.handleGeolocationPrompt(
                origin = origin,
                callback = callback,
                isIncognito = tab.isIncognito,
                tabId = tabId,
                onRequireOsPermission = ::requestOsRuntimePermission
            )
        }

        override fun onScrollCollapseChanged(tabId: String, shouldCollapse: Boolean) {
            if (tabId == _activeTabId.value && _uiState.value.isOmniboxCollapsed != shouldCollapse) {
                _uiState.update { it.copy(isOmniboxCollapsed = shouldCollapse) }
            }
        }

        override fun onThemeColorChanged(tabId: String, colorArgb: Int?, isAuthoritative: Boolean) {
            updateTab(tabId) { tab ->
                when {
                    isAuthoritative -> tab.copy(
                        siteThemeColorArgb = colorArgb,
                        hasAuthoritativeThemeColor = colorArgb != null
                    )
                    !tab.hasAuthoritativeThemeColor && colorArgb != null -> tab.copy(
                        siteThemeColorArgb = colorArgb
                    )
                    else -> tab
                }
            }
        }
    }

    val webViewPool: WebViewPoolManager = WebViewPoolManager(application, adBlockerEngine, webCallbacks, safeBrowsingChecker)

    private val automationDriver = object : AutomationWebDriver {
        override fun getTabSnapshot(tabId: String): TabSession? = sessionCoordinator.findTab(tabId)

        override suspend fun openUrl(tabId: String, url: String): Boolean = withContext(Dispatchers.Main) {
            if (sessionCoordinator.findTab(tabId) == null) return@withContext false
            loadUrlInTab(tabId, url)
            true
        }

        override suspend fun goBack(tabId: String): Boolean = withContext(Dispatchers.Main) {
            val t = sessionCoordinator.findTab(tabId) ?: return@withContext false
            val wv = webViewPool.getExistingWebView(tabId, t.isIncognito) ?: return@withContext false
            if (!wv.canGoBack()) return@withContext false
            wv.goBack()
            true
        }

        override suspend fun goForward(tabId: String): Boolean = withContext(Dispatchers.Main) {
            val t = sessionCoordinator.findTab(tabId) ?: return@withContext false
            val wv = webViewPool.getExistingWebView(tabId, t.isIncognito) ?: return@withContext false
            if (!wv.canGoForward()) return@withContext false
            wv.goForward()
            true
        }

        override suspend fun reload(tabId: String): Boolean = withContext(Dispatchers.Main) {
            val t = sessionCoordinator.findTab(tabId) ?: return@withContext false
            val wv = webViewPool.getExistingWebView(tabId, t.isIncognito) ?: return@withContext false
            wv.reload()
            true
        }

        override suspend fun evaluateJs(tabId: String, isIncognito: Boolean, script: String): String? =
            withContext(Dispatchers.Main) {
                suspendCancellableCoroutine { cont ->
                    webViewPool.evaluateJavascriptSafe(tabId, script, isIncognito) { raw ->
                        if (cont.isActive) cont.resume(raw)
                    }
                }
            }

        override fun onNotification(message: String) {
            showMessage(message)
        }
    }

    private val automationEngine = WebAutomationEngine(viewModelScope, automationDriver)
    val automationExecutionState: StateFlow<AutomationExecutionState> = automationEngine.state

    private val scheduledRefreshController = ScheduledRefreshController(
        appContext = application,
        scope = viewModelScope,
        tabLookup = { tabId -> sessionCoordinator.findTab(tabId) },
        environmentSnapshotProvider = {
            val ui = _uiState.value
            val autoState = automationEngine.state.value
            RefreshEnvironmentSnapshot(
                activeTabId = _activeTabId.value,
                isBrowserScreenVisible = ui.currentScreen == NovaScreen.BROWSER && !ui.isPageComparisonVisible,
                isAppInBackground = isAppInBackground,
                isUserTypingInChrome = ui.isOmniboxFocused ||
                    ui.isFindInPageVisible ||
                    ui.pendingHighlightSelection != null ||
                    (autoState.isActive && autoState.tabId == _activeTabId.value),
                memoryPressure = AdaptiveMemoryManager.inspectMemoryPressure(getApplication())
            )
        },
        checkWebFormBusy = { tabId, callback ->
            val tab = sessionCoordinator.findTab(tabId)
            if (tab == null || tab.isHomePage || tab.isSuspended) {
                callback(false)
            } else {
                webViewPool.evaluateJavascriptSafe(
                    tabId = tabId,
                    isIncognito = tab.isIncognito,
                    script = ScheduledRefreshController.JS_CHECK_FORM_BUSY
                ) { raw ->
                    val res = PageIntelligenceExtractor.unescapeEvalResult(raw)
                    callback(res == "busy")
                }
            }
        },
        triggerReload = { tabId -> reloadTabForScheduledRefresh(tabId) }
    )
    val scheduledRefreshStates: StateFlow<Map<String, ScheduledRefreshTabState>> = scheduledRefreshController.states

    init {
        sessionPersistenceController.markRestoring()

        viewModelScope.launch {
            sitePermissionManager.pendingPrompt.collect { prompt ->
                _uiState.update { it.copy(pendingPermissionPrompt = prompt) }
            }
        }

        viewModelScope.launch {
            dataRepository.blockRules.collect { rules -> adBlockerEngine.updateRules(rules) }
        }

        viewModelScope.launch {
            settingsRepository.settingsFlow.collect { s ->
                webViewPool.updateSettings(s)
                downloadManager.wifiOnlyMode = s.wifiOnlyDownloads
                downloadManager.updateStoragePreference(s.downloadTreeUri, s.downloadFolderLabel)
                if (loadedAdBlockCustomUrl != s.customAdBlockListUrl) {
                    val cachedLists = withContext(Dispatchers.IO) {
                        adBlockFilterListRepository.loadCached(s.customAdBlockListUrl)
                    }
                    loadedAdBlockFilterLists = cachedLists
                    adBlockerEngine.replaceFilterLists(cachedLists)
                    loadedAdBlockCustomUrl = s.customAdBlockListUrl
                    _adBlockFilterUpdateState.update {
                        it.copy(
                            supportedRuleCount = cachedLists.sumOf { list -> list.rules.size },
                            unsupportedLineCount = cachedLists.sumOf { list -> list.unsupportedLineCount },
                            lastSuccessfulUpdateAt = s.adBlockFilterLastSuccessAt
                        )
                    }
                }
                val refreshConfiguration =
                    "${s.customAdBlockListUrl}|${s.adBlockFilterRefreshIntervalDays}|${s.adBlockFilterLastAttemptAt}"
                if (checkedAdBlockRefreshConfiguration != refreshConfiguration) {
                    checkedAdBlockRefreshConfiguration = refreshConfiguration
                    val intervalMs = s.adBlockFilterRefreshIntervalDays * 24L * 60L * 60L * 1000L
                    val waitMs = if (s.adBlockFilterLastAttemptAt == 0L) {
                        0L
                    } else {
                        (s.adBlockFilterLastAttemptAt + intervalMs - System.currentTimeMillis()).coerceAtLeast(0L)
                    }
                    adBlockFilterRefreshScheduleJob?.cancel()
                    adBlockFilterRefreshScheduleJob = viewModelScope.launch {
                        if (waitMs > 0L) delay(waitMs)
                        adBlockFilterRefreshScheduleJob = null
                        viewModelScope.launch { refreshAdBlockFilterListsInternal(s.customAdBlockListUrl) }
                    }
                }
            }
        }

        runStartupSessionRestore()

        // Clean up stale incognito profile only if a previous private session was interrupted, after startup settles
        viewModelScope.launch {
            delay(1500)
            val needsCleanup = withContext(Dispatchers.IO) {
                webViewPool.hasPendingIncognitoCleanup()
            }
            if (needsCleanup && sessionCoordinator.privateTabs().isEmpty()) {
                runCatching { webViewPool.wipeIncognitoSessionData() }
            }
        }
    }

    /**
     * Deterministic 8-step startup restoration sequence:
     * 1. Initialize persistent storage & read authoritative settings
     * 2. Load saved session metadata from Room (with file/legacy recovery)
     * 3. Validate & sanitize loaded tab records
     * 4. Reconstruct ordered tab list, active tab index, and favicons
     * 5. Populate coordinator & ViewModel state flows before marking RESTORING -> COMPLETED
     * 6. Sync UI state flows
     * 7. Apply Restore Pages preference (ON: restore active tab eagerly; OFF: keep restored web tabs deferred/unloaded)
     * 8. Keep background tabs suspended until selected
     */
    private fun runStartupSessionRestore() {
        viewModelScope.launch {
            NovaDiagnostics.logSessionDebug(
                title = "Session restoration started",
                detail = "Reading settings and durable storage before restoring tabs."
            )

            // Step 1: Initialize settings, active profile, and storage cleanly before touching WebViews
            val initialSettings = runCatching { settingsRepository.settingsFlow.first() }
                .onFailure { err ->
                    NovaDiagnostics.log(
                        category = DiagnosticCategory.SESSION,
                        severity = DiagnosticSeverity.WARNING,
                        title = "Initial settings read recovered with defaults",
                        detail = "Using default BrowserSettings after startup read failure.",
                        throwable = err
                    )
                }
                .getOrDefault(BrowserSettings())

            val effectiveProfileId = withContext(Dispatchers.IO) {
                dataRepository.ensureDefaultProfile()
                val requestedPid = initialSettings.activeProfileId.trim().ifBlank { "default" }
                if (requestedPid == "default" || dataRepository.getProfileById(requestedPid) != null) {
                    requestedPid
                } else {
                    "default"
                }
            }
            if (effectiveProfileId != initialSettings.activeProfileId) {
                viewModelScope.launch { settingsRepository.updateActiveProfileId(effectiveProfileId) }
            }
            dataRepository.setActiveProfileId(effectiveProfileId)

            webViewPool.updateSettings(initialSettings)
            _uiState.update {
                val effectivePrivateLock = initialSettings.privateTabLockEnabled || settings.value.privateTabLockEnabled
                it.copy(
                    isAppLocked = initialSettings.appLockEnabled || it.isAppLocked,
                    isPrivateSessionUnlocked = it.isPrivateSessionUnlocked && !effectivePrivateLock
                )
            }

            // Step 2 & 3 & 4: Always load and validate normal session metadata from Room + secondary stores on IO
            val reconciled = withContext(Dispatchers.IO) {
                loadProfileSessionFromStorage(
                    profileId = effectiveProfileId,
                    legacySettingsJson = if (effectiveProfileId == "default") initialSettings.savedSessionJson else ""
                )
            }

            // Step 5 & 6 & 7 & 8: Populate coordinator/UI flows & restore active tab on Main
            val restoredSession = reconciled.session
            if (restoredSession != null && restoredSession.tabs.isNotEmpty()) {
                val activeRestoredId = restoredSession.tabs[restoredSession.activeIndex].id
                val existingNormal = sessionCoordinator.normalTabs()
                val finalSession = if (hasUserMutatedNormalSession && existingNormal.isNotEmpty()) {
                    val restoredIds = restoredSession.tabs.mapTo(HashSet()) { it.id }
                    val extraTabs = existingNormal.filter { it.id !in restoredIds && (!it.isHomePage || it.url.isNotBlank()) }
                    if (extraTabs.isNotEmpty()) {
                        val merged = restoredSession.tabs + extraTabs.map {
                            it.copy(isIncognito = false, profileId = effectiveProfileId, isSuspended = true)
                        }
                        restoredSession.copy(tabs = merged)
                    } else {
                        restoredSession
                    }
                } else {
                    restoredSession
                }

                val restorePages = initialSettings.restorePreviousSession
                applyRestoredNormalSession(
                    restored = finalSession,
                    profileId = effectiveProfileId,
                    switchToNormalMode = true,
                    restorePages = restorePages
                )
                normalSessionStore.pruneOrphanedArtifacts(
                    activeNormalTabIds = finalSession.tabs.mapTo(HashSet()) { it.id },
                    profileId = effectiveProfileId
                )
                sessionPersistenceController.markRestorationCompleted()

                NovaDiagnostics.logSessionDebug(
                    title = "Session restoration completed",
                    detail = "profile=$effectiveProfileId, restoredCount=${finalSession.tabs.size}, activeTabId=$activeRestoredId, restorePages=$restorePages, source=${finalSession.source}, reason=${reconciled.summaryReason}"
                )

                if (reconciled.needsRoomBackfill || hasUserMutatedNormalSession) {
                    val activeNow = sessionCoordinator.currentSnapshot().normal.activeTabId
                    sessionPersistenceController.saveImmediate(
                        tabs = sessionCoordinator.normalTabs(),
                        activeTabId = activeNow,
                        reason = "startup_reconcile"
                    )
                }
            } else {
                val activeProfileDesktop = withContext(Dispatchers.IO) {
                    dataRepository.getProfileById(effectiveProfileId)?.desktopModeDefault
                } ?: initialSettings.desktopModeDefault
                val (_, snap) = sessionCoordinator.resetNormalSessionForProfileSwitch(
                    profileId = effectiveProfileId,
                    restoredTabs = null,
                    activeIndex = 0,
                    defaultDesktopMode = activeProfileDesktop,
                    switchToNormalMode = false
                )
                syncFlowsFromCoordinator(snap)
                sessionPersistenceController.markRestorationCompleted()
                NovaDiagnostics.logSessionDebug(
                    title = "Session restoration fallback",
                    detail = "profile=$effectiveProfileId | ${reconciled.summaryReason}"
                )
            }

            replayPendingExternalViewUrls()
        }
    }

    private fun replayPendingExternalViewUrls() {
        val pending = synchronized(pendingExternalViewUrls) {
            if (pendingExternalViewUrls.isEmpty()) emptyList()
            else pendingExternalViewUrls.toList().also { pendingExternalViewUrls.clear() }
        }
        pending.forEach { url ->
            createNewTab(isIncognito = false, initialUrl = url, switchToTab = true)
        }
    }

    fun registerExternalIntentLauncher(launcher: (Intent) -> Unit) {
        externalIntentLauncher = launcher
    }

    fun registerUnknownSourcesLauncher(launcher: (Intent) -> Unit) {
        unknownSourcesPermissionLauncher = launcher
    }

    fun registerFileChooserLauncher(launcher: (acceptTypes: Array<String>, allowMultiple: Boolean) -> Unit) {
        fileChooserLauncher = launcher
    }

    fun registerOsPermissionLauncher(launcher: (permission: String) -> Unit) {
        osPermissionLauncher = launcher
        pumpNextOsPermissionRequest()
    }

    fun clearActivityLaunchers() {
        externalIntentLauncher = null
        unknownSourcesPermissionLauncher = null
        fileChooserLauncher = null
        osPermissionLauncher = null
        val pendingCallback = activeOsPermissionCallback
        activeOsPermissionCallback = null
        pendingCallback?.invoke(false)
    }

    fun resolveOsPermissionResult(granted: Boolean) {
        val callback = activeOsPermissionCallback
        activeOsPermissionCallback = null
        callback?.invoke(granted)
        pumpNextOsPermissionRequest()
    }

    private fun requestOsRuntimePermission(permission: String, onResult: (Boolean) -> Unit) {
        val alreadyGranted = androidx.core.content.ContextCompat.checkSelfPermission(
            getApplication(),
            permission
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        if (alreadyGranted) {
            onResult(true)
            return
        }
        val launcher = osPermissionLauncher
        if (launcher == null) {
            // Fail closed when Activity launcher is unavailable
            onResult(false)
            return
        }
        osPermissionQueue.addLast(permission to onResult)
        pumpNextOsPermissionRequest()
    }

    private fun pumpNextOsPermissionRequest() {
        if (activeOsPermissionCallback != null) return
        if (osPermissionQueue.isEmpty()) return
        val (perm, onResult) = osPermissionQueue.removeFirst()
        val alreadyGranted = androidx.core.content.ContextCompat.checkSelfPermission(
            getApplication(),
            perm
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        if (alreadyGranted) {
            onResult(true)
            pumpNextOsPermissionRequest()
            return
        }
        val launcher = osPermissionLauncher
        if (launcher == null) {
            onResult(false)
            pumpNextOsPermissionRequest()
            return
        }
        activeOsPermissionCallback = onResult
        runCatching { launcher(perm) }.onFailure {
            activeOsPermissionCallback = null
            onResult(false)
            pumpNextOsPermissionRequest()
        }
    }

    fun resolveFileChooserResult(uris: Array<Uri>?) {
        val cb = pendingFilePathCallback
        pendingFilePathCallback = null
        cb?.onReceiveValue(uris)
    }

    fun getActiveTab(): TabSession = sessionCoordinator.getActiveTab()

    fun unlockApp() {
        _uiState.update { it.copy(isAppLocked = false) }
    }

    fun unlockPrivateSession() {
        _uiState.update { it.copy(isPrivateSessionUnlocked = true, isAuthenticatingPrivateTabs = false) }
    }

    fun lockPrivateSession() {
        _uiState.update { it.copy(isPrivateSessionUnlocked = false) }
    }

    fun beginPrivateTabAuth() {
        _uiState.update { it.copy(isAuthenticatingPrivateTabs = true) }
    }

    fun finishPrivateTabAuth(success: Boolean) {
        _uiState.update {
            it.copy(
                isAuthenticatingPrivateTabs = false,
                isPrivateSessionUnlocked = if (success) true else it.isPrivateSessionUnlocked
            )
        }
    }

    fun setViewingPrivateTabOverview(viewing: Boolean) {
        val wasViewing = _uiState.value.isViewingPrivateTabOverview
        if (wasViewing != viewing) {
            if (wasViewing && !viewing) {
                relockPrivateSessionIfEnabled()
                val snap = sessionCoordinator.currentSnapshot()
                if (snap.privateSession.tabs.isEmpty()) {
                    if (snap.activeMode == BrowsingSessionMode.PRIVATE) {
                        syncFlowsFromCoordinator(sessionCoordinator.exitPrivateBrowsingToNormal())
                    }
                    cleanupEmptyPrivateSessionResources()
                }
            }
            val snap = sessionCoordinator.currentSnapshot()
            _uiState.update {
                it.copy(
                    isViewingPrivateTabOverview = viewing,
                    isTopicGroupingActive = if (viewing) snap.privateSession.isTopicGroupingActive else snap.normal.isTopicGroupingActive,
                    recentlyClosedTab = if (viewing) snap.privateSession.recentlyClosedTab else snap.normal.recentlyClosedTab
                )
            }
        }
    }

    private fun relockPrivateSessionIfEnabled() {
        if (settings.value.privateTabLockEnabled && !_uiState.value.isAuthenticatingPrivateTabs) {
            _uiState.update { it.copy(isPrivateSessionUnlocked = false) }
        }
    }

    private fun cleanupEmptyPrivateSessionResources() {
        privateClipboardStore.wipeAll()
        sitePermissionManager.clearPrivateSessionPermissions()
        automationEngine.onPrivateSessionEnded()
    }

    fun expandOmnibox() {
        _uiState.update { it.copy(isOmniboxCollapsed = false) }
        webViewPool.resetScrollCollapseState(_activeTabId.value)
    }

    fun openControlCenter() {
        refreshActiveSiteCookieInspection()
        _uiState.update {
            it.copy(
                isControlCenterVisible = true,
                isOmniboxFocused = false,
                isOmniboxCollapsed = false
            )
        }
    }

    fun dismissControlCenter() {
        _uiState.update { it.copy(isControlCenterVisible = false) }
    }

    fun openTabOverviewSheet() {
        var snap = sessionCoordinator.currentSnapshot()
        val active = snap.activeTab
        if (!active.isHomePage) {
            val thumb = webViewPool.captureThumbnail(active.id)
            if (thumb != null) {
                updateTab(active.id) { it.copy(thumbnail = thumb) }
                persistAndTrimThumbnailIfNormal(active.id, active.isIncognito, active.profileId, thumb)
            }
            snap = sessionCoordinator.currentSnapshot()
        }
        hydrateOverviewThumbnailsFromDisk(snap.normal.tabs)
        val viewingPrivate = snap.activeMode == BrowsingSessionMode.PRIVATE
        _uiState.update {
            it.copy(
                isTabOverviewSheetVisible = true,
                isControlCenterVisible = false,
                isOmniboxFocused = false,
                isOmniboxCollapsed = false,
                isEditingFavorites = false,
                isViewingPrivateTabOverview = viewingPrivate,
                isTopicGroupingActive = if (viewingPrivate) snap.privateSession.isTopicGroupingActive else snap.normal.isTopicGroupingActive,
                recentlyClosedTab = if (viewingPrivate) snap.privateSession.recentlyClosedTab else snap.normal.recentlyClosedTab
            )
        }
    }

    fun dismissTabOverviewSheet() {
        var snap = sessionCoordinator.currentSnapshot()
        if (snap.privateSession.tabs.isEmpty()) {
            if (snap.activeMode == BrowsingSessionMode.PRIVATE) {
                snap = sessionCoordinator.exitPrivateBrowsingToNormal()
                syncFlowsFromCoordinator(snap)
            }
            cleanupEmptyPrivateSessionResources()
            relockPrivateSessionIfEnabled()
        } else if (!snap.activeTab.isIncognito) {
            relockPrivateSessionIfEnabled()
        }
        _uiState.update {
            it.copy(
                isTabOverviewSheetVisible = false,
                isViewingPrivateTabOverview = false
            )
        }
        syncUiSessionMirrors(sessionCoordinator.currentSnapshot())
    }

    fun getAdjacentTabInActiveSession(delta: Int): TabSession? {
        if (delta == 0) return null
        val snap = sessionCoordinator.currentSnapshot()
        val sessionTabs = snap.activeSessionTabs
        if (sessionTabs.size <= 1) return null
        val currentIdx = sessionTabs.indexOfFirst { it.id == snap.activeTabId }
        if (currentIdx < 0) return null
        return sessionTabs.getOrNull(currentIdx + delta)
    }

    fun switchToAdjacentTabInActiveSession(delta: Int): Boolean {
        val target = getAdjacentTabInActiveSession(delta) ?: return false
        switchToTab(target.id)
        return true
    }

    fun navigateToScreen(screen: NovaScreen) {
        var snap = sessionCoordinator.currentSnapshot()
        if (screen == NovaScreen.TAB_OVERVIEW) {
            val active = snap.activeTab
            if (!active.isHomePage) {
                val thumb = webViewPool.captureThumbnail(active.id)
                if (thumb != null) {
                    updateTab(active.id) { it.copy(thumbnail = thumb) }
                    persistAndTrimThumbnailIfNormal(active.id, active.isIncognito, active.profileId, thumb)
                }
                snap = sessionCoordinator.currentSnapshot()
            }
            hydrateOverviewThumbnailsFromDisk(snap.normal.tabs)
            navigationHistory.push(NavDestination.TabOverview)
            val viewingPrivate = snap.activeMode == BrowsingSessionMode.PRIVATE
            _uiState.update {
                it.copy(
                    currentScreen = screen,
                    navigationDepth = navigationHistory.depth(),
                    selectedSettingsCategory = null,
                    highlightedSettingKey = null,
                    settingsSearchQuery = "",
                    isOmniboxFocused = false,
                    isControlCenterVisible = false,
                    isTabOverviewSheetVisible = false,
                    isOmniboxCollapsed = false,
                    isEditingFavorites = false,
                    isViewingPrivateTabOverview = viewingPrivate,
                    isTopicGroupingActive = if (viewingPrivate) snap.privateSession.isTopicGroupingActive else snap.normal.isTopicGroupingActive,
                    recentlyClosedTab = if (viewingPrivate) snap.privateSession.recentlyClosedTab else snap.normal.recentlyClosedTab
                )
            }
            return
        }
        if (screen == NovaScreen.DOWNLOADS || screen == NovaScreen.SETTINGS) {
            refreshStorageTelemetry()
        }
        if (screen == NovaScreen.SECURITY_DASHBOARD) {
            refreshActiveSiteCookieInspection()
        }
        if (screen == NovaScreen.BROWSER) {
            navigationHistory.resetToBrowser()
            if (snap.privateSession.tabs.isEmpty()) {
                if (snap.activeMode == BrowsingSessionMode.PRIVATE) {
                    snap = sessionCoordinator.exitPrivateBrowsingToNormal()
                    syncFlowsFromCoordinator(snap)
                }
                cleanupEmptyPrivateSessionResources()
                relockPrivateSessionIfEnabled()
            } else if (!snap.activeTab.isIncognito) {
                relockPrivateSessionIfEnabled()
            }
            _uiState.update {
                it.copy(
                    currentScreen = NovaScreen.BROWSER,
                    navigationDepth = navigationHistory.depth(),
                    selectedSettingsCategory = null,
                    highlightedSettingKey = null,
                    settingsSearchQuery = "",
                    isOmniboxFocused = false,
                    isControlCenterVisible = false,
                    isTabOverviewSheetVisible = false,
                    isOmniboxCollapsed = false,
                    isViewingPrivateTabOverview = false,
                    omniboxQuery = snap.activeTab.url
                )
            }
            syncUiSessionMirrors(sessionCoordinator.currentSnapshot())
            scheduledRefreshController.reEvaluateAll()
            return
        }

        val dest = NavigationHistoryManager.fromScreen(screen)
        navigationHistory.push(dest)
        val active = snap.activeTab
        if (active.isIncognito || _uiState.value.isViewingPrivateTabOverview) {
            relockPrivateSessionIfEnabled()
        }
        val settingsDest = dest as? NavDestination.Settings
        _uiState.update {
            it.copy(
                currentScreen = screen,
                navigationDepth = navigationHistory.depth(),
                selectedSettingsCategory = settingsDest?.category,
                highlightedSettingKey = settingsDest?.highlightedKey,
                settingsSearchQuery = if (screen == NovaScreen.SETTINGS) it.settingsSearchQuery else "",
                isOmniboxFocused = false,
                isControlCenterVisible = false,
                isTabOverviewSheetVisible = false,
                isOmniboxCollapsed = false,
                isEditingFavorites = false,
                isViewingPrivateTabOverview = false
            )
        }
        syncUiSessionMirrors(sessionCoordinator.currentSnapshot())
        scheduledRefreshController.reEvaluateAll()
    }

    fun selectSettingsCategory(category: SettingsCategory?, highlightedSettingKey: String? = null) {
        if (category == SettingsCategory.DOWNLOADS || category == SettingsCategory.ADVANCED) {
            refreshStorageTelemetry()
        }
        if (category != null && navigationHistory.current() !is NavDestination.Settings) {
            navigationHistory.push(NavDestination.Settings())
        }
        navigationHistory.push(NavDestination.Settings(category, highlightedSettingKey))
        _uiState.update {
            it.copy(
                currentScreen = NovaScreen.SETTINGS,
                navigationDepth = navigationHistory.depth(),
                selectedSettingsCategory = category,
                highlightedSettingKey = highlightedSettingKey
            )
        }
    }

    fun updateSettingsSearchQuery(query: String) {
        _uiState.update { it.copy(settingsSearchQuery = query) }
    }

    fun navigateBackInApp(): Boolean {
        val state = _uiState.value
        if (state.fullscreenCustomView != null) {
            exitFullscreenVideo()
            return true
        }
        if (state.linkPreviewState != null) {
            dismissSmartLinkPreview()
            return true
        }
        if (state.quickTranslationState != null) {
            dismissQuickTranslation()
            return true
        }
        if (state.qrShareUrl != null) {
            dismissQrShareDialog()
            return true
        }
        if (state.screenshotCaptureProgress != null) {
            cancelFullPageCapture()
            return true
        }
        if (state.screenshotPreview != null) {
            discardPreviewScreenshot()
            return true
        }
        if (state.pendingHighlightSelection != null) {
            dismissHighlightComposer()
            return true
        }
        if (state.isScheduledRefreshDialogVisible) {
            dismissScheduledRefreshDialog()
            return true
        }
        if (state.isClipboardSheetVisible) {
            dismissClipboardSheet()
            return true
        }
        if (state.isImageSearchDialogVisible) {
            dismissImageSearchDialog()
            return true
        }
        if (state.isPageComparisonVisible) {
            dismissPageComparison()
            return true
        }
        if (state.isTabTimelineSheetVisible) {
            dismissTabTimelineSheet()
            return true
        }
        if (state.isProfilesDialogVisible) {
            dismissProfilesDialog()
            return true
        }
        if (state.isSearchShortcutsDialogVisible) {
            dismissSearchShortcutsDialog()
            return true
        }
        if (state.isSiteDesktopRulesDialogVisible) {
            dismissSiteDesktopRulesDialog()
            return true
        }
        if (state.isIntelligenceSheetVisible) {
            dismissPageIntelligenceSheet()
            return true
        }
        if (state.isTranslateSheetVisible) {
            _uiState.update { it.copy(isTranslateSheetVisible = false) }
            return true
        }
        if (state.pendingDownload != null) {
            dismissPendingDownload()
            return true
        }
        if (state.pendingPermissionPrompt != null) {
            dismissPermissionPrompt()
            return true
        }
        if (state.isOmniboxFocused) {
            _uiState.update { it.copy(isOmniboxFocused = false) }
            return true
        }
        if (state.isControlCenterVisible) {
            dismissControlCenter()
            return true
        }
        if (state.isUpdateSheetVisible) {
            dismissUpdateSheet()
            return true
        }
        if (state.isTabOverviewSheetVisible) {
            dismissTabOverviewSheet()
            return true
        }
        if (state.isFindInPageVisible) {
            closeFindInPage()
            return true
        }
        val activeBeforePop = getActiveTab()
        if (state.currentScreen == NovaScreen.BROWSER && activeBeforePop.isHomePage && state.isEditingFavorites) {
            _uiState.update { it.copy(isEditingFavorites = false) }
            return true
        }
        val previousDest = navigationHistory.pop()
        if (previousDest != null) {
            var snap = sessionCoordinator.currentSnapshot()
            if (state.currentScreen == NovaScreen.TAB_OVERVIEW &&
                previousDest is NavDestination.Browser &&
                snap.activeMode == BrowsingSessionMode.PRIVATE &&
                snap.privateSession.tabs.isEmpty()
            ) {
                snap = sessionCoordinator.exitPrivateBrowsingToNormal()
                syncFlowsFromCoordinator(snap)
                cleanupEmptyPrivateSessionResources()
                relockPrivateSessionIfEnabled()
            } else {
                if (snap.privateSession.tabs.isEmpty()) {
                    cleanupEmptyPrivateSessionResources()
                }
                if ((previousDest is NavDestination.Browser && !snap.activeTab.isIncognito) ||
                    (previousDest !is NavDestination.Browser && previousDest !is NavDestination.TabOverview)
                ) {
                    relockPrivateSessionIfEnabled()
                }
            }
            if (previousDest.screen == NovaScreen.DOWNLOADS || previousDest.screen == NovaScreen.SETTINGS) {
                refreshStorageTelemetry()
            }
            val settingsDest = previousDest as? NavDestination.Settings
            val viewingPrivate = previousDest is NavDestination.TabOverview &&
                snap.activeMode == BrowsingSessionMode.PRIVATE
            _uiState.update {
                it.copy(
                    currentScreen = previousDest.screen,
                    navigationDepth = navigationHistory.depth(),
                    selectedSettingsCategory = settingsDest?.category,
                    highlightedSettingKey = settingsDest?.highlightedKey,
                    settingsSearchQuery = if (previousDest is NavDestination.Settings) it.settingsSearchQuery else "",
                    isOmniboxFocused = false,
                    isViewingPrivateTabOverview = viewingPrivate,
                    omniboxQuery = if (previousDest is NavDestination.Browser) snap.activeTab.url else it.omniboxQuery
                )
            }
            syncUiSessionMirrors(snap)
            return true
        }
        val active = getActiveTab()
        if (active.isReaderMode) {
            updateTab(active.id) { it.copy(isReaderMode = false) }
            return true
        }
        if (!active.isHomePage) {
            val wv = webViewPool.getExistingWebView(active.id, active.isIncognito)
            if (wv != null && wv.canGoBack()) {
                wv.goBack()
                return true
            } else {
                goHomeInActiveTab()
                return true
            }
        }
        return false
    }

    fun loadInputInActiveTab(rawInput: String) {
        val currentSettings = settings.value
        val activeSearchEngine = activeProfileSearchEngine() ?: currentSettings.searchEngine
        val targetUrl = BrowserUrlUtils.resolveInputToUrl(
            rawInput = rawInput,
            searchEngine = activeSearchEngine,
            shortcuts = currentSettings.searchShortcuts
        )
        if (targetUrl.isBlank()) {
            if (rawInput.isNotBlank()) {
                NovaDiagnostics.log(
                    category = DiagnosticCategory.NAVIGATION_ERROR,
                    severity = DiagnosticSeverity.WARNING,
                    title = "Empty or invalid omnibox input",
                    detail = "Input could not be resolved to a valid URL or search query."
                )
            }
            return
        }
        loadUrlInTab(getActiveTab().id, targetUrl)
        navigationHistory.resetToBrowser()
        _uiState.update {
            it.copy(
                currentScreen = NovaScreen.BROWSER,
                navigationDepth = navigationHistory.depth(),
                selectedSettingsCategory = null,
                highlightedSettingKey = null,
                isOmniboxFocused = false,
                isControlCenterVisible = false,
                isTabOverviewSheetVisible = false,
                isOmniboxCollapsed = false,
                isEditingFavorites = false,
                omniboxQuery = targetUrl,
                suggestions = emptyList()
            )
        }
    }

    fun loadUrlInTab(tabId: String, rawUrl: String, isStartupRestore: Boolean = false) {
        val trimmed = rawUrl.trim()
        val url = if (settings.value.trackerProtectionEnabled) {
            PrivacyUrlCleaner.cleanUrl(trimmed)
        } else {
            trimmed
        }
        if (url.isBlank()) return
        if (!BrowserUrlUtils.isAllowedWebUrl(url)) {
            NovaDiagnostics.log(
                category = DiagnosticCategory.NAVIGATION_ERROR,
                severity = DiagnosticSeverity.WARNING,
                title = "Blocked unsupported URL navigation",
                detail = "Host=${NovaDiagnostics.sanitizeUrlHost(url)}"
            )
            updateTab(tabId) {
                it.copy(
                    isHomePage = false,
                    isLoading = false,
                    networkError = "Unsupported or malformed web address."
                )
            }
            return
        }

        val navToken = navSeqByTab.compute(tabId) { _, prev -> (prev ?: 0L) + 1L } ?: 1L
        userDismissedMediaByTab.remove(tabId)
        val mediaReset = MediaPlaybackPolicy.applyLifecycleReset(MediaTransitionEvent.PAGE_STARTED)

        val targetTab = sessionCoordinator.findTab(tabId)
        val resolvedDesktop = resolveDesktopModeForUrl(url, targetTab?.desktopOverride)
        updateTab(tabId) {
            val (nextTimeline, nextIdx) = if (!isStartupRestore) {
                TabTimelineHelper.recordNavigation(
                    current = it.timeline,
                    currentIndex = it.timelineIndex,
                    url = url,
                    title = it.title
                )
            } else {
                it.timeline to it.timelineIndex
            }
            it.copy(
                isHomePage = false,
                url = url,
                isLoading = true,
                progress = 10,
                isDesktopMode = resolvedDesktop,
                sslErrorMessage = null,
                networkError = null,
                pendingSafeBrowsingUrl = null,
                pendingHttpUrl = null,
                securityCheckStatus = SecurityCheckStatus.CHECKING,
                securityReason = null,
                originalUrlBeforeTranslate = null,
                isTranslated = false,
                isMediaPlaying = mediaReset.isMediaPlaying,
                hasActiveMediaSession = mediaReset.hasActiveMediaSession,
                hasVideoElement = mediaReset.hasVideoElement,
                playbackRate = mediaReset.playbackRate,
                isReaderMode = false,
                isSuspended = false,
                isRendererCrashed = false,
                siteThemeColorArgb = null,
                hasAuthoritativeThemeColor = false,
                timeline = nextTimeline,
                timelineIndex = nextIdx,
                lastActiveAt = System.currentTimeMillis()
            )
        }
        if (tabId == _activeTabId.value) {
            _uiState.update { it.copy(isOmniboxCollapsed = false) }
        }
        if (!isStartupRestore && targetTab != null && !targetTab.isIncognito) {
            hasUserMutatedNormalSession = true
            scheduleDebouncedSessionPersist("load_url")
        }
        stopMediaServiceIfNothingPlaying()

        val currentSettingsSnapshot = settings.value
        val isIncognito = targetTab?.isIncognito == true
        val fastResult = safeBrowsingChecker.checkLocalFast(
            url = url,
            safeBrowsingEnabled = currentSettingsSnapshot.safeBrowsingEnabled,
            httpsOnlyWarning = currentSettingsSnapshot.httpsOnlyWarning,
            isMainFrame = true,
            isIncognito = isIncognito
        )
        if (fastResult != null) {
            applySafeBrowsingResultAndProceed(tabId, url, navToken, fastResult, currentSettingsSnapshot)
            return
        }

        viewModelScope.launch {
            val result = safeBrowsingChecker.checkUrl(
                url = url,
                safeBrowsingEnabled = settings.value.safeBrowsingEnabled,
                isMainFrame = true,
                isIncognito = isIncognito
            )
            if (navSeqByTab[tabId] != navToken) return@launch
            if (sessionCoordinator.findTab(tabId) == null) return@launch
            applySafeBrowsingResultAndProceed(tabId, url, navToken, result, settings.value)
        }
    }

    private fun applySafeBrowsingResultAndProceed(
        tabId: String,
        url: String,
        navToken: Long,
        result: com.example.security.SafeBrowsingResult,
        currentSettings: BrowserSettings
    ) {
        if (navSeqByTab[tabId] != navToken) return
        val tab = sessionCoordinator.findTab(tabId) ?: return

        if (result.checkedAtMillis - lastPersistedSecurityCheckTimestamp >= 30_000L) {
            pendingSecurityCheckTimestamp = result.checkedAtMillis
            scheduleCoalescedStatsFlush()
        }

        updateTab(tabId) {
            it.copy(
                securityCheckStatus = result.status,
                detectionSource = result.source,
                securityReason = result.reason,
                securityRiskLevel = result.riskLevel,
                isIdn = result.isIdn,
                decodedUnicodeHost = result.decodedUnicodeHost
            )
        }

        if (result.status == SecurityCheckStatus.WARNING_MALICIOUS) {
            if (result.riskLevel == SecurityRiskLevel.DANGEROUS) {
                viewModelScope.launch { settingsRepository.incrementDangerousUrlsBlocked() }
            }
            recordSecurityEvent(
                url = url,
                riskLevel = result.riskLevel,
                isSubresource = false,
                reason = result.reason ?: "Deceptive or malicious website blocked"
            )
            updateTab(tabId) {
                it.copy(
                    isLoading = false,
                    pendingSafeBrowsingUrl = url,
                    pendingSafeBrowsingReason = result.reason,
                    pendingRiskLevel = result.riskLevel,
                    pendingDecodedHost = result.decodedUnicodeHost,
                    pendingOriginalHost = result.originalHost
                )
            }
            return
        }

        if (result.status == SecurityCheckStatus.WARNING_INSECURE_HTTP && currentSettings.httpsOnlyWarning) {
            updateTab(tabId) { it.copy(isLoading = false, pendingHttpUrl = url) }
            return
        }

        val compat = resolveCompatibilityForUrl(url, tab.desktopOverride)
        webViewPool.getOrCreateWebView(
            tabId = tabId,
            isIncognito = tab.isIncognito,
            isDesktopMode = compat.isDesktopLayout,
            profileId = tab.profileId
        )?.let { wv ->
            webViewPool.applyCompatibilityConfig(tabId, wv, compat)
        }
        webViewPool.safeLoadUrl(tabId, url, tab.isIncognito, compat.isDesktopLayout, profileId = tab.profileId)
        maybeAutoSuspendInactiveTabs(tab.isIncognito, tabId)
        scheduledRefreshController.reEvaluateAll()
    }

    fun cancelUnsafeNavigation(tabId: String) {
        val target = sessionCoordinator.findTab(tabId)
        updateTab(tabId) {
            it.copy(
                pendingSafeBrowsingUrl = null,
                pendingSafeBrowsingReason = null,
                pendingRiskLevel = SecurityRiskLevel.TRUSTED,
                pendingDecodedHost = null,
                pendingOriginalHost = null,
                pendingHttpUrl = null,
                sslErrorMessage = null,
                isHomePage = it.url.isBlank()
            )
        }
        val wv = webViewPool.getExistingWebView(tabId, target?.isIncognito)
        if (wv != null && wv.canGoBack()) {
            wv.goBack()
        } else {
            goHomeInActiveTab()
        }
    }

    fun proceedSuspiciousOnce(tabId: String, url: String) {
        val tab = sessionCoordinator.findTab(tabId) ?: return
        if (tab.pendingRiskLevel != SecurityRiskLevel.SUSPICIOUS || tab.pendingSafeBrowsingUrl != url) {
            return
        }
        webViewPool.allowSuspiciousOnce(url)
        updateTab(tabId) {
            it.copy(
                pendingSafeBrowsingUrl = null,
                pendingSafeBrowsingReason = null,
                pendingRiskLevel = SecurityRiskLevel.TRUSTED,
                pendingDecodedHost = null,
                pendingOriginalHost = null,
                isLoading = true
            )
        }
        webViewPool.safeLoadUrl(tabId, url, tab.isIncognito, tab.isDesktopMode, profileId = tab.profileId)
    }

    fun recordSecurityEvent(
        url: String,
        riskLevel: SecurityRiskLevel,
        isSubresource: Boolean,
        reason: String
    ) {
        val parsedHost = runCatching { Uri.parse(url).host.orEmpty() }.getOrDefault("")
        val idn = IdnSecurityEngine.analyzeHost(parsedHost)
        val event = SecurityEventItem(
            url = url,
            host = parsedHost.ifBlank { url },
            decodedHost = if (idn.isIdn) idn.unicodeHost else null,
            riskLevel = riskLevel,
            isSubresource = isSubresource,
            reason = reason
        )
        _securityEvents.update { current ->
            listOf(event) + current.take(29)
        }
    }

    fun clearSecurityEvents() {
        _securityEvents.value = emptyList()
    }

    fun proceedInsecureHttpOnce(tabId: String, url: String) {
        webViewPool.allowHttpOnce(url)
        updateTab(tabId) { it.copy(pendingHttpUrl = null, isLoading = true) }
        val tab = sessionCoordinator.findTab(tabId) ?: return
        webViewPool.safeLoadUrl(tabId, url, tab.isIncognito, tab.isDesktopMode, profileId = tab.profileId)
    }

    fun upgradeHttpToHttps(tabId: String, httpUrl: String) {
        val httpsUrl = httpUrl.replaceFirst("http://", "https://", ignoreCase = true)
        loadUrlInTab(tabId, httpsUrl)
    }

    fun goHomeInActiveTab() {
        val tab = getActiveTab()
        val configuredHome = settings.value.homepageUrl
        if (configuredHome.isNotBlank() && !configuredHome.equals("nova://home", ignoreCase = true)) {
            loadUrlInTab(tab.id, configuredHome)
            return
        }
        navSeqByTab.compute(tab.id) { _, prev -> (prev ?: 0L) + 1L }
        if (_uiState.value.fullscreenCustomView != null) {
            exitFullscreenVideo()
        }
        userDismissedMediaByTab.remove(tab.id)
        val mediaReset = MediaPlaybackPolicy.applyLifecycleReset(MediaTransitionEvent.GO_HOME)
        webViewPool.getExistingWebView(tab.id, tab.isIncognito)?.stopLoading()
        updateTab(tab.id) {
            it.copy(
                isHomePage = true,
                url = "",
                title = if (it.isIncognito) "Private Tab" else "New Tab",
                isLoading = false,
                progress = 0,
                isMediaPlaying = mediaReset.isMediaPlaying,
                hasActiveMediaSession = mediaReset.hasActiveMediaSession,
                hasVideoElement = mediaReset.hasVideoElement,
                playbackRate = mediaReset.playbackRate,
                sslErrorMessage = null,
                networkError = null,
                pendingSafeBrowsingUrl = null,
                pendingHttpUrl = null,
                isReaderMode = false,
                isRendererCrashed = false,
                siteThemeColorArgb = null,
                hasAuthoritativeThemeColor = false
            )
        }
        stopMediaServiceIfNothingPlaying()
        navigationHistory.resetToBrowser()
        _uiState.update {
            it.copy(
                omniboxQuery = "",
                currentScreen = NovaScreen.BROWSER,
                navigationDepth = navigationHistory.depth(),
                selectedSettingsCategory = null,
                highlightedSettingKey = null,
                isControlCenterVisible = false,
                isTabOverviewSheetVisible = false,
                isOmniboxCollapsed = false
            )
        }
        if (!tab.isIncognito) {
            hasUserMutatedNormalSession = true
            normalSessionStore.deleteTabArtifacts(tab.id, profileId = tab.profileId)
            persistNormalSessionNow("go_home")
        }
        scheduledRefreshController.reEvaluateAll()
    }

    fun createNewTab(
        isIncognito: Boolean = false,
        initialUrl: String? = null,
        switchToTab: Boolean = true
    ) {
        val current = getActiveTab()
        if (!current.isHomePage) {
            val thumb = webViewPool.captureThumbnail(current.id)
            if (thumb != null) {
                updateTab(current.id) { it.copy(thumbnail = thumb) }
                persistAndTrimThumbnailIfNormal(current.id, current.isIncognito, current.profileId, thumb)
            }
            if (!current.isIncognito) {
                captureNormalWebViewStateAsync(current.id, current.profileId)
            }
        }
        val effectiveDesktopDefault = activeProfile.value?.desktopModeDefault ?: settings.value.desktopModeDefault
        val (newTab, snap) = sessionCoordinator.createTab(
            isIncognito = isIncognito,
            isDesktopMode = effectiveDesktopDefault,
            switchToTab = switchToTab,
            profileId = currentActiveProfileId()
        )
        syncFlowsFromCoordinator(snap)

        if (switchToTab) {
            if (!isIncognito) {
                relockPrivateSessionIfEnabled()
            }
            webViewPool.pauseInactiveTabs(newTab.id, settings.value.backgroundMediaPlayback)
            navigationHistory.resetToBrowser()
            _uiState.update {
                it.copy(
                    currentScreen = NovaScreen.BROWSER,
                    navigationDepth = navigationHistory.depth(),
                    selectedSettingsCategory = null,
                    highlightedSettingKey = null,
                    omniboxQuery = initialUrl.orEmpty(),
                    isOmniboxFocused = false,
                    isControlCenterVisible = false,
                    isTabOverviewSheetVisible = false,
                    isOmniboxCollapsed = false,
                    isViewingPrivateTabOverview = false
                )
            }
        }
        if (!initialUrl.isNullOrBlank()) {
            loadUrlInTab(newTab.id, initialUrl)
        }
        val protectedSessionTabId = if (isIncognito) {
            snap.privateSession.activeTabId ?: newTab.id
        } else {
            snap.normal.activeTabId
        }
        maybeAutoSuspendInactiveTabs(isIncognito, protectedSessionTabId)
        if (!isIncognito) {
            hasUserMutatedNormalSession = true
            persistNormalSessionNow("create_tab")
        }
    }

    fun switchToTab(tabId: String) {
        val current = getActiveTab()
        if (current.id != tabId && !current.isHomePage) {
            val thumb = webViewPool.captureThumbnail(current.id)
            if (thumb != null) {
                updateTab(current.id) { it.copy(thumbnail = thumb) }
                persistAndTrimThumbnailIfNormal(current.id, current.isIncognito, current.profileId, thumb)
            }
            if (!current.isIncognito) {
                captureNormalWebViewStateAsync(current.id, current.profileId)
            }
        }
        val target = sessionCoordinator.switchToTab(tabId) ?: return
        val snapAfterSwitch = sessionCoordinator.currentSnapshot()
        syncFlowsFromCoordinator(snapAfterSwitch)

        if (snapAfterSwitch.privateSession.tabs.isEmpty()) {
            cleanupEmptyPrivateSessionResources()
        }
        if (!target.isIncognito) {
            relockPrivateSessionIfEnabled()
            if (automationEngine.state.value.isIncognito) {
                automationEngine.onPrivateSessionEnded()
            }
        }
        if (target.isSuspended && !target.isHomePage && target.url.isNotBlank()) {
            updateTab(tabId) { it.copy(isSuspended = false) }
            restoreTabStateOrLoad(target, isStartupRestore = true)
        }
        webViewPool.resetScrollCollapseState(tabId)
        webViewPool.pauseInactiveTabs(tabId, settings.value.backgroundMediaPlayback)
        navigationHistory.resetToBrowser()
        _uiState.update {
            it.copy(
                currentScreen = NovaScreen.BROWSER,
                navigationDepth = navigationHistory.depth(),
                selectedSettingsCategory = null,
                highlightedSettingKey = null,
                omniboxQuery = target.url,
                isOmniboxFocused = false,
                isControlCenterVisible = false,
                isTabOverviewSheetVisible = false,
                isOmniboxCollapsed = false,
                isViewingPrivateTabOverview = false
            )
        }
        if (!target.isIncognito) {
            hasUserMutatedNormalSession = true
            persistNormalSessionNow("switch_tab")
        }
        scheduledRefreshController.reEvaluateAll()
    }

    fun closeTab(tabId: String) {
        sitePermissionManager.cancelRequestsForTab(tabId)
        scheduledRefreshController.cancelTab(tabId)
        automationEngine.onTabClosed(tabId)
        val outcome = sessionCoordinator.closeTab(tabId) ?: return
        val closedIsIncognito = outcome.closedTab.isIncognito

        if (outcome.closedWasActiveOverall && _uiState.value.fullscreenCustomView != null) {
            exitFullscreenVideo()
        }
        navSeqByTab.remove(tabId)
        userDismissedMediaByTab.remove(tabId)

        if (!closedIsIncognito) {
            normalUndoTabTimerJob?.cancel()
        } else {
            privateUndoTabTimerJob?.cancel()
        }

        // Destroy any evicted previous undo WebViews strictly within the same session
        outcome.evictedUndoTabs.forEach { evicted ->
            webViewPool.destroyTab(evicted.id, evicted.isIncognito, outcome.remainingPrivateCount)
            if (!evicted.isIncognito) {
                normalSessionStore.deleteTabArtifacts(evicted.id, profileId = evicted.profileId)
            }
        }
        if (outcome.destroyClosedImmediately) {
            webViewPool.destroyTab(
                outcome.closedTab.id,
                outcome.closedTab.isIncognito,
                outcome.remainingPrivateCount
            )
            if (!outcome.closedTab.isIncognito) {
                normalSessionStore.deleteTabArtifacts(outcome.closedTab.id, profileId = outcome.closedTab.profileId)
            }
        }

        syncFlowsFromCoordinator(outcome.snapshot)

        if (!closedIsIncognito) {
            hasUserMutatedNormalSession = true
            val snap = outcome.snapshot
            if (outcome.sessionBecameEmpty && outcome.closedWasActiveOverall) {
                relockPrivateSessionIfEnabled()
                navigationHistory.resetToBrowser()
                _uiState.update {
                    it.copy(
                        currentScreen = NovaScreen.BROWSER,
                        navigationDepth = navigationHistory.depth(),
                        selectedSettingsCategory = null,
                        highlightedSettingKey = null,
                        omniboxQuery = "",
                        isOmniboxCollapsed = false,
                        isViewingPrivateTabOverview = false
                    )
                }
            } else if (outcome.closedWasActiveOverall) {
                val nextActive = snap.normal.activeTab
                _uiState.update { it.copy(omniboxQuery = nextActive.url, isOmniboxCollapsed = false) }
                if (nextActive.isSuspended && !nextActive.isHomePage && nextActive.url.isNotBlank()) {
                    updateTab(nextActive.id) { it.copy(isSuspended = false) }
                    restoreTabStateOrLoad(nextActive, isStartupRestore = true)
                }
                webViewPool.pauseInactiveTabs(nextActive.id, settings.value.backgroundMediaPlayback)
            } else {
                webViewPool.pauseInactiveTabs(snap.activeTabId, settings.value.backgroundMediaPlayback)
            }

            if (!outcome.destroyClosedImmediately) {
                normalUndoTabTimerJob = viewModelScope.launch {
                    delay(5500L)
                    finalizePendingClosedTab(forIncognito = false)
                }
            }
            persistNormalSessionNow("close_tab")
        } else {
            val snap = outcome.snapshot
            if (outcome.sessionBecameEmpty) {
                cleanupEmptyPrivateSessionResources()
                relockPrivateSessionIfEnabled()
                if (_uiState.value.currentScreen == NovaScreen.BROWSER &&
                    snap.activeMode == BrowsingSessionMode.PRIVATE
                ) {
                    if (_uiState.value.isTabOverviewSheetVisible) {
                        // Keep TabOverviewSheet open in Private mode without pushing a full-screen route
                        _uiState.update {
                            it.copy(
                                omniboxQuery = "",
                                isOmniboxCollapsed = false,
                                isViewingPrivateTabOverview = true
                            )
                        }
                        syncUiSessionMirrors(snap)
                    } else {
                        // Stay in Private empty overview sheet until user explicitly navigates out of Private mode
                        _uiState.update {
                            it.copy(
                                isTabOverviewSheetVisible = true,
                                isControlCenterVisible = false,
                                omniboxQuery = "",
                                isOmniboxCollapsed = false,
                                isViewingPrivateTabOverview = true
                            )
                        }
                        syncUiSessionMirrors(snap)
                    }
                }
                webViewPool.pauseInactiveTabs(
                    if (snap.activeMode == BrowsingSessionMode.NORMAL) snap.activeTabId else null,
                    settings.value.backgroundMediaPlayback
                )
            } else {
                if (outcome.closedWasActiveOverall) {
                    val nextActive = snap.privateSession.activeTab
                    if (nextActive != null) {
                        _uiState.update { it.copy(omniboxQuery = nextActive.url, isOmniboxCollapsed = false) }
                        if (nextActive.isSuspended && !nextActive.isHomePage && nextActive.url.isNotBlank()) {
                            updateTab(nextActive.id) { it.copy(isSuspended = false) }
                            webViewPool.safeLoadUrl(nextActive.id, nextActive.url, true, nextActive.isDesktopMode)
                        }
                        webViewPool.pauseInactiveTabs(nextActive.id, settings.value.backgroundMediaPlayback)
                    }
                } else {
                    webViewPool.pauseInactiveTabs(snap.activeTabId, settings.value.backgroundMediaPlayback)
                }
                privateUndoTabTimerJob = viewModelScope.launch {
                    delay(5500L)
                    finalizePendingClosedTab(forIncognito = true)
                }
            }
        }

        stopMediaServiceIfNothingPlaying()
    }

    fun undoCloseTab(forIncognito: Boolean? = null) {
        val isOverviewOpen = _uiState.value.currentScreen == NovaScreen.TAB_OVERVIEW ||
            _uiState.value.isTabOverviewSheetVisible
        val targetIncognito = forIncognito ?: run {
            val snap = sessionCoordinator.currentSnapshot()
            if (isOverviewOpen) {
                _uiState.value.isViewingPrivateTabOverview
            } else {
                snap.activeMode == BrowsingSessionMode.PRIVATE
            }
        }

        val outcome = sessionCoordinator.undoCloseTab(targetIncognito) ?: return
        if (targetIncognito) {
            privateUndoTabTimerJob?.cancel()
        } else {
            normalUndoTabTimerJob?.cancel()
            relockPrivateSessionIfEnabled()
        }

        syncFlowsFromCoordinator(outcome.snapshot)
        val restored = outcome.restoredTab
        val stillInOverview = _uiState.value.currentScreen == NovaScreen.TAB_OVERVIEW ||
            _uiState.value.isTabOverviewSheetVisible
        _uiState.update {
            it.copy(
                omniboxQuery = restored.url,
                isOmniboxCollapsed = false,
                isViewingPrivateTabOverview = if (stillInOverview) targetIncognito else false
            )
        }
        if (!restored.isHomePage && restored.url.isNotBlank() &&
            webViewPool.getExistingWebView(restored.id, restored.isIncognito) == null
        ) {
            restoreTabStateOrLoad(restored, isStartupRestore = true)
        }
        webViewPool.pauseInactiveTabs(restored.id, settings.value.backgroundMediaPlayback)
        if (!targetIncognito) {
            hasUserMutatedNormalSession = true
            persistNormalSessionNow("undo_close_tab")
        }
    }

    private fun finalizePendingClosedTab(forIncognito: Boolean) {
        val pending = sessionCoordinator.consumeTopUndoTab(forIncognito) ?: return
        val remainingPrivate = sessionCoordinator.privateTabs().size
        syncFlowsFromCoordinator(sessionCoordinator.currentSnapshot())
        webViewPool.destroyTab(pending.id, pending.isIncognito, remainingPrivate)
        if (!pending.isIncognito) {
            normalSessionStore.deleteTabArtifacts(pending.id, profileId = pending.profileId)
        }
        if (forIncognito && remainingPrivate == 0) {
            sitePermissionManager.clearPrivateSessionPermissions()
            privateClipboardStore.wipeAll()
        }
    }

    fun closeAllTabs(incognitoOnly: Boolean) {
        val outcome = sessionCoordinator.closeAllTabs(incognitoOnly)
        if (outcome.activeWasClosed && _uiState.value.fullscreenCustomView != null) {
            exitFullscreenVideo()
        }
        if (incognitoOnly) {
            privateUndoTabTimerJob?.cancel()
            sitePermissionManager.clearPrivateSessionPermissions()
            privateClipboardStore.wipeAll()
            automationEngine.onPrivateSessionEnded()
        } else {
            normalUndoTabTimerJob?.cancel()
            hasUserMutatedNormalSession = true
        }

        (outcome.closedTabs + outcome.clearedPendingUndoTabs).forEach { tab ->
            scheduledRefreshController.cancelTab(tab.id)
            sitePermissionManager.cancelRequestsForTab(tab.id)
            automationEngine.onTabClosed(tab.id)
            navSeqByTab.remove(tab.id)
            userDismissedMediaByTab.remove(tab.id)
            webViewPool.destroyTab(tab.id, incognitoOnly, outcome.remainingPrivateCount)
            if (!incognitoOnly) {
                normalSessionStore.deleteTabArtifacts(tab.id, profileId = tab.profileId)
            }
        }

        syncFlowsFromCoordinator(outcome.snapshot)

        if (!incognitoOnly) {
            if (outcome.snapshot.activeMode == BrowsingSessionMode.NORMAL) {
                relockPrivateSessionIfEnabled()
                navigationHistory.resetToBrowser()
                _uiState.update {
                    it.copy(
                        currentScreen = NovaScreen.BROWSER,
                        navigationDepth = navigationHistory.depth(),
                        selectedSettingsCategory = null,
                        highlightedSettingKey = null,
                        omniboxQuery = "",
                        isControlCenterVisible = false,
                        isTabOverviewSheetVisible = false,
                        isOmniboxCollapsed = false,
                        isViewingPrivateTabOverview = false
                    )
                }
            }
            webViewPool.pauseInactiveTabs(outcome.snapshot.activeTabId, settings.value.backgroundMediaPlayback)
            persistNormalSessionNow("close_all_tabs")
        } else {
            relockPrivateSessionIfEnabled()
            if (outcome.snapshot.activeMode == BrowsingSessionMode.PRIVATE &&
                _uiState.value.currentScreen == NovaScreen.BROWSER
            ) {
                if (_uiState.value.isTabOverviewSheetVisible) {
                    _uiState.update {
                        it.copy(
                            omniboxQuery = "",
                            isOmniboxCollapsed = false,
                            isViewingPrivateTabOverview = true
                        )
                    }
                    syncUiSessionMirrors(outcome.snapshot)
                } else {
                    _uiState.update {
                        it.copy(
                            isTabOverviewSheetVisible = true,
                            isControlCenterVisible = false,
                            omniboxQuery = "",
                            isOmniboxCollapsed = false,
                            isViewingPrivateTabOverview = true
                        )
                    }
                    syncUiSessionMirrors(outcome.snapshot)
                }
            }
            webViewPool.pauseInactiveTabs(
                if (outcome.snapshot.activeMode == BrowsingSessionMode.NORMAL) outcome.snapshot.activeTabId else null,
                settings.value.backgroundMediaPlayback
            )
        }
        stopMediaServiceIfNothingPlaying()
    }

    fun closeOtherTabs(keepTabId: String) {
        val outcome = sessionCoordinator.closeOtherTabs(keepTabId) ?: return
        val keepTab = sessionCoordinator.findTab(keepTabId)
        val closedIsIncognito = keepTab?.isIncognito ?: outcome.closedTabs.firstOrNull()?.isIncognito ?: false

        if (outcome.activeWasClosed && _uiState.value.fullscreenCustomView != null) {
            exitFullscreenVideo()
        }
        if (closedIsIncognito) {
            privateUndoTabTimerJob?.cancel()
        } else {
            normalUndoTabTimerJob?.cancel()
            hasUserMutatedNormalSession = true
        }

        (outcome.closedTabs + outcome.clearedPendingUndoTabs).forEach { tab ->
            scheduledRefreshController.cancelTab(tab.id)
            sitePermissionManager.cancelRequestsForTab(tab.id)
            automationEngine.onTabClosed(tab.id)
            navSeqByTab.remove(tab.id)
            userDismissedMediaByTab.remove(tab.id)
            webViewPool.destroyTab(tab.id, tab.isIncognito, outcome.remainingPrivateCount)
            if (!tab.isIncognito) {
                normalSessionStore.deleteTabArtifacts(tab.id, profileId = tab.profileId)
            }
        }

        syncFlowsFromCoordinator(outcome.snapshot)

        if (!closedIsIncognito && outcome.snapshot.activeMode == BrowsingSessionMode.NORMAL) {
            relockPrivateSessionIfEnabled()
        }
        if (keepTab != null && keepTab.isSuspended && !keepTab.isHomePage && keepTab.url.isNotBlank()) {
            updateTab(keepTab.id) { it.copy(isSuspended = false) }
            restoreTabStateOrLoad(keepTab, isStartupRestore = true)
        }
        if (outcome.activeWasClosed && keepTab != null) {
            _uiState.update { it.copy(omniboxQuery = keepTab.url) }
        }
        webViewPool.pauseInactiveTabs(
            if (outcome.snapshot.activeMode == BrowsingSessionMode.NORMAL || keepTab?.isIncognito == true) {
                outcome.snapshot.activeTabId
            } else {
                null
            },
            settings.value.backgroundMediaPlayback
        )
        if (!closedIsIncognito) {
            persistNormalSessionNow("close_other_tabs")
        }
        stopMediaServiceIfNothingPlaying()
        val count = outcome.closedTabs.size
        if (count > 0) {
            showMessage("Closed $count other ${if (count == 1) "tab" else "tabs"}")
        }
    }

    fun reorderTab(tabId: String, targetIndex: Int) {
        if (sessionCoordinator.reorderTab(tabId, targetIndex)) {
            val snap = sessionCoordinator.currentSnapshot()
            syncFlowsFromCoordinator(snap)
            if (snap.normal.tabs.any { it.id == tabId }) {
                hasUserMutatedNormalSession = true
                persistNormalSessionNow("reorder_tab")
            }
        }
    }

    fun reloadOrStopActiveTab() {
        val tab = getActiveTab()
        if (tab.isRendererCrashed && tab.url.isNotBlank()) {
            recoverCrashedTab(tab.id)
            return
        }
        if (tab.isSuspended && !tab.isHomePage && tab.url.isNotBlank()) {
            updateTab(tab.id) { it.copy(isSuspended = false) }
            restoreTabStateOrLoad(tab, isStartupRestore = true)
            return
        }
        val wv = webViewPool.getExistingWebView(tab.id, tab.isIncognito) ?: return
        if (tab.isLoading) wv.stopLoading() else wv.reload()
    }

    fun recoverCrashedTab(tabId: String) {
        val tab = sessionCoordinator.findTab(tabId) ?: return
        updateTab(tabId) { it.copy(isRendererCrashed = false, rendererUnresponsive = false, networkError = null) }
        if (!tab.isHomePage && tab.url.isNotBlank()) {
            webViewPool.safeLoadUrl(tabId, tab.url, tab.isIncognito, tab.isDesktopMode, profileId = tab.profileId)
        }
    }

    fun goBackActiveTab() {
        val tab = getActiveTab()
        if (tab.isReaderMode) {
            updateTab(tab.id) { it.copy(isReaderMode = false) }
            return
        }
        val wv = webViewPool.getExistingWebView(tab.id, tab.isIncognito)
        if (wv != null && wv.canGoBack()) wv.goBack() else goHomeInActiveTab()
    }

    fun goForwardActiveTab() {
        val tab = getActiveTab()
        webViewPool.getExistingWebView(tab.id, tab.isIncognito)?.takeIf { it.canGoForward() }?.goForward()
    }

    fun toggleDesktopModeActiveTab() {
        val tab = getActiveTab()
        val newMode = !tab.isDesktopMode
        updateTab(tab.id) { it.copy(isDesktopMode = newMode, desktopOverride = newMode) }
        val compat = resolveCompatibilityForUrl(tab.url, newMode)
        val wv = webViewPool.getExistingWebView(tab.id, tab.isIncognito)
        if (wv != null) {
            webViewPool.applyCompatibilityConfig(tab.id, wv, compat)
            if (!tab.isHomePage) wv.reload()
        }
        if (!tab.isIncognito) {
            hasUserMutatedNormalSession = true
            persistNormalSessionNow("toggle_desktop_mode")
        }
        showMessage(if (newMode) "Desktop site enabled for this tab" else "Mobile site enabled for this tab")
    }

    fun toggleBookmarkActiveTab(currentlyBookmarked: Boolean) {
        val tab = getActiveTab()
        if (tab.isIncognito) {
            showMessage("Bookmarks are not saved automatically in Incognito mode")
            return
        }
        if (tab.isHomePage || tab.url.isBlank()) return
        viewModelScope.launch {
            dataRepository.toggleBookmark(tab.title, tab.url, currentlyBookmarked)
            showMessage(if (currentlyBookmarked) "Bookmark removed" else "Bookmarked ${tab.title}")
        }
    }

    // Productivity: Reader Mode, Reading List, Notes, Page Intelligence, Screenshot, PDF
    fun toggleReaderModeActiveTab() {
        val tab = getActiveTab()
        if (tab.isHomePage || tab.url.isBlank()) {
            showMessage("Open an article or webpage first")
            return
        }
        if (tab.isReaderMode) {
            updateTab(tab.id) { it.copy(isReaderMode = false) }
            return
        }
        webViewPool.extractReaderContent(tab.id) { extractedTitle, content ->
            if (content.isBlank()) {
                showMessage("Could not extract article text on this page")
            } else {
                updateTab(tab.id) {
                    it.copy(
                        isReaderMode = true,
                        readerTitle = extractedTitle.ifBlank { it.title },
                        readerContent = content
                    )
                }
            }
        }
    }

    fun openPageIntelligenceSheet() {
        val tab = getActiveTab()
        if (tab.isHomePage || tab.url.isBlank()) {
            showMessage("Open a webpage to inspect outlines, tables, and unit conversions")
            return
        }
        _uiState.update { it.copy(isIntelligenceSheetVisible = true, isLoadingIntelligence = true) }
        webViewPool.extractPageIntelligence(tab.id) { result ->
            _uiState.update {
                it.copy(
                    isLoadingIntelligence = false,
                    pageIntelligence = result
                )
            }
            updateTab(tab.id) {
                it.copy(
                    estimatedDomNodes = result.metrics.domNodes,
                    estimatedHeapMb = result.metrics.estimatedHeapMb
                )
            }
        }
    }

    fun dismissPageIntelligenceSheet() {
        _uiState.update { it.copy(isIntelligenceSheetVisible = false) }
    }

    fun saveActivePageToReadingList() {
        val tab = getActiveTab()
        if (tab.isHomePage || tab.url.isBlank()) return
        viewModelScope.launch {
            dataRepository.addReadingListItem(
                title = tab.title,
                url = tab.url,
                excerpt = tab.extractedSnippet
            )
            showMessage("Saved to Reading List")
        }
    }

    fun setReadingListRead(id: Long, isRead: Boolean) = viewModelScope.launch {
        dataRepository.setReadingListRead(id, isRead)
    }

    fun deleteReadingListItem(id: Long) = viewModelScope.launch {
        dataRepository.deleteReadingListItem(id)
    }

    fun saveNote(
        title: String,
        content: String,
        linkedUrl: String = "",
        linkedTitle: String = "",
        isClip: Boolean = false,
        tags: String = ""
    ) = viewModelScope.launch {
        dataRepository.saveNote(
            title = title,
            content = content,
            linkedUrl = linkedUrl,
            linkedTitle = linkedTitle,
            isClip = isClip,
            tags = tags,
            profileId = currentActiveProfileId()
        )
        showMessage("Note saved")
    }

    fun updateNote(note: WebNoteEntity) = viewModelScope.launch {
        dataRepository.updateNote(note)
        if (note.isHighlight && BrowserUrlUtils.isAllowedWebUrl(note.linkedUrl)) {
            val active = getActiveTab()
            if (!active.isIncognito && !active.isHomePage &&
                WebHighlightEngine.normalizeUrlForHighlight(active.url) ==
                WebHighlightEngine.normalizeUrlForHighlight(note.linkedUrl)
            ) {
                applySavedHighlightsIfNeeded(active.id, active.url)
            }
        }
        showMessage("Note updated")
    }

    fun deleteNote(id: Long) = viewModelScope.launch {
        dataRepository.deleteNote(id)
    }

    fun captureFullPageScreenshot() {
        val tab = getActiveTab()
        if (tab.isHomePage || !BrowserUrlUtils.isAllowedWebUrl(tab.url)) {
            showMessage("Open a webpage to capture a full-page screenshot")
            return
        }
        if (tab.isIncognito && settings.value.incognitoBlockScreenshots) {
            showMessage("Screenshots are locked in Private mode")
            return
        }
        val webView = webViewPool.getExistingWebView(tab.id, tab.isIncognito)
        if (webView == null || webView.isTerminatedOrDestroyed || webView.width <= 0 || webView.height <= 0) {
            showMessage("Webpage is not ready to capture yet")
            return
        }
        discardPreviewScreenshot()
        screenshotJob?.cancel()
        _uiState.update {
            it.copy(screenshotCaptureProgress = FullPageCaptureProgress(0, 1, "Preparing page capture…"))
        }
        screenshotJob = viewModelScope.launch {
            val res = FullPageCaptureEngine.captureWebViewToTempFile(
                context = getApplication(),
                webView = webView,
                pageTitle = tab.title,
                pageUrl = tab.url,
                isIncognito = tab.isIncognito,
                onProgress = { progress ->
                    _uiState.update { it.copy(screenshotCaptureProgress = progress) }
                }
            )
            _uiState.update { it.copy(screenshotCaptureProgress = null) }
            res.onSuccess { preview ->
                _uiState.update { it.copy(screenshotPreview = preview) }
            }.onFailure { err ->
                if (err !is kotlinx.coroutines.CancellationException) {
                    showMessage(err.localizedMessage ?: "Failed to capture webpage")
                }
            }
        }
    }

    fun exportActivePageToPdf(activity: Activity) {
        val tab = getActiveTab()
        if (tab.isHomePage) {
            showMessage("Open a webpage to export as PDF")
            return
        }
        val wv = webViewPool.getExistingWebView(tab.id)
        if (wv == null) {
            showMessage("Webpage not loaded")
            return
        }
        PageIntelligenceExtractor.exportWebPageToPdf(activity, wv, tab.title)
    }

    // Intelligent Tab Management: Grouping, Suspension & Workspaces
    fun toggleSmartTopicGrouping(forIncognito: Boolean? = null) {
        val isOverviewOpen = _uiState.value.currentScreen == NovaScreen.TAB_OVERVIEW ||
            _uiState.value.isTabOverviewSheetVisible
        val targetIncognito = forIncognito ?: run {
            val snap = sessionCoordinator.currentSnapshot()
            if (isOverviewOpen) {
                _uiState.value.isViewingPrivateTabOverview
            } else {
                snap.activeMode == BrowsingSessionMode.PRIVATE
            }
        }
        val (next, snap) = sessionCoordinator.toggleTopicGrouping(targetIncognito)
        syncFlowsFromCoordinator(snap)
        if (!targetIncognito) {
            hasUserMutatedNormalSession = true
            persistNormalSessionNow("topic_grouping")
        }
        showMessage(if (next) "Tabs grouped by topic" else "Topic grouping cleared")
    }

    fun suspendInactiveTabsManual(forIncognito: Boolean? = null) {
        val snapBefore = sessionCoordinator.currentSnapshot()
        var suspendedCount = 0
        val reset = MediaPlaybackPolicy.applyLifecycleReset(MediaTransitionEvent.TAB_SUSPENDED)

        val suspendInSession: (Boolean, String?) -> Unit = { isIncognito, protectedTabId ->
            sessionCoordinator.updateAllTabsInSession(isIncognito) { tab ->
                if (tab.id != protectedTabId && !tab.isHomePage && !tab.isMediaPlaying && !tab.isSuspended) {
                    if (!tab.isIncognito) {
                        captureNormalWebViewStateAsync(tab.id)
                    }
                    webViewPool.suspendTab(tab.id, tab.isIncognito)
                    suspendedCount++
                    tab.copy(
                        isSuspended = true,
                        isMediaPlaying = reset.isMediaPlaying,
                        hasActiveMediaSession = reset.hasActiveMediaSession,
                        hasVideoElement = reset.hasVideoElement,
                        estimatedDomNodes = 0,
                        estimatedHeapMb = 0.0
                    )
                } else tab
            }
        }

        when (forIncognito) {
            false -> suspendInSession(false, snapBefore.normal.activeTabId)
            true -> suspendInSession(true, snapBefore.privateSession.activeTabId)
            null -> {
                suspendInSession(false, snapBefore.normal.activeTabId)
                suspendInSession(true, snapBefore.privateSession.activeTabId)
            }
        }

        syncFlowsFromCoordinator(sessionCoordinator.currentSnapshot())
        stopMediaServiceIfNothingPlaying()
        refreshStorageTelemetry()
        showMessage(
            if (suspendedCount > 0) "Suspended $suspendedCount inactive tab(s) to free memory"
            else "No inactive background tabs to suspend"
        )
    }

    private fun maybeAutoSuspendInactiveTabs(isIncognito: Boolean, protectedTabId: String) {
        if (!settings.value.autoSuspendInactiveTabs) return
        val snap = sessionCoordinator.currentSnapshot()
        val sessionTabs = if (isIncognito) snap.privateSession.tabs else snap.normal.tabs
        val candidates = sessionTabs.filter {
            it.id != protectedTabId && !it.isHomePage && !it.isMediaPlaying && !it.isSuspended
        }
        val maxWarm = AdaptiveMemoryManager.recommendedMaxWarmBackgroundTabs(getApplication())
        val excessCount = candidates.size - maxWarm
        if (excessCount > 0) {
            val reset = MediaPlaybackPolicy.applyLifecycleReset(MediaTransitionEvent.TAB_SUSPENDED)
            candidates
                .sortedBy { it.lastActiveAt }
                .take(excessCount)
                .forEach { oldest ->
                    if (!oldest.isIncognito) {
                        captureNormalWebViewStateAsync(oldest.id, profileId = oldest.profileId)
                    }
                    webViewPool.suspendTab(oldest.id, oldest.isIncognito)
                    updateTab(oldest.id) {
                        it.copy(
                            isSuspended = true,
                            isMediaPlaying = reset.isMediaPlaying,
                            hasActiveMediaSession = reset.hasActiveMediaSession,
                            hasVideoElement = reset.hasVideoElement,
                            estimatedDomNodes = 0,
                            estimatedHeapMb = 0.0
                        )
                    }
                }
        }
    }

    fun saveWorkspace(name: String) {
        val normalList = sessionCoordinator.normalTabs()
        val json = serializeTabsToJson(normalList)
        viewModelScope.launch {
            dataRepository.saveWorkspace(name, json, normalList.size)
            showMessage("Workspace \"$name\" saved (${normalList.size} tabs)")
        }
    }

    fun restoreWorkspace(workspace: WorkspaceEntity) {
        val decoded = NormalSessionCodec.decodeToTabSessions(
            rawJson = workspace.tabsJson,
            isAllowedUrl = BrowserUrlUtils::isAllowedWebUrl
        ) ?: return
        if (decoded.tabs.isNotEmpty()) {
            hasUserMutatedNormalSession = true
            val pid = currentActiveProfileId()
            val (evictedNormal, snap) = sessionCoordinator.replaceNormalSessionTabs(
                restoredTabs = decoded.tabs,
                activeIndex = decoded.activeIndex,
                switchToNormalMode = true,
                profileId = pid
            )
            val remainingPrivateCount = snap.privateSession.tabs.size
            evictedNormal.forEach { oldTab ->
                navSeqByTab.remove(oldTab.id)
                userDismissedMediaByTab.remove(oldTab.id)
                webViewPool.destroyTab(oldTab.id, isIncognito = false, remainingIncognitoCount = remainingPrivateCount)
                normalSessionStore.deleteTabArtifacts(oldTab.id, profileId = oldTab.profileId)
            }
            syncFlowsFromCoordinator(snap)
            relockPrivateSessionIfEnabled()
            val first = snap.normal.activeTab
            navigationHistory.resetToBrowser()
            _uiState.update {
                it.copy(
                    currentScreen = NovaScreen.BROWSER,
                    navigationDepth = navigationHistory.depth(),
                    selectedSettingsCategory = null,
                    highlightedSettingKey = null,
                    omniboxQuery = first.url,
                    isViewingPrivateTabOverview = false
                )
            }
            if (!first.isHomePage && first.url.isNotBlank()) {
                loadUrlInTab(first.id, first.url, isStartupRestore = true)
            }
            persistNormalSessionNow("restore_workspace")
            showMessage("Restored workspace \"${workspace.name}\"")
        }
    }

    fun deleteWorkspace(id: Long) = viewModelScope.launch {
        dataRepository.deleteWorkspace(id)
    }

    // Find in Page
    fun toggleFindInPage() {
        val next = !_uiState.value.isFindInPageVisible
        _uiState.update {
            it.copy(
                isFindInPageVisible = next,
                isOmniboxCollapsed = if (next) false else it.isOmniboxCollapsed
            )
        }
        if (!next) closeFindInPage() else scheduledRefreshController.reEvaluateAll()
    }

    fun updateFindQuery(query: String) {
        val tab = getActiveTab()
        updateTab(tab.id) { it.copy(findQuery = query) }
        val wv = webViewPool.getExistingWebView(tab.id) ?: return
        if (query.isBlank()) {
            wv.clearMatches()
            updateTab(tab.id) { it.copy(findActiveIndex = 0, findTotalMatches = 0) }
        } else {
            wv.findAllAsync(query)
        }
    }

    fun findNext(forward: Boolean) {
        webViewPool.getExistingWebView(getActiveTab().id)?.findNext(forward)
    }

    fun closeFindInPage() {
        val tab = getActiveTab()
        webViewPool.getExistingWebView(tab.id)?.clearMatches()
        updateTab(tab.id) { it.copy(findQuery = "", findActiveIndex = 0, findTotalMatches = 0) }
        _uiState.update { it.copy(isFindInPageVisible = false) }
        scheduledRefreshController.reEvaluateAll()
    }

    // Omnibox
    fun updateOmniboxQuery(query: String) {
        _uiState.update { it.copy(omniboxQuery = query) }
        suggestionJob?.cancel()
        if (query.isBlank()) {
            _uiState.update { it.copy(suggestions = emptyList()) }
            return
        }
        suggestionJob = viewModelScope.launch {
            delay(180)
            val local = dataRepository.searchLocalSuggestions(query).map { (title, url) ->
                OmniboxSuggestion(text = title, url = url, isHistoryOrBookmark = true)
            }
            val remote = if (settings.value.searchSuggestions) {
                suggestionsClient.fetchWebSuggestions(query).map {
                    OmniboxSuggestion(text = it, url = null, isHistoryOrBookmark = false)
                }
            } else {
                emptyList()
            }
            _uiState.update { it.copy(suggestions = (local + remote).distinctBy { s -> s.url ?: s.text }) }
        }
    }

    fun setOmniboxFocused(focused: Boolean) {
        _uiState.update {
            it.copy(
                isOmniboxFocused = focused,
                omniboxQuery = if (focused) getActiveTab().url else it.omniboxQuery
            )
        }
        scheduledRefreshController.reEvaluateAll()
    }

    fun toggleFavoritesEditMode() {
        _uiState.update { it.copy(isEditingFavorites = !it.isEditingFavorites) }
    }

    // Website Translation
    fun openTranslateSheet() {
        _uiState.update { it.copy(isTranslateSheetVisible = true) }
    }

    fun dismissTranslateSheet() {
        _uiState.update { it.copy(isTranslateSheetVisible = false) }
    }

    fun translateWithGoogleTranslate(targetLangCode: String) {
        val tab = getActiveTab()
        if (tab.isHomePage || tab.url.isBlank()) return
        val original = tab.originalUrlBeforeTranslate ?: tab.url
        val translatedUrl = BrowserUrlUtils.buildGoogleTranslateUrl(original, targetLangCode)
        updateTab(tab.id) {
            it.copy(originalUrlBeforeTranslate = original, isTranslated = true)
        }
        webViewPool.safeLoadUrl(tab.id, translatedUrl, tab.isIncognito, tab.isDesktopMode, profileId = tab.profileId)
        _uiState.update { it.copy(isTranslateSheetVisible = false) }
    }

    fun restoreOriginalUntranslatedUrl() {
        val tab = getActiveTab()
        val orig = tab.originalUrlBeforeTranslate ?: return
        updateTab(tab.id) { it.copy(originalUrlBeforeTranslate = null, isTranslated = false) }
        loadUrlInTab(tab.id, orig)
    }

    // Voice Control & Read Aloud
    fun executeVoiceInput(rawSpoken: String) {
        when (val action = VoiceCommandProcessor.parseVoiceCommand(rawSpoken)) {
            is VoiceAction.NewTab -> createNewTab(isIncognito = action.isIncognito)
            VoiceAction.CloseCurrentTab -> closeTab(getActiveTab().id)
            VoiceAction.GoBack -> goBackActiveTab()
            VoiceAction.GoForward -> goForwardActiveTab()
            VoiceAction.Reload -> reloadOrStopActiveTab()
            VoiceAction.GoHome -> goHomeInActiveTab()
            VoiceAction.OpenBookmarks -> navigateToScreen(NovaScreen.BOOKMARKS)
            VoiceAction.OpenHistory -> navigateToScreen(NovaScreen.HISTORY)
            VoiceAction.OpenDownloads -> navigateToScreen(NovaScreen.DOWNLOADS)
            VoiceAction.OpenSettings -> navigateToScreen(NovaScreen.SETTINGS)
            VoiceAction.OpenTabs -> openTabOverviewSheet()
            VoiceAction.ReadPageAloud -> readActivePageAloud()
            VoiceAction.StopReading -> stopReadingAloud()
            is VoiceAction.NavigateOrSearch -> loadInputInActiveTab(action.query)
        }
    }

    fun readActivePageAloud() {
        val tab = getActiveTab()
        if (tab.isHomePage || tab.url.isBlank()) {
            showMessage("Open a webpage or article to read aloud")
            return
        }
        val controller = ttsController ?: NovaTtsController(getApplication()) { speaking ->
            _uiState.update { it.copy(isTtsSpeaking = speaking) }
        }.also { ttsController = it }

        if (tab.isReaderMode && tab.readerContent.isNotBlank()) {
            controller.speak("${tab.readerTitle}. ${tab.readerContent}")
        } else {
            webViewPool.extractPageText(tab.id) { text ->
                if (text.isBlank()) {
                    showMessage("No readable text detected on this page")
                } else {
                    controller.speak("${tab.title}. $text")
                }
            }
        }
    }

    fun stopReadingAloud() {
        ttsController?.stop()
    }

    // Media, Fullscreen & PiP
    fun setMediaPlaybackRate(rate: Float) {
        val tab = getActiveTab()
        updateTab(tab.id) { it.copy(playbackRate = rate) }
        webViewPool.setMediaPlaybackRate(tab.id, rate)
    }

    fun toggleActiveTabMediaPlayPause() {
        val tab = getActiveTab()
        val nextPlaying = !tab.isMediaPlaying
        webViewPool.controlActiveMedia(tab.id, nextPlaying)
        updateTab(tab.id) {
            it.copy(
                isMediaPlaying = nextPlaying,
                hasActiveMediaSession = true
            )
        }
        if (nextPlaying && settings.value.backgroundMediaPlayback) {
            val host = BrowserUrlUtils.extractDisplayHost(tab.url)
            MediaPlaybackService.startOrUpdate(getApplication(), tab.title, host, true)
        } else {
            stopMediaServiceIfNothingPlaying()
        }
    }

    fun dismissActiveTabMediaControls() {
        val tab = getActiveTab()
        userDismissedMediaByTab[tab.id] = true
        if (tab.isMediaPlaying) {
            webViewPool.controlActiveMedia(tab.id, play = false)
        }
        val reset = MediaPlaybackPolicy.applyLifecycleReset(MediaTransitionEvent.USER_DISMISSED)
        updateTab(tab.id) {
            it.copy(
                isMediaPlaying = reset.isMediaPlaying,
                hasActiveMediaSession = reset.hasActiveMediaSession,
                hasVideoElement = reset.hasVideoElement,
                playbackRate = reset.playbackRate
            )
        }
        stopMediaServiceIfNothingPlaying()
    }

    fun toggleTabMediaPlayPause(tabId: String, currentPlaying: Boolean) {
        val tab = _tabs.value.firstOrNull { it.id == tabId } ?: return
        val nextPlaying = !currentPlaying
        webViewPool.controlActiveMedia(tab.id, nextPlaying)
        updateTab(tab.id) {
            it.copy(
                isMediaPlaying = nextPlaying,
                hasActiveMediaSession = true
            )
        }
        if (nextPlaying && settings.value.backgroundMediaPlayback) {
            val host = BrowserUrlUtils.extractDisplayHost(tab.url)
            MediaPlaybackService.startOrUpdate(getApplication(), tab.title, host, true)
        } else {
            stopMediaServiceIfNothingPlaying()
        }
    }

    fun seekTabMedia(tabId: String, deltaSeconds: Int) {
        val tab = _tabs.value.firstOrNull { it.id == tabId } ?: return
        if (!tab.isHomePage) {
            webViewPool.seekActiveMedia(tab.id, deltaSeconds)
        }
    }

    fun dismissTabMediaControls(tabId: String) {
        val tab = _tabs.value.firstOrNull { it.id == tabId } ?: return
        userDismissedMediaByTab[tab.id] = true
        if (tab.isMediaPlaying) {
            webViewPool.controlActiveMedia(tab.id, play = false)
        }
        val reset = MediaPlaybackPolicy.applyLifecycleReset(MediaTransitionEvent.USER_DISMISSED)
        updateTab(tab.id) {
            it.copy(
                isMediaPlaying = reset.isMediaPlaying,
                hasActiveMediaSession = reset.hasActiveMediaSession,
                hasVideoElement = reset.hasVideoElement,
                playbackRate = reset.playbackRate
            )
        }
        stopMediaServiceIfNothingPlaying()
    }

    private fun stopMediaServiceIfNothingPlaying() {
        val statuses = _tabs.value.map {
            TabMediaStatus(
                isMediaPlaying = it.isMediaPlaying,
                hasActiveMediaSession = it.hasActiveMediaSession,
                hasVideoElement = it.hasVideoElement,
                isHomePage = it.isHomePage,
                isSuspended = it.isSuspended
            )
        }
        if (!MediaPlaybackPolicy.shouldRunBackgroundService(settings.value.backgroundMediaPlayback, statuses)) {
            MediaPlaybackService.stop(getApplication())
        }
    }

    fun exitFullscreenVideo() {
        customViewCallback?.onCustomViewHidden()
        customViewCallback = null
        _uiState.update { it.copy(fullscreenCustomView = null) }
    }

    fun setPipMode(inPip: Boolean) {
        _uiState.update { it.copy(isInPipMode = inPip) }
    }

    fun shouldEnterPipOnLeave(): Boolean {
        val tab = getActiveTab()
        return MediaPlaybackPolicy.shouldEnterPipOnLeave(
            isFullscreenVideo = _uiState.value.fullscreenCustomView != null,
            isMediaPlaying = tab.isMediaPlaying,
            hasVideoElement = tab.hasVideoElement,
            isHomePage = tab.isHomePage
        )
    }

    // Downloads confirmation
    fun confirmPendingDownload() {
        val req = _uiState.value.pendingDownload ?: return
        _uiState.update { it.copy(pendingDownload = null) }
        downloadManager.enqueueDownload(req.url, req.userAgent, req.contentDisposition, req.mimeType, req.contentLength)
        showMessage("Download started")
    }

    fun dismissPendingDownload() {
        _uiState.update { it.copy(pendingDownload = null) }
    }

    // Website Permissions
    fun respondToPermissionPrompt(allow: Boolean, remember: Boolean) {
        val prompt = _uiState.value.pendingPermissionPrompt ?: return
        if (allow) {
            prompt.onAllow(remember)
        } else {
            prompt.onBlock(remember)
        }
    }

    fun dismissPermissionPrompt() {
        val prompt = _uiState.value.pendingPermissionPrompt ?: return
        prompt.onDismiss()
    }

    fun updateSitePermissionPolicy(domain: String, type: SitePermissionType, policy: PermissionPolicy) {
        sitePermissionManager.setPolicy(domain, type, policy, isIncognito = false)
    }

    fun revokeSitePermission(id: Long) {
        val match = sitePermissions.value.firstOrNull { it.id == id }
        val knownType = match?.let { runCatching { SitePermissionType.valueOf(it.permissionType) }.getOrNull() }
        sitePermissionManager.revokeById(id, match?.domain, knownType)
        showMessage("Site permission revoked")
    }

    fun revokeSitePermissionsForDomain(domain: String) {
        sitePermissionManager.revokeAllForDomain(domain)
        showMessage("All permissions revoked for $domain")
    }

    // Clear browsing data & Privacy reports
    fun clearBrowsingData(
        clearHistory: Boolean,
        clearCookiesAndStorage: Boolean,
        clearCache: Boolean,
        clearDownloadsList: Boolean
    ) {
        val pid = currentActiveProfileId()
        viewModelScope.launch {
            if (clearHistory) dataRepository.clearHistory(pid)
            if (clearCookiesAndStorage) webViewPool.clearAllBrowsingCookiesAndStorage(pid)
            if (clearCache) {
                _tabs.value.forEach { webViewPool.getExistingWebView(it.id)?.clearCache(true) }
            }
            if (clearDownloadsList) dataRepository.clearDownloads()
            refreshStorageTelemetry()
            refreshActiveSiteCookieInspection()
            showMessage("Selected browsing data cleared")
        }
    }

    fun refreshActiveSiteCookieInspection() {
        val tab = getActiveTab()
        val profileLabel = if (tab.isIncognito) {
            "Private Session"
        } else {
            activeProfile.value?.name ?: "Personal"
        }
        val (cookieMgr, _, _) = webViewPool.resolveCookieStore(tab.profileId, tab.isIncognito)
        _siteCookieInspection.value = CookiePrivacyManager.inspectSiteCookies(
            cookieManager = cookieMgr,
            url = tab.url,
            profileId = tab.profileId,
            profileLabel = profileLabel,
            isIncognito = tab.isIncognito,
            isMultiProfileSupported = isMultiProfileIsolationSupported
        )
    }

    fun clearActiveSiteCookies() {
        val tab = getActiveTab()
        val (cookieMgr, _, _) = webViewPool.resolveCookieStore(tab.profileId, tab.isIncognito)
        CookiePrivacyManager.clearSiteCookies(cookieMgr, tab.url) { result ->
            refreshActiveSiteCookieInspection()
            val message = when {
                result.host.isBlank() -> "Open an HTTP or HTTPS website to clear site cookies"
                !result.hadVisibleCookies -> "No removable visible cookies found for ${result.host}"
                result.remainingVisibleCount == 0 -> "Cleared ${result.attemptedCount} cookie(s) for ${result.host}"
                else -> "Expired ${result.attemptedCount - result.remainingVisibleCount} cookie(s); ${result.remainingVisibleCount} scoped cookie(s) remain"
            }
            showMessage(message)
        }
    }

    fun clearCurrentProfileCookies(
        sessionOnly: Boolean = false,
        includeSiteStorage: Boolean = false
    ) {
        val tab = getActiveTab()
        if (tab.isIncognito && !sessionOnly) {
            webViewPool.wipeIncognitoSessionData()
            refreshActiveSiteCookieInspection()
            showMessage(
                if (includeSiteStorage) "Cleared Private session cookies & storage"
                else "Cleared Private session cookies"
            )
            return
        }
        val (cookieMgr, webStorage, _) = webViewPool.resolveCookieStore(tab.profileId, tab.isIncognito)
        val profileLabel = if (tab.isIncognito) {
            "Private session"
        } else {
            activeProfile.value?.name ?: "Personal"
        }
        CookiePrivacyManager.clearProfileCookies(
            cookieManager = cookieMgr,
            webStorage = webStorage,
            sessionOnly = sessionOnly,
            includeSiteStorage = includeSiteStorage
        ) {
            refreshActiveSiteCookieInspection()
            val scopeLabel = if (sessionOnly) "session cookies" else if (includeSiteStorage) "cookies & site storage" else "cookies"
            showMessage("Cleared $scopeLabel for $profileLabel")
        }
    }

    fun clearDomainReports() {
        adBlockerEngine.clearDomainReports()
        showMessage("Per-domain privacy reports cleared")
    }

    fun performExitCleanupIfEnabled() {
        sitePermissionManager.clearPrivateSessionPermissions()
        privateClipboardStore.wipeAll()
        val pid = currentActiveProfileId()
        if (settings.value.clearDataOnExit) {
            webViewPool.clearAllBrowsingCookiesAndStorage(pid)
            viewModelScope.launch(Dispatchers.IO) {
                dataRepository.clearHistory(pid)
            }
        }
    }

    fun refreshStorageTelemetry() {
        viewModelScope.launch(Dispatchers.IO) {
            val cache = webViewPool.inspectWebViewCacheBytes()
            val dl = downloadManager.calculateStorageUsageBytes(downloads.value)
            _uiState.update { it.copy(webCacheBytes = cache, downloadStorageBytes = dl) }
        }
    }

    // Diagnostics Runner
    fun collectSystemHealthSnapshot(): SystemHealthSnapshot =
        NovaDiagnostics.collectSystemSnapshot(getApplication())

    fun runDiagnostics() {
        if (_isRunningDiagnostics.value) return
        _isRunningDiagnostics.value = true
        viewModelScope.launch {
            try {
                val cache = withContext(Dispatchers.IO) { webViewPool.inspectWebViewCacheBytes() }
                val dl = withContext(Dispatchers.IO) { downloadManager.calculateStorageUsageBytes(downloads.value) }
                _uiState.update { it.copy(webCacheBytes = cache, downloadStorageBytes = dl) }
                val report = DiagnosticsRunner.runFullDiagnostics(
                    context = getApplication(),
                    settings = settings.value,
                    tabs = _tabs.value,
                    activeWebViewCount = webViewPool.activeWebViewCount(),
                    webCacheBytes = cache,
                    downloadStorageBytes = dl,
                    adBlockerEngine = adBlockerEngine,
                    database = db
                )
                _diagnosticReport.value = report
            } finally {
                _isRunningDiagnostics.value = false
            }
        }
    }

    fun clearDiagnostics() {
        NovaDiagnostics.clearLogs(getApplication())
        runDiagnostics()
        showMessage("Diagnostic logs cleared")
    }

    // Lifecycle hooks from MainActivity
    fun handleExternalUrl(url: String) {
        if (BrowserUrlUtils.isAllowedWebUrl(url)) {
            if (sessionPersistenceController.restorationState != SessionRestorationState.COMPLETED) {
                synchronized(pendingExternalViewUrls) {
                    pendingExternalViewUrls.add(url)
                }
            } else {
                createNewTab(isIncognito = false, initialUrl = url, switchToTab = true)
            }
        } else if (url.isNotBlank()) {
            NovaDiagnostics.log(
                category = DiagnosticCategory.NAVIGATION_ERROR,
                severity = DiagnosticSeverity.WARNING,
                title = "Ignored external non-web intent URL",
                detail = "Host=${NovaDiagnostics.sanitizeUrlHost(url)}"
            )
        }
    }

    fun handleMediaBroadcastCommand(cmd: String) {
        val snap = sessionCoordinator.currentSnapshot()
        val target = snap.combinedTabs.firstOrNull { it.isMediaPlaying }
            ?: snap.combinedTabs.firstOrNull { it.hasActiveMediaSession && !it.isHomePage && !it.isSuspended }
            ?: getActiveTab()
        when (cmd) {
            MediaPlaybackService.CMD_PLAY -> {
                if (!target.isHomePage) {
                    webViewPool.controlActiveMedia(target.id, play = true)
                    updateTab(target.id) { it.copy(isMediaPlaying = true) }
                    if (settings.value.backgroundMediaPlayback) {
                        val host = BrowserUrlUtils.extractDisplayHost(target.url)
                        MediaPlaybackService.startOrUpdate(getApplication(), target.title, host, true)
                    }
                }
            }
            MediaPlaybackService.CMD_PAUSE -> {
                webViewPool.controlActiveMedia(target.id, play = false)
                updateTab(target.id) { it.copy(isMediaPlaying = false) }
            }
            MediaPlaybackService.CMD_FORWARD -> {
                if (!target.isHomePage) {
                    webViewPool.seekActiveMedia(target.id, 10)
                }
            }
            MediaPlaybackService.CMD_REWIND -> {
                if (!target.isHomePage) {
                    webViewPool.seekActiveMedia(target.id, -10)
                }
            }
        }
    }

    fun onAppBackgrounded() {
        isAppInBackground = true
        scheduledRefreshController.reEvaluateAll()
        flushNormalSessionSync()
        flushSecurityStatsAsync()
        if (_uiState.value.isInPipMode) return
        val privatePending = sessionCoordinator.clearClosedTabHistory(forIncognito = true)
        if (privatePending.isNotEmpty()) {
            privateUndoTabTimerJob?.cancel()
            val remainingPrivate = sessionCoordinator.privateTabs().size
            privatePending.forEach { tab ->
                webViewPool.destroyTab(tab.id, isIncognito = true, remainingIncognitoCount = remainingPrivate)
            }
            syncFlowsFromCoordinator(sessionCoordinator.currentSnapshot())
        }
        if (settings.value.privateTabLockEnabled) {
            relockPrivateSessionIfEnabled()
        }
        if (!settings.value.backgroundMediaPlayback) {
            webViewPool.pauseInactiveTabs(activeTabId = null, allowBackgroundMedia = false)
        } else {
            val active = getActiveTab()
            if (!active.isMediaPlaying) {
                webViewPool.pauseInactiveTabs(activeTabId = null, allowBackgroundMedia = false)
            }
        }
    }

    fun onAppForegrounded() {
        isAppInBackground = false
        webViewPool.pauseInactiveTabs(_activeTabId.value, settings.value.backgroundMediaPlayback)
        scheduledRefreshController.reEvaluateAll()
        if (pendingInstallAfterPermission && updateManager.canRequestPackageInstalls()) {
            onReturnedFromUnknownSourcesSettings()
        }
    }

    fun onTrimMemory(level: Int) {
        val activeId = _activeTabId.value
        when {
            level >= ComponentCallbacks2.TRIM_MEMORY_COMPLETE ||
                level == ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL -> {
                safeBrowsingChecker.trimCache(32)
                adBlockerEngine.trimDomainReports(5)
                releaseInactiveThumbnails(activeId)
                webViewPool.clearInactiveCaches(activeTabId = activeId, includeDiskFiles = false)
                suspendInactiveBackgroundTabsToLimit(maxWarmTabs = 0)
            }
            level >= ComponentCallbacks2.TRIM_MEMORY_MODERATE ||
                level == ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW -> {
                safeBrowsingChecker.trimCache(64)
                adBlockerEngine.trimDomainReports(10)
                releaseInactiveThumbnails(activeId)
                webViewPool.clearInactiveCaches(activeTabId = activeId, includeDiskFiles = false)
                suspendInactiveBackgroundTabsToLimit(maxWarmTabs = 1)
            }
            level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN ||
                level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_MODERATE -> {
                safeBrowsingChecker.trimCache(128)
                adBlockerEngine.trimDomainReports(15)
                releaseInactiveThumbnails(activeId)
            }
        }
        scheduledRefreshController.reEvaluateAll()
    }

    private fun releaseInactiveThumbnails(activeTabId: String) {
        var changed = false
        listOf(false, true).forEach { isIncognito ->
            sessionCoordinator.updateAllTabsInSession(isIncognito) { tab ->
                if (tab.id != activeTabId && tab.thumbnail != null) {
                    changed = true
                    tab.copy(thumbnail = null)
                } else {
                    tab
                }
            }
        }
        if (changed) {
            syncFlowsFromCoordinator(sessionCoordinator.currentSnapshot())
        }
    }

    private fun suspendInactiveBackgroundTabsToLimit(maxWarmTabs: Int) {
        val snap = sessionCoordinator.currentSnapshot()
        val reset = MediaPlaybackPolicy.applyLifecycleReset(MediaTransitionEvent.TAB_SUSPENDED)
        var changed = false
        listOf(
            false to snap.normal.activeTabId,
            true to snap.privateSession.activeTabId
        ).forEach { (isIncognito, protectedId) ->
            val sessionTabs = if (isIncognito) snap.privateSession.tabs else snap.normal.tabs
            val candidates = sessionTabs.filter {
                it.id != protectedId && it.id != snap.activeTabId && !it.isHomePage && !it.isMediaPlaying && !it.isSuspended
            }.sortedBy { it.lastActiveAt }
            val toSuspendCount = (candidates.size - maxWarmTabs).coerceAtLeast(0)
            if (toSuspendCount > 0) {
                val toSuspendIds = candidates.take(toSuspendCount).mapTo(HashSet()) { it.id }
                sessionCoordinator.updateAllTabsInSession(isIncognito) { tab ->
                    if (tab.id in toSuspendIds) {
                        if (!tab.isIncognito) {
                            captureNormalWebViewStateAsync(tab.id)
                        }
                        webViewPool.suspendTab(tab.id, tab.isIncognito)
                        changed = true
                        tab.copy(
                            isSuspended = true,
                            isMediaPlaying = reset.isMediaPlaying,
                            hasActiveMediaSession = reset.hasActiveMediaSession,
                            hasVideoElement = reset.hasVideoElement,
                            estimatedDomNodes = 0,
                            estimatedHeapMb = 0.0
                        )
                    } else tab
                }
            }
        }
        if (changed) {
            syncFlowsFromCoordinator(sessionCoordinator.currentSnapshot())
        }
    }

    private fun consumeBufferedTabBlocks(tabId: String): Pair<Int, Int> {
        val counts = pendingTabBlockedCounts.remove(tabId) ?: return 0 to 0
        return counts.first.getAndSet(0) to counts.second.getAndSet(0)
    }

    private fun scheduleCoalescedStatsFlush() {
        if (statsFlushJob?.isActive == true) return
        statsFlushJob = viewModelScope.launch {
            delay(350)
            flushTabBlockCountersToUi()
            flushSecurityStatsAsync()
        }
    }

    private fun flushTabBlockCountersToUi() {
        if (pendingTabBlockedCounts.isEmpty()) return
        val snapshotIds = pendingTabBlockedCounts.keys.toList()
        var anyChanged = false
        snapshotIds.forEach { tabId ->
            val (adsDelta, trackersDelta) = consumeBufferedTabBlocks(tabId)
            if (adsDelta > 0 || trackersDelta > 0) {
                sessionCoordinator.updateTab(tabId) {
                    it.copy(
                        adsBlocked = it.adsBlocked + adsDelta,
                        trackersBlocked = it.trackersBlocked + trackersDelta
                    )
                }
                anyChanged = true
            }
        }
        if (anyChanged) {
            syncFlowsFromCoordinator(sessionCoordinator.currentSnapshot())
        }
    }

    private fun flushSecurityStatsAsync() {
        val ads = pendingAdsDelta.getAndSet(0L)
        val trackers = pendingTrackersDelta.getAndSet(0L)
        val subresources = pendingSubresourcesDelta.getAndSet(0L)
        val checkTs = pendingSecurityCheckTimestamp
        pendingSecurityCheckTimestamp = null
        if (ads <= 0L && trackers <= 0L && subresources <= 0L && checkTs == null) return
        if (checkTs != null) {
            lastPersistedSecurityCheckTimestamp = checkTs
        }
        sessionPersistenceScope.launch {
            runCatching {
                settingsRepository.recordSecurityStatsBatch(
                    adsDelta = ads,
                    trackersDelta = trackers,
                    subresourcesDelta = subresources,
                    lastSecurityCheckTimestamp = checkTs
                )
            }
        }
    }

    @Volatile
    private var lastLifecycleFlushAtMs: Long = 0L

    fun flushNormalSessionSync(reason: String = "lifecycle") {
        if (sessionPersistenceController.restorationState != SessionRestorationState.COMPLETED) return
        val now = System.currentTimeMillis()
        if (reason == "lifecycle" && now - lastLifecycleFlushAtMs < 500L) return
        lastLifecycleFlushAtMs = now
        val snap = sessionCoordinator.currentSnapshot()
        val normalList = snap.normal.tabs
        val pid = snap.normal.profileId.ifBlank { currentActiveProfileId() }
        val capturedBundles = mutableListOf<Pair<String, android.os.Bundle>>()
        if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) {
            normalList.forEach { tab ->
                if (!tab.isIncognito && !tab.isHomePage && !tab.isSuspended) {
                    webViewPool.saveWebViewState(tab.id, isIncognito = false)?.let { bundle ->
                        capturedBundles.add(tab.id to bundle)
                    }
                }
            }
        }
        if (capturedBundles.isNotEmpty()) {
            sessionPersistenceScope.launch {
                capturedBundles.forEach { (tabId, bundle) ->
                    runCatching { normalSessionStore.saveWebStateBundleSync(tabId, bundle, profileId = pid) }
                }
            }
        }
        sessionPersistenceController.flushSync(
            tabs = normalList,
            activeTabId = snap.normal.activeTabId,
            reason = reason,
            profileId = pid
        )
    }

    private fun scheduleDebouncedSessionPersist(reason: String = "debounced_update") {
        val snap = sessionCoordinator.currentSnapshot()
        sessionPersistenceController.scheduleCoalescedSave(
            tabs = snap.normal.tabs,
            activeTabId = snap.normal.activeTabId,
            reason = reason,
            profileId = currentActiveProfileId()
        )
    }

    private fun persistNormalSessionNow(reason: String) {
        val snap = sessionCoordinator.currentSnapshot()
        sessionPersistenceController.saveImmediate(
            tabs = snap.normal.tabs,
            activeTabId = snap.normal.activeTabId,
            reason = reason,
            profileId = currentActiveProfileId()
        )
    }

    private fun captureNormalWebViewStateAsync(tabId: String, profileId: String = currentActiveProfileId()) {
        val bundle = webViewPool.saveWebViewState(tabId, isIncognito = false) ?: return
        sessionPersistenceScope.launch {
            normalSessionStore.saveWebStateBundleSync(tabId, bundle, profileId = profileId)
        }
    }

    private fun restoreTabStateOrLoad(tab: TabSession, isStartupRestore: Boolean = false) {
        if (tab.isIncognito || tab.isHomePage || tab.url.isBlank()) {
            if (!tab.isHomePage && tab.url.isNotBlank()) {
                loadUrlInTab(tab.id, tab.url, isStartupRestore = isStartupRestore)
            }
            return
        }
        val savedBundle = normalSessionStore.loadWebStateBundleSync(tab.id, profileId = tab.profileId)
        val compat = resolveCompatibilityForUrl(tab.url, tab.desktopOverride)
        if (savedBundle != null &&
            webViewPool.restoreWebViewState(
                tabId = tab.id,
                expectedUrl = tab.url,
                isIncognito = false,
                isDesktopMode = compat.isDesktopLayout,
                savedState = savedBundle,
                profileId = tab.profileId
            )
        ) {
            webViewPool.getExistingWebView(tab.id, false)?.let { wv ->
                webViewPool.applyCompatibilityConfig(tab.id, wv, compat)
            }
            updateTab(tab.id) {
                it.copy(
                    isSuspended = false,
                    isLoading = true,
                    progress = 25,
                    isSecureHttps = tab.url.startsWith("https://", ignoreCase = true)
                )
            }
            return
        }
        normalSessionStore.deleteTabArtifacts(tab.id, profileId = tab.profileId)
        loadUrlInTab(tab.id, tab.url, isStartupRestore = isStartupRestore)
    }

    fun showMessage(msg: String) {
        _uiState.update { it.copy(snackbarMessage = msg) }
    }

    fun clearMessage() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    private fun syncFlowsFromCoordinator(snap: TabSessionsSnapshot) {
        _normalTabs.value = snap.normal.tabs
        _privateTabs.value = snap.privateSession.tabs
        _activeNormalTabId.value = snap.normal.activeTabId
        _activePrivateTabId.value = snap.privateSession.activeTabId
        _activeBrowsingMode.value = snap.activeMode
        _tabs.value = snap.combinedTabs
        _activeTabId.value = snap.activeTabId
        syncUiSessionMirrors(snap)
    }

    private fun syncUiSessionMirrors(snap: TabSessionsSnapshot) {
        val isOverviewOpen = _uiState.value.currentScreen == NovaScreen.TAB_OVERVIEW ||
            _uiState.value.isTabOverviewSheetVisible
        val usePrivateMirror = if (isOverviewOpen) {
            _uiState.value.isViewingPrivateTabOverview
        } else {
            snap.activeMode == BrowsingSessionMode.PRIVATE
        }
        _uiState.update {
            it.copy(
                normalRecentlyClosedTab = snap.normal.recentlyClosedTab,
                privateRecentlyClosedTab = snap.privateSession.recentlyClosedTab,
                recentlyClosedTab = if (usePrivateMirror) snap.privateSession.recentlyClosedTab else snap.normal.recentlyClosedTab,
                isNormalTopicGroupingActive = snap.normal.isTopicGroupingActive,
                isPrivateTopicGroupingActive = snap.privateSession.isTopicGroupingActive,
                isTopicGroupingActive = if (usePrivateMirror) snap.privateSession.isTopicGroupingActive else snap.normal.isTopicGroupingActive
            )
        }
    }

    private fun updateTab(tabId: String, transform: (TabSession) -> TabSession) {
        val next = sessionCoordinator.updateTab(tabId, transform)
        syncFlowsFromCoordinator(next)
    }

    private fun serializeTabsToJson(tabList: List<TabSession>): String {
        val activeId = sessionCoordinator.currentSnapshot().normal.activeTabId
        return NormalSessionCodec.encode(tabList, activeId, profileId = currentActiveProfileId())
    }

    private fun applyRestoredNormalSession(
        restored: RestoredNormalSession,
        profileId: String = currentActiveProfileId(),
        switchToNormalMode: Boolean,
        restorePages: Boolean
    ) {
        if (restored.tabs.isEmpty()) return
        val policyApplied = NormalSessionReconciler.applyRestorePolicy(restored, restorePages)
        val (_, snap) = sessionCoordinator.replaceNormalSessionTabs(
            restoredTabs = policyApplied.tabs,
            activeIndex = policyApplied.activeIndex,
            switchToNormalMode = switchToNormalMode,
            profileId = profileId
        )
        syncFlowsFromCoordinator(snap)
        val active = snap.normal.activeTab
        _uiState.update { it.copy(omniboxQuery = active.url) }
        // Step 7: Load active webpage only when Restore Pages is ON; keep background (or all if OFF) lazy/deferred
        if (restorePages && !active.isHomePage && active.url.isNotBlank()) {
            restoreTabStateOrLoad(active, isStartupRestore = true)
        }
    }

    private suspend fun loadProfileSessionFromStorage(
        profileId: String,
        legacySettingsJson: String = ""
    ) = run {
        val roomLoadResult = dataRepository.loadNormalSession(profileId)
        val roomReport = roomLoadResult.fold(
            onSuccess = { (meta, entities) ->
                if (entities.isEmpty()) {
                    SessionDecodeReport(session = null, failureReason = "empty_room_table")
                } else {
                    val records = entities.map { entity ->
                        PersistedTabRecord(
                            id = entity.id,
                            url = entity.url,
                            title = entity.title,
                            isHomePage = entity.isHomePage,
                            isDesktopMode = entity.isDesktopMode,
                            desktopOverride = entity.desktopOverride,
                            lastActiveAt = entity.lastActiveAt,
                            updatedAt = entity.updatedAt,
                            topicGroup = entity.topicGroup,
                            timeline = TabTimelineHelper.decodeTimeline(entity.timelineJson),
                            isIncognito = entity.isIncognito
                        )
                    }
                    NormalSessionCodec.validateRecords(
                        records = records,
                        activeTabId = meta?.activeTabId,
                        activeIndexHint = 0,
                        savedAt = meta?.savedAt ?: 0L,
                        source = "room",
                        isAllowedUrl = BrowserUrlUtils::isAllowedWebUrl,
                        profileId = profileId
                    )
                }
            },
            onFailure = { err ->
                SessionDecodeReport(
                    session = null,
                    failureReason = "room_error:${err.javaClass.simpleName}"
                )
            }
        )

        val fileReport = normalSessionStore.loadSessionReportSync(
            isAllowedUrl = BrowserUrlUtils::isAllowedWebUrl,
            profileId = profileId
        )
        val legacyReport = if (legacySettingsJson.isNotBlank()) {
            NormalSessionCodec.decodeToTabSessionsWithReport(
                rawJson = legacySettingsJson,
                isAllowedUrl = BrowserUrlUtils::isAllowedWebUrl,
                source = "legacy_datastore",
                profileId = profileId
            )
        } else {
            null
        }

        val selection = NormalSessionReconciler.selectBestSession(
            roomReport = roomReport,
            fileReport = fileReport,
            legacyReport = legacyReport
        )

        val sessionWithFavicons = selection.session?.let { s ->
            val hydrated = s.tabs.map { tab ->
                if (tab.isHomePage || tab.favicon != null) tab
                else tab.copy(favicon = normalSessionStore.loadFaviconSync(tab.id, profileId))
            }
            s.copy(tabs = hydrated)
        }
        selection.copy(session = sessionWithFavicons)
    }

    private fun currentActiveProfileId(): String =
        sessionCoordinator.currentSnapshot().normal.profileId.ifBlank {
            settings.value.activeProfileId.ifBlank { "default" }
        }

    private fun activeProfileSearchEngine(): SearchEngine? {
        val engineName = activeProfile.value?.searchEngine ?: return null
        return runCatching { SearchEngine.valueOf(engineName) }.getOrNull()
    }

    fun resolveDesktopModeForUrl(url: String, tabOverride: Boolean?): Boolean {
        return resolveCompatibilityForUrl(url, tabOverride).isDesktopLayout
    }

    fun resolveCompatibilityForUrl(
        url: String,
        tabOverride: Boolean?,
        overrideSiteMap: Map<String, SiteDesktopPreferenceEntity>? = null
    ): ResolvedSiteCompatibility {
        val siteMap = overrideSiteMap ?: siteDesktopPreferences.value.associateBy { it.domain }
        val profileOrGlobalDefault = activeProfile.value?.desktopModeDefault ?: settings.value.desktopModeDefault
        return WebCompatibilityResolver.resolveForUrl(
            url = url,
            tabDesktopOverride = tabOverride,
            sitePrefsByDomain = siteMap,
            defaultDesktopMode = profileOrGlobalDefault
        )
    }

    private fun persistAndTrimThumbnailIfNormal(
        tabId: String,
        isIncognito: Boolean,
        profileId: String,
        bitmap: Bitmap
    ) {
        if (!isIncognito) {
            sessionPersistenceScope.launch {
                normalSessionStore.saveThumbnailSync(tabId, bitmap, profileId)
            }
        }
        val snap = sessionCoordinator.currentSnapshot()
        val withThumbs = snap.combinedTabs.filter { !it.isHomePage && it.thumbnail != null }
        if (withThumbs.size > MAX_IN_MEMORY_THUMBNAILS) {
            val activeIds = setOfNotNull(snap.normal.activeTabId, snap.privateSession.activeTabId, tabId)
            val evictIds = withThumbs
                .filter { it.id !in activeIds }
                .sortedBy { it.lastActiveAt }
                .take(withThumbs.size - MAX_IN_MEMORY_THUMBNAILS)
                .mapTo(HashSet()) { it.id }
            if (evictIds.isNotEmpty()) {
                listOf(false, true).forEach { inc ->
                    sessionCoordinator.updateAllTabsInSession(inc) { t ->
                        if (t.id in evictIds) t.copy(thumbnail = null) else t
                    }
                }
                syncFlowsFromCoordinator(sessionCoordinator.currentSnapshot())
            }
        }
    }

    private fun hydrateOverviewThumbnailsFromDisk(normalTabs: List<TabSession>) {
        val candidates = normalTabs
            .filter { !it.isIncognito && !it.isHomePage && it.thumbnail == null }
            .sortedByDescending { it.lastActiveAt }
            .take(MAX_IN_MEMORY_THUMBNAILS)
        if (candidates.isEmpty()) return
        sessionPersistenceScope.launch {
            val loaded = candidates.mapNotNull { tab ->
                normalSessionStore.loadThumbnailSync(tab.id, tab.profileId)?.let { tab.id to it }
            }.toMap()
            if (loaded.isEmpty()) return@launch
            withContext(Dispatchers.Main) {
                sessionCoordinator.updateAllTabsInSession(false) { tab ->
                    val bmp = loaded[tab.id]
                    if (bmp != null && tab.thumbnail == null) tab.copy(thumbnail = bmp) else tab
                }
                syncFlowsFromCoordinator(sessionCoordinator.currentSnapshot())
            }
        }
    }

    // Phase 1A: Multi-Profile Management
    fun openProfilesDialog() {
        _uiState.update { it.copy(isProfilesDialogVisible = true) }
    }

    fun dismissProfilesDialog() {
        _uiState.update { it.copy(isProfilesDialogVisible = false) }
    }

    fun switchProfile(targetProfileId: String) {
        val cleanTarget = targetProfileId.trim().ifBlank { "default" }
        val currentPid = currentActiveProfileId()
        _uiState.update { it.copy(isProfilesDialogVisible = false) }
        if (cleanTarget == currentPid) {
            if (sessionCoordinator.currentSnapshot().activeMode == BrowsingSessionMode.PRIVATE) {
                val nextSnap = sessionCoordinator.exitPrivateBrowsingToNormal()
                syncFlowsFromCoordinator(nextSnap)
                automationEngine.onPrivateSessionEnded()
            }
            return
        }
        viewModelScope.launch {
            scheduledRefreshController.cancelAll()
            automationEngine.onPrivateSessionEnded()
            automationEngine.onProfileSwitched(cleanTarget)
            val currentActive = sessionCoordinator.currentSnapshot().normal.activeTab
            if (!currentActive.isHomePage) {
                val thumb = webViewPool.captureThumbnail(currentActive.id)
                if (thumb != null) {
                    normalSessionStore.saveThumbnailSync(currentActive.id, thumb, currentPid)
                }
                captureNormalWebViewStateAsync(currentActive.id, currentPid)
            }
            flushNormalSessionSync("profile_switch_out")
            webViewPool.suspendNormalProfileWebViews()

            val targetProfile = withContext(Dispatchers.IO) {
                dataRepository.getProfileById(cleanTarget) ?: dataRepository.ensureDefaultProfile()
            }
            val effectiveId = targetProfile.id
            dataRepository.setActiveProfileId(effectiveId)
            settingsRepository.updateActiveProfileId(effectiveId)

            val reconciled = withContext(Dispatchers.IO) {
                loadProfileSessionFromStorage(profileId = effectiveId)
            }
            val restorePages = settings.value.restorePreviousSession
            val restoredWithPolicy = reconciled.session?.let {
                NormalSessionReconciler.applyRestorePolicy(it, restorePages)
            }
            val (evicted, nextSnap) = sessionCoordinator.resetNormalSessionForProfileSwitch(
                profileId = effectiveId,
                restoredTabs = restoredWithPolicy?.tabs,
                activeIndex = restoredWithPolicy?.activeIndex ?: 0,
                defaultDesktopMode = targetProfile.desktopModeDefault,
                switchToNormalMode = true
            )
            evicted.forEach { oldTab ->
                navSeqByTab.remove(oldTab.id)
                userDismissedMediaByTab.remove(oldTab.id)
            }
            syncFlowsFromCoordinator(nextSnap)
            relockPrivateSessionIfEnabled()
            val active = nextSnap.normal.activeTab
            navigationHistory.resetToBrowser()
            _uiState.update {
                it.copy(
                    currentScreen = NovaScreen.BROWSER,
                    navigationDepth = navigationHistory.depth(),
                    omniboxQuery = active.url,
                    isOmniboxFocused = false,
                    isViewingPrivateTabOverview = false
                )
            }
            if (restorePages && !active.isHomePage && active.url.isNotBlank()) {
                restoreTabStateOrLoad(active, isStartupRestore = true)
            }
            if (reconciled.needsRoomBackfill) {
                persistNormalSessionNow("profile_switch_backfill")
            }
            showMessage("Switched to ${targetProfile.name} profile")
        }
    }

    fun createProfile(
        name: String,
        iconKey: String,
        accentHex: Long,
        switchImmediately: Boolean = true
    ) {
        val cleanName = name.trim()
        if (cleanName.isBlank()) {
            showMessage("Enter a profile name")
            return
        }
        val newId = "prof_${UUID.randomUUID().toString().take(8)}"
        viewModelScope.launch {
            dataRepository.createProfile(
                id = newId,
                name = cleanName,
                iconKey = iconKey,
                accentHex = accentHex,
                searchEngine = settings.value.searchEngine.name,
                desktopModeDefault = settings.value.desktopModeDefault
            )
            if (switchImmediately) {
                switchProfile(newId)
            } else {
                showMessage("Created $cleanName profile")
            }
        }
    }

    fun updateProfileDetails(
        profile: BrowserProfileEntity,
        newName: String,
        newIconKey: String,
        newAccentHex: Long,
        newDesktopDefault: Boolean = profile.desktopModeDefault
    ) {
        val cleanName = newName.trim().ifBlank { profile.name }
        viewModelScope.launch {
            dataRepository.updateProfile(
                profile.copy(
                    name = cleanName,
                    iconKey = newIconKey,
                    accentHex = newAccentHex,
                    desktopModeDefault = newDesktopDefault
                )
            )
            if (profile.isDefault && newDesktopDefault != settings.value.desktopModeDefault) {
                settingsRepository.updateDesktopModeDefault(newDesktopDefault)
            }
            showMessage("Updated $cleanName profile")
        }
    }

    fun deleteCustomProfile(profileId: String) {
        if (profileId == "default") return
        viewModelScope.launch {
            if (currentActiveProfileId() == profileId) {
                switchProfile("default")
            }
            withContext(Dispatchers.IO) {
                dataRepository.deleteCustomProfile(profileId)
                normalSessionStore.deleteCustomProfileStorageSync(profileId)
            }
            webViewPool.wipeCustomProfileStorage(profileId)
            showMessage("Profile deleted")
        }
    }

    // Phase 1C: Search Engine Shortcuts
    fun openSearchShortcutsDialog() {
        _uiState.update { it.copy(isSearchShortcutsDialogVisible = true) }
    }

    fun dismissSearchShortcutsDialog() {
        _uiState.update { it.copy(isSearchShortcutsDialogVisible = false) }
    }

    fun upsertSearchShortcut(
        editingId: String?,
        keyword: String,
        label: String,
        urlTemplate: String
    ): SearchShortcutValidationResult {
        val current = settings.value.searchShortcuts
        val validation = SearchShortcutRegistry.validateShortcut(
            rawKeyword = keyword,
            rawLabel = label,
            rawUrlTemplate = urlTemplate,
            existingShortcuts = current,
            editingId = editingId
        )
        if (!validation.isValid) return validation

        val updatedList = if (editingId == null) {
            current + SearchShortcut(
                id = "custom_${UUID.randomUUID().toString().take(8)}",
                keyword = validation.normalizedKeyword,
                label = label.trim(),
                urlTemplate = urlTemplate.trim(),
                isBuiltIn = false,
                isEnabled = true
            )
        } else {
            current.map { item ->
                if (item.id == editingId) {
                    item.copy(
                        keyword = validation.normalizedKeyword,
                        label = label.trim(),
                        urlTemplate = urlTemplate.trim()
                    )
                } else item
            }
        }
        viewModelScope.launch { settingsRepository.updateSearchShortcuts(updatedList) }
        showMessage("Saved shortcut ${validation.normalizedKeyword}:")
        return validation
    }

    fun toggleSearchShortcutEnabled(shortcutId: String) {
        val updated = settings.value.searchShortcuts.map {
            if (it.id == shortcutId) it.copy(isEnabled = !it.isEnabled) else it
        }
        viewModelScope.launch { settingsRepository.updateSearchShortcuts(updated) }
    }

    fun deleteSearchShortcut(shortcutId: String) {
        val target = settings.value.searchShortcuts.firstOrNull { it.id == shortcutId } ?: return
        if (target.isBuiltIn) {
            toggleSearchShortcutEnabled(shortcutId)
            return
        }
        val updated = settings.value.searchShortcuts.filterNot { it.id == shortcutId }
        viewModelScope.launch { settingsRepository.updateSearchShortcuts(updated) }
        showMessage("Shortcut ${target.keyword}: deleted")
    }

    fun resetSearchShortcuts() {
        viewModelScope.launch {
            settingsRepository.resetSearchShortcuts()
            showMessage("Search shortcuts reset to defaults")
        }
    }

    // Phase 1D: Tab History Timeline
    fun openTabTimelineSheet() {
        _uiState.update { it.copy(isTabTimelineSheetVisible = true) }
    }

    fun dismissTabTimelineSheet() {
        _uiState.update { it.copy(isTabTimelineSheetVisible = false) }
    }

    fun jumpToTabTimelineEntry(entryId: String) {
        val tab = getActiveTab()
        val targetIdx = tab.timeline.indexOfFirst { it.id == entryId }
        if (targetIdx !in tab.timeline.indices) return
        val entry = tab.timeline[targetIdx]
        val currentIdx = if (tab.timelineIndex in tab.timeline.indices) tab.timelineIndex else tab.timeline.lastIndex
        val stepsDelta = targetIdx - currentIdx
        val resolvedDesktop = resolveDesktopModeForUrl(entry.url, tab.desktopOverride)

        updateTab(tab.id) {
            it.copy(
                isHomePage = false,
                url = entry.url,
                title = entry.title,
                isLoading = true,
                progress = 15,
                isDesktopMode = resolvedDesktop,
                timelineIndex = targetIdx,
                isReaderMode = false,
                isSuspended = false,
                lastActiveAt = System.currentTimeMillis()
            )
        }
        _uiState.update {
            it.copy(
                isTabTimelineSheetVisible = false,
                omniboxQuery = entry.url
            )
        }
        webViewPool.navigateToTimelineEntry(
            tabId = tab.id,
            isIncognito = tab.isIncognito,
            isDesktopMode = resolvedDesktop,
            profileId = tab.profileId,
            stepsDelta = stepsDelta,
            targetUrl = entry.url
        )
        if (!tab.isIncognito) {
            hasUserMutatedNormalSession = true
            scheduleDebouncedSessionPersist("timeline_jump")
        }
    }

    fun clearActiveTabTimeline() {
        val tab = getActiveTab()
        updateTab(tab.id) {
            it.copy(
                timeline = emptyList(),
                timelineIndex = -1
            )
        }
        if (!tab.isIncognito) {
            hasUserMutatedNormalSession = true
            persistNormalSessionNow("clear_tab_timeline")
        }
        showMessage("Tab timeline cleared")
    }

    // Phase 1F + Phase 5A: Smart Desktop Mode & Website Compatibility Mode
    fun openSiteDesktopRulesDialog() {
        _uiState.update { it.copy(isSiteDesktopRulesDialogVisible = true) }
    }

    fun dismissSiteDesktopRulesDialog() {
        _uiState.update { it.copy(isSiteDesktopRulesDialogVisible = false) }
    }

    fun setSiteDesktopPreference(urlOrDomain: String, enabled: Boolean?) {
        val domain = SmartDesktopResolver.normalizeDomain(urlOrDomain)
        if (domain.isBlank()) return
        if (enabled == null) {
            resetSiteCompatibilityPreference(domain)
            return
        }
        val existing = siteDesktopPreferences.value.firstOrNull { it.domain == domain }
        setSiteCompatibilityPreference(
            urlOrDomain = domain,
            profile = if (enabled) WebCompatibilityProfile.DESKTOP else WebCompatibilityProfile.MOBILE,
            forceZoom = existing?.forceZoom ?: false,
            applyViewportShim = existing?.applyViewportShim ?: false
        )
    }

    fun setSiteCompatibilityPreference(
        urlOrDomain: String,
        profile: WebCompatibilityProfile,
        forceZoom: Boolean,
        applyViewportShim: Boolean,
        antiFingerprintException: Boolean? = null
    ) {
        val domain = SmartDesktopResolver.normalizeDomain(urlOrDomain)
        if (domain.isBlank()) return
        val desktopEnabled = profile == WebCompatibilityProfile.DESKTOP
        val existingRule = siteDesktopPreferences.value.firstOrNull { it.domain == domain }
        val resolvedExempt = antiFingerprintException ?: (existingRule?.antiFingerprintException ?: false)
        viewModelScope.launch {
            dataRepository.setSiteCompatibilityPreference(
                domain = domain,
                compatProfile = profile.name,
                desktopEnabled = desktopEnabled,
                forceZoom = forceZoom,
                applyViewportShim = applyViewportShim,
                antiFingerprintException = resolvedExempt
            )
            val updatedSiteMap = siteDesktopPreferences.value
                .associateBy { it.domain }
                .toMutableMap()
            updatedSiteMap[domain] = SiteDesktopPreferenceEntity(
                domain = domain,
                desktopEnabled = desktopEnabled,
                updatedAt = System.currentTimeMillis(),
                compatProfile = profile.name,
                forceZoom = forceZoom,
                applyViewportShim = applyViewportShim,
                antiFingerprintException = resolvedExempt
            )
            val defaultMode = activeProfile.value?.desktopModeDefault ?: settings.value.desktopModeDefault
            reapplyCompatibilityForTabs(updatedSiteMap, defaultMode, targetDomain = domain, forceReloadMatchingActive = true)
            showMessage("Applied ${profile.shortLabel} compatibility for $domain")
        }
    }

    fun toggleSiteAntiFingerprintException(urlOrDomain: String) {
        val domain = SmartDesktopResolver.normalizeDomain(urlOrDomain)
        if (domain.isBlank()) return
        val existing = siteDesktopPreferences.value.firstOrNull { it.domain == domain }
        val nextExempt = !(existing?.antiFingerprintException ?: false)
        viewModelScope.launch {
            dataRepository.setSiteAntiFingerprintException(domain, nextExempt)
            val updatedSiteMap = siteDesktopPreferences.value
                .associateBy { it.domain }
                .toMutableMap()
            if (!nextExempt &&
                existing.compatProfile == "DEFAULT" &&
                !existing.desktopEnabled &&
                !existing.forceZoom &&
                !existing.applyViewportShim
            ) {
                updatedSiteMap.remove(domain)
            } else {
                updatedSiteMap[domain] = SiteDesktopPreferenceEntity(
                    domain = domain,
                    desktopEnabled = existing?.desktopEnabled ?: false,
                    updatedAt = System.currentTimeMillis(),
                    compatProfile = existing?.compatProfile ?: "DEFAULT",
                    forceZoom = existing?.forceZoom ?: false,
                    applyViewportShim = existing?.applyViewportShim ?: false,
                    antiFingerprintException = nextExempt
                )
            }
            val defaultMode = activeProfile.value?.desktopModeDefault ?: settings.value.desktopModeDefault
            reapplyCompatibilityForTabs(updatedSiteMap, defaultMode, targetDomain = domain, forceReloadMatchingActive = true)
            showMessage(
                if (nextExempt) "Anti-fingerprinting exception enabled for $domain"
                else "Anti-fingerprinting protection restored for $domain"
            )
        }
    }

    fun resetSiteCompatibilityPreference(urlOrDomain: String) {
        val domain = SmartDesktopResolver.normalizeDomain(urlOrDomain)
        if (domain.isBlank()) return
        viewModelScope.launch {
            dataRepository.resetSiteCompatibilityPreference(domain)
            val updatedSiteMap = siteDesktopPreferences.value
                .associateBy { it.domain }
                .toMutableMap()
            updatedSiteMap.remove(domain)
            val defaultMode = activeProfile.value?.desktopModeDefault ?: settings.value.desktopModeDefault
            reapplyCompatibilityForTabs(updatedSiteMap, defaultMode, targetDomain = domain, forceReloadMatchingActive = true)
            showMessage("Reset compatibility settings for $domain")
        }
    }

    fun clearTabDesktopOverrideActiveTab() {
        val tab = getActiveTab()
        val compat = resolveCompatibilityForUrl(tab.url, tabOverride = null)
        updateTab(tab.id) { it.copy(desktopOverride = null, isDesktopMode = compat.isDesktopLayout) }
        val wv = webViewPool.getExistingWebView(tab.id, tab.isIncognito)
        if (wv != null) {
            webViewPool.applyCompatibilityConfig(tab.id, wv, compat)
            if (!tab.isHomePage) wv.reload()
        }
        if (!tab.isIncognito) {
            hasUserMutatedNormalSession = true
            persistNormalSessionNow("clear_tab_desktop_override")
        }
        showMessage("Using site compatibility rule")
    }

    private fun reapplyCompatibilityForTabs(
        siteMap: Map<String, SiteDesktopPreferenceEntity>,
        defaultMode: Boolean,
        targetDomain: String? = null,
        forceReloadMatchingActive: Boolean = false
    ) {
        val activeId = _activeTabId.value
        listOf(false, true).forEach { inc ->
            sessionCoordinator.updateAllTabsInSession(inc) { tab ->
                val tabDomain = SmartDesktopResolver.normalizeDomain(tab.url)
                if (targetDomain != null && tabDomain != targetDomain) {
                    return@updateAllTabsInSession tab
                }
                val compat = WebCompatibilityResolver.resolveForUrl(
                    url = tab.url,
                    tabDesktopOverride = tab.desktopOverride,
                    sitePrefsByDomain = siteMap,
                    defaultDesktopMode = defaultMode
                )
                val wv = webViewPool.getExistingWebView(tab.id, tab.isIncognito)
                if (wv != null) {
                    webViewPool.applyCompatibilityConfig(tab.id, wv, compat)
                    if (tab.id == activeId && !tab.isHomePage && (forceReloadMatchingActive || compat.isDesktopLayout != tab.isDesktopMode)) {
                        wv.reload()
                    }
                }
                if (compat.isDesktopLayout != tab.isDesktopMode) {
                    tab.copy(isDesktopMode = compat.isDesktopLayout)
                } else {
                    tab
                }
            }
        }
        syncFlowsFromCoordinator(sessionCoordinator.currentSnapshot())
    }

    // Phase 2A: Scheduled Page Refresh
    fun openScheduledRefreshDialog() {
        _uiState.update { it.copy(isScheduledRefreshDialogVisible = true) }
    }

    fun dismissScheduledRefreshDialog() {
        _uiState.update { it.copy(isScheduledRefreshDialogVisible = false) }
    }

    fun configureScheduledRefresh(tabId: String, enabled: Boolean, intervalSeconds: Int) {
        scheduledRefreshController.configureTab(tabId, enabled, intervalSeconds)
        if (enabled) {
            showMessage("Auto-refresh every ${com.example.browser.ScheduledRefreshConfig.formatIntervalLabel(intervalSeconds)}")
        } else {
            showMessage("Scheduled refresh turned off")
        }
    }

    private fun reloadTabForScheduledRefresh(tabId: String) {
        val tab = sessionCoordinator.findTab(tabId) ?: return
        if (tab.isLoading || tab.isSuspended || tab.isRendererCrashed || tab.isHomePage) return
        val wv = webViewPool.getExistingWebView(tabId, tab.isIncognito) ?: return
        if (!wv.isTerminatedOrDestroyed) {
            wv.reload()
        }
    }

    // Phase 2B: Web Notes & Highlights
    fun dismissHighlightComposer() {
        _uiState.update { it.copy(pendingHighlightSelection = null) }
        scheduledRefreshController.reEvaluateAll()
    }

    fun saveWebHighlight(
        color: HighlightColor,
        annotation: String,
        tags: String
    ) {
        val pending = _uiState.value.pendingHighlightSelection ?: return
        val validated = WebHighlightEngine.validateHighlightPayload(
            rawUrl = pending.pageUrl,
            rawSelectedText = pending.selectedText,
            rawContextSnippet = pending.contextSnippet
        )
        _uiState.update { it.copy(pendingHighlightSelection = null) }
        scheduledRefreshController.reEvaluateAll()
        if (validated == null) {
            showMessage("Selected text could not be highlighted")
            return
        }
        val tab = sessionCoordinator.findTab(pending.tabId)
        if (tab != null && tab.isIncognito) {
            showMessage("Highlights are disabled in Private mode")
            return
        }
        val profileId = tab?.profileId ?: currentActiveProfileId()
        viewModelScope.launch {
            val savedId = dataRepository.saveHighlight(
                selectedText = validated.selectedText,
                normalizedUrl = validated.normalizedUrl,
                pageTitle = pending.pageTitle,
                highlightColor = color,
                annotation = annotation,
                contextSnippet = validated.contextSnippet,
                tags = tags,
                profileId = profileId
            )
            applySavedHighlightsIfNeeded(pending.tabId, pending.pageUrl, scrollToId = savedId)
            showMessage("Highlight saved to Notes")
        }
    }

    fun openAndLocateHighlight(note: WebNoteEntity) {
        if (!BrowserUrlUtils.isAllowedWebUrl(note.linkedUrl)) return
        val normalizedTarget = WebHighlightEngine.normalizeUrlForHighlight(note.linkedUrl)
        pendingLocateHighlight = normalizedTarget to note.id
        val snap = sessionCoordinator.currentSnapshot()
        val normalTab = snap.normal.activeTab
        if (snap.activeMode == BrowsingSessionMode.PRIVATE) {
            val switchedSnap = sessionCoordinator.exitPrivateBrowsingToNormal()
            syncFlowsFromCoordinator(switchedSnap)
        }
        val targetTab = sessionCoordinator.currentSnapshot().normal.activeTab
        navigationHistory.resetToBrowser()
        _uiState.update {
            it.copy(
                currentScreen = NovaScreen.BROWSER,
                navigationDepth = navigationHistory.depth(),
                selectedSettingsCategory = null,
                highlightedSettingKey = null,
                isOmniboxFocused = false,
                isViewingPrivateTabOverview = false,
                omniboxQuery = note.linkedUrl
            )
        }
        if (!targetTab.isHomePage &&
            !targetTab.isSuspended &&
            WebHighlightEngine.normalizeUrlForHighlight(targetTab.url) == normalizedTarget &&
            webViewPool.getExistingWebView(targetTab.id, isIncognito = false) != null
        ) {
            applySavedHighlightsIfNeeded(targetTab.id, targetTab.url)
        } else {
            loadUrlInTab(normalTab.id, note.linkedUrl)
        }
    }

    private fun applySavedHighlightsIfNeeded(tabId: String, pageUrl: String, scrollToId: Long? = null) {
        val tab = sessionCoordinator.findTab(tabId) ?: return
        if (tab.isIncognito || tab.isHomePage || !BrowserUrlUtils.isAllowedWebUrl(pageUrl)) return
        val normalizedUrl = WebHighlightEngine.normalizeUrlForHighlight(pageUrl)
        if (normalizedUrl.isBlank()) return
        val profileId = tab.profileId
        viewModelScope.launch {
            val profileHighlights = withContext(Dispatchers.IO) {
                dataRepository.getHighlightsForProfileSync(profileId)
            }
            val matching = profileHighlights.filter {
                WebHighlightEngine.normalizeUrlForHighlight(it.linkedUrl) == normalizedUrl
            }
            val requestedScrollId = scrollToId ?: pendingLocateHighlight?.let { (urlKey, id) ->
                if (urlKey == normalizedUrl) {
                    pendingLocateHighlight = null
                    id
                } else null
            }
            if (matching.isEmpty()) return@launch
            val payloads = WebHighlightEngine.toAnchorPayloads(matching)
            if (payloads.isEmpty()) return@launch
            webViewPool.applyHighlightsToTab(
                tabId = tabId,
                isIncognito = false,
                highlights = payloads,
                scrollToId = requestedScrollId
            ) { applied, _ ->
                if (requestedScrollId != null && applied == 0) {
                    showMessage("Highlight opened — page text may have changed")
                }
            }
        }
    }

    // Phase 2C: Page Comparison
    fun openPageComparison(
        initialLeftUrl: String? = null,
        initialRightUrl: String? = null
    ) {
        val snap = sessionCoordinator.currentSnapshot()
        val active = snap.activeTab
        val sessionTabs = if (active.isIncognito) snap.privateSession.tabs else snap.normal.tabs
        val left = initialLeftUrl?.takeIf { BrowserUrlUtils.isAllowedWebUrl(it) }
            ?: active.url.takeIf { BrowserUrlUtils.isAllowedWebUrl(it) }
            ?: sessionTabs.firstOrNull { !it.isHomePage && BrowserUrlUtils.isAllowedWebUrl(it.url) }?.url
            ?: ""
        val right = initialRightUrl?.takeIf { BrowserUrlUtils.isAllowedWebUrl(it) }
            ?: sessionTabs.firstOrNull { it.id != active.id && !it.isHomePage && BrowserUrlUtils.isAllowedWebUrl(it.url) }?.url
            ?: bookmarks.value.firstOrNull { BrowserUrlUtils.isAllowedWebUrl(it.url) && it.url != left }?.url
            ?: ""
        _uiState.update {
            it.copy(
                isPageComparisonVisible = true,
                comparisonLeftUrl = left,
                comparisonRightUrl = right
            )
        }
        scheduledRefreshController.reEvaluateAll()
    }

    fun dismissPageComparison() {
        _uiState.update { it.copy(isPageComparisonVisible = false) }
        scheduledRefreshController.reEvaluateAll()
    }

    fun setComparisonUrls(leftUrl: String, rightUrl: String) {
        _uiState.update {
            it.copy(
                comparisonLeftUrl = leftUrl,
                comparisonRightUrl = rightUrl
            )
        }
    }

    fun swapComparisonUrls() {
        _uiState.update {
            it.copy(
                comparisonLeftUrl = it.comparisonRightUrl,
                comparisonRightUrl = it.comparisonLeftUrl
            )
        }
    }

    // Phase 2D: Full-Page Screenshot Preview, Save & Share
    fun cancelFullPageCapture() {
        screenshotJob?.cancel()
        screenshotJob = null
        _uiState.update { it.copy(screenshotCaptureProgress = null) }
    }

    fun discardPreviewScreenshot() {
        val existingPath = _uiState.value.screenshotPreview?.tempFilePath
        _uiState.update { it.copy(screenshotPreview = null) }
        if (!existingPath.isNullOrBlank()) {
            sessionPersistenceScope.launch {
                FullPageCaptureEngine.cleanupCaptureFile(existingPath)
            }
        }
    }

    fun savePreviewScreenshotToGallery() {
        val preview = _uiState.value.screenshotPreview ?: return
        _uiState.update { it.copy(screenshotPreview = null) }
        viewModelScope.launch(Dispatchers.IO) {
            val bmp = runCatching { BitmapFactory.decodeFile(preview.tempFilePath) }.getOrNull()
            if (bmp == null) {
                FullPageCaptureEngine.cleanupCaptureFile(preview.tempFilePath)
                withContext(Dispatchers.Main) { showMessage("Screenshot preview file expired") }
                return@launch
            }
            val saveRes = try {
                PageIntelligenceExtractor.saveScreenshotToGallery(
                    getApplication(),
                    bmp,
                    preview.pageTitle
                )
            } finally {
                bmp.recycle()
                FullPageCaptureEngine.cleanupCaptureFile(preview.tempFilePath)
            }
            withContext(Dispatchers.Main) {
                saveRes.onSuccess { path -> showMessage("Screenshot saved: $path") }
                    .onFailure { showMessage(it.localizedMessage ?: "Failed to save screenshot") }
            }
        }
    }

    fun sharePreviewScreenshot(context: Context) {
        val preview = _uiState.value.screenshotPreview ?: return
        if (preview.isIncognito && settings.value.incognitoBlockScreenshots) {
            showMessage("Screenshots are locked in Private mode")
            return
        }
        val file = File(preview.tempFilePath)
        if (!file.exists()) {
            showMessage("Screenshot file is no longer available")
            return
        }
        runCatching {
            val authority = "${context.packageName}.fileprovider"
            val uri = FileProvider.getUriForFile(context, authority, file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, preview.pageTitle.ifBlank { "NOVA Page Capture" })
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share webpage screenshot"))
        }.onFailure {
            showMessage("Unable to share screenshot on this device")
        }
    }

    // Phase 2E: Clipboard Manager
    fun openClipboardSheet() {
        _uiState.update { it.copy(isClipboardSheetVisible = true) }
    }

    fun dismissClipboardSheet() {
        _uiState.update { it.copy(isClipboardSheetVisible = false) }
    }

    fun captureSystemClipboardExplicitly(context: Context) {
        val active = getActiveTab()
        when (val decision = PrivateClipboardStore.readSystemClipboardExplicitly(context)) {
            is ClipboardFilterDecision.Rejected -> showMessage(decision.reason)
            is ClipboardFilterDecision.Allowed -> {
                saveFilteredClipboardEntry(
                    decision = decision,
                    sourceTitle = if (active.isHomePage) "System Clipboard" else active.title,
                    isIncognito = active.isIncognito,
                    profileId = active.profileId
                )
                showMessage(if (active.isIncognito) "Saved to Private memory clipboard" else "Saved clipboard item")
            }
        }
    }

    fun addManualClipboardText(rawText: String) {
        val active = getActiveTab()
        when (val decision = ClipboardPrivacyFilter.evaluateText(rawText)) {
            is ClipboardFilterDecision.Rejected -> showMessage(decision.reason)
            is ClipboardFilterDecision.Allowed -> {
                saveFilteredClipboardEntry(
                    decision = decision,
                    sourceTitle = "Manual Clip",
                    isIncognito = active.isIncognito,
                    profileId = active.profileId
                )
                showMessage("Clip saved")
            }
        }
    }

    fun recordInAppCopy(
        text: String,
        sourceTitle: String = "",
        sourceUrl: String = "",
        isIncognito: Boolean = getActiveTab().isIncognito,
        showFeedback: Boolean = false
    ) {
        when (val decision = ClipboardPrivacyFilter.evaluateText(text)) {
            is ClipboardFilterDecision.Rejected -> {
                if (showFeedback) showMessage(decision.reason)
            }
            is ClipboardFilterDecision.Allowed -> {
                val active = getActiveTab()
                val host = decision.host.ifBlank { BrowserUrlUtils.extractDisplayHost(sourceUrl) }
                saveFilteredClipboardEntry(
                    decision = decision.copy(host = host),
                    sourceTitle = sourceTitle,
                    isIncognito = isIncognito,
                    profileId = active.profileId
                )
                if (showFeedback) showMessage("Copied to NOVA Clipboard")
            }
        }
    }

    private fun saveFilteredClipboardEntry(
        decision: ClipboardFilterDecision.Allowed,
        sourceTitle: String,
        isIncognito: Boolean,
        profileId: String
    ) {
        if (isIncognito) {
            privateClipboardStore.save(
                content = decision.sanitizedText,
                isUrl = decision.isUrl,
                sourceTitle = sourceTitle,
                sourceHost = decision.host
            )
        } else {
            viewModelScope.launch {
                dataRepository.saveClipboardEntry(
                    content = decision.sanitizedText,
                    isUrl = decision.isUrl,
                    sourceTitle = sourceTitle,
                    sourceHost = decision.host,
                    profileId = profileId
                )
            }
        }
    }

    fun toggleClipboardPin(entry: ClipboardEntryEntity) {
        val activeIncognito = _activeBrowsingMode.value == BrowsingSessionMode.PRIVATE || entry.id < 0L
        if (activeIncognito) {
            privateClipboardStore.setPinned(entry.id, !entry.isPinned)
        } else {
            viewModelScope.launch {
                dataRepository.setClipboardPinned(entry.id, !entry.isPinned)
            }
        }
    }

    fun deleteClipboardEntry(entry: ClipboardEntryEntity) {
        val activeIncognito = _activeBrowsingMode.value == BrowsingSessionMode.PRIVATE || entry.id < 0L
        if (activeIncognito) {
            privateClipboardStore.deleteById(entry.id)
        } else {
            viewModelScope.launch {
                dataRepository.deleteClipboardEntry(entry.id)
            }
        }
    }

    fun clearClipboardHistory(includePinned: Boolean = false) {
        val isPrivate = _activeBrowsingMode.value == BrowsingSessionMode.PRIVATE
        if (isPrivate) {
            privateClipboardStore.clear(includePinned)
        } else {
            viewModelScope.launch {
                dataRepository.clearClipboardHistory(includePinned, currentActiveProfileId())
            }
        }
        showMessage(if (includePinned) "Clipboard history cleared" else "Cleared unpinned clipboard items")
    }

    fun openClipboardUrlInNova(url: String) {
        if (!BrowserUrlUtils.isAllowedWebUrl(url)) return
        _uiState.update { it.copy(isClipboardSheetVisible = false) }
        val active = getActiveTab()
        if (active.isHomePage) {
            loadUrlInTab(active.id, url)
            navigationHistory.resetToBrowser()
            _uiState.update {
                it.copy(
                    currentScreen = NovaScreen.BROWSER,
                    navigationDepth = navigationHistory.depth(),
                    omniboxQuery = url
                )
            }
        } else {
            createNewTab(isIncognito = active.isIncognito, initialUrl = url, switchToTab = true)
        }
    }

    // Settings pass-through helpers
    fun updateThemeMode(mode: ThemeMode) = viewModelScope.launch { settingsRepository.updateThemeMode(mode) }
    fun updateDynamicColor(v: Boolean) = viewModelScope.launch { settingsRepository.updateDynamicColor(v) }
    fun updateDynamicSiteTint(enabled: Boolean) = viewModelScope.launch { settingsRepository.updateDynamicSiteTint(enabled) }
    fun dismissOmniboxGestureHint() = viewModelScope.launch { settingsRepository.markOmniboxGestureHintSeen() }
    fun updateAccentPalette(p: AccentPalette) = viewModelScope.launch { settingsRepository.updateAccentPalette(p) }
    fun updateCustomAccentHex(hex: Long) = viewModelScope.launch { settingsRepository.updateCustomAccentHex(hex) }
    fun updateUiDensity(d: UiDensity) = viewModelScope.launch { settingsRepository.updateUiDensity(d) }
    fun updateSmoothAnimations(v: Boolean) = viewModelScope.launch { settingsRepository.updateSmoothAnimations(v) }
    fun updateWallpaper(w: WallpaperOption) = viewModelScope.launch { settingsRepository.updateWallpaper(w) }
    fun updateTabOverviewLayout(l: TabOverviewLayout) = viewModelScope.launch { settingsRepository.updateTabOverviewLayout(l) }
    fun updateSwipeNavigation(v: Boolean) = viewModelScope.launch { settingsRepository.updateSwipeNavigation(v) }
    fun updateTextZoom(pct: Int) = viewModelScope.launch { settingsRepository.updateTextZoom(pct) }
    fun updateForceDarkWebContent(v: Boolean) = viewModelScope.launch { settingsRepository.updateForceDarkWebContent(v) }
    fun updateShowGreeting(v: Boolean) = viewModelScope.launch { settingsRepository.updateShowGreeting(v) }
    fun updateShowDateProtection(v: Boolean) = viewModelScope.launch { settingsRepository.updateShowDateProtection(v) }
    fun updateShowQuickLinks(v: Boolean) = viewModelScope.launch { settingsRepository.updateShowQuickLinks(v) }
    fun updateShowFavorites(v: Boolean) = viewModelScope.launch { settingsRepository.updateShowFavorites(v) }
    fun toggleQuickLink(q: QuickLinkItem) = viewModelScope.launch { settingsRepository.toggleQuickLink(q) }
    fun updateSearchEngine(e: SearchEngine) = viewModelScope.launch { settingsRepository.updateSearchEngine(e) }
    fun updateSearchSuggestions(v: Boolean) = viewModelScope.launch { settingsRepository.updateSearchSuggestions(v) }
    fun updateHomepageUrl(url: String) = viewModelScope.launch { settingsRepository.updateHomepageUrl(url) }
    fun updateOpenLinksInNewTabs(v: Boolean) = viewModelScope.launch { settingsRepository.updateOpenLinksInNewTabs(v) }
    fun updateRestoreSession(v: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateRestoreSession(v)
        }
    }
    fun updateDesktopModeDefault(v: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateDesktopModeDefault(v)
            activeProfile.value?.let { prof ->
                dataRepository.updateProfile(prof.copy(desktopModeDefault = v))
            }
            val siteMap = siteDesktopPreferences.value.associateBy { it.domain }
            reapplyCompatibilityForTabs(siteMap, v)
        }
    }
    fun updateBackgroundMedia(v: Boolean) {
        viewModelScope.launch { settingsRepository.updateBackgroundMedia(v) }
        if (!v) {
            MediaPlaybackService.stop(getApplication())
        }
    }
    fun updateShowFeatureDiscovery(v: Boolean) = viewModelScope.launch { settingsRepository.updateShowFeatureDiscovery(v) }
    fun updateAutoSuspendTabs(v: Boolean) = viewModelScope.launch { settingsRepository.updateAutoSuspendTabs(v) }
    fun updateSafeBrowsing(v: Boolean) = viewModelScope.launch { settingsRepository.updateSafeBrowsing(v) }
    fun updateAdBlocker(v: Boolean) = viewModelScope.launch { settingsRepository.updateAdBlocker(v) }
    fun updateTrackerProtection(v: Boolean) = viewModelScope.launch { settingsRepository.updateTrackerProtection(v) }
    fun updateCustomAdBlockListUrl(url: String) = viewModelScope.launch {
        val normalized = url.trim()
        settingsRepository.updateCustomAdBlockListUrl(normalized)
        if (normalized.isNotEmpty()) refreshAdBlockFilterListsInternal(normalized)
    }
    fun updateAdBlockFilterRefreshIntervalDays(days: Int) =
        viewModelScope.launch { settingsRepository.updateAdBlockFilterRefreshIntervalDays(days) }
    fun refreshAdBlockFilterLists() =
        viewModelScope.launch { refreshAdBlockFilterListsInternal(settings.value.customAdBlockListUrl) }

    private suspend fun refreshAdBlockFilterListsInternal(customUrl: String) {
        if (!adBlockFilterRefreshMutex.tryLock()) return
        val attemptAt = System.currentTimeMillis()
        _adBlockFilterUpdateState.update { it.copy(isRefreshing = true, statusMessage = "Updating filter lists…") }
        try {
            val result = withContext(Dispatchers.IO) {
                adBlockFilterListRepository.refresh(customUrl, loadedAdBlockFilterLists)
            }
            loadedAdBlockFilterLists = result.lists
            withContext(Dispatchers.IO) { adBlockerEngine.replaceFilterLists(result.lists) }
            loadedAdBlockCustomUrl = customUrl
            val successAt = attemptAt.takeIf { result.updatedListIds.isNotEmpty() }
            settingsRepository.recordAdBlockFilterRefresh(attemptAt, successAt)
            val sourceNames = result.updatedListIds.mapNotNull { id ->
                when (id) {
                    "easylist" -> "EasyList"
                    "easyprivacy" -> "EasyPrivacy"
                    "custom" -> "Custom list"
                    else -> null
                }
            }
            val statusMessage = when {
                result.errors.isEmpty() -> if (sourceNames.isEmpty()) "Filter lists are up to date." else "Updated ${sourceNames.joinToString()}."
                result.updatedListIds.isEmpty() -> "Update failed; keeping the last available lists. ${result.errors.values.first()}"
                else -> "Updated ${sourceNames.joinToString()}; unavailable lists are using saved copies."
            }
            _adBlockFilterUpdateState.value = AdBlockFilterUpdateState(
                isRefreshing = false,
                statusMessage = statusMessage,
                supportedRuleCount = result.lists.sumOf { it.rules.size },
                unsupportedLineCount = result.lists.sumOf { it.unsupportedLineCount },
                lastSuccessfulUpdateAt = successAt ?: settings.value.adBlockFilterLastSuccessAt
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            settingsRepository.recordAdBlockFilterRefresh(attemptAt)
            _adBlockFilterUpdateState.update {
                it.copy(isRefreshing = false, statusMessage = "Update failed; keeping the last available lists. ${error.message ?: "Unexpected error"}")
            }
        } finally {
            adBlockFilterRefreshMutex.unlock()
        }
    }
    fun updateHttpsOnlyWarning(v: Boolean) = viewModelScope.launch { settingsRepository.updateHttpsOnlyWarning(v) }
    fun updateBlockThirdPartyCookies(v: Boolean) = viewModelScope.launch { settingsRepository.updateBlockThirdPartyCookies(v) }
    fun updateAntiFingerprinting(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateAntiFingerprinting(enabled)
            val siteMap = siteDesktopPreferences.value.associateBy { it.domain }
            val defaultMode = activeProfile.value?.desktopModeDefault ?: settings.value.desktopModeDefault
            reapplyCompatibilityForTabs(siteMap, defaultMode, forceReloadMatchingActive = false)
        }
    }
    fun updateIncognitoScreenshots(v: Boolean) = viewModelScope.launch { settingsRepository.updateIncognitoBlockScreenshots(v) }
    fun updateClearDataOnExit(v: Boolean) = viewModelScope.launch { settingsRepository.updateClearDataOnExit(v) }
    fun updateAskBeforeDownloading(v: Boolean) = viewModelScope.launch { settingsRepository.updateAskBeforeDownloading(v) }
    fun updateWifiOnlyDownloads(v: Boolean) = viewModelScope.launch { settingsRepository.updateWifiOnlyDownloads(v) }
    fun updateAppLock(enabled: Boolean, pinHash: String? = null) =
        viewModelScope.launch { settingsRepository.updateAppLock(enabled, pinHash) }

    fun resetAccentDefault() = viewModelScope.launch { settingsRepository.resetAccentDefault() }

    fun requestTogglePrivateTabLock(enabled: Boolean) {
        val hasConfiguredPin = settings.value.appLockPinHash.isNotBlank()
        if (enabled && !AppLockManager.canAuthenticatePrivateTabs(getApplication(), hasConfiguredPin)) {
            showMessage("Set a device PIN, pattern, password, biometric, or NOVA App Lock PIN first.")
            return
        }
        updatePrivateTabLockEnabled(enabled)
    }

    fun verifyPrivatePin(pin: String): Boolean {
        val remainingMs = AppLockManager.pinAttemptLimiter.remainingLockoutMs()
        if (remainingMs > 0L) {
            val seconds = ((remainingMs + 999L) / 1000L).coerceAtLeast(1L)
            showMessage("Too many incorrect PIN attempts. Try again in ${seconds}s.")
            return false
        }
        val hash = settings.value.appLockPinHash
        if (hash.isBlank()) return false
        val ok = AppLockManager.verifyPin(pin, hash)
        if (ok) {
            AppLockManager.pinAttemptLimiter.recordSuccess()
            if (AppLockManager.needsRehash(hash)) {
                viewModelScope.launch {
                    val upgraded = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                        AppLockManager.hashPin(pin)
                    }
                    settingsRepository.updateAppLock(settings.value.appLockEnabled, upgraded)
                }
            }
            unlockPrivateSession()
        } else {
            val lockoutMs = AppLockManager.pinAttemptLimiter.recordFailure()
            if (lockoutMs > 0L) {
                val seconds = ((lockoutMs + 999L) / 1000L).coerceAtLeast(1L)
                showMessage("Too many incorrect PIN attempts. Locked for ${seconds}s.")
            }
        }
        return ok
    }

    fun upgradePinHashIfLegacy(pin: String) {
        val hash = settings.value.appLockPinHash
        if (!AppLockManager.needsRehash(hash)) return
        viewModelScope.launch {
            val upgraded = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                AppLockManager.hashPin(pin)
            }
            settingsRepository.updateAppLock(settings.value.appLockEnabled, upgraded)
        }
    }

    fun updatePrivateTabLockEnabled(enabled: Boolean) {
        _uiState.update { it.copy(isPrivateSessionUnlocked = !enabled) }
        viewModelScope.launch { settingsRepository.updatePrivateTabLockEnabled(enabled) }
    }

    fun updatePrivateLockOnBackground(enabled: Boolean) =
        viewModelScope.launch { settingsRepository.updatePrivateLockOnBackground(enabled) }

    fun updateDisplayRefreshMode(mode: DisplayRefreshMode) =
        viewModelScope.launch { settingsRepository.updateDisplayRefreshMode(mode) }

    fun updateWallpaperPreset(presetId: String) =
        viewModelScope.launch { settingsRepository.updateWallpaperPreset(presetId) }

    fun updateWallpaperCustom(path: String) =
        viewModelScope.launch { settingsRepository.updateWallpaperCustom(path) }

    fun applyWallpaperDraft(draft: BrowserSettings) =
        viewModelScope.launch { settingsRepository.applyWallpaperDraft(draft) }

    fun clearCustomWallpaper() = viewModelScope.launch {
        CustomWallpaperStorage.deleteCustomWallpaper(getApplication(), settings.value.wallpaperCustomPath)
        settingsRepository.applyWallpaperDraft(
            settings.value.copy(
                wallpaperCustomPath = "",
                wallpaperPresetId = if (settings.value.wallpaperPresetId == "CUSTOM_PHOTO") "AURORA_LAVENDER" else settings.value.wallpaperPresetId
            )
        )
    }

    fun updateDownloadLocation(treeUri: String, folderLabel: String) = viewModelScope.launch {
        downloadManager.updateStoragePreference(treeUri, folderLabel)
        settingsRepository.updateDownloadLocation(treeUri, folderLabel)
    }

    fun restoreDefaultDownloadLocation() = updateDownloadLocation("", "Downloads (Public)")

    // =========================================================================
    // In-App GitHub Release Updater
    // =========================================================================

    fun updateAutoCheckUpdates(enabled: Boolean) = viewModelScope.launch {
        settingsRepository.updateAutoCheckUpdates(enabled)
    }

    fun openUpdateSheet() {
        _uiState.update { it.copy(isUpdateSheetVisible = true) }
    }

    fun dismissUpdateSheet() {
        _uiState.update { it.copy(isUpdateSheetVisible = false) }
    }

    fun skipUpdateVersion(buildCode: Int) = viewModelScope.launch {
        if (buildCode > 0) {
            settingsRepository.updateSkippedUpdateBuild(buildCode)
            showMessage("Skipped update Build $buildCode")
        }
        _uiState.update { it.copy(isUpdateSheetVisible = false) }
    }

    fun checkForUpdates(manual: Boolean) {
        if (!manual) {
            if (hasTriggeredStartupUpdateCheck) return
            hasTriggeredStartupUpdateCheck = true
        }
        if (updateCheckJob?.isActive == true) return
        val currentState = updateState.value
        if (currentState is UpdateState.Downloading) {
            if (manual) openUpdateSheet()
            return
        }

        updateCheckJob = viewModelScope.launch {
            val currentSettings = runCatching { settingsRepository.settingsFlow.first() }
                .getOrElse { settings.value }
            val now = System.currentTimeMillis()

            if (!manual) {
                if (!currentSettings.autoCheckUpdates) return@launch
                val elapsed = now - currentSettings.lastUpdateCheckTimestamp
                if (currentSettings.lastUpdateCheckTimestamp > 0L &&
                    elapsed in 0L until GitHubUpdateManager.AUTO_CHECK_INTERVAL_MILLIS
                ) {
                    return@launch
                }
            }

            val result = updateManager.checkForUpdates()
            if (result is UpdateState.Available || result is UpdateState.UpToDate) {
                settingsRepository.updateLastUpdateCheckTimestamp(System.currentTimeMillis())
            }

            when (result) {
                is UpdateState.Available -> {
                    val isSkipped = result.release.buildNumber > 0 &&
                        result.release.buildNumber == currentSettings.skippedUpdateBuild
                    if (manual || !isSkipped) {
                        _uiState.update { it.copy(isUpdateSheetVisible = true) }
                    }
                }
                is UpdateState.UpToDate -> {
                    if (manual) {
                        showMessage("NOVA Browser is up to date (v${result.currentVersionName})")
                    }
                }
                is UpdateState.Error -> {
                    if (manual) {
                        showMessage(result.message)
                    }
                }
                else -> Unit
            }
        }
    }

    fun downloadAndInstallUpdate() {
        when (val state = updateState.value) {
            is UpdateState.ReadyToInstall -> {
                installDownloadedUpdate(state.apkFile)
            }
            is UpdateState.Downloading -> Unit
            is UpdateState.Available -> startApkDownloadAndInstall(state.release)
            is UpdateState.Error -> {
                val release = state.release
                if (release != null) {
                    startApkDownloadAndInstall(release)
                } else {
                    checkForUpdates(manual = true)
                }
            }
            else -> checkForUpdates(manual = true)
        }
    }

    private fun startApkDownloadAndInstall(release: com.example.update.GitHubReleaseInfo) {
        if (updateDownloadJob?.isActive == true) return
        updateDownloadJob = viewModelScope.launch {
            val result = updateManager.downloadUpdate(release)
            when (result) {
                is UpdateState.ReadyToInstall -> {
                    installDownloadedUpdate(result.apkFile)
                }
                is UpdateState.Error -> {
                    showMessage(result.message)
                }
                else -> Unit
            }
        }
    }

    private fun installDownloadedUpdate(apkFile: File) {
        val result = updateManager.launchInstaller(apkFile) { settingsIntent ->
            pendingInstallAfterPermission = true
            val launcher = unknownSourcesPermissionLauncher
            if (launcher != null) {
                showMessage("Allow NOVA Browser to install updates, then return to continue.")
                launcher(settingsIntent)
            } else {
                val fallback = Intent(settingsIntent).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                runCatching { getApplication<Application>().startActivity(fallback) }
                    .onFailure { showMessage("Unable to open Install Unknown Apps settings.") }
            }
        }
        result.onFailure { err ->
            showMessage(err.localizedMessage ?: "Unable to launch package installer.")
        }
    }

    fun onReturnedFromUnknownSourcesSettings() {
        if (!pendingInstallAfterPermission) return
        pendingInstallAfterPermission = false
        if (updateManager.canRequestPackageInstalls()) {
            val ready = updateState.value as? UpdateState.ReadyToInstall
            if (ready != null) {
                installDownloadedUpdate(ready.apkFile)
            }
        } else {
            showMessage("Enable 'Install unknown apps' to install the NOVA Browser update.")
        }
    }

    fun updateWallpaperAdjustments(
        scale: Float? = null,
        offsetX: Float? = null,
        offsetY: Float? = null,
        brightness: Float? = null,
        dimAlpha: Float? = null,
        blurDp: Float? = null,
        overlayOpacity: Float? = null
    ) = viewModelScope.launch {
        settingsRepository.updateWallpaperAdjustments(
            scale, offsetX, offsetY, brightness, dimAlpha, blurDp, overlayOpacity
        )
    }

    fun resetWallpaperDefaults() =
        viewModelScope.launch { settingsRepository.resetWallpaperDefaults() }

    fun updateSurfaceTransparency(alpha: Float) =
        viewModelScope.launch { settingsRepository.updateSurfaceTransparency(alpha) }

    fun viewModelScopeAddRule(domain: String, isException: Boolean) =
        viewModelScope.launch { dataRepository.addBlockRule(domain, isException) }

    fun viewModelScopeRemoveRule(id: Long) =
        viewModelScope.launch { dataRepository.removeBlockRule(id) }

    fun toggleSiteAdBlockException(pageUrl: String) {
        val host = BrowserUrlUtils.extractDisplayHost(pageUrl)
        if (host.isBlank()) return
        viewModelScope.launch {
            if (adBlockerEngine.isSiteExcepted(pageUrl)) {
                dataRepository.removeExceptionForDomain(host)
                showMessage("AdBlock enabled for $host")
            } else {
                dataRepository.addBlockRule(host, isException = true)
                showMessage("AdBlock paused on $host")
            }
        }
    }

    fun addFavorite(title: String, url: String, colorHex: Long) =
        viewModelScope.launch { dataRepository.addFavorite(title, url, colorHex) }

    fun updateFavorite(favorite: FavoriteEntity) =
        viewModelScope.launch { dataRepository.updateFavorite(favorite) }

    fun reorderFavorites(reordered: List<FavoriteEntity>) =
        viewModelScope.launch { dataRepository.reorderFavorites(reordered) }

    fun deleteFavorite(id: Long) =
        viewModelScope.launch { dataRepository.deleteFavorite(id) }

    fun addBookmark(title: String, url: String) =
        viewModelScope.launch { dataRepository.addBookmark(title, url) }

    fun deleteBookmark(id: Long) =
        viewModelScope.launch { dataRepository.deleteBookmark(id) }

    fun deleteHistoryItem(id: Long) =
        viewModelScope.launch { dataRepository.deleteHistoryItem(id) }

    fun clearHistory() =
        viewModelScope.launch { dataRepository.clearHistory() }

    fun deleteDownloadRecord(id: Long) = viewModelScope.launch {
        downloadManager.cancelDownload(id)
        dataRepository.deleteDownload(id)
        refreshStorageTelemetry()
    }

    fun clearDownloadHistory() = viewModelScope.launch {
        downloads.value.forEach { downloadManager.cancelDownload(it.id) }
        dataRepository.clearDownloads()
        refreshStorageTelemetry()
    }

    fun setMaxConcurrentDownloads(count: Int) {
        val clamped = count.coerceIn(1, 4)
        downloadManager.maxConcurrentDownloads = clamped
        _maxConcurrentDownloads.value = clamped
        downloadManager.dispatchQueue()
    }

    fun renameMediaFile(item: com.example.media.MediaItem, newName: String) {
        viewModelScope.launch {
            mediaLibraryManager.renameMediaFile(item, newName)
                .onSuccess { showMessage("Renamed to ${it.fileName}") }
                .onFailure { showMessage(it.localizedMessage ?: "Rename failed") }
        }
    }

    fun deleteMediaFile(item: com.example.media.MediaItem) {
        viewModelScope.launch {
            mediaLibraryManager.deleteMediaFile(item)
                .onSuccess {
                    refreshStorageTelemetry()
                    showMessage("Deleted ${item.fileName}")
                }
                .onFailure { showMessage(it.localizedMessage ?: "Delete failed") }
        }
    }

    fun openImageSearchDialog(initialImageUrl: String? = null) {
        _uiState.update {
            it.copy(
                isImageSearchDialogVisible = true,
                imageSearchInitialUrl = initialImageUrl
            )
        }
    }

    fun dismissImageSearchDialog() {
        _uiState.update {
            it.copy(
                isImageSearchDialogVisible = false,
                imageSearchInitialUrl = null
            )
        }
    }

    fun performImageSearch(searchUrl: String) {
        val active = getActiveTab()
        createNewTab(
            isIncognito = active.isIncognito,
            initialUrl = searchUrl,
            switchToTab = true
        )
        navigateToScreen(NovaScreen.BROWSER)
    }

    // Phase 5B: Smart Link Preview
    fun openSmartLinkPreview(rawUrl: String, imageUrl: String? = null) {
        val cleanUrl = rawUrl.trim()
        if (cleanUrl.isBlank()) return
        val active = getActiveTab()
        linkPreviewJob?.cancel()
        _uiState.update {
            it.copy(
                linkPreviewState = SmartLinkPreviewState(
                    url = cleanUrl,
                    imageUrl = imageUrl?.trim()?.takeIf { img -> img.isNotBlank() },
                    isLoading = true
                )
            )
        }
        linkPreviewJob = viewModelScope.launch {
            val fetched = LinkPreviewFetcher.fetchPreview(
                rawUrl = cleanUrl,
                imageUrl = imageUrl,
                isIncognito = active.isIncognito,
                safeBrowsingEnabled = settings.value.safeBrowsingEnabled,
                safeBrowsingChecker = safeBrowsingChecker
            )
            _uiState.update { it.copy(linkPreviewState = fetched) }
        }
    }

    fun retrySmartLinkPreview() {
        val current = _uiState.value.linkPreviewState ?: return
        openSmartLinkPreview(current.url, current.imageUrl)
    }

    fun dismissSmartLinkPreview() {
        linkPreviewJob?.cancel()
        linkPreviewJob = null
        _uiState.update { it.copy(linkPreviewState = null) }
    }

    // Phase 5C: Quick Translation Popup
    fun openQuickTranslation(
        rawText: String,
        targetLangCode: String = lastQuickTranslateTargetLang
    ) {
        val (prepared, truncated) = QuickTranslationEngine.prepareInputText(rawText)
        if (prepared.isBlank()) {
            showMessage("Select webpage text to translate")
            return
        }
        val cleanTarget = targetLangCode.trim().ifBlank { "en" }
        lastQuickTranslateTargetLang = cleanTarget
        quickTranslateJob?.cancel()
        _uiState.update {
            it.copy(
                quickTranslationState = QuickTranslationState(
                    sourceText = prepared,
                    targetLangCode = cleanTarget,
                    isLoading = true,
                    wasTruncated = truncated
                )
            )
        }
        quickTranslateJob = viewModelScope.launch {
            val result = QuickTranslationEngine.translate(prepared, cleanTarget)
            _uiState.update { state ->
                val cur = state.quickTranslationState ?: return@update state
                val next = result.fold(
                    onSuccess = { parsed ->
                        cur.copy(
                            translatedText = parsed.translatedText,
                            detectedSourceLangCode = parsed.detectedSourceLangCode,
                            isLoading = false,
                            errorMessage = null
                        )
                    },
                    onFailure = { err ->
                        cur.copy(
                            isLoading = false,
                            errorMessage = err.localizedMessage?.takeIf { msg -> msg.isNotBlank() }
                                ?: "Translation request failed. Check your connection and try again."
                        )
                    }
                )
                state.copy(quickTranslationState = next)
            }
        }
    }

    fun changeQuickTranslateTargetLanguage(langCode: String) {
        val current = _uiState.value.quickTranslationState ?: return
        openQuickTranslation(current.sourceText, langCode)
    }

    fun retryQuickTranslation() {
        val current = _uiState.value.quickTranslationState ?: return
        openQuickTranslation(current.sourceText, current.targetLangCode)
    }

    fun dismissQuickTranslation() {
        quickTranslateJob?.cancel()
        quickTranslateJob = null
        _uiState.update { it.copy(quickTranslationState = null) }
    }

    // Phase 5D: QR Link Sharing
    fun openQrShareForActiveTab() {
        val tab = getActiveTab()
        if (tab.isHomePage || tab.url.isBlank()) {
            showMessage("Open an HTTP or HTTPS page to generate a QR code")
            return
        }
        openQrShare(tab.url, tab.title)
    }

    fun openQrShare(url: String, title: String = "") {
        val check = QrCodeGenerator.validateShareableUrl(url)
        if (check.isFailure) {
            showMessage(check.exceptionOrNull()?.localizedMessage ?: "Unsupported URL for QR sharing")
            return
        }
        _uiState.update {
            it.copy(
                qrShareUrl = check.getOrNull(),
                qrShareTitle = title.ifBlank { BrowserUrlUtils.extractDisplayHost(url) }
            )
        }
    }

    fun dismissQrShareDialog() {
        _uiState.update { it.copy(qrShareUrl = null, qrShareTitle = null) }
    }

    // Phase 6 Stage 1: Web Automation Foundation
    fun saveAutomationWorkflow(
        existingId: String?,
        name: String,
        description: String,
        enabled: Boolean,
        allowedDomainsRaw: String,
        steps: List<AutomationStep>
    ): String? {
        if (getActiveTab().isIncognito) {
            return "Workflows cannot be created or modified while in Private Mode."
        }
        val validationError = AutomationSafetyPolicy.validateWorkflow(name, allowedDomainsRaw, steps)
        if (validationError != null) {
            return validationError
        }
        val normalizedDomains = AutomationSafetyPolicy.parseAllowedDomains(allowedDomainsRaw).joinToString(", ")
        val now = System.currentTimeMillis()
        val profileId = currentActiveProfileId()
        viewModelScope.launch {
            val existing = existingId?.let { id ->
                automationWorkflows.value.firstOrNull { it.id == id }
            }
            val entity = AutomationWorkflowEntity(
                id = existing?.id ?: UUID.randomUUID().toString(),
                profileId = existing?.profileId ?: profileId,
                name = name.trim(),
                description = description.trim(),
                enabled = enabled,
                allowedDomains = normalizedDomains,
                stepsJson = AutomationStepCodec.encode(steps),
                createdAt = existing?.createdAt ?: now,
                updatedAt = now
            )
            dataRepository.upsertAutomationWorkflow(entity)
            showMessage(if (existing == null) "Workflow saved" else "Workflow updated")
        }
        return null
    }

    fun toggleAutomationWorkflowEnabled(workflow: AutomationWorkflowEntity) {
        if (getActiveTab().isIncognito) {
            showMessage("Switch to Normal mode to modify saved workflows")
            return
        }
        viewModelScope.launch {
            dataRepository.setAutomationWorkflowEnabled(workflow.id, !workflow.enabled)
        }
    }

    fun duplicateAutomationWorkflow(workflow: AutomationWorkflowEntity) {
        if (getActiveTab().isIncognito) {
            showMessage("Switch to Normal mode to duplicate workflows")
            return
        }
        viewModelScope.launch {
            dataRepository.duplicateAutomationWorkflow(workflow, UUID.randomUUID().toString())
            showMessage("Duplicated \"${workflow.name}\"")
        }
    }

    fun deleteAutomationWorkflow(workflowId: String) {
        if (getActiveTab().isIncognito) {
            showMessage("Switch to Normal mode to delete workflows")
            return
        }
        if (automationEngine.state.value.isActive && automationEngine.state.value.workflowId == workflowId) {
            automationEngine.cancel("Stopped because workflow was deleted.")
        }
        viewModelScope.launch {
            dataRepository.deleteAutomationWorkflow(workflowId)
            showMessage("Workflow deleted")
        }
    }

    fun runAutomationWorkflow(workflow: AutomationWorkflowEntity) {
        val activeTab = getActiveTab()
        if (activeTab.isIncognito && settings.value.privateTabLockEnabled && !_uiState.value.isPrivateSessionUnlocked) {
            showMessage("Unlock Private Tabs before running automation in Private Mode")
            return
        }
        val result = automationEngine.startWorkflow(workflow, activeTab)
        if (result.isFailure) {
            showMessage(result.exceptionOrNull()?.localizedMessage ?: "Unable to start workflow")
        } else {
            scheduledRefreshController.reEvaluateAll()
            showMessage("Running \"${workflow.name}\" on ${if (activeTab.isIncognito) "Private tab" else "active tab"}")
        }
    }

    fun pauseAutomationWorkflow() {
        automationEngine.pause()
    }

    fun resumeAutomationWorkflow() {
        automationEngine.resume()
    }

    fun cancelAutomationWorkflow() {
        automationEngine.cancel()
        scheduledRefreshController.reEvaluateAll()
    }

    fun confirmAutomationSensitiveAction(approved: Boolean) {
        automationEngine.confirmPendingAction(approved)
    }

    fun dismissAutomationStatus() {
        automationEngine.dismissCompletedOrFailedBanner()
    }

    override fun onCleared() {
        scheduledRefreshController.cancelAll()
        automationEngine.shutdown()
        screenshotJob?.cancel()
        linkPreviewJob?.cancel()
        quickTranslateJob?.cancel()
        FullPageCaptureEngine.cleanupAllTempCaptures(getApplication())
        privateClipboardStore.wipeAll()
        statsFlushJob?.cancel()
        flushSecurityStatsAsync()
        flushNormalSessionSync("view_model_cleared")
        normalUndoTabTimerJob?.cancel()
        privateUndoTabTimerJob?.cancel()
        finalizePendingClosedTab(forIncognito = false)
        finalizePendingClosedTab(forIncognito = true)
        pendingFilePathCallback?.onReceiveValue(null)
        pendingFilePathCallback = null
        MediaPlaybackService.stop(getApplication())
        ttsController?.shutdown()
        webViewPool.destroyAll()
        super.onCleared()
    }

    companion object {
        private const val MAX_IN_MEMORY_THUMBNAILS = 6
    }
}
