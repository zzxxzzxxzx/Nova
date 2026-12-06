package com.example.ui

import android.app.Activity
import android.content.Intent
import android.provider.DocumentsContract
import android.provider.Settings
import android.speech.RecognizerIntent
import android.view.ViewGroup
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.browser.PrivateClipboardStore
import com.example.data.settings.TabOverviewLayout
import com.example.performance.DisplayPerformanceManager
import com.example.security.AppLockManager
import com.example.ui.screens.AppLockScreen
import com.example.ui.screens.BookmarksScreen
import com.example.ui.screens.BrowserProfilesDialog
import com.example.ui.screens.BrowserWebViewScreen
import com.example.ui.screens.ClipboardManagerSheet
import com.example.ui.screens.DiagnosticsScreen
import com.example.ui.screens.DownloadsScreen
import com.example.ui.components.MediaMiniPlayer
import com.example.ui.components.NovaAlertDialog
import com.example.ui.components.NovaTextField
import com.example.ui.screens.HighlightComposerDialog
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ImageSearchDialog
import com.example.ui.screens.OmniboxOverlay
import com.example.ui.screens.PageComparisonOverlay
import com.example.ui.screens.PageIntelligenceSheet
import com.example.ui.screens.PrivateTabsLockGate
import com.example.ui.screens.QrScannerScreen
import com.example.ui.screens.QrShareDialog
import com.example.ui.screens.QuickTranslationDialog
import com.example.ui.screens.ReadingListScreen
import com.example.ui.screens.ScheduledRefreshDialog
import com.example.ui.screens.ScreenshotCaptureOverlay
import com.example.ui.screens.ScreenshotPreviewDialog
import com.example.ui.screens.SearchShortcutsDialog
import com.example.ui.screens.SecurityDashboardScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SiteDesktopRulesDialog
import com.example.ui.screens.SmartLinkPreviewDialog
import com.example.ui.screens.TabOverviewScreen
import com.example.ui.screens.TabOverviewSheet
import com.example.ui.screens.TabTimelineDialog
import com.example.ui.screens.TranslatePageDialog
import com.example.ui.screens.WallpaperStudioScreen
import com.example.ui.screens.WebNotesScreen
import com.example.ui.screens.WorkflowManagerScreen
import com.example.ui.theme.NovaBrowserTheme
import com.example.ui.theme.NovaGlassBackground
import com.example.ui.theme.NovaMotion
import com.example.ui.theme.LocalNovaGlass
import com.example.ui.theme.novaOutlinedTextFieldColors

@Composable
fun NovaBrowserApp(
    viewModel: NovaBrowserViewModel,
    onRequestPipMode: () -> Unit = {}
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val sessionSnapshot by viewModel.sessionSnapshot.collectAsStateWithLifecycle()
    val tabs by viewModel.tabs.collectAsStateWithLifecycle()
    val activeTabId by viewModel.activeTabId.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val activeProfile by viewModel.activeProfile.collectAsStateWithLifecycle()
    val activeTab = sessionSnapshot.activeTab
    val activeSessionTabCount = if (activeTab.isIncognito) {
        sessionSnapshot.privateSession.tabs.size
    } else {
        sessionSnapshot.normal.tabs.size
    }

    val snackbarHostState = remember { SnackbarHostState() }
    var showVoiceFallbackDialog by remember { mutableStateOf(false) }

    val voiceLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                viewModel.executeVoiceInput(spoken)
            }
        }
    }

    val launchVoiceControl: () -> Unit = {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_WEB_SEARCH)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak a search or command (e.g. 'New tab', 'Read page')")
        }
        val canHandle = context.packageManager.resolveActivity(intent, 0) != null
        if (canHandle) {
            voiceLauncher.launch(intent)
        } else {
            showVoiceFallbackDialog = true
        }
    }

    val multipleDocsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        viewModel.resolveFileChooserResult(if (uris.isEmpty()) null else uris.toTypedArray())
    }

    val singleDocLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        viewModel.resolveFileChooserResult(uri?.let { arrayOf(it) })
    }

    val osPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.resolveOsPermissionResult(granted)
    }

    val fragmentActivity = context as? FragmentActivity
    val authenticatePrivateTabs: () -> Unit = {
        if (fragmentActivity != null) {
            AppLockManager.authenticatePrivateTabs(
                activity = fragmentActivity,
                onAuthStarted = viewModel::beginPrivateTabAuth,
                onSuccess = { viewModel.finishPrivateTabAuth(true) },
                onCancelled = { viewModel.finishPrivateTabAuth(false) },
                onError = { msg ->
                    viewModel.finishPrivateTabAuth(false)
                    viewModel.showMessage(msg)
                }
            )
        } else {
            viewModel.showMessage("Device authentication unavailable in this window.")
        }
    }

    val downloadFolderLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            runCatching {
                context.contentResolver.takePersistableUriPermission(treeUri, flags)
            }.onSuccess {
                val docId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull().orEmpty()
                val folderName = docId.substringAfter(':', docId).substringAfterLast('/')
                    .ifBlank { treeUri.lastPathSegment ?: "Custom Folder" }
                viewModel.updateDownloadLocation(treeUri.toString(), folderName)
                viewModel.showMessage("Downloads folder set to $folderName")
            }.onFailure {
                viewModel.showMessage("Unable to persist permission for selected folder")
            }
        }
    }

    LaunchedEffect(activity, settings.displayRefreshMode) {
        activity?.let { DisplayPerformanceManager.applyRefreshMode(it, settings.displayRefreshMode) }
    }

    LaunchedEffect(uiState.snackbarMessage) {
        uiState.snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    DisposableEffect(viewModel, context) {
        viewModel.registerExternalIntentLauncher { intent ->
            runCatching { context.startActivity(intent) }
        }
        viewModel.registerOsPermissionLauncher { permission ->
            osPermissionLauncher.launch(permission)
        }
        viewModel.registerFileChooserLauncher { acceptTypes, allowMultiple ->
            val mimeTypes = acceptTypes.ifEmpty { arrayOf("*/*") }
            runCatching {
                if (allowMultiple) {
                    multipleDocsLauncher.launch(mimeTypes)
                } else {
                    singleDocLauncher.launch(mimeTypes)
                }
            }.onFailure {
                viewModel.resolveFileChooserResult(null)
            }
        }
        onDispose {
            viewModel.clearActivityLaunchers()
        }
    }

    val isViewingPrivateWindow = activeTab.isIncognito ||
        (uiState.currentScreen == NovaScreen.TAB_OVERVIEW && uiState.isViewingPrivateTabOverview) ||
        (uiState.isTabOverviewSheetVisible && uiState.isViewingPrivateTabOverview)
    LaunchedEffect(activity, isViewingPrivateWindow, settings.incognitoBlockScreenshots) {
        val window = activity?.window ?: return@LaunchedEffect
        if (isViewingPrivateWindow && settings.incognitoBlockScreenshots) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    val isPrivateGateBlocking = uiState.currentScreen == NovaScreen.BROWSER &&
        activeTab.isIncognito &&
        settings.privateTabLockEnabled &&
        !uiState.isPrivateSessionUnlocked

    BackHandler(
        enabled = !uiState.isAppLocked &&
            !isPrivateGateBlocking &&
            (uiState.fullscreenCustomView != null ||
                uiState.isControlCenterVisible ||
                uiState.isTabOverviewSheetVisible ||
                uiState.currentScreen != NovaScreen.BROWSER ||
                uiState.navigationDepth > 1 ||
                uiState.isOmniboxFocused ||
                uiState.isFindInPageVisible ||
                uiState.isIntelligenceSheetVisible ||
                uiState.isTranslateSheetVisible ||
                uiState.isTabTimelineSheetVisible ||
                uiState.isProfilesDialogVisible ||
                uiState.isSearchShortcutsDialogVisible ||
                uiState.isSiteDesktopRulesDialogVisible ||
                uiState.screenshotCaptureProgress != null ||
                uiState.screenshotPreview != null ||
                uiState.pendingHighlightSelection != null ||
                uiState.isScheduledRefreshDialogVisible ||
                uiState.isClipboardSheetVisible ||
                uiState.isImageSearchDialogVisible ||
                uiState.isPageComparisonVisible ||
                uiState.linkPreviewState != null ||
                uiState.quickTranslationState != null ||
                uiState.qrShareUrl != null ||
                uiState.pendingDownload != null ||
                uiState.pendingPermissionPrompt != null ||
                uiState.isEditingFavorites ||
                activeTab.isReaderMode ||
                !activeTab.isHomePage)
    ) {
        viewModel.navigateBackInApp()
    }

    val osAnimatorScale = remember(context) {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        }.getOrDefault(1f)
    }
    val effectiveSmoothAnimations = settings.smoothAnimations && osAnimatorScale > 0f

    NovaBrowserTheme(
        themeMode = settings.themeMode,
        dynamicColor = settings.dynamicColor,
        accentPalette = settings.accentPalette,
        customAccentHex = settings.customAccentHex,
        uiDensity = settings.uiDensity,
        smoothAnimations = effectiveSmoothAnimations,
        uiOpacityLight = settings.uiOpacityLight,
        uiOpacityDark = settings.uiOpacityDark,
        wallpaperOption = settings.wallpaperOption,
        isIncognito = activeTab.isIncognito
    ) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground,
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = if (uiState.currentScreen == NovaScreen.BROWSER) {
                        Modifier.padding(bottom = 76.dp)
                    } else {
                        Modifier
                    }
                )
            }
        ) { _ ->
            NovaGlassBackground {
                if (uiState.isAppLocked) {
                    AppLockScreen(
                        storedPinHash = settings.appLockPinHash,
                        onUnlocked = viewModel::unlockApp
                    )
                } else {
                    AnimatedContent(
                        targetState = uiState.currentScreen,
                        transitionSpec = {
                            if (!effectiveSmoothAnimations) {
                                EnterTransition.None togetherWith ExitTransition.None
                            } else if (targetState == NovaScreen.BROWSER) {
                                (fadeIn(tween(180, easing = FastOutSlowInEasing)) +
                                    slideInHorizontally(tween(180, easing = FastOutSlowInEasing)) { -it / 12 }) togetherWith
                                    (fadeOut(tween(140)) + slideOutHorizontally(tween(140)) { it / 12 })
                            } else {
                                (fadeIn(tween(200, easing = FastOutSlowInEasing)) +
                                    slideInHorizontally(tween(200, easing = FastOutSlowInEasing)) { it / 12 }) togetherWith
                                    (fadeOut(tween(150)) + slideOutHorizontally(tween(150)) { -it / 16 })
                            }
                        },
                        label = "nova_screen_transition"
                    ) { screen ->
                        when (screen) {
                            NovaScreen.BROWSER -> {
                                if (activeTab.isIncognito && settings.privateTabLockEnabled && !uiState.isPrivateSessionUnlocked) {
                                    PrivateTabsLockGate(
                                        hasConfiguredPin = settings.appLockPinHash.isNotBlank(),
                                        onVerifyPin = viewModel::verifyPrivatePin,
                                        onUnlock = authenticatePrivateTabs
                                    )
                                } else if (activeTab.isHomePage) {
                                    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
                                    val recentHistory by viewModel.history.collectAsStateWithLifecycle()
                                    val homeBookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
                                    HomeScreen(
                                        settings = settings,
                                        favorites = favorites,
                                        tabCount = activeSessionTabCount,
                                        isIncognito = activeTab.isIncognito,
                                        isEditingFavorites = uiState.isEditingFavorites,
                                        onToggleEditFavorites = viewModel::toggleFavoritesEditMode,
                                        onOpenSearchFocus = { viewModel.setOmniboxFocused(true) },
                                        onSelectSearchEngine = viewModel::updateSearchEngine,
                                        onOpenQrScanner = { viewModel.navigateToScreen(NovaScreen.QR_SCANNER) },
                                        onOpenVoiceSearch = launchVoiceControl,
                                        onOpenWallpaperStudio = { viewModel.navigateToScreen(NovaScreen.WALLPAPER_STUDIO) },
                                        onOpenIncognitoTab = { viewModel.createNewTab(isIncognito = true) },
                                        onOpenBookmarks = { viewModel.navigateToScreen(NovaScreen.BOOKMARKS) },
                                        onOpenHistory = { viewModel.navigateToScreen(NovaScreen.HISTORY) },
                                        onOpenSecurityDashboard = { viewModel.navigateToScreen(NovaScreen.SECURITY_DASHBOARD) },
                                        onOpenSettings = { viewModel.navigateToScreen(NovaScreen.SETTINGS) },
                                        onOpenDownloads = { viewModel.navigateToScreen(NovaScreen.DOWNLOADS) },
                                        onOpenReadingList = { viewModel.navigateToScreen(NovaScreen.READING_LIST) },
                                        onOpenNotes = { viewModel.navigateToScreen(NovaScreen.NOTES_CLIPS) },
                                        onOpenFavoriteUrl = { url, incognito ->
                                            if (incognito) {
                                                viewModel.createNewTab(isIncognito = true, initialUrl = url)
                                            } else {
                                                viewModel.loadUrlInTab(activeTab.id, url)
                                            }
                                        },
                                        onAddFavorite = viewModel::addFavorite,
                                        onUpdateFavorite = viewModel::updateFavorite,
                                        onReorderFavorites = viewModel::reorderFavorites,
                                        onDeleteFavorite = viewModel::deleteFavorite,
                                        onCreateNewTab = { viewModel.createNewTab(isIncognito = false) },
                                        onOpenTabOverview = viewModel::openTabOverviewSheet,
                                        onOpenDiagnostics = { viewModel.navigateToScreen(NovaScreen.DIAGNOSTICS) },
                                        activeProfile = activeProfile,
                                        onOpenProfiles = viewModel::openProfilesDialog,
                                        onOpenClipboardManager = viewModel::openClipboardSheet,
                                        onOpenPageComparison = { viewModel.openPageComparison() },
                                        onOpenImageSearch = { viewModel.openImageSearchDialog(null) },
                                        onOpenAutomation = { viewModel.navigateToScreen(NovaScreen.AUTOMATION) },
                                        recentHistory = if (activeTab.isIncognito) emptyList() else recentHistory,
                                        bookmarks = if (activeTab.isIncognito) emptyList() else homeBookmarks
                                    )
                                } else {
                                    val isCurrentBookmarked by remember(activeTab.url) {
                                        viewModel.observeIsBookmarked(activeTab.url)
                                    }.collectAsStateWithLifecycle(initialValue = false)
                                    val blockRules by viewModel.blockRules.collectAsStateWithLifecycle()
                                    val siteDesktopPreferences by viewModel.siteDesktopPreferences.collectAsStateWithLifecycle()
                                    val scheduledRefreshStates by viewModel.scheduledRefreshStates.collectAsStateWithLifecycle()
                                    val siteCookieInspection by viewModel.siteCookieInspection.collectAsStateWithLifecycle()
                                    val automationExecutionState by viewModel.automationExecutionState.collectAsStateWithLifecycle()
                                    val isSiteAdBlockExcepted = remember(blockRules, activeTab.url) {
                                        viewModel.adBlockerEngine.isSiteExcepted(activeTab.url)
                                    }
                                    BrowserWebViewScreen(
                                        tab = activeTab,
                                        tabCount = activeSessionTabCount,
                                        settings = settings,
                                        webViewPool = viewModel.webViewPool,
                                        isBookmarked = isCurrentBookmarked,
                                        isSiteAdBlockExcepted = isSiteAdBlockExcepted,
                                        isFindInPageVisible = uiState.isFindInPageVisible,
                                        isTtsSpeaking = uiState.isTtsSpeaking,
                                        isInPipMode = uiState.isInPipMode,
                                        onUpdateFindQuery = viewModel::updateFindQuery,
                                        onFindNext = viewModel::findNext,
                                        onOpenFindInPage = viewModel::toggleFindInPage,
                                        onCloseFindInPage = viewModel::closeFindInPage,
                                        onFocusAddressBar = { viewModel.setOmniboxFocused(true) },
                                        onReloadOrStop = viewModel::reloadOrStopActiveTab,
                                        onRecoverCrash = { viewModel.recoverCrashedTab(activeTab.id) },
                                        onGoBack = viewModel::goBackActiveTab,
                                        onGoForward = viewModel::goForwardActiveTab,
                                        onGoHome = viewModel::goHomeInActiveTab,
                                        onToggleBookmark = { viewModel.toggleBookmarkActiveTab(isCurrentBookmarked) },
                                        onToggleDesktopMode = viewModel::toggleDesktopModeActiveTab,
                                        onToggleReaderMode = viewModel::toggleReaderModeActiveTab,
                                        onOpenPageIntelligence = viewModel::openPageIntelligenceSheet,
                                        onSaveToReadingList = viewModel::saveActivePageToReadingList,
                                        onOpenReadingList = { viewModel.navigateToScreen(NovaScreen.READING_LIST) },
                                        onOpenNotes = { viewModel.navigateToScreen(NovaScreen.NOTES_CLIPS) },
                                        onSaveReaderToNotes = {
                                            viewModel.saveNote(
                                                title = activeTab.readerTitle.ifBlank { activeTab.title },
                                                content = activeTab.readerContent.take(8000),
                                                linkedUrl = activeTab.url,
                                                linkedTitle = activeTab.title,
                                                isClip = true
                                            )
                                        },
                                        onCaptureFullScreenshot = viewModel::captureFullPageScreenshot,
                                        onExportPdf = {
                                            activity?.let { viewModel.exportActivePageToPdf(it) }
                                        },
                                        onVoiceControl = launchVoiceControl,
                                        onReadAloud = viewModel::readActivePageAloud,
                                        onStopReading = viewModel::stopReadingAloud,
                                        onToggleMediaPlayPause = viewModel::toggleActiveTabMediaPlayPause,
                                        onChangePlaybackRate = viewModel::setMediaPlaybackRate,
                                        onEnterPipMode = onRequestPipMode,
                                        onDismissMediaControls = viewModel::dismissActiveTabMediaControls,
                                        onToggleSiteAdBlockException = viewModel::toggleSiteAdBlockException,
                                        onOpenTabOverview = viewModel::openTabOverviewSheet,
                                        onCreateNewTab = { incog -> viewModel.createNewTab(isIncognito = incog) },
                                        onOpenTranslate = viewModel::openTranslateSheet,
                                        onRestoreUntranslated = viewModel::restoreOriginalUntranslatedUrl,
                                        onOpenBookmarks = { viewModel.navigateToScreen(NovaScreen.BOOKMARKS) },
                                        onOpenHistory = { viewModel.navigateToScreen(NovaScreen.HISTORY) },
                                        onOpenDownloads = { viewModel.navigateToScreen(NovaScreen.DOWNLOADS) },
                                        onOpenSecurityDashboard = { viewModel.navigateToScreen(NovaScreen.SECURITY_DASHBOARD) },
                                        onOpenSettings = { viewModel.navigateToScreen(NovaScreen.SETTINGS) },
                                        onOpenDiagnostics = { viewModel.navigateToScreen(NovaScreen.DIAGNOSTICS) },
                                        onCancelUnsafe = { viewModel.cancelUnsafeNavigation(activeTab.id) },
                                        onProceedSuspiciousOnce = { suspiciousUrl -> viewModel.proceedSuspiciousOnce(activeTab.id, suspiciousUrl) },
                                        onUpgradeHttp = { httpUrl -> viewModel.upgradeHttpToHttps(activeTab.id, httpUrl) },
                                        onProceedHttpOnce = { httpUrl -> viewModel.proceedInsecureHttpOnce(activeTab.id, httpUrl) },
                                        onOpenLinkInNewTab = { url, incog ->
                                            viewModel.createNewTab(isIncognito = incog, initialUrl = url)
                                        },
                                        onShowToast = viewModel::showMessage,
                                        siteDesktopPreferences = siteDesktopPreferences,
                                        activeProfile = activeProfile,
                                        onOpenTabTimeline = viewModel::openTabTimelineSheet,
                                        onSetSiteDesktopPreference = viewModel::setSiteDesktopPreference,
                                        onClearTabDesktopOverride = viewModel::clearTabDesktopOverrideActiveTab,
                                        onOpenProfiles = viewModel::openProfilesDialog,
                                        scheduledRefreshState = scheduledRefreshStates[activeTab.id],
                                        onOpenScheduledRefresh = viewModel::openScheduledRefreshDialog,
                                        onOpenPageComparison = { viewModel.openPageComparison() },
                                        onOpenClipboardManager = viewModel::openClipboardSheet,
                                        onRecordCopiedText = { copied ->
                                            viewModel.recordInAppCopy(
                                                text = copied,
                                                sourceTitle = activeTab.title,
                                                sourceUrl = activeTab.url,
                                                isIncognito = activeTab.isIncognito
                                            )
                                        },
                                        onOpenImageSearch = { imgUrl -> viewModel.openImageSearchDialog(imgUrl) },
                                        onPreviewLink = viewModel::openSmartLinkPreview,
                                        onOpenQrShare = viewModel::openQrShareForActiveTab,
                                        onOpenSiteCompatibility = viewModel::openSiteDesktopRulesDialog,
                                        onSaveSiteCompatibility = viewModel::setSiteCompatibilityPreference,
                                        onResetSiteCompatibility = viewModel::resetSiteCompatibilityPreference,
                                        siteCookieInspection = siteCookieInspection,
                                        onRefreshSiteCookieInspection = viewModel::refreshActiveSiteCookieInspection,
                                        onClearSiteCookies = viewModel::clearActiveSiteCookies,
                                        onToggleSiteAntiFingerprintException = viewModel::toggleSiteAntiFingerprintException,
                                        automationExecutionState = automationExecutionState,
                                        onOpenAutomation = { viewModel.navigateToScreen(NovaScreen.AUTOMATION) },
                                        onPauseAutomation = viewModel::pauseAutomationWorkflow,
                                        onResumeAutomation = viewModel::resumeAutomationWorkflow,
                                        onCancelAutomation = viewModel::cancelAutomationWorkflow,
                                        onDismissAutomationStatus = viewModel::dismissAutomationStatus,
                                        isOmniboxCollapsed = uiState.isOmniboxCollapsed,
                                        onExpandOmnibox = viewModel::expandOmnibox,
                                        isControlCenterVisible = uiState.isControlCenterVisible,
                                        onOpenControlCenter = viewModel::openControlCenter,
                                        onDismissControlCenter = viewModel::dismissControlCenter,
                                        onGetAdjacentTab = viewModel::getAdjacentTabInActiveSession,
                                        onSwitchAdjacentTab = viewModel::switchToAdjacentTabInActiveSession,
                                        showOmniboxGestureHint = !settings.hasSeenOmniboxGestureHint,
                                        onDismissOmniboxGestureHint = viewModel::dismissOmniboxGestureHint
                                    )
                                }
                            }

                            NovaScreen.TAB_OVERVIEW -> {
                                val workspaces by viewModel.workspaces.collectAsStateWithLifecycle()
                                val favorites by viewModel.favorites.collectAsStateWithLifecycle()
                                TabOverviewScreen(
                                    tabs = tabs,
                                    activeTabId = activeTabId,
                                    layout = settings.tabOverviewLayout,
                                    isTopicGroupingActive = uiState.isTopicGroupingActive,
                                    workspaces = workspaces,
                                    favorites = favorites,
                                    onOpenFavoriteUrl = { url, incog ->
                                        viewModel.createNewTab(isIncognito = incog, initialUrl = url, switchToTab = true)
                                    },
                                    isPrivateSessionUnlocked = uiState.isPrivateSessionUnlocked,
                                    privateTabLockEnabled = settings.privateTabLockEnabled,
                                    hasConfiguredPin = settings.appLockPinHash.isNotBlank(),
                                    recentlyClosedTab = uiState.recentlyClosedTab,
                                    normalTabs = sessionSnapshot.normal.tabs,
                                    privateTabs = sessionSnapshot.privateSession.tabs,
                                    activeNormalTabId = sessionSnapshot.normal.activeTabId,
                                    activePrivateTabId = sessionSnapshot.privateSession.activeTabId,
                                    initialShowingIncognito = uiState.isViewingPrivateTabOverview,
                                    normalRecentlyClosedTab = uiState.normalRecentlyClosedTab,
                                    privateRecentlyClosedTab = uiState.privateRecentlyClosedTab,
                                    isNormalTopicGroupingActive = uiState.isNormalTopicGroupingActive,
                                    isPrivateTopicGroupingActive = uiState.isPrivateTopicGroupingActive,
                                    onUnlockPrivateSession = authenticatePrivateTabs,
                                    onVerifyPrivatePin = viewModel::verifyPrivatePin,
                                    onPrivateSegmentChanged = viewModel::setViewingPrivateTabOverview,
                                    onUndoCloseTab = { viewModel.undoCloseTab() },
                                    onUndoCloseTabForSession = { incog -> viewModel.undoCloseTab(incog) },
                                    onToggleLayout = {
                                        val next = if (settings.tabOverviewLayout == TabOverviewLayout.GRID) {
                                            TabOverviewLayout.COMPACT_LIST
                                        } else TabOverviewLayout.GRID
                                        viewModel.updateTabOverviewLayout(next)
                                    },
                                    onToggleTopicGrouping = { viewModel.toggleSmartTopicGrouping() },
                                    onToggleTopicGroupingForSession = { incog -> viewModel.toggleSmartTopicGrouping(incog) },
                                    onSuspendInactive = { viewModel.suspendInactiveTabsManual() },
                                    onSuspendInactiveForSession = { incog -> viewModel.suspendInactiveTabsManual(incog) },
                                    onSaveWorkspace = viewModel::saveWorkspace,
                                    onRestoreWorkspace = viewModel::restoreWorkspace,
                                    onDeleteWorkspace = viewModel::deleteWorkspace,
                                    onSelectTab = viewModel::switchToTab,
                                    onCloseTab = viewModel::closeTab,
                                    onCloseAllTabs = viewModel::closeAllTabs,
                                    onCloseOtherTabs = viewModel::closeOtherTabs,
                                    onNewTab = { incog -> viewModel.createNewTab(isIncognito = incog) },
                                    onBack = { viewModel.navigateBackInApp() },
                                    activeProfile = activeProfile,
                                    onOpenProfiles = viewModel::openProfilesDialog
                                )
                            }

                            NovaScreen.SETTINGS -> {
                                SettingsScreen(
                                    settings = settings,
                                    webCacheBytes = uiState.webCacheBytes,
                                    downloadStorageBytes = uiState.downloadStorageBytes,
                                    viewModel = viewModel,
                                    selectedCategory = uiState.selectedSettingsCategory,
                                    searchQuery = uiState.settingsSearchQuery,
                                    highlightedSettingKey = uiState.highlightedSettingKey,
                                    onSelectCategory = viewModel::selectSettingsCategory,
                                    onSearchQueryChange = viewModel::updateSettingsSearchQuery,
                                    onOpenDownloads = { viewModel.navigateToScreen(NovaScreen.DOWNLOADS) },
                                    onOpenSecurityDashboard = { viewModel.navigateToScreen(NovaScreen.SECURITY_DASHBOARD) },
                                    onOpenReadingList = { viewModel.navigateToScreen(NovaScreen.READING_LIST) },
                                    onOpenNotes = { viewModel.navigateToScreen(NovaScreen.NOTES_CLIPS) },
                                    onCustomizeFavorites = {
                                        viewModel.goHomeInActiveTab()
                                        if (!uiState.isEditingFavorites) viewModel.toggleFavoritesEditMode()
                                        viewModel.navigateToScreen(NovaScreen.BROWSER)
                                    },
                                    onOpenWallpaperStudio = { viewModel.navigateToScreen(NovaScreen.WALLPAPER_STUDIO) },
                                    onOpenDiagnostics = { viewModel.navigateToScreen(NovaScreen.DIAGNOSTICS) },
                                    onBack = { viewModel.navigateBackInApp() }
                                )
                            }

                            NovaScreen.BOOKMARKS -> {
                                val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
                                BookmarksScreen(
                                    bookmarks = bookmarks,
                                    onOpenUrl = { url ->
                                        viewModel.loadUrlInTab(activeTab.id, url)
                                        viewModel.navigateToScreen(NovaScreen.BROWSER)
                                    },
                                    onAddBookmark = viewModel::addBookmark,
                                    onDeleteBookmark = viewModel::deleteBookmark,
                                    onBack = { viewModel.navigateBackInApp() }
                                )
                            }

                            NovaScreen.HISTORY -> {
                                val history by viewModel.history.collectAsStateWithLifecycle()
                                HistoryScreen(
                                    history = history,
                                    onOpenUrl = { url ->
                                        viewModel.loadUrlInTab(activeTab.id, url)
                                        viewModel.navigateToScreen(NovaScreen.BROWSER)
                                    },
                                    onDeleteItem = viewModel::deleteHistoryItem,
                                    onClearAll = viewModel::clearHistory,
                                    onBack = { viewModel.navigateBackInApp() }
                                )
                            }

                            NovaScreen.DOWNLOADS -> {
                                val downloads by viewModel.downloads.collectAsStateWithLifecycle()
                                val liveMetrics by viewModel.downloadLiveMetrics.collectAsStateWithLifecycle()
                                val maxConcurrent by viewModel.maxConcurrentDownloads.collectAsStateWithLifecycle()
                                DownloadsScreen(
                                    downloads = downloads,
                                    storageBytes = uiState.downloadStorageBytes,
                                    wifiOnlyMode = settings.wifiOnlyDownloads,
                                    downloadLocationSummary = viewModel.downloadManager.currentLocationSummary(),
                                    hasCustomFolder = settings.downloadTreeUri.isNotBlank(),
                                    liveMetrics = liveMetrics,
                                    maxConcurrentDownloads = maxConcurrent,
                                    onChangeConcurrency = viewModel::setMaxConcurrentDownloads,
                                    onChangeDownloadFolder = {
                                        runCatching { downloadFolderLauncher.launch(null) }
                                            .onFailure { viewModel.showMessage("Folder picker unavailable on this device") }
                                    },
                                    onRestoreDefaultDownloadFolder = {
                                        viewModel.restoreDefaultDownloadLocation()
                                        viewModel.showMessage("Restored default Public Downloads folder")
                                    },
                                    onPause = viewModel.downloadManager::pauseDownload,
                                    onResume = viewModel.downloadManager::resumeDownload,
                                    onRetry = viewModel.downloadManager::retryDownload,
                                    onChangePriority = viewModel.downloadManager::setDownloadPriority,
                                    onCancel = viewModel.downloadManager::cancelDownload,
                                    onOpenFile = { entity ->
                                        viewModel.downloadManager.openDownloadedFile(entity).onFailure { err ->
                                            viewModel.showMessage(err.localizedMessage ?: "Unable to open file")
                                        }
                                    },
                                    onShareFile = { entity ->
                                        viewModel.downloadManager.shareDownloadedFile(entity).onFailure { err ->
                                            viewModel.showMessage(err.localizedMessage ?: "Unable to share file")
                                        }
                                    },
                                    onDeleteRecord = viewModel::deleteDownloadRecord,
                                    onClearAll = viewModel::clearDownloadHistory,
                                    mediaLibraryManager = viewModel.mediaLibraryManager,
                                    onRenameMediaFile = viewModel::renameMediaFile,
                                    onDeleteMediaFile = viewModel::deleteMediaFile,
                                    onBack = { viewModel.navigateBackInApp() }
                                )
                            }

                            NovaScreen.SECURITY_DASHBOARD -> {
                                val blockRules by viewModel.blockRules.collectAsStateWithLifecycle()
                                val sitePermissions by viewModel.sitePermissions.collectAsStateWithLifecycle()
                                val domainReports by viewModel.domainReports.collectAsStateWithLifecycle()
                                SecurityDashboardScreen(
                                    settings = settings,
                                    activeTab = activeTab,
                                    blockRules = blockRules,
                                    sitePermissions = sitePermissions,
                                    domainReports = domainReports,
                                    viewModel = viewModel,
                                    onBack = { viewModel.navigateBackInApp() }
                                )
                            }

                            NovaScreen.QR_SCANNER -> {
                                QrScannerScreen(
                                    onScannedText = { raw -> viewModel.loadInputInActiveTab(raw) },
                                    onBack = { viewModel.navigateBackInApp() }
                                )
                            }

                            NovaScreen.READING_LIST -> {
                                val readingList by viewModel.readingList.collectAsStateWithLifecycle()
                                ReadingListScreen(
                                    items = readingList,
                                    onOpenUrl = { url ->
                                        viewModel.loadUrlInTab(activeTab.id, url)
                                        viewModel.navigateToScreen(NovaScreen.BROWSER)
                                    },
                                    onToggleRead = viewModel::setReadingListRead,
                                    onDelete = viewModel::deleteReadingListItem,
                                    onBack = { viewModel.navigateBackInApp() }
                                )
                            }

                            NovaScreen.NOTES_CLIPS -> {
                                val webNotes by viewModel.webNotes.collectAsStateWithLifecycle()
                                WebNotesScreen(
                                    notes = webNotes,
                                    activePageUrl = activeTab.url,
                                    activePageTitle = activeTab.title,
                                    onOpenUrl = { url ->
                                        viewModel.loadUrlInTab(activeTab.id, url)
                                        viewModel.navigateToScreen(NovaScreen.BROWSER)
                                    },
                                    onLocateHighlight = viewModel::openAndLocateHighlight,
                                    onSaveNote = { title, content, url, pageTitle ->
                                        viewModel.saveNote(title, content, url, pageTitle, isClip = false)
                                    },
                                    onUpdateNote = viewModel::updateNote,
                                    onDeleteNote = viewModel::deleteNote,
                                    onBack = { viewModel.navigateBackInApp() }
                                )
                            }

                            NovaScreen.DIAGNOSTICS -> {
                                val diagnosticsEntries by viewModel.diagnosticsEntries.collectAsStateWithLifecycle()
                                val diagnosticReport by viewModel.diagnosticReport.collectAsStateWithLifecycle()
                                val isRunningDiagnostics by viewModel.isRunningDiagnostics.collectAsStateWithLifecycle()
                                DiagnosticsScreen(
                                    report = diagnosticReport,
                                    isRunningDiagnostics = isRunningDiagnostics,
                                    entries = diagnosticsEntries,
                                    onRunDiagnostics = viewModel::runDiagnostics,
                                    onClearLogs = viewModel::clearDiagnostics,
                                    onShowToast = viewModel::showMessage,
                                    onBack = { viewModel.navigateBackInApp() }
                                )
                            }

                            NovaScreen.WALLPAPER_STUDIO -> {
                                WallpaperStudioScreen(
                                    settings = settings,
                                    onSelectPreset = viewModel::updateWallpaperPreset,
                                    onCustomWallpaperImported = viewModel::updateWallpaperCustom,
                                    onUpdateAdjustments = { scale, offX, offY, bright, dim, blur, overlay ->
                                        viewModel.updateWallpaperAdjustments(scale, offX, offY, bright, dim, blur, overlay)
                                    },
                                    onApplyDraft = viewModel::applyWallpaperDraft,
                                    onClearCustomWallpaper = viewModel::clearCustomWallpaper,
                                    onApplyTransparencyPreset = viewModel::applyTransparencyPreset,
                                    onUpdateTransparency = { light, dark ->
                                        viewModel.updateUiTransparency(light, dark)
                                    },
                                    onResetWallpaperDefaults = viewModel::resetWallpaperDefaults,
                                    onShowToast = viewModel::showMessage,
                                    onBack = { viewModel.navigateBackInApp() }
                                )
                            }

                            NovaScreen.AUTOMATION -> {
                                val workflows by viewModel.automationWorkflows.collectAsStateWithLifecycle()
                                val executionState by viewModel.automationExecutionState.collectAsStateWithLifecycle()
                                val currentDomain = remember(activeTab.url, activeTab.isHomePage) {
                                    if (activeTab.isHomePage) "" else com.example.browser.SmartDesktopResolver.normalizeDomain(activeTab.url)
                                }
                                WorkflowManagerScreen(
                                    workflows = workflows,
                                    executionState = executionState,
                                    activeTabDomain = currentDomain,
                                    activeProfileName = activeProfile?.name ?: "Personal",
                                    isIncognito = activeTab.isIncognito,
                                    onSaveWorkflow = viewModel::saveAutomationWorkflow,
                                    onToggleEnabled = viewModel::toggleAutomationWorkflowEnabled,
                                    onDuplicateWorkflow = viewModel::duplicateAutomationWorkflow,
                                    onDeleteWorkflow = viewModel::deleteAutomationWorkflow,
                                    onRunWorkflow = viewModel::runAutomationWorkflow,
                                    onPauseExecution = viewModel::pauseAutomationWorkflow,
                                    onResumeExecution = viewModel::resumeAutomationWorkflow,
                                    onCancelExecution = viewModel::cancelAutomationWorkflow,
                                    onDismissExecutionStatus = viewModel::dismissAutomationStatus,
                                    onOpenActiveTab = { viewModel.navigateToScreen(NovaScreen.BROWSER) },
                                    onShowMessage = viewModel::showMessage,
                                    onBack = { viewModel.navigateBackInApp() }
                                )
                            }
                        }
                    }

                    if (uiState.isTabOverviewSheetVisible) {
                        val workspaces by viewModel.workspaces.collectAsStateWithLifecycle()
                        val favorites by viewModel.favorites.collectAsStateWithLifecycle()
                        TabOverviewSheet(
                            tabs = tabs,
                            activeTabId = activeTabId,
                            layout = settings.tabOverviewLayout,
                            isTopicGroupingActive = uiState.isTopicGroupingActive,
                            workspaces = workspaces,
                            favorites = favorites,
                            onOpenFavoriteUrl = { url, incog ->
                                viewModel.createNewTab(isIncognito = incog, initialUrl = url, switchToTab = true)
                            },
                            isPrivateSessionUnlocked = uiState.isPrivateSessionUnlocked,
                            privateTabLockEnabled = settings.privateTabLockEnabled,
                            hasConfiguredPin = settings.appLockPinHash.isNotBlank(),
                            recentlyClosedTab = uiState.recentlyClosedTab,
                            normalTabs = sessionSnapshot.normal.tabs,
                            privateTabs = sessionSnapshot.privateSession.tabs,
                            activeNormalTabId = sessionSnapshot.normal.activeTabId,
                            activePrivateTabId = sessionSnapshot.privateSession.activeTabId,
                            initialShowingIncognito = uiState.isViewingPrivateTabOverview,
                            normalRecentlyClosedTab = uiState.normalRecentlyClosedTab,
                            privateRecentlyClosedTab = uiState.privateRecentlyClosedTab,
                            isNormalTopicGroupingActive = uiState.isNormalTopicGroupingActive,
                            isPrivateTopicGroupingActive = uiState.isPrivateTopicGroupingActive,
                            onUnlockPrivateSession = authenticatePrivateTabs,
                            onVerifyPrivatePin = viewModel::verifyPrivatePin,
                            onPrivateSegmentChanged = viewModel::setViewingPrivateTabOverview,
                            onUndoCloseTab = { viewModel.undoCloseTab() },
                            onUndoCloseTabForSession = { incog -> viewModel.undoCloseTab(incog) },
                            onToggleLayout = {
                                val next = if (settings.tabOverviewLayout == TabOverviewLayout.GRID) {
                                    TabOverviewLayout.COMPACT_LIST
                                } else TabOverviewLayout.GRID
                                viewModel.updateTabOverviewLayout(next)
                            },
                            onToggleTopicGrouping = { viewModel.toggleSmartTopicGrouping() },
                            onToggleTopicGroupingForSession = { incog -> viewModel.toggleSmartTopicGrouping(incog) },
                            onSuspendInactive = { viewModel.suspendInactiveTabsManual() },
                            onSuspendInactiveForSession = { incog -> viewModel.suspendInactiveTabsManual(incog) },
                            onSaveWorkspace = viewModel::saveWorkspace,
                            onRestoreWorkspace = viewModel::restoreWorkspace,
                            onDeleteWorkspace = viewModel::deleteWorkspace,
                            onSelectTab = { id ->
                                viewModel.switchToTab(id)
                                viewModel.dismissTabOverviewSheet()
                            },
                            onCloseTab = viewModel::closeTab,
                            onCloseAllTabs = viewModel::closeAllTabs,
                            onCloseOtherTabs = viewModel::closeOtherTabs,
                            onNewTab = { incog -> viewModel.createNewTab(isIncognito = incog) },
                            onDismiss = viewModel::dismissTabOverviewSheet,
                            activeProfile = activeProfile,
                            onOpenProfiles = viewModel::openProfilesDialog
                        )
                    }

                    AnimatedVisibility(
                        visible = uiState.isOmniboxFocused,
                        enter = NovaMotion.overlayFadeEnter(effectiveSmoothAnimations),
                        exit = NovaMotion.overlayFadeExit(effectiveSmoothAnimations)
                    ) {
                        OmniboxOverlay(
                            query = uiState.omniboxQuery,
                            suggestions = uiState.suggestions,
                            searchShortcuts = settings.searchShortcuts,
                            onQueryChange = viewModel::updateOmniboxQuery,
                            onSubmitQuery = viewModel::loadInputInActiveTab,
                            onOpenQrScanner = {
                                viewModel.setOmniboxFocused(false)
                                viewModel.navigateToScreen(NovaScreen.QR_SCANNER)
                            },
                            onDismiss = { viewModel.setOmniboxFocused(false) }
                        )
                    }

                    if (uiState.isIntelligenceSheetVisible) {
                        PageIntelligenceSheet(
                            result = uiState.pageIntelligence,
                            isLoading = uiState.isLoadingIntelligence,
                            onSearchKeyword = { kw ->
                                viewModel.dismissPageIntelligenceSheet()
                                viewModel.loadInputInActiveTab(kw)
                            },
                            onSaveTableNote = { caption, csv ->
                                viewModel.saveNote(
                                    title = "Table: $caption",
                                    content = csv,
                                    linkedUrl = activeTab.url,
                                    linkedTitle = activeTab.title,
                                    isClip = true
                                )
                            },
                            onDismiss = viewModel::dismissPageIntelligenceSheet
                        )
                    }

                    if (uiState.isTranslateSheetVisible) {
                        TranslatePageDialog(
                            currentUrl = activeTab.url,
                            onSelectLanguage = viewModel::translateWithGoogleTranslate,
                            onDismiss = viewModel::dismissTranslateSheet
                        )
                    }

                    if (uiState.isProfilesDialogVisible) {
                        val profiles by viewModel.profiles.collectAsStateWithLifecycle()
                        BrowserProfilesDialog(
                            profiles = profiles,
                            activeProfileId = activeProfile?.id ?: settings.activeProfileId,
                            isMultiProfileIsolationSupported = viewModel.webViewPool.isMultiProfileIsolationSupported(),
                            onSwitchProfile = viewModel::switchProfile,
                            onCreateProfile = viewModel::createProfile,
                            onUpdateProfile = viewModel::updateProfileDetails,
                            onDeleteProfile = viewModel::deleteCustomProfile,
                            onDismiss = viewModel::dismissProfilesDialog
                        )
                    }

                    if (uiState.isTabTimelineSheetVisible) {
                        TabTimelineDialog(
                            tab = activeTab,
                            onJumpToEntry = viewModel::jumpToTabTimelineEntry,
                            onClearTimeline = viewModel::clearActiveTabTimeline,
                            onDismiss = viewModel::dismissTabTimelineSheet
                        )
                    }

                    if (uiState.isSearchShortcutsDialogVisible) {
                        SearchShortcutsDialog(
                            shortcuts = settings.searchShortcuts,
                            onUpsertShortcut = viewModel::upsertSearchShortcut,
                            onToggleEnabled = viewModel::toggleSearchShortcutEnabled,
                            onDeleteShortcut = viewModel::deleteSearchShortcut,
                            onResetDefaults = viewModel::resetSearchShortcuts,
                            onDismiss = viewModel::dismissSearchShortcutsDialog
                        )
                    }

                    if (uiState.isSiteDesktopRulesDialogVisible) {
                        val siteDesktopPreferences by viewModel.siteDesktopPreferences.collectAsStateWithLifecycle()
                        SiteDesktopRulesDialog(
                            rules = siteDesktopPreferences,
                            currentUrl = activeTab.url,
                            onSetRule = viewModel::setSiteDesktopPreference,
                            onSaveCompatibilityRule = viewModel::setSiteCompatibilityPreference,
                            onResetRule = viewModel::resetSiteCompatibilityPreference,
                            onToggleAntiFingerprintException = viewModel::toggleSiteAntiFingerprintException,
                            onDismiss = viewModel::dismissSiteDesktopRulesDialog
                        )
                    }

                    if (uiState.isPageComparisonVisible) {
                        val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
                        val sessionTabs = if (activeTab.isIncognito) {
                            sessionSnapshot.privateSession.tabs
                        } else {
                            sessionSnapshot.normal.tabs
                        }
                        PageComparisonOverlay(
                            leftUrl = uiState.comparisonLeftUrl,
                            rightUrl = uiState.comparisonRightUrl,
                            isIncognito = activeTab.isIncognito,
                            profileId = activeProfile?.id ?: settings.activeProfileId,
                            searchEngine = settings.searchEngine,
                            searchShortcuts = settings.searchShortcuts,
                            openTabs = sessionTabs,
                            bookmarks = bookmarks,
                            webViewPool = viewModel.webViewPool,
                            onUpdateUrls = viewModel::setComparisonUrls,
                            onSwapPanes = viewModel::swapComparisonUrls,
                            onOpenInTab = { url ->
                                viewModel.createNewTab(
                                    isIncognito = activeTab.isIncognito,
                                    initialUrl = url,
                                    switchToTab = true
                                )
                                viewModel.dismissPageComparison()
                            },
                            onClose = viewModel::dismissPageComparison
                        )
                    }

                    if (uiState.isScheduledRefreshDialogVisible) {
                        val scheduledRefreshStates by viewModel.scheduledRefreshStates.collectAsStateWithLifecycle()
                        ScheduledRefreshDialog(
                            tabTitle = activeTab.title,
                            tabUrl = activeTab.url,
                            currentState = scheduledRefreshStates[activeTab.id],
                            onApply = { enabled, intervalSeconds ->
                                viewModel.configureScheduledRefresh(activeTab.id, enabled, intervalSeconds)
                            },
                            onDismiss = viewModel::dismissScheduledRefreshDialog
                        )
                    }

                    uiState.pendingHighlightSelection?.let { selection ->
                        HighlightComposerDialog(
                            selection = selection,
                            onSave = viewModel::saveWebHighlight,
                            onDismiss = viewModel::dismissHighlightComposer
                        )
                    }

                    uiState.screenshotCaptureProgress?.let { progress ->
                        ScreenshotCaptureOverlay(
                            progress = progress,
                            onCancel = viewModel::cancelFullPageCapture
                        )
                    }

                    uiState.screenshotPreview?.let { result ->
                        ScreenshotPreviewDialog(
                            result = result,
                            onSaveToGallery = viewModel::savePreviewScreenshotToGallery,
                            onShare = { viewModel.sharePreviewScreenshot(context) },
                            onDiscard = viewModel::discardPreviewScreenshot
                        )
                    }

                    if (uiState.isClipboardSheetVisible) {
                        val clipboardEntries by viewModel.clipboardEntries.collectAsStateWithLifecycle()
                        ClipboardManagerSheet(
                            entries = clipboardEntries,
                            isPrivateMode = activeTab.isIncognito,
                            onCaptureSystemClipboard = { viewModel.captureSystemClipboardExplicitly(context) },
                            onAddManualClip = viewModel::addManualClipboardText,
                            onCopyEntry = { entry ->
                                PrivateClipboardStore.copyTextToSystemClipboard(context, "NOVA Clipboard", entry.content)
                                viewModel.showMessage("Copied to clipboard")
                            },
                            onOpenUrl = viewModel::openClipboardUrlInNova,
                            onTogglePin = viewModel::toggleClipboardPin,
                            onDeleteEntry = viewModel::deleteClipboardEntry,
                            onClearHistory = viewModel::clearClipboardHistory,
                            onDismiss = viewModel::dismissClipboardSheet
                        )
                    }

                    if (uiState.isImageSearchDialogVisible) {
                        ImageSearchDialog(
                            initialImageUrl = uiState.imageSearchInitialUrl,
                            onDismiss = viewModel::dismissImageSearchDialog,
                            onPerformSearch = viewModel::performImageSearch
                        )
                    }

                    uiState.linkPreviewState?.let { previewState ->
                        SmartLinkPreviewDialog(
                            state = previewState,
                            onOpenCurrentTab = { targetUrl ->
                                viewModel.dismissSmartLinkPreview()
                                viewModel.loadUrlInTab(activeTab.id, targetUrl)
                            },
                            onOpenNewTab = { targetUrl, incog ->
                                viewModel.dismissSmartLinkPreview()
                                viewModel.createNewTab(isIncognito = incog, initialUrl = targetUrl)
                            },
                            onCopyLink = { copiedUrl ->
                                viewModel.recordInAppCopy(
                                    text = copiedUrl,
                                    sourceTitle = previewState.title,
                                    sourceUrl = copiedUrl,
                                    isIncognito = activeTab.isIncognito,
                                    showFeedback = true
                                )
                            },
                            onReverseImageSearch = { imgUrl ->
                                viewModel.dismissSmartLinkPreview()
                                viewModel.openImageSearchDialog(imgUrl)
                            },
                            onRetry = viewModel::retrySmartLinkPreview,
                            onDismiss = viewModel::dismissSmartLinkPreview
                        )
                    }

                    uiState.quickTranslationState?.let { qtState ->
                        QuickTranslationDialog(
                            state = qtState,
                            onSelectTargetLanguage = viewModel::changeQuickTranslateTargetLanguage,
                            onCopyTranslation = { translated ->
                                viewModel.recordInAppCopy(
                                    text = translated,
                                    sourceTitle = activeTab.title,
                                    sourceUrl = activeTab.url,
                                    isIncognito = activeTab.isIncognito,
                                    showFeedback = false
                                )
                                viewModel.showMessage("Translation copied")
                            },
                            onRetry = viewModel::retryQuickTranslation,
                            onOpenFullTranslator = { targetLang ->
                                viewModel.dismissQuickTranslation()
                                viewModel.translateWithGoogleTranslate(targetLang)
                            },
                            onDismiss = viewModel::dismissQuickTranslation
                        )
                    }

                    uiState.qrShareUrl?.let { qrUrl ->
                        QrShareDialog(
                            url = qrUrl,
                            pageTitle = uiState.qrShareTitle.orEmpty(),
                            onCopyLink = { copied ->
                                viewModel.recordInAppCopy(
                                    text = copied,
                                    sourceTitle = uiState.qrShareTitle.orEmpty(),
                                    sourceUrl = copied,
                                    isIncognito = activeTab.isIncognito,
                                    showFeedback = true
                                )
                            },
                            onShowMessage = viewModel::showMessage,
                            onDismiss = viewModel::dismissQrShareDialog
                        )
                    }

                    if (uiState.currentScreen == NovaScreen.BROWSER && !uiState.isInPipMode && settings.backgroundMediaPlayback) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .navigationBarsPadding()
                                .padding(bottom = 84.dp),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            MediaMiniPlayer(
                                activeTab = activeTab,
                                allTabs = tabs,
                                onTogglePlay = viewModel::toggleTabMediaPlayPause,
                                onSeek = viewModel::seekTabMedia,
                                onJumpToTab = { tabId ->
                                    viewModel.switchToTab(tabId)
                                    viewModel.navigateToScreen(NovaScreen.BROWSER)
                                },
                                onDismiss = viewModel::dismissTabMediaControls
                            )
                        }
                    }

                    uiState.pendingDownload?.let { req ->
                        val previewMeta = remember(req) {
                            com.example.downloads.DownloadFileResolver.resolveMetadata(
                                url = req.url,
                                contentDisposition = req.contentDisposition,
                                mimeType = req.mimeType
                            )
                        }
                        NovaAlertDialog(
                            title = "Download File?",
                            icon = Icons.Outlined.Download,
                            onDismissRequest = viewModel::dismissPendingDownload,
                            confirmText = "Download",
                            onConfirm = viewModel::confirmPendingDownload,
                            dismissText = "Cancel"
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = previewMeta.fileName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Type: ${previewMeta.category.label} (${previewMeta.mimeType})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = req.url,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 3
                                )
                            }
                        }
                    }

                    if (showVoiceFallbackDialog) {
                        var query by remember { mutableStateOf("") }
                        NovaAlertDialog(
                            title = "Voice Command / Search",
                            icon = Icons.Outlined.Mic,
                            onDismissRequest = { showVoiceFallbackDialog = false },
                            confirmText = "Run",
                            onConfirm = {
                                showVoiceFallbackDialog = false
                                if (query.isNotBlank()) viewModel.executeVoiceInput(query)
                            },
                            dismissText = "Cancel"
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "No system speech recognizer is installed. Enter a search or command (e.g. 'New tab', 'Read page', 'Open bookmarks'):",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                NovaTextField(
                                    value = query,
                                    onValueChange = { query = it },
                                    label = "Command or search query",
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    // Fullscreen Video CustomView Host with gesture controls & orientation toggles
                    uiState.fullscreenCustomView?.let { fsView ->
                        com.example.media.NovaFullscreenHost(
                            customView = fsView,
                            title = activeTab.title,
                            host = com.example.browser.BrowserUrlUtils.extractDisplayHost(activeTab.url),
                            onExitFullscreen = viewModel::exitFullscreenVideo
                        )
                    }

                    // Website Permission Prompt Dialog
                    uiState.pendingPermissionPrompt?.let { prompt ->
                        WebsitePermissionPromptDialog(
                            prompt = prompt,
                            onAllow = { remember -> prompt.onAllow(remember) },
                            onBlock = { remember -> prompt.onBlock(remember) },
                            onDismiss = prompt.onDismiss
                        )
                    }

                    // Phase 6 Stage 1: Sensitive Automation Step Confirmation
                    val globalAutomationState by viewModel.automationExecutionState.collectAsStateWithLifecycle()
                    if (globalAutomationState.status == com.example.automation.AutomationRunStatus.AWAITING_CONFIRMATION &&
                        globalAutomationState.pendingConfirmationPrompt != null
                    ) {
                        AlertDialog(
                            onDismissRequest = { viewModel.confirmAutomationSensitiveAction(false) },
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            titleContentColor = MaterialTheme.colorScheme.onSurface,
                            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            title = { Text("Confirm Automation Action", style = MaterialTheme.typography.headlineSmall) },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = globalAutomationState.workflowName,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = globalAutomationState.pendingConfirmationPrompt.orEmpty(),
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            },
                            confirmButton = {
                                TextButton(
                                    onClick = { viewModel.confirmAutomationSensitiveAction(true) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("automation_confirm_sensitive_yes")
                                ) {
                                    Text("Allow Once", color = MaterialTheme.colorScheme.primary)
                                }
                            },
                            dismissButton = {
                                TextButton(
                                    onClick = { viewModel.confirmAutomationSensitiveAction(false) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("automation_confirm_sensitive_no")
                                ) {
                                    Text("Stop Workflow", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun WebsitePermissionPromptDialog(
    prompt: com.example.security.PermissionPromptRequest,
    onAllow: (remember: Boolean) -> Unit,
    onBlock: (remember: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var rememberDecision by remember { mutableStateOf(false) }
    val permissionTitle = when (prompt.type) {
        com.example.data.db.SitePermissionType.CAMERA -> "Camera Access"
        com.example.data.db.SitePermissionType.MICROPHONE -> "Microphone Access"
        com.example.data.db.SitePermissionType.LOCATION -> "Location Access"
        com.example.data.db.SitePermissionType.NOTIFICATIONS -> "Notifications"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        icon = {
            Icon(
                imageVector = Icons.Outlined.Security,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text("$permissionTitle Requested", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column {
                Text(
                    text = "Website \"${prompt.domain}\" is requesting access to your ${permissionTitle.lowercase()}${if (prompt.isIncognito) " (Incognito session)" else ""}.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clickable { rememberDecision = !rememberDecision },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    androidx.compose.material3.Checkbox(
                        checked = rememberDecision,
                        onCheckedChange = { rememberDecision = it }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (prompt.isIncognito) "Remember for this private session" else "Remember this decision",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(
                    onClick = { onBlock(rememberDecision) },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text("Block", color = MaterialTheme.colorScheme.error)
                }
                TextButton(
                    onClick = { onAllow(rememberDecision) },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text("Allow", color = MaterialTheme.colorScheme.primary)
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text("Not Now")
            }
        }
    )
}
