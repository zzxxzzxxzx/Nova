package com.example.ui

import android.app.Activity
import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.view.View
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.example.browser.BrowserUrlUtils
import com.example.browser.BrowsingSessionMode
import com.example.browser.NormalSessionCodec
import com.example.browser.NormalTabSessionStore
import com.example.browser.OmniboxSuggestion
import com.example.browser.PageIntelligenceExtractor
import com.example.browser.RestoredNormalSession
import com.example.browser.SearchSuggestionsClient
import com.example.browser.TabSession
import com.example.browser.TabSessionCoordinator
import com.example.browser.TabSessionsSnapshot
import com.example.browser.TextSelectionAction
import com.example.browser.TopicClassifier
import com.example.browser.WebViewEventCallbacks
import com.example.browser.WebViewPoolManager
import com.example.data.db.BookmarkEntity
import com.example.data.db.BrowserDataRepository
import com.example.data.db.CustomBlockRuleEntity
import com.example.data.db.DownloadEntity
import com.example.data.db.FavoriteEntity
import com.example.data.db.HistoryEntity
import com.example.data.db.NovaDatabase
import com.example.data.db.ReadingListEntity
import com.example.data.db.WebNoteEntity
import com.example.data.db.WorkspaceEntity
import com.example.data.settings.AddressBarPosition
import com.example.data.settings.BrowserSettings
import com.example.data.settings.DisplayRefreshMode
import com.example.data.settings.QuickLinkItem
import com.example.data.settings.SearchEngine
import com.example.data.settings.SettingsRepository
import com.example.data.settings.TabOverviewLayout
import com.example.data.settings.ThemeMode
import com.example.data.settings.ToolbarAction
import com.example.data.settings.TransparencyPreset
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
import com.example.media.MediaPlaybackPolicy
import com.example.media.MediaPlaybackService
import com.example.media.MediaTransitionEvent
import com.example.media.TabMediaStatus
import com.example.media.WebMediaSnapshot
import com.example.security.AdBlockerEngine
import com.example.security.AppLockManager
import com.example.security.BlockCategory
import com.example.security.DomainPrivacyReport
import com.example.security.IdnSecurityEngine
import com.example.security.SafeBrowsingChecker
import com.example.security.SecurityCheckStatus
import com.example.security.SecurityEventItem
import com.example.security.SecurityRiskLevel
import com.example.ui.theme.AccentPalette
import com.example.ui.wallpaper.CustomWallpaperStorage
import com.example.voice.NovaTtsController
import com.example.voice.VoiceAction
import com.example.voice.VoiceCommandProcessor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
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
import com.example.media.NovaMediaLifecycleManager
import com.example.performance.AdaptiveMemoryManager
import com.example.security.PrivacyUrlCleaner
import com.example.security.SitePermissionManager
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap

class NovaBrowserViewModel(application: Application) : AndroidViewModel(application) {

    private val db = NovaDatabase.getInstance(application)
    val dataRepository = BrowserDataRepository(db)
    val settingsRepository = SettingsRepository(application)
    val adBlockerEngine = AdBlockerEngine()
    private val safeBrowsingChecker = SafeBrowsingChecker()
    private val suggestionsClient = SearchSuggestionsClient()
    val downloadManager = NovaDownloadManager(application, dataRepository, safeBrowsingChecker)
    val sitePermissionManager = SitePermissionManager(application, dataRepository, viewModelScope)
    val mediaLifecycleManager = NovaMediaLifecycleManager(application)

    val settings: StateFlow<BrowserSettings> = settingsRepository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, BrowserSettings())

    val bookmarks: StateFlow<List<BookmarkEntity>> = dataRepository.bookmarks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val history: StateFlow<List<HistoryEntity>> = dataRepository.history
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favorites: StateFlow<List<FavoriteEntity>> = dataRepository.favorites
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloads: StateFlow<List<DownloadEntity>> = dataRepository.downloads
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val blockRules: StateFlow<List<CustomBlockRuleEntity>> = dataRepository.blockRules
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sitePermissions: StateFlow<List<SitePermissionEntity>> = dataRepository.sitePermissions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val readingList: StateFlow<List<ReadingListEntity>> = dataRepository.readingList
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val webNotes: StateFlow<List<WebNoteEntity>> = dataRepository.webNotes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val workspaces: StateFlow<List<WorkspaceEntity>> = dataRepository.workspaces
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val domainReports: StateFlow<Map<String, DomainPrivacyReport>> = adBlockerEngine.domainReports

    private val _securityEvents = MutableStateFlow<List<SecurityEventItem>>(emptyList())
    val securityEvents: StateFlow<List<SecurityEventItem>> = _securityEvents.asStateFlow()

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

    private var suggestionJob: Job? = null
    private var normalUndoTabTimerJob: Job? = null
    private var privateUndoTabTimerJob: Job? = null
    private var sessionPersistDebounceJob: Job? = null
    private var externalIntentLauncher: ((Intent) -> Unit)? = null
    private var fileChooserLauncher: ((acceptTypes: Array<String>, allowMultiple: Boolean) -> Unit)? = null
    private var osPermissionLauncher: ((permission: String) -> Unit)? = null
    private val osPermissionQueue = ArrayDeque<Pair<String, (Boolean) -> Unit>>()
    private var activeOsPermissionCallback: ((Boolean) -> Unit)? = null
    private var pendingFilePathCallback: ValueCallback<Array<Uri>>? = null
    private var customViewCallback: WebChromeClient.CustomViewCallback? = null
    private var ttsController: NovaTtsController? = null
    private val navSeqByTab = ConcurrentHashMap<String, Long>()
    private val userDismissedMediaByTab = ConcurrentHashMap<String, Boolean>()
    private val normalSessionStore = NormalTabSessionStore(application)
    @Volatile
    private var hasCompletedInitialSessionRestore = false
    @Volatile
    private var hasUserMutatedNormalSession = false

    private val webCallbacks: WebViewEventCallbacks = object : WebViewEventCallbacks {
        override fun onPageStarted(tabId: String, url: String) {
            userDismissedMediaByTab.remove(tabId)
            val reset = MediaPlaybackPolicy.applyLifecycleReset(MediaTransitionEvent.PAGE_STARTED)
            val tab = sessionCoordinator.findTab(tabId)
            updateTab(tabId) {
                it.copy(
                    isHomePage = false,
                    url = url,
                    isLoading = true,
                    progress = 15,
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
                    lastActiveAt = System.currentTimeMillis()
                )
            }
            stopMediaServiceIfNothingPlaying()
            if (tabId == _activeTabId.value) {
                _uiState.update { it.copy(omniboxQuery = url) }
            }
            if (tab != null && !tab.isIncognito && !url.startsWith("about:")) {
                hasUserMutatedNormalSession = true
                scheduleDebouncedSessionPersist()
            }
        }

        override fun onPageFinished(tabId: String, url: String, title: String) {
            val tab = sessionCoordinator.findTab(tabId)
            val resolvedTitle = title.ifBlank { BrowserUrlUtils.extractDisplayHost(url) }
            val snap = sessionCoordinator.currentSnapshot()
            val groupingForTabSession = if (tab?.isIncognito == true) {
                snap.privateSession.isTopicGroupingActive
            } else {
                snap.normal.isTopicGroupingActive
            }
            updateTab(tabId) {
                it.copy(
                    url = url,
                    title = resolvedTitle,
                    isLoading = false,
                    progress = 100,
                    isSecureHttps = url.startsWith("https://", ignoreCase = true),
                    thumbnail = webViewPool.captureThumbnail(tabId) ?: it.thumbnail,
                    topicGroup = if (groupingForTabSession) {
                        TopicClassifier.inferTopic(resolvedTitle, url)
                    } else it.topicGroup,
                    updatedAt = System.currentTimeMillis()
                )
            }
            if (tab != null && !tab.isIncognito && !url.startsWith("about:")) {
                hasUserMutatedNormalSession = true
                viewModelScope.launch {
                    dataRepository.recordHistory(resolvedTitle, url)
                    persistSessionIfEnabled()
                }
            }
        }

        override fun onProgressChanged(tabId: String, progress: Int) {
            updateTab(tabId) { it.copy(progress = progress, isLoading = progress < 100) }
        }

        override fun onTitleReceived(tabId: String, title: String) {
            val tab = sessionCoordinator.findTab(tabId)
            updateTab(tabId) { it.copy(title = title) }
            if (tab != null && !tab.isIncognito && !tab.isHomePage) {
                scheduleDebouncedSessionPersist()
            }
        }

        override fun onFaviconReceived(tabId: String, icon: Bitmap?) {
            if (icon != null) {
                val tab = sessionCoordinator.findTab(tabId)
                updateTab(tabId) { it.copy(favicon = icon) }
                if (tab != null && !tab.isIncognito) {
                    viewModelScope.launch(Dispatchers.IO) {
                        normalSessionStore.saveFaviconSync(tabId, icon)
                    }
                }
            }
        }

        override fun onNavigationStateChanged(tabId: String, canGoBack: Boolean, canGoForward: Boolean) {
            updateTab(tabId) { it.copy(canGoBack = canGoBack, canGoForward = canGoForward) }
        }

        override fun onResourceBlocked(tabId: String, category: BlockCategory) {
            updateTab(tabId) {
                when (category) {
                    BlockCategory.TRACKER -> it.copy(trackersBlocked = it.trackersBlocked + 1)
                    BlockCategory.AD, BlockCategory.CUSTOM -> it.copy(adsBlocked = it.adsBlocked + 1)
                    BlockCategory.NONE -> it
                }
            }
            viewModelScope.launch {
                when (category) {
                    BlockCategory.TRACKER -> settingsRepository.incrementTrackersBlocked()
                    BlockCategory.AD, BlockCategory.CUSTOM -> settingsRepository.incrementAdsBlocked()
                    BlockCategory.NONE -> Unit
                }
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
            viewModelScope.launch {
                settingsRepository.incrementBlockedSubresources()
            }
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
            val tab = sessionCoordinator.findTab(tabId) ?: getActiveTab()
            when (action) {
                TextSelectionAction.CLIP_NOTE -> {
                    viewModelScope.launch {
                        dataRepository.saveNote(
                            title = "Clip: ${tab.title.take(36)}",
                            content = selectedText,
                            linkedUrl = tab.url,
                            linkedTitle = tab.title,
                            isClip = true
                        )
                        showMessage("Clipped selection to Notes")
                    }
                }

                TextSelectionAction.SEARCH -> {
                    loadInputInActiveTab(selectedText)
                }

                TextSelectionAction.TRANSLATE -> {
                    val encoded = runCatching { URLEncoder.encode(selectedText, "UTF-8") }.getOrDefault(selectedText)
                    loadUrlInTab(
                        tabId,
                        "https://translate.google.com/?sl=auto&tl=en&text=$encoded&op=translate"
                    )
                }
            }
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
    }

    val webViewPool: WebViewPoolManager = WebViewPoolManager(application, adBlockerEngine, webCallbacks, safeBrowsingChecker)

    init {
        if (WebViewFeature.isFeatureSupported(WebViewFeature.START_SAFE_BROWSING)) {
            runCatching { WebViewCompat.startSafeBrowsing(application) {} }
        }

        // Purge any stale incognito WebView profile remnants after a process kill
        runCatching { webViewPool.wipeIncognitoSessionData() }

        // Synchronously restore normal tabs before any user action or external VIEW intent runs
        if (normalSessionStore.isRestoreEnabledSync()) {
            val restored = normalSessionStore.loadSessionSync(BrowserUrlUtils::isAllowedWebUrl)
            if (restored != null && restored.tabs.isNotEmpty()) {
                applyRestoredNormalSession(restored, switchToNormalMode = true)
                hasCompletedInitialSessionRestore = true
                normalSessionStore.pruneOrphanedArtifacts(restored.tabs.mapTo(HashSet()) { it.id })
            }
        }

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
            }
        }

        viewModelScope.launch {
            val initialSettings = runCatching { settingsRepository.settingsFlow.first() }
                .onFailure { err ->
                    NovaDiagnostics.log(
                        category = DiagnosticCategory.FATAL_EXCEPTION,
                        severity = DiagnosticSeverity.WARNING,
                        title = "Initial settings read recovered with defaults",
                        detail = "Using default BrowserSettings after startup read failure.",
                        throwable = err
                    )
                }
                .getOrDefault(BrowserSettings())
            _uiState.update {
                it.copy(
                    isAppLocked = initialSettings.appLockEnabled,
                    isPrivateSessionUnlocked = !initialSettings.privateTabLockEnabled
                )
            }
            normalSessionStore.setRestoreEnabledSync(initialSettings.restorePreviousSession)
            if (!initialSettings.restorePreviousSession) {
                if (hasCompletedInitialSessionRestore && !hasUserMutatedNormalSession) {
                    val fresh = TabSession(isIncognito = false)
                    val (evicted, snap) = sessionCoordinator.replaceNormalSessionTabs(
                        restoredTabs = listOf(fresh),
                        activeIndex = 0,
                        switchToNormalMode = true
                    )
                    evicted.forEach { webViewPool.destroyTab(it.id, false, snap.privateSession.tabs.size) }
                    syncFlowsFromCoordinator(snap)
                    _uiState.update { it.copy(omniboxQuery = "") }
                }
            } else if (!hasCompletedInitialSessionRestore &&
                !hasUserMutatedNormalSession &&
                initialSettings.savedSessionJson.isNotBlank()
            ) {
                // Upgrade fallback from legacy DataStore-only session JSON
                restoreSavedTabs(initialSettings.savedSessionJson)
            }
        }
    }

    fun registerExternalIntentLauncher(launcher: (Intent) -> Unit) {
        externalIntentLauncher = launcher
    }

    fun registerFileChooserLauncher(launcher: (acceptTypes: Array<String>, allowMultiple: Boolean) -> Unit) {
        fileChooserLauncher = launcher
    }

    fun registerOsPermissionLauncher(launcher: (permission: String) -> Unit) {
        osPermissionLauncher = launcher
        pumpNextOsPermissionRequest()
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
                if (snap.activeMode == BrowsingSessionMode.PRIVATE && snap.privateSession.tabs.isEmpty()) {
                    syncFlowsFromCoordinator(sessionCoordinator.exitPrivateBrowsingToNormal())
                    sitePermissionManager.clearPrivateSessionPermissions()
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

    fun navigateToScreen(screen: NovaScreen) {
        var snap = sessionCoordinator.currentSnapshot()
        if (screen == NovaScreen.TAB_OVERVIEW) {
            val active = snap.activeTab
            if (!active.isHomePage) {
                val thumb = webViewPool.captureThumbnail(active.id)
                if (thumb != null) updateTab(active.id) { it.copy(thumbnail = thumb) }
                snap = sessionCoordinator.currentSnapshot()
            }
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
        if (screen == NovaScreen.BROWSER) {
            navigationHistory.resetToBrowser()
            if (snap.activeMode == BrowsingSessionMode.PRIVATE &&
                snap.privateSession.tabs.isEmpty()
            ) {
                snap = sessionCoordinator.exitPrivateBrowsingToNormal()
                syncFlowsFromCoordinator(snap)
                sitePermissionManager.clearPrivateSessionPermissions()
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
                    isViewingPrivateTabOverview = false,
                    omniboxQuery = snap.activeTab.url
                )
            }
            syncUiSessionMirrors(sessionCoordinator.currentSnapshot())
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
                isEditingFavorites = false,
                isViewingPrivateTabOverview = false
            )
        }
        syncUiSessionMirrors(sessionCoordinator.currentSnapshot())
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
        if (state.isFindInPageVisible) {
            closeFindInPage()
            return true
        }
        if (state.isOmniboxFocused) {
            _uiState.update { it.copy(isOmniboxFocused = false) }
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
                sitePermissionManager.clearPrivateSessionPermissions()
                relockPrivateSessionIfEnabled()
            } else if ((previousDest is NavDestination.Browser && !snap.activeTab.isIncognito) ||
                (previousDest !is NavDestination.Browser && previousDest !is NavDestination.TabOverview)
            ) {
                relockPrivateSessionIfEnabled()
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
        val targetUrl = BrowserUrlUtils.resolveInputToUrl(rawInput, currentSettings.searchEngine)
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
                isEditingFavorites = false,
                omniboxQuery = targetUrl,
                suggestions = emptyList()
            )
        }
    }

    fun loadUrlInTab(tabId: String, rawUrl: String) {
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
        updateTab(tabId) {
            it.copy(
                isHomePage = false,
                url = url,
                isLoading = true,
                progress = 10,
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
                lastActiveAt = System.currentTimeMillis()
            )
        }
        if (targetTab != null && !targetTab.isIncognito) {
            hasUserMutatedNormalSession = true
            scheduleDebouncedSessionPersist()
        }
        stopMediaServiceIfNothingPlaying()

        viewModelScope.launch {
            val result = safeBrowsingChecker.checkUrl(url, settings.value.safeBrowsingEnabled, isMainFrame = true)
            if (navSeqByTab[tabId] != navToken) return@launch
            if (sessionCoordinator.findTab(tabId) == null) return@launch
            settingsRepository.updateLastSecurityCheck(result.checkedAtMillis)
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
                    settingsRepository.incrementDangerousUrlsBlocked()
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
                return@launch
            }
            if (result.status == SecurityCheckStatus.WARNING_INSECURE_HTTP && settings.value.httpsOnlyWarning) {
                updateTab(tabId) { it.copy(isLoading = false, pendingHttpUrl = url) }
                return@launch
            }

            if (navSeqByTab[tabId] != navToken) return@launch
            val tab = sessionCoordinator.findTab(tabId) ?: return@launch
            webViewPool.safeLoadUrl(tabId, url, tab.isIncognito, tab.isDesktopMode)
            maybeAutoSuspendInactiveTabs(tab.isIncognito, tabId)
        }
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
        webViewPool.safeLoadUrl(tabId, url, tab.isIncognito, tab.isDesktopMode)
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
        webViewPool.safeLoadUrl(tabId, url, tab.isIncognito, tab.isDesktopMode)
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
                isRendererCrashed = false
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
                highlightedSettingKey = null
            )
        }
        if (!tab.isIncognito) {
            hasUserMutatedNormalSession = true
            normalSessionStore.deleteTabArtifacts(tab.id)
            viewModelScope.launch { persistSessionIfEnabled() }
        }
    }

    fun createNewTab(
        isIncognito: Boolean = false,
        initialUrl: String? = null,
        switchToTab: Boolean = true
    ) {
        val current = getActiveTab()
        if (!current.isHomePage) {
            val thumb = webViewPool.captureThumbnail(current.id)
            if (thumb != null) updateTab(current.id) { it.copy(thumbnail = thumb) }
            if (!current.isIncognito) {
                captureNormalWebViewStateAsync(current.id)
            }
        }
        val (newTab, snap) = sessionCoordinator.createTab(
            isIncognito = isIncognito,
            isDesktopMode = settings.value.desktopModeDefault,
            switchToTab = switchToTab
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
            viewModelScope.launch { persistSessionIfEnabled() }
        }
    }

    fun switchToTab(tabId: String) {
        val current = getActiveTab()
        if (current.id != tabId && !current.isHomePage) {
            val thumb = webViewPool.captureThumbnail(current.id)
            if (thumb != null) updateTab(current.id) { it.copy(thumbnail = thumb) }
            if (!current.isIncognito) {
                captureNormalWebViewStateAsync(current.id)
            }
        }
        val target = sessionCoordinator.switchToTab(tabId) ?: return
        syncFlowsFromCoordinator(sessionCoordinator.currentSnapshot())

        if (!target.isIncognito) {
            relockPrivateSessionIfEnabled()
        }
        if (target.isSuspended && !target.isHomePage && target.url.isNotBlank()) {
            updateTab(tabId) { it.copy(isSuspended = false) }
            restoreTabStateOrLoad(target)
        }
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
                isViewingPrivateTabOverview = false
            )
        }
        if (!target.isIncognito) {
            hasUserMutatedNormalSession = true
            viewModelScope.launch { persistSessionIfEnabled() }
        }
    }

    fun closeTab(tabId: String) {
        sitePermissionManager.cancelRequestsForTab(tabId)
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

        // Destroy any evicted previous undo WebView strictly within the same session
        outcome.evictedUndoTab?.let { evicted ->
            webViewPool.destroyTab(evicted.id, evicted.isIncognito, outcome.remainingPrivateCount)
            if (!evicted.isIncognito) {
                normalSessionStore.deleteTabArtifacts(evicted.id)
            }
        }
        if (outcome.destroyClosedImmediately) {
            webViewPool.destroyTab(
                outcome.closedTab.id,
                outcome.closedTab.isIncognito,
                outcome.remainingPrivateCount
            )
            if (!outcome.closedTab.isIncognito) {
                normalSessionStore.deleteTabArtifacts(outcome.closedTab.id)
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
                        isViewingPrivateTabOverview = false
                    )
                }
            } else if (outcome.closedWasActiveOverall) {
                val nextActive = snap.normal.activeTab
                _uiState.update { it.copy(omniboxQuery = nextActive.url) }
                if (nextActive.isSuspended && !nextActive.isHomePage && nextActive.url.isNotBlank()) {
                    updateTab(nextActive.id) { it.copy(isSuspended = false) }
                    restoreTabStateOrLoad(nextActive)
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
            viewModelScope.launch { persistSessionIfEnabled() }
        } else {
            val snap = outcome.snapshot
            if (outcome.sessionBecameEmpty) {
                relockPrivateSessionIfEnabled()
                if (_uiState.value.currentScreen == NovaScreen.BROWSER &&
                    snap.activeMode == BrowsingSessionMode.PRIVATE
                ) {
                    // Stay in Private empty overview until user explicitly navigates out of Private mode
                    navigationHistory.push(NavDestination.TabOverview)
                    _uiState.update {
                        it.copy(
                            currentScreen = NovaScreen.TAB_OVERVIEW,
                            navigationDepth = navigationHistory.depth(),
                            selectedSettingsCategory = null,
                            highlightedSettingKey = null,
                            omniboxQuery = "",
                            isViewingPrivateTabOverview = true
                        )
                    }
                    syncUiSessionMirrors(snap)
                }
                webViewPool.pauseInactiveTabs(
                    if (snap.activeMode == BrowsingSessionMode.NORMAL) snap.activeTabId else null,
                    settings.value.backgroundMediaPlayback
                )
            } else {
                if (outcome.closedWasActiveOverall) {
                    val nextActive = snap.privateSession.activeTab
                    if (nextActive != null) {
                        _uiState.update { it.copy(omniboxQuery = nextActive.url) }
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
        val targetIncognito = forIncognito ?: run {
            val snap = sessionCoordinator.currentSnapshot()
            if (_uiState.value.currentScreen == NovaScreen.TAB_OVERVIEW) {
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
        _uiState.update {
            it.copy(
                omniboxQuery = restored.url,
                isViewingPrivateTabOverview = if (_uiState.value.currentScreen == NovaScreen.TAB_OVERVIEW) targetIncognito else false
            )
        }
        if (!restored.isHomePage && restored.url.isNotBlank() &&
            webViewPool.getExistingWebView(restored.id, restored.isIncognito) == null
        ) {
            restoreTabStateOrLoad(restored)
        }
        webViewPool.pauseInactiveTabs(restored.id, settings.value.backgroundMediaPlayback)
        if (!targetIncognito) {
            viewModelScope.launch { persistSessionIfEnabled() }
        }
    }

    private fun finalizePendingClosedTab(forIncognito: Boolean) {
        val pending = sessionCoordinator.consumeTopUndoTab(forIncognito) ?: return
        val remainingPrivate = sessionCoordinator.privateTabs().size
        syncFlowsFromCoordinator(sessionCoordinator.currentSnapshot())
        webViewPool.destroyTab(pending.id, pending.isIncognito, remainingPrivate)
        if (!pending.isIncognito) {
            normalSessionStore.deleteTabArtifacts(pending.id)
        }
        if (forIncognito && remainingPrivate == 0) {
            sitePermissionManager.clearPrivateSessionPermissions()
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
        } else {
            normalUndoTabTimerJob?.cancel()
            hasUserMutatedNormalSession = true
        }

        (outcome.closedTabs + outcome.clearedPendingUndoTabs).forEach { tab ->
            sitePermissionManager.cancelRequestsForTab(tab.id)
            navSeqByTab.remove(tab.id)
            userDismissedMediaByTab.remove(tab.id)
            webViewPool.destroyTab(tab.id, incognitoOnly, outcome.remainingPrivateCount)
            if (!incognitoOnly) {
                normalSessionStore.deleteTabArtifacts(tab.id)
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
                        isViewingPrivateTabOverview = false
                    )
                }
            }
            webViewPool.pauseInactiveTabs(outcome.snapshot.activeTabId, settings.value.backgroundMediaPlayback)
            viewModelScope.launch { persistSessionIfEnabled() }
        } else {
            relockPrivateSessionIfEnabled()
            if (outcome.snapshot.activeMode == BrowsingSessionMode.PRIVATE &&
                _uiState.value.currentScreen == NovaScreen.BROWSER
            ) {
                navigationHistory.push(NavDestination.TabOverview)
                _uiState.update {
                    it.copy(
                        currentScreen = NovaScreen.TAB_OVERVIEW,
                        navigationDepth = navigationHistory.depth(),
                        selectedSettingsCategory = null,
                        highlightedSettingKey = null,
                        omniboxQuery = "",
                        isViewingPrivateTabOverview = true
                    )
                }
                syncUiSessionMirrors(outcome.snapshot)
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
            sitePermissionManager.cancelRequestsForTab(tab.id)
            navSeqByTab.remove(tab.id)
            userDismissedMediaByTab.remove(tab.id)
            webViewPool.destroyTab(tab.id, tab.isIncognito, outcome.remainingPrivateCount)
            if (!tab.isIncognito) {
                normalSessionStore.deleteTabArtifacts(tab.id)
            }
        }

        syncFlowsFromCoordinator(outcome.snapshot)

        if (!closedIsIncognito && outcome.snapshot.activeMode == BrowsingSessionMode.NORMAL) {
            relockPrivateSessionIfEnabled()
        }
        if (keepTab != null && keepTab.isSuspended && !keepTab.isHomePage && keepTab.url.isNotBlank()) {
            updateTab(keepTab.id) { it.copy(isSuspended = false) }
            restoreTabStateOrLoad(keepTab)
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
            viewModelScope.launch { persistSessionIfEnabled() }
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
                viewModelScope.launch { persistSessionIfEnabled() }
            }
        }
    }

    fun reloadOrStopActiveTab() {
        val tab = getActiveTab()
        if (tab.isRendererCrashed && tab.url.isNotBlank()) {
            recoverCrashedTab(tab.id)
            return
        }
        val wv = webViewPool.getExistingWebView(tab.id, tab.isIncognito) ?: return
        if (tab.isLoading) wv.stopLoading() else wv.reload()
    }

    fun recoverCrashedTab(tabId: String) {
        val tab = sessionCoordinator.findTab(tabId) ?: return
        updateTab(tabId) { it.copy(isRendererCrashed = false, rendererUnresponsive = false, networkError = null) }
        if (!tab.isHomePage && tab.url.isNotBlank()) {
            webViewPool.safeLoadUrl(tabId, tab.url, tab.isIncognito, tab.isDesktopMode)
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
        updateTab(tab.id) { it.copy(isDesktopMode = newMode) }
        val wv = webViewPool.getExistingWebView(tab.id, tab.isIncognito)
        if (wv != null) {
            webViewPool.applyDesktopMode(wv, newMode)
            if (!tab.isHomePage) wv.reload()
        }
        if (!tab.isIncognito) {
            viewModelScope.launch { persistSessionIfEnabled() }
        }
        showMessage(if (newMode) "Desktop site enabled" else "Mobile site enabled")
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
        isClip: Boolean = false
    ) = viewModelScope.launch {
        dataRepository.saveNote(title, content, linkedUrl, linkedTitle, isClip)
        showMessage("Note saved")
    }

    fun updateNote(note: WebNoteEntity) = viewModelScope.launch {
        dataRepository.updateNote(note)
        showMessage("Note updated")
    }

    fun deleteNote(id: Long) = viewModelScope.launch {
        dataRepository.deleteNote(id)
    }

    fun captureFullPageScreenshot() {
        val tab = getActiveTab()
        if (tab.isHomePage) {
            showMessage("Open a webpage to capture a full-page screenshot")
            return
        }
        if (tab.isIncognito && settings.value.incognitoBlockScreenshots) {
            showMessage("Screenshots are locked in Private mode")
            return
        }
        val bitmap = webViewPool.captureFullPageBitmap(tab.id)
        if (bitmap == null) {
            showMessage("Webpage is not ready to capture yet")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val res = PageIntelligenceExtractor.saveScreenshotToGallery(
                getApplication(),
                bitmap,
                tab.title
            )
            withContext(Dispatchers.Main) {
                res.onSuccess { path -> showMessage("Screenshot saved: $path") }
                    .onFailure { showMessage(it.localizedMessage ?: "Failed to save screenshot") }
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
        val targetIncognito = forIncognito ?: run {
            val snap = sessionCoordinator.currentSnapshot()
            if (_uiState.value.currentScreen == NovaScreen.TAB_OVERVIEW) {
                _uiState.value.isViewingPrivateTabOverview
            } else {
                snap.activeMode == BrowsingSessionMode.PRIVATE
            }
        }
        val (next, snap) = sessionCoordinator.toggleTopicGrouping(targetIncognito)
        syncFlowsFromCoordinator(snap)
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
        if (candidates.size > maxWarm) {
            val oldest = candidates.minByOrNull { it.lastActiveAt } ?: return
            val reset = MediaPlaybackPolicy.applyLifecycleReset(MediaTransitionEvent.TAB_SUSPENDED)
            if (!oldest.isIncognito) {
                captureNormalWebViewStateAsync(oldest.id)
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
            val (evictedNormal, snap) = sessionCoordinator.replaceNormalSessionTabs(
                restoredTabs = decoded.tabs,
                activeIndex = decoded.activeIndex,
                switchToNormalMode = true
            )
            val remainingPrivateCount = snap.privateSession.tabs.size
            evictedNormal.forEach { oldTab ->
                navSeqByTab.remove(oldTab.id)
                userDismissedMediaByTab.remove(oldTab.id)
                webViewPool.destroyTab(oldTab.id, isIncognito = false, remainingIncognitoCount = remainingPrivateCount)
                normalSessionStore.deleteTabArtifacts(oldTab.id)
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
                loadUrlInTab(first.id, first.url)
            }
            viewModelScope.launch { persistSessionIfEnabled() }
            showMessage("Restored workspace \"${workspace.name}\"")
        }
    }

    fun deleteWorkspace(id: Long) = viewModelScope.launch {
        dataRepository.deleteWorkspace(id)
    }

    // Find in Page
    fun toggleFindInPage() {
        val next = !_uiState.value.isFindInPageVisible
        _uiState.update { it.copy(isFindInPageVisible = next) }
        if (!next) closeFindInPage()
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
        webViewPool.safeLoadUrl(tab.id, translatedUrl, tab.isIncognito, tab.isDesktopMode)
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
            VoiceAction.OpenTabs -> navigateToScreen(NovaScreen.TAB_OVERVIEW)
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
        viewModelScope.launch {
            if (clearHistory) dataRepository.clearHistory()
            if (clearCookiesAndStorage) webViewPool.clearAllBrowsingCookiesAndStorage()
            if (clearCache) {
                _tabs.value.forEach { webViewPool.getExistingWebView(it.id)?.clearCache(true) }
            }
            if (clearDownloadsList) dataRepository.clearDownloads()
            refreshStorageTelemetry()
            showMessage("Selected browsing data cleared")
        }
    }

    fun clearDomainReports() {
        adBlockerEngine.clearDomainReports()
        showMessage("Per-domain privacy reports cleared")
    }

    fun performExitCleanupIfEnabled() {
        sitePermissionManager.clearPrivateSessionPermissions()
        if (settings.value.clearDataOnExit) {
            webViewPool.clearAllBrowsingCookiesAndStorage()
            viewModelScope.launch(Dispatchers.IO) {
                dataRepository.clearHistory()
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
            createNewTab(isIncognito = false, initialUrl = url, switchToTab = true)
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
        val active = getActiveTab()
        when (cmd) {
            MediaPlaybackService.CMD_PLAY -> {
                if (!active.isHomePage) {
                    webViewPool.controlActiveMedia(active.id, play = true)
                    updateTab(active.id) { it.copy(isMediaPlaying = true) }
                    if (settings.value.backgroundMediaPlayback) {
                        val host = BrowserUrlUtils.extractDisplayHost(active.url)
                        MediaPlaybackService.startOrUpdate(getApplication(), active.title, host, true)
                    }
                }
            }
            MediaPlaybackService.CMD_PAUSE -> {
                webViewPool.controlActiveMedia(active.id, play = false)
                updateTab(active.id) { it.copy(isMediaPlaying = false) }
                MediaPlaybackService.stop(getApplication())
            }
        }
    }

    fun onAppBackgrounded() {
        flushNormalSessionSync()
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
        webViewPool.pauseInactiveTabs(_activeTabId.value, settings.value.backgroundMediaPlayback)
    }

    fun flushNormalSessionSync() {
        sessionPersistDebounceJob?.cancel()
        if (!normalSessionStore.isRestoreEnabledSync() || !settings.value.restorePreviousSession) return
        val snap = sessionCoordinator.currentSnapshot()
        val normalList = snap.normal.tabs
        if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) {
            normalList.forEach { tab ->
                if (!tab.isIncognito && !tab.isHomePage && !tab.isSuspended) {
                    webViewPool.saveWebViewState(tab.id, isIncognito = false)?.let { bundle ->
                        normalSessionStore.saveWebStateBundleSync(tab.id, bundle)
                    }
                }
            }
        }
        normalSessionStore.saveSessionSync(normalList, snap.normal.activeTabId)
    }

    private fun scheduleDebouncedSessionPersist() {
        if (!normalSessionStore.isRestoreEnabledSync() || !settings.value.restorePreviousSession) return
        sessionPersistDebounceJob?.cancel()
        sessionPersistDebounceJob = viewModelScope.launch {
            delay(250L)
            persistSessionIfEnabled()
        }
    }

    private fun captureNormalWebViewStateAsync(tabId: String) {
        val bundle = webViewPool.saveWebViewState(tabId, isIncognito = false) ?: return
        viewModelScope.launch(Dispatchers.IO) {
            normalSessionStore.saveWebStateBundleSync(tabId, bundle)
        }
    }

    private fun restoreTabStateOrLoad(tab: TabSession) {
        if (tab.isIncognito || tab.isHomePage || tab.url.isBlank()) {
            if (!tab.isHomePage && tab.url.isNotBlank()) {
                loadUrlInTab(tab.id, tab.url)
            }
            return
        }
        val savedBundle = normalSessionStore.loadWebStateBundleSync(tab.id)
        if (savedBundle != null &&
            webViewPool.restoreWebViewState(
                tabId = tab.id,
                expectedUrl = tab.url,
                isIncognito = false,
                isDesktopMode = tab.isDesktopMode,
                savedState = savedBundle
            )
        ) {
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
        normalSessionStore.deleteTabArtifacts(tab.id)
        loadUrlInTab(tab.id, tab.url)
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
        val usePrivateMirror = if (_uiState.value.currentScreen == NovaScreen.TAB_OVERVIEW) {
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
        return NormalSessionCodec.encode(tabList, activeId)
    }

    private suspend fun persistSessionIfEnabled() {
        if (!settings.value.restorePreviousSession) return
        val snap = sessionCoordinator.currentSnapshot()
        val normalList = snap.normal.tabs
        val encoded = NormalSessionCodec.encode(normalList, snap.normal.activeTabId)
        withContext(Dispatchers.IO) {
            normalSessionStore.saveRawJsonSync(encoded)
        }
        settingsRepository.saveSessionJson(encoded)
    }

    private fun restoreSavedTabs(json: String) {
        val decoded = NormalSessionCodec.decodeToTabSessions(
            rawJson = json,
            isAllowedUrl = BrowserUrlUtils::isAllowedWebUrl
        ) ?: return
        applyRestoredNormalSession(decoded, switchToNormalMode = true)
        hasCompletedInitialSessionRestore = true
        normalSessionStore.saveSessionSync(decoded.tabs, decoded.tabs[decoded.activeIndex].id)
    }

    private fun applyRestoredNormalSession(
        restored: RestoredNormalSession,
        switchToNormalMode: Boolean
    ) {
        if (restored.tabs.isEmpty()) return
        val (_, snap) = sessionCoordinator.replaceNormalSessionTabs(
            restoredTabs = restored.tabs,
            activeIndex = restored.activeIndex,
            switchToNormalMode = switchToNormalMode
        )
        syncFlowsFromCoordinator(snap)
        val active = snap.normal.activeTab
        _uiState.update { it.copy(omniboxQuery = active.url) }
        if (!active.isHomePage && active.url.isNotBlank()) {
            restoreTabStateOrLoad(active)
        }
    }

    // Settings pass-through helpers
    fun updateThemeMode(mode: ThemeMode) = viewModelScope.launch { settingsRepository.updateThemeMode(mode) }
    fun updateDynamicColor(v: Boolean) = viewModelScope.launch { settingsRepository.updateDynamicColor(v) }
    fun updateAccentPalette(p: AccentPalette) = viewModelScope.launch { settingsRepository.updateAccentPalette(p) }
    fun updateCustomAccentHex(hex: Long) = viewModelScope.launch { settingsRepository.updateCustomAccentHex(hex) }
    fun updateUiDensity(d: UiDensity) = viewModelScope.launch { settingsRepository.updateUiDensity(d) }
    fun updateSmoothAnimations(v: Boolean) = viewModelScope.launch { settingsRepository.updateSmoothAnimations(v) }
    fun updateAddressBarPosition(p: AddressBarPosition) = viewModelScope.launch { settingsRepository.updateAddressBarPosition(p) }
    fun updateWallpaper(w: WallpaperOption) = viewModelScope.launch { settingsRepository.updateWallpaper(w) }
    fun updateTabOverviewLayout(l: TabOverviewLayout) = viewModelScope.launch { settingsRepository.updateTabOverviewLayout(l) }
    fun toggleToolbarAction(a: ToolbarAction) {
        val current = settings.value.toolbarActions
        if (a in current && current.size <= 1) {
            showMessage("At least 1 quick action must remain on the toolbar")
            return
        }
        if (a !in current && current.size >= 3) {
            showMessage("Up to 3 quick actions allowed — deselect one first")
            return
        }
        viewModelScope.launch { settingsRepository.toggleToolbarAction(a) }
    }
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
        normalSessionStore.setRestoreEnabledSync(v)
        viewModelScope.launch {
            settingsRepository.updateRestoreSession(v)
            if (v) {
                persistSessionIfEnabled()
            } else {
                settingsRepository.saveSessionJson("")
            }
        }
    }
    fun updateDesktopModeDefault(v: Boolean) = viewModelScope.launch { settingsRepository.updateDesktopModeDefault(v) }
    fun updateBackgroundMedia(v: Boolean) {
        viewModelScope.launch { settingsRepository.updateBackgroundMedia(v) }
        if (!v) {
            MediaPlaybackService.stop(getApplication())
        }
    }
    fun updateAutoSuspendTabs(v: Boolean) = viewModelScope.launch { settingsRepository.updateAutoSuspendTabs(v) }
    fun updateSafeBrowsing(v: Boolean) = viewModelScope.launch { settingsRepository.updateSafeBrowsing(v) }
    fun updateAdBlocker(v: Boolean) = viewModelScope.launch { settingsRepository.updateAdBlocker(v) }
    fun updateTrackerProtection(v: Boolean) = viewModelScope.launch { settingsRepository.updateTrackerProtection(v) }
    fun updateHttpsOnlyWarning(v: Boolean) = viewModelScope.launch { settingsRepository.updateHttpsOnlyWarning(v) }
    fun updateBlockThirdPartyCookies(v: Boolean) = viewModelScope.launch { settingsRepository.updateBlockThirdPartyCookies(v) }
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
        val hash = settings.value.appLockPinHash
        if (hash.isBlank()) return false
        val ok = AppLockManager.verifyPin(pin, hash)
        if (ok) {
            unlockPrivateSession()
        }
        return ok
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

    fun updateUiTransparency(lightAlpha: Float? = null, darkAlpha: Float? = null) =
        viewModelScope.launch { settingsRepository.updateUiTransparency(lightAlpha, darkAlpha) }

    fun applyTransparencyPreset(preset: TransparencyPreset) =
        viewModelScope.launch { settingsRepository.applyTransparencyPreset(preset) }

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

    override fun onCleared() {
        flushNormalSessionSync()
        sessionPersistDebounceJob?.cancel()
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
}
