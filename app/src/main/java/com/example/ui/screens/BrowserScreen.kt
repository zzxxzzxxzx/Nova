package com.example.ui.screens

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.os.Message
import android.view.View
import android.view.ViewGroup
import android.webkit.WebView
import android.widget.FrameLayout
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.AutoAwesomeMotion
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.systemGestures
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import com.example.automation.AutomationExecutionState
import com.example.automation.AutomationRunStatus
import com.example.browser.BrowserUrlUtils
import com.example.browser.OmniboxSuggestion
import com.example.browser.ScheduledRefreshPauseReason
import com.example.browser.ScheduledRefreshTabState
import com.example.browser.SmartDesktopResolver
import com.example.browser.TabSession
import com.example.browser.WebCompatibilityProfile
import com.example.browser.WebCompatibilityResolver
import com.example.browser.WebViewPoolManager
import com.example.data.db.BrowserProfileEntity
import com.example.data.db.SiteDesktopPreferenceEntity
import com.example.data.settings.BrowserSettings
import com.example.data.settings.SearchShortcut
import com.example.data.settings.SearchShortcutRegistry
import com.example.security.SecurityCheckStatus
import com.example.security.SecurityRiskLevel
import com.example.ui.components.NovaModalBottomSheet
import com.example.ui.components.NovaSegmentedControl
import com.example.ui.components.NovaSwitch
import com.example.ui.theme.AmoledOnSurface
import com.example.ui.theme.LocalNovaGlass
import com.example.ui.theme.NovaDimensions
import com.example.ui.theme.NovaElevation
import com.example.ui.theme.NovaMotion
import com.example.ui.theme.NovaSpacing
import com.example.ui.theme.OmniboxCollapsedDomainStyle
import com.example.ui.theme.OmniboxDomainStyle
import com.example.ui.theme.PrivateOledBackground
import com.example.ui.theme.PrivateOledSurfaceHigh
import com.example.ui.theme.PrivateSecurityAccent
import com.example.ui.theme.computeSiteTintedContainer
import com.example.ui.theme.contrastOn
import com.example.ui.theme.novaOutlinedTextFieldColors
import com.example.ui.theme.reportBottomChrome
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class OmniboxGestureAxis {
    NONE,
    HORIZONTAL,
    VERTICAL_UP
}

@Composable
fun BrowserWebViewScreen(
    tab: TabSession,
    tabCount: Int,
    settings: BrowserSettings,
    webViewPool: WebViewPoolManager,
    isBookmarked: Boolean,
    isSiteAdBlockExcepted: Boolean,
    isFindInPageVisible: Boolean,
    isTtsSpeaking: Boolean,
    isInPipMode: Boolean,
    onUpdateFindQuery: (String) -> Unit,
    onFindNext: (Boolean) -> Unit,
    onOpenFindInPage: () -> Unit,
    onCloseFindInPage: () -> Unit,
    onFocusAddressBar: () -> Unit,
    onReloadOrStop: () -> Unit,
    onRecoverCrash: () -> Unit,
    onGoBack: () -> Unit,
    onGoForward: () -> Unit,
    onGoHome: () -> Unit,
    onToggleBookmark: () -> Unit,
    onToggleDesktopMode: () -> Unit,
    onToggleReaderMode: () -> Unit,
    onOpenPageIntelligence: () -> Unit,
    onSaveToReadingList: () -> Unit,
    onOpenReadingList: () -> Unit,
    onOpenNotes: () -> Unit,
    onSaveReaderToNotes: () -> Unit,
    onCaptureFullScreenshot: () -> Unit,
    onExportPdf: () -> Unit,
    onVoiceControl: () -> Unit,
    onReadAloud: () -> Unit,
    onStopReading: () -> Unit,
    onToggleMediaPlayPause: () -> Unit,
    onChangePlaybackRate: (Float) -> Unit,
    onEnterPipMode: () -> Unit,
    onDismissMediaControls: () -> Unit = {},
    onToggleSiteAdBlockException: (String) -> Unit,
    onOpenTabOverview: () -> Unit,
    onCreateNewTab: (Boolean) -> Unit,
    onOpenTranslate: () -> Unit,
    onRestoreUntranslated: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenSecurityDashboard: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDiagnostics: () -> Unit = {},
    onCancelUnsafe: () -> Unit,
    onProceedSuspiciousOnce: ((String) -> Unit)? = null,
    onUpgradeHttp: (String) -> Unit,
    onProceedHttpOnce: (String) -> Unit,
    onOpenLinkInNewTab: (String, Boolean) -> Unit,
    onShowToast: (String) -> Unit,
    siteDesktopPreferences: List<SiteDesktopPreferenceEntity> = emptyList(),
    activeProfile: BrowserProfileEntity? = null,
    onOpenTabTimeline: () -> Unit = {},
    onSetSiteDesktopPreference: (String, Boolean?) -> Unit = { _, _ -> },
    onClearTabDesktopOverride: () -> Unit = {},
    onOpenProfiles: () -> Unit = {},
    scheduledRefreshState: ScheduledRefreshTabState? = null,
    onOpenScheduledRefresh: () -> Unit = {},
    onOpenPageComparison: () -> Unit = {},
    onOpenClipboardManager: () -> Unit = {},
    onRecordCopiedText: (String) -> Unit = {},
    onOpenImageSearch: (String?) -> Unit = {},
    onPreviewLink: (url: String, imageUrl: String?) -> Unit = { _, _ -> },
    onOpenQrShare: () -> Unit = {},
    onOpenSiteCompatibility: () -> Unit = {},
    onSaveSiteCompatibility: (domain: String, profile: WebCompatibilityProfile, forceZoom: Boolean, applyViewportShim: Boolean) -> Unit = { _, _, _, _ -> },
    onResetSiteCompatibility: (domain: String) -> Unit = {},
    siteCookieInspection: com.example.security.SiteCookieInspection? = null,
    onRefreshSiteCookieInspection: () -> Unit = {},
    onClearSiteCookies: () -> Unit = {},
    onToggleSiteAntiFingerprintException: (String) -> Unit = {},
    automationExecutionState: AutomationExecutionState = AutomationExecutionState(),
    onOpenAutomation: () -> Unit = {},
    onPauseAutomation: () -> Unit = {},
    onResumeAutomation: () -> Unit = {},
    onCancelAutomation: () -> Unit = {},
    onDismissAutomationStatus: () -> Unit = {},
    isOmniboxCollapsed: Boolean = false,
    isControlCenterVisible: Boolean = false,
    onOpenControlCenter: () -> Unit = {},
    onDismissControlCenter: () -> Unit = {},
    onGetAdjacentTab: (Int) -> TabSession? = { null },
    onSwitchAdjacentTab: (Int) -> Boolean = { false },
    onExpandOmnibox: () -> Unit = {},
    showOmniboxGestureHint: Boolean = false,
    onDismissOmniboxGestureHint: () -> Unit = {},
    hasUpdateAvailable: Boolean = false,
    onOpenUpdateSheet: () -> Unit = {}
) {
    val context = LocalContext.current
    val glass = LocalNovaGlass.current
    val density = LocalDensity.current
    val view = LocalView.current
    val animationsEnabled = NovaMotion.rememberAnimationsEnabled()
    var showSecurityInfoDialog by remember { mutableStateOf(false) }
    var longPressedImageUrl by remember { mutableStateOf<String?>(null) }
    val currentOnPreviewLink by rememberUpdatedState(onPreviewLink)

    val shareCurrentUrl: () -> Unit = {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, tab.title)
            putExtra(Intent.EXTRA_TEXT, tab.url)
        }
        context.startActivity(Intent.createChooser(send, "Share webpage"))
    }

    val siteTintColor = remember(settings.dynamicSiteTintEnabled, tab.isIncognito, tab.siteThemeColorArgb) {
        if (settings.dynamicSiteTintEnabled && !tab.isIncognito && tab.siteThemeColorArgb != null) {
            Color(tab.siteThemeColorArgb)
        } else {
            null
        }
    }
    val isDarkCapsule = glass.isDark || tab.isIncognito
    val surfaceAlpha = settings.surfaceTransparency.coerceIn(0.35f, 1.00f)
    val rootBackgroundColor = if (tab.isIncognito) {
        PrivateOledBackground
    } else {
        MaterialTheme.colorScheme.background
    }
    val omniboxBaseSurface = if (tab.isIncognito) {
        PrivateOledSurfaceHigh
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val omniboxSurfaceColor = when {
        tab.isIncognito -> omniboxBaseSurface.copy(alpha = surfaceAlpha)
        siteTintColor != null -> computeSiteTintedContainer(omniboxBaseSurface, siteTintColor, 0.10f).copy(alpha = surfaceAlpha)
        else -> omniboxBaseSurface.copy(alpha = surfaceAlpha)
    }
    val omniboxContentColor = (if (tab.isIncognito) AmoledOnSurface else MaterialTheme.colorScheme.onSurface).copy(alpha = 1f)
    val omniboxBorderColor = when {
        isDarkCapsule -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f)
        siteTintColor != null -> lerp(MaterialTheme.colorScheme.outlineVariant, siteTintColor, 0.22f).copy(alpha = 0.65f)
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
    }

    if (!view.isInEditMode) {
        val defaultLightIcons = !glass.isDark
        DisposableEffect(view, rootBackgroundColor, tab.isIncognito, defaultLightIcons) {
            val window = (view.context as? Activity)?.window
            val controller = if (window != null) WindowCompat.getInsetsController(window, view) else null
            if (controller != null) {
                val lightIcons = !tab.isIncognito && rootBackgroundColor.luminance() > 0.5f
                controller.isAppearanceLightStatusBars = lightIcons
                controller.isAppearanceLightNavigationBars = lightIcons
            }
            onDispose {
                if (controller != null) {
                    controller.isAppearanceLightStatusBars = defaultLightIcons
                    controller.isAppearanceLightNavigationBars = defaultLightIcons
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(rootBackgroundColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (isInPipMode) Modifier
                    else Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
                )
        ) {
            // Preserved Top Status Banners
        if (!isInPipMode) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            ) {
                if (tab.isTranslated) {
                    Surface(
                        color = glass.accentSoft,
                        contentColor = glass.onAccentSoft,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Translate, null, tint = glass.accent, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Translated via Google Translate", style = MaterialTheme.typography.labelMedium)
                            }
                            TextButton(
                                onClick = onRestoreUntranslated,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) { Text("Show Original") }
                        }
                    }
                }

                if (tab.rendererUnresponsive) {
                    Surface(color = glass.warningContainer.copy(alpha = 0.92f), modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Page script is unresponsive",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            TextButton(
                                onClick = onReloadOrStop,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) { Text("Reload") }
                        }
                    }
                }

                if (automationExecutionState.tabId == tab.id &&
                    automationExecutionState.status != AutomationRunStatus.IDLE
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("browser_automation_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = NovaDimensions.MinTouchTarget)
                                    .clickable(onClick = onOpenAutomation)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AutoAwesomeMotion,
                                    contentDescription = null,
                                    tint = glass.accent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${automationExecutionState.workflowName} • ${automationExecutionState.status.label}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val stepProgress = "Step ${
                                        (automationExecutionState.currentStepIndex +
                                            if (automationExecutionState.status == AutomationRunStatus.COMPLETED) 0 else 1)
                                            .coerceAtMost(automationExecutionState.totalSteps.coerceAtLeast(1))
                                    }/${automationExecutionState.totalSteps}"
                                    Text(
                                        text = automationExecutionState.lastError?.takeIf { it.isNotBlank() }
                                            ?: "$stepProgress • ${automationExecutionState.currentActionLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (automationExecutionState.status == AutomationRunStatus.RUNNING) {
                                    IconButton(
                                        onClick = onPauseAutomation,
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Outlined.Pause, contentDescription = "Pause workflow", modifier = Modifier.size(20.dp))
                                    }
                                } else if (automationExecutionState.status == AutomationRunStatus.PAUSED) {
                                    IconButton(
                                        onClick = onResumeAutomation,
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Outlined.PlayArrow, contentDescription = "Resume workflow", modifier = Modifier.size(20.dp))
                                    }
                                }
                                if (automationExecutionState.isActive) {
                                    IconButton(
                                        onClick = onCancelAutomation,
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Outlined.Stop, contentDescription = "Stop workflow", modifier = Modifier.size(20.dp))
                                    }
                                } else {
                                    IconButton(
                                        onClick = onDismissAutomationStatus,
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Outlined.Close, contentDescription = "Dismiss workflow status", modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Main WebView / Interstitial Viewport (full-bleed edge-to-edge to physical bottom)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when {
                tab.isRendererCrashed -> {
                    SecurityInterstitialCard(
                        icon = Icons.Outlined.WarningAmber,
                        accentColor = glass.warningColor,
                        title = "Tab process stopped",
                        subtitle = "Android WebView stopped this tab's renderer process to protect browser stability.",
                        primaryButtonText = "Reload Tab",
                        onPrimaryClick = onRecoverCrash,
                        secondaryButtonText = "Go to NOVA Home",
                        onSecondaryClick = onGoHome
                    )
                }

                tab.sslErrorMessage != null -> {
                    SecurityInterstitialCard(
                        icon = Icons.Outlined.Security,
                        accentColor = glass.errorColor,
                        title = "Your connection is not private",
                        subtitle = tab.sslErrorMessage,
                        primaryButtonText = "Back to Safety",
                        onPrimaryClick = onCancelUnsafe,
                        secondaryButtonText = null,
                        onSecondaryClick = null
                    )
                }

                tab.pendingSafeBrowsingUrl != null -> {
                    val isSuspicious = tab.pendingRiskLevel == SecurityRiskLevel.SUSPICIOUS
                    val title = if (isSuspicious) "Suspicious website warning" else "Dangerous website blocked"
                    val accent = if (isSuspicious) glass.warningColor else glass.errorColor
                    val subtitle = buildString {
                        if (!tab.pendingDecodedHost.isNullOrBlank()) {
                            append("Decoded Address: ${tab.pendingDecodedHost}\n")
                        }
                        if (!tab.pendingOriginalHost.isNullOrBlank()) {
                            append("Domain Name: ${tab.pendingOriginalHost}\n\n")
                        }
                        append(tab.pendingSafeBrowsingReason ?: if (isSuspicious) {
                            "This website domain uses lookalike characters or mixes character sets in a way that may disguise its true identity."
                        } else {
                            "Phishing or malware threat detected."
                        })
                        append("\n\nTarget URL: ${tab.pendingSafeBrowsingUrl}")
                    }
                    SecurityInterstitialCard(
                        icon = Icons.Outlined.WarningAmber,
                        accentColor = accent,
                        title = title,
                        subtitle = subtitle,
                        primaryButtonText = "Back to Safety",
                        onPrimaryClick = onCancelUnsafe,
                        secondaryButtonText = if (isSuspicious && onProceedSuspiciousOnce != null) "Proceed to Site" else null,
                        onSecondaryClick = if (isSuspicious && onProceedSuspiciousOnce != null) {
                            { onProceedSuspiciousOnce(tab.pendingSafeBrowsingUrl) }
                        } else null
                    )
                }

                tab.pendingHttpUrl != null -> {
                    SecurityInterstitialCard(
                        icon = Icons.Outlined.WarningAmber,
                        accentColor = glass.warningColor,
                        title = "Insecure HTTP connection",
                        subtitle = "This site (${tab.pendingHttpUrl}) does not use HTTPS encryption. Information you view or enter could be intercepted.",
                        primaryButtonText = "Upgrade to HTTPS",
                        onPrimaryClick = { onUpgradeHttp(tab.pendingHttpUrl) },
                        secondaryButtonText = "Continue to Insecure Site",
                        onSecondaryClick = { onProceedHttpOnce(tab.pendingHttpUrl) },
                        tertiaryText = "Back to Safety",
                        onTertiaryClick = onCancelUnsafe
                    )
                }

                tab.networkError != null -> {
                    val errText = tab.networkError
                    val isOfflineLike = errText.contains("DISCONNECTED", ignoreCase = true) ||
                        errText.contains("INTERNET", ignoreCase = true) ||
                        errText.contains("offline", ignoreCase = true)
                    val errorTitle = when {
                        errText.contains("WebView", ignoreCase = true) -> "WebView Engine Error"
                        errText.contains("Malformed", ignoreCase = true) || errText.contains("Unsupported", ignoreCase = true) -> "Invalid Web Address"
                        isOfflineLike -> "You appear to be offline"
                        else -> "Page could not be loaded"
                    }
                    val hostHint = BrowserUrlUtils.extractDisplayHost(tab.url)
                    SecurityInterstitialCard(
                        icon = if (isOfflineLike) Icons.Outlined.WifiOff else Icons.Outlined.WarningAmber,
                        accentColor = glass.accent,
                        title = errorTitle,
                        subtitle = buildString {
                            if (hostHint.isNotBlank()) append("Address: $hostHint\n\n")
                            append(errText)
                        },
                        primaryButtonText = "Retry Page",
                        onPrimaryClick = onReloadOrStop,
                        secondaryButtonText = "Go to NOVA Home",
                        onSecondaryClick = onGoHome
                    )
                }

                tab.isSuspended && !tab.isHomePage && tab.url.isNotBlank() -> {
                    val hostHint = BrowserUrlUtils.extractDisplayHost(tab.url)
                    Box(modifier = Modifier.fillMaxSize().testTag("deferred_tab_placeholder")) {
                        SecurityInterstitialCard(
                            icon = Icons.Outlined.Refresh,
                            accentColor = glass.accent,
                            title = tab.title.ifBlank { hostHint.ifBlank { "Saved Tab" } },
                            subtitle = buildString {
                                if (hostHint.isNotBlank()) {
                                    append(hostHint)
                                    append("\n\n")
                                }
                                append("Saved session restored without loading the webpage automatically.")
                            },
                            primaryButtonText = "Load Page",
                            onPrimaryClick = onReloadOrStop,
                            secondaryButtonText = "Go to NOVA Home",
                            onSecondaryClick = onGoHome
                        )
                    }
                }

                else -> {
                    key(tab.id, tab.isIncognito, tab.profileId) {
                        val longPressListener = remember(tab.id, tab.isIncognito) {
                            android.view.View.OnLongClickListener { v ->
                                val wv = v as? WebView ?: return@OnLongClickListener false
                                val result = wv.hitTestResult
                                when (result.type) {
                                    WebView.HitTestResult.SRC_ANCHOR_TYPE -> {
                                        val anchorUrl = result.extra
                                        if (!anchorUrl.isNullOrBlank()) {
                                            currentOnPreviewLink(anchorUrl, null)
                                            true
                                        } else false
                                    }
                                    WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE -> {
                                        val imgExtra = result.extra
                                        val handler = Handler(Looper.getMainLooper()) { msg ->
                                            val href = msg.data?.getString("url").orEmpty()
                                            val src = msg.data?.getString("src").orEmpty().ifBlank { imgExtra.orEmpty() }
                                            if (href.isNotBlank()) {
                                                currentOnPreviewLink(href, src.ifBlank { null })
                                            } else if (src.isNotBlank()) {
                                                longPressedImageUrl = src
                                            }
                                            true
                                        }
                                        wv.requestFocusNodeHref(Message.obtain(handler))
                                        true
                                    }
                                    WebView.HitTestResult.IMAGE_TYPE -> {
                                        val extraUrl = result.extra
                                        if (!extraUrl.isNullOrBlank()) {
                                            longPressedImageUrl = extraUrl
                                            true
                                        } else false
                                    }
                                    else -> false
                                }
                            }
                        }
                        AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { viewCtx ->
                                FrameLayout(viewCtx).apply {
                                    layoutParams = ViewGroup.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT
                                    )
                                    val attached = webViewPool.attachWebViewToContainer(
                                        tabId = tab.id,
                                        isIncognito = tab.isIncognito,
                                        isDesktopMode = tab.isDesktopMode,
                                        container = this,
                                        hostContext = viewCtx,
                                        profileId = tab.profileId
                                    )
                                    if (attached) {
                                        webViewPool.getExistingWebView(tab.id, tab.isIncognito)
                                            ?.setOnLongClickListener(longPressListener)
                                    }
                                }
                            },
                            update = { container ->
                                val existing = webViewPool.getExistingWebView(tab.id, tab.isIncognito)
                                if (existing == null || existing.parent !== container) {
                                    val attached = webViewPool.attachWebViewToContainer(
                                        tabId = tab.id,
                                        isIncognito = tab.isIncognito,
                                        isDesktopMode = tab.isDesktopMode,
                                        container = container,
                                        hostContext = container.context,
                                        profileId = tab.profileId
                                    )
                                    if (attached) {
                                        webViewPool.getExistingWebView(tab.id, tab.isIncognito)
                                            ?.setOnLongClickListener(longPressListener)
                                    }
                                }
                            },
                            onRelease = { container ->
                                webViewPool.getExistingWebView(tab.id, tab.isIncognito)
                                    ?.setOnLongClickListener(null)
                                webViewPool.detachWebViewFromContainer(tab.id, tab.isIncognito, container)
                            }
                        )
                    }

                    // Reader Mode overlay
                    if (tab.isReaderMode) {
                        ReaderModeOverlay(
                            title = tab.readerTitle,
                            content = tab.readerContent,
                            isSpeaking = isTtsSpeaking,
                            pageUrl = tab.url,
                            onReadAloud = onReadAloud,
                            onStopReading = onStopReading,
                            onSaveToNotes = onSaveReaderToNotes,
                            onCopyLink = onRecordCopiedText,
                            onShowToast = onShowToast,
                            onClose = onToggleReaderMode
                        )
                    }

                    // Edge Swipe Navigation Zones (non-intrusive 20dp edges, <= 200dp systemGestureExclusion cap)
                    if (settings.swipeNavigationEnabled && !isInPipMode) {
                        val thresholdPx = with(density) { 64.dp.toPx() }
                        val layoutDirection = LocalLayoutDirection.current
                        // Start the swipe zones inside the OS back-gesture region so they never fight system Back.
                        val gestureLeft = with(density) { WindowInsets.systemGestures.getLeft(density, layoutDirection).toDp() }
                        val gestureRight = with(density) { WindowInsets.systemGestures.getRight(density, layoutDirection).toDp() }
                        var leftDrag by remember { mutableFloatStateOf(0f) }
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(start = gestureLeft)
                                .width(20.dp)
                                .height(180.dp)
                                .pointerInput(tab.id) {
                                    detectHorizontalDragGestures(
                                        onDragStart = { leftDrag = 0f },
                                        onDragEnd = {
                                            if (leftDrag > thresholdPx) onGoBack()
                                            leftDrag = 0f
                                        },
                                        onHorizontalDrag = { _, delta -> leftDrag += delta }
                                    )
                                }
                        )
                        var rightDrag by remember { mutableFloatStateOf(0f) }
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = gestureRight)
                                .width(20.dp)
                                .height(180.dp)
                                .pointerInput(tab.id) {
                                    detectHorizontalDragGestures(
                                        onDragStart = { rightDrag = 0f },
                                        onDragEnd = {
                                            if (rightDrag < -thresholdPx && tab.canGoForward) onGoForward()
                                            rightDrag = 0f
                                        },
                                        onHorizontalDrag = { _, delta -> rightDrag += delta }
                                    )
                                }
                        )
                    }
                }
            }
        }
        }

        // Floating Bottom Chrome Overlay: Find-in-Page Bar + True Floating Glass Omnibox Capsule
        if (!isInPipMode) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .reportBottomChrome()
                    .fillMaxWidth()
                    .background(Color.Transparent)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AnimatedVisibility(
                    visible = isFindInPageVisible,
                    enter = if (animationsEnabled) fadeIn() + expandVertically() else EnterTransition.None,
                    exit = if (animationsEnabled) fadeOut() + shrinkVertically() else ExitTransition.None
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = omniboxSurfaceColor,
                        border = BorderStroke(1.dp, omniboxBorderColor),
                        tonalElevation = 0.dp,
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 640.dp)
                            .padding(bottom = NovaSpacing.xs)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = tab.findQuery,
                                onValueChange = onUpdateFindQuery,
                                placeholder = { Text("Find in page") },
                                singleLine = true,
                                colors = novaOutlinedTextFieldColors(
                                    focusedBorderColor = Color.Transparent,
                                    unfocusedBorderColor = Color.Transparent
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (tab.findTotalMatches > 0) "${tab.findActiveIndex + 1}/${tab.findTotalMatches}" else "0/0",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            IconButton(
                                onClick = { onFindNext(false) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Outlined.KeyboardArrowUp, contentDescription = "Previous match")
                            }
                            IconButton(
                                onClick = { onFindNext(true) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = "Next match")
                            }
                            IconButton(
                                onClick = onCloseFindInPage,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Outlined.Close, contentDescription = "Close find")
                            }
                        }
                    }
                }

                NovaGestureOmnibox(
                    tab = tab,
                    tabCount = tabCount,
                    activeProfile = activeProfile,
                    scheduledRefreshState = scheduledRefreshState,
                    isOmniboxCollapsed = isOmniboxCollapsed,
                    isFindInPageVisible = isFindInPageVisible,
                    isControlCenterVisible = isControlCenterVisible,
                    surfaceColor = omniboxSurfaceColor,
                    contentColor = omniboxContentColor,
                    borderColor = omniboxBorderColor,
                    onFocusAddressBar = onFocusAddressBar,
                    onOpenSecurityInfo = {
                        onRefreshSiteCookieInspection()
                        showSecurityInfoDialog = true
                    },
                    onOpenScheduledRefresh = onOpenScheduledRefresh,
                    onOpenTabOverview = onOpenTabOverview,
                    onOpenControlCenter = onOpenControlCenter,
                    onGetAdjacentTab = onGetAdjacentTab,
                    onSwitchAdjacentTab = onSwitchAdjacentTab,
                    onExpandOmnibox = onExpandOmnibox,
                    showGestureHint = showOmniboxGestureHint,
                    onDismissGestureHint = onDismissOmniboxGestureHint
                )
            }
        }
    }

    // Phase 2 — Bento Control Center ModalBottomSheet
    if (isControlCenterVisible && !isInPipMode) {
        NovaControlCenterSheet(
            tab = tab,
            settings = settings,
            isBookmarked = isBookmarked,
            isSiteAdBlockExcepted = isSiteAdBlockExcepted,
            isTtsSpeaking = isTtsSpeaking,
            siteCookieInspection = siteCookieInspection,
            automationExecutionState = automationExecutionState,
            onDismiss = onDismissControlCenter,
            onGoBack = onGoBack,
            onGoForward = onGoForward,
            onReloadOrStop = onReloadOrStop,
            onGoHome = onGoHome,
            onToggleSiteAdBlockException = onToggleSiteAdBlockException,
            onToggleDesktopMode = onToggleDesktopMode,
            onToggleReaderMode = onToggleReaderMode,
            onOpenTranslate = onOpenTranslate,
            onRestoreUntranslated = onRestoreUntranslated,
            onOpenAutomation = onOpenAutomation,
            onOpenPageIntelligence = onOpenPageIntelligence,
            onOpenNotes = onOpenNotes,
            onOpenFindInPage = onOpenFindInPage,
            onOpenQrShare = onOpenQrShare,
            onOpenDownloads = onOpenDownloads,
            onOpenBookmarks = onOpenBookmarks,
            onOpenHistory = onOpenHistory,
            onCreateNewTab = onCreateNewTab,
            onToggleBookmark = onToggleBookmark,
            onShareCurrentUrl = shareCurrentUrl,
            onRecordCopiedText = onRecordCopiedText,
            onShowToast = onShowToast,
            onReadAloud = onReadAloud,
            onStopReading = onStopReading,
            onSaveToReadingList = onSaveToReadingList,
            onOpenReadingList = onOpenReadingList,
            onOpenTabTimeline = onOpenTabTimeline,
            onCaptureFullScreenshot = onCaptureFullScreenshot,
            onExportPdf = onExportPdf,
            onOpenScheduledRefresh = onOpenScheduledRefresh,
            onOpenPageComparison = onOpenPageComparison,
            onOpenClipboardManager = onOpenClipboardManager,
            onOpenImageSearch = onOpenImageSearch,
            onOpenSiteCompatibility = onOpenSiteCompatibility,
            onOpenSecurityDashboard = onOpenSecurityDashboard,
            onOpenSettings = onOpenSettings,
            onOpenDiagnostics = onOpenDiagnostics,
            onInspectSecurity = {
                onRefreshSiteCookieInspection()
                showSecurityInfoDialog = true
            },
            hasUpdateAvailable = hasUpdateAvailable,
            onOpenUpdateSheet = onOpenUpdateSheet
        )
    }

    // Site Security & TLS Certificate Inspector Sheet
    if (showSecurityInfoDialog) {
        val host = BrowserUrlUtils.extractDisplayHost(tab.url)
        val normalizedDomain = remember(tab.url) { SmartDesktopResolver.normalizeDomain(tab.url) }
        val siteRule = remember(siteDesktopPreferences, normalizedDomain) {
            siteDesktopPreferences.firstOrNull { it.domain == normalizedDomain }
        }
        var selectedInspectorTab by remember(tab.url) { mutableIntStateOf(0) }
        NovaModalBottomSheet(
            onDismissRequest = { showSecurityInfoDialog = false },
            surfaceTransparency = settings.surfaceTransparency
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(bottom = 12.dp)
            ) {
                Icon(
                    imageVector = if (tab.isSecureHttps && tab.sslErrorMessage == null) Icons.Outlined.Lock else Icons.Outlined.WarningAmber,
                    contentDescription = null,
                    tint = if (tab.isSecureHttps) MaterialTheme.colorScheme.primary else glass.warningColor
                )
                Text(
                    text = host.ifBlank { "Site Security" },
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (normalizedDomain.isNotBlank()) {
                NovaSegmentedControl(
                    options = listOf(0, 1),
                    selectedOption = selectedInspectorTab,
                    onOptionSelected = { selectedInspectorTab = it },
                    labelProvider = { if (it == 0) "Security" else "Site Settings" },
                    modifier = Modifier
                        .padding(bottom = 12.dp)
                        .testTag("site_inspector_tabs")
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (selectedInspectorTab == 0 || normalizedDomain.isBlank()) {
                    Text(
                        text = if (tab.isSecureHttps) "Connection is encrypted (HTTPS)" else "Connection is NOT encrypted (HTTP)",
                        color = if (tab.isSecureHttps) glass.successColor else glass.warningColor,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text("Safety Check: ${tab.securityCheckStatus.label}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text("Source: ${tab.detectionSource.label}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    tab.securityReason?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (tab.isIdn && !tab.decodedUnicodeHost.isNullOrBlank()) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("Internationalized Domain (IDN)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                Text("Decoded: ${tab.decodedUnicodeHost}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                                Text("Punycode: $host", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    if (tab.tlsIssuedTo != null || tab.tlsIssuedBy != null || tab.tlsValidUntil != null) {
                        HorizontalDivider()
                        Text("TLS Certificate", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        tab.tlsIssuedTo?.let { Text("Issued To: $it", style = MaterialTheme.typography.bodySmall) }
                        tab.tlsIssuedBy?.let { Text("Issued By: $it", style = MaterialTheme.typography.bodySmall) }
                        tab.tlsValidUntil?.let { Text("Expires: $it", style = MaterialTheme.typography.bodySmall) }
                    } else if (tab.isSecureHttps) {
                        HorizontalDivider()
                        Text("TLS Certificate", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = "Certificate metadata becomes available once the HTTPS handshake completes.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    HorizontalDivider()
                    Text(
                        text = "This tab: ${tab.adsBlocked} ads • ${tab.trackersBlocked} trackers blocked",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (tab.estimatedDomNodes > 0) {
                        Text(
                            text = "Tab footprint: ${tab.estimatedDomNodes} DOM nodes • ~${tab.estimatedHeapMb} MB JS heap",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (normalizedDomain.isNotBlank() && siteCookieInspection != null && siteCookieInspection.isSupportedSiteUrl) {
                        HorizontalDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Site Cookies (${siteCookieInspection.cookieCount} visible)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "${siteCookieInspection.profileLabel} • Non-HttpOnly cookies",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(
                                onClick = onClearSiteCookies,
                                enabled = siteCookieInspection.cookieCount > 0,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text("Clear")
                            }
                        }
                    }
                    if (tab.url.isNotBlank()) {
                        HorizontalDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            TextButton(
                                onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("URL", tab.url))
                                    onRecordCopiedText(tab.url)
                                    onShowToast("URL copied")
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                            ) { Text("Copy URL") }
                            TextButton(
                                onClick = {
                                    val send = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, tab.title)
                                        putExtra(Intent.EXTRA_TEXT, tab.url)
                                    }
                                    context.startActivity(Intent.createChooser(send, "Share link"))
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                            ) { Text("Share") }
                            if (BrowserUrlUtils.isAllowedWebUrl(tab.url)) {
                                TextButton(
                                    onClick = {
                                        showSecurityInfoDialog = false
                                        onOpenQrShare()
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                ) { Text("QR Code") }
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Ad & Tracker Blocker")
                        NovaSwitch(checked = !isSiteAdBlockExcepted, onCheckedChange = { onToggleSiteAdBlockException(tab.url) })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text("Anti-Fingerprinting")
                            Text(
                                text = when {
                                    !settings.antiFingerprintingEnabled -> "Disabled globally in Settings"
                                    siteRule?.antiFingerprintException == true -> "Site exception active"
                                    else -> "Reduced WebView User-Agent active"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        NovaSwitch(
                            checked = settings.antiFingerprintingEnabled && !(siteRule?.antiFingerprintException ?: false),
                            enabled = settings.antiFingerprintingEnabled,
                            onCheckedChange = { onToggleSiteAntiFingerprintException(normalizedDomain) }
                        )
                    }
                    HorizontalDivider()
                    val defaultDesktop = activeProfile?.desktopModeDefault ?: settings.desktopModeDefault
                    val resolvedCompat = remember(tab.url, tab.desktopOverride, siteRule, defaultDesktop) {
                        WebCompatibilityResolver.resolveForUrl(
                            url = tab.url,
                            tabDesktopOverride = tab.desktopOverride,
                            sitePrefsByDomain = siteRule?.let { mapOf(normalizedDomain to it) } ?: emptyMap(),
                            defaultDesktopMode = defaultDesktop
                        )
                    }
                    val activeProfileMode = siteRule?.let {
                        WebCompatibilityProfile.fromStored(it.compatProfile, it.desktopEnabled)
                    }
                    Text(
                        text = "Website Compatibility: ${resolvedCompat.profile.label}" +
                            if (resolvedCompat.isTabOverrideActive) " (Tab override)" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(
                            WebCompatibilityProfile.MOBILE,
                            WebCompatibilityProfile.DESKTOP,
                            WebCompatibilityProfile.ANDROID_LEGACY_COMPAT,
                            WebCompatibilityProfile.MOBILE_WIDE_VIEWPORT
                        ).forEach { profileOption ->
                            val selected = activeProfileMode == profileOption ||
                                (activeProfileMode == null && resolvedCompat.profile == profileOption && siteRule != null)
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    onSaveSiteCompatibility(
                                        normalizedDomain,
                                        profileOption,
                                        siteRule?.forceZoom ?: false,
                                        siteRule?.applyViewportShim ?: false
                                    )
                                },
                                label = { Text(profileOption.shortLabel) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Force Pinch-Zoom", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        NovaSwitch(
                            checked = siteRule?.forceZoom ?: false,
                            onCheckedChange = { enabled ->
                                val baseProfile = activeProfileMode ?: resolvedCompat.profile
                                onSaveSiteCompatibility(
                                    normalizedDomain,
                                    baseProfile,
                                    enabled,
                                    siteRule?.applyViewportShim ?: false
                                )
                            }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Viewport Reflow Fix", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        NovaSwitch(
                            checked = siteRule?.applyViewportShim ?: false,
                            onCheckedChange = { enabled ->
                                val baseProfile = activeProfileMode ?: resolvedCompat.profile
                                onSaveSiteCompatibility(
                                    normalizedDomain,
                                    baseProfile,
                                    siteRule?.forceZoom ?: false,
                                    enabled
                                )
                            }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (siteRule != null) {
                            TextButton(
                                onClick = { onResetSiteCompatibility(normalizedDomain) },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Outlined.RestartAlt, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Reset Site")
                            }
                        }
                        TextButton(
                            onClick = {
                                showSecurityInfoDialog = false
                                onOpenSiteCompatibility()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Outlined.Tune, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("All Rules")
                        }
                    }
                    if (tab.desktopOverride != null) {
                        TextButton(
                            onClick = onClearTabDesktopOverride,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                        ) {
                            Text("Reset Tab Override to Site/Profile Rule")
                        }
                    }
                }
            }
            TextButton(
                onClick = { showSecurityInfoDialog = false },
                modifier = Modifier
                    .align(Alignment.End)
                    .minimumInteractiveComponentSize()
            ) { Text("Close") }
        }
    }

    longPressedImageUrl?.let { imageUrl ->
        AlertDialog(
            onDismissRequest = { longPressedImageUrl = null },
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            icon = {
                Icon(
                    imageVector = Icons.Outlined.Image,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text(
                    text = BrowserUrlUtils.extractDisplayHost(imageUrl).ifBlank { "Image Options" },
                    style = MaterialTheme.typography.headlineSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    TextButton(
                        onClick = {
                            longPressedImageUrl = null
                            onOpenImageSearch(imageUrl)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                    ) { Text("Reverse Image Search") }
                    TextButton(
                        onClick = {
                            longPressedImageUrl = null
                            onOpenLinkInNewTab(imageUrl, tab.isIncognito)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                    ) { Text("Open image in new tab") }
                    TextButton(
                        onClick = {
                            longPressedImageUrl = null
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("Image URL", imageUrl))
                            onRecordCopiedText(imageUrl)
                            onShowToast("Image URL copied")
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                    ) { Text("Copy image address") }
                    TextButton(
                        onClick = {
                            longPressedImageUrl = null
                            val send = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, imageUrl)
                            }
                            context.startActivity(Intent.createChooser(send, "Share image link"))
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                    ) { Text("Share image link") }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { longPressedImageUrl = null },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun NovaGestureOmnibox(
    tab: TabSession,
    tabCount: Int,
    activeProfile: BrowserProfileEntity? = null,
    scheduledRefreshState: ScheduledRefreshTabState? = null,
    isOmniboxCollapsed: Boolean = false,
    isFindInPageVisible: Boolean = false,
    isControlCenterVisible: Boolean = false,
    surfaceColor: Color = (if (tab.isIncognito) {
        PrivateOledSurfaceHigh
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }).copy(alpha = LocalNovaGlass.current.uiOpacity.coerceIn(0.35f, 1.00f)),
    contentColor: Color = (if (tab.isIncognito) AmoledOnSurface else MaterialTheme.colorScheme.onSurface).copy(alpha = 1f),
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant.copy(
        alpha = if (LocalNovaGlass.current.isDark || tab.isIncognito) 0.72f else 0.65f
    ),
    onFocusAddressBar: () -> Unit,
    onOpenSecurityInfo: () -> Unit,
    onOpenScheduledRefresh: () -> Unit = {},
    onOpenTabOverview: () -> Unit,
    onOpenControlCenter: () -> Unit,
    onGetAdjacentTab: (Int) -> TabSession? = { null },
    onSwitchAdjacentTab: (Int) -> Boolean = { false },
    onExpandOmnibox: () -> Unit = {},
    showGestureHint: Boolean = false,
    onDismissGestureHint: () -> Unit = {}
) {
    val glass = LocalNovaGlass.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val animationsEnabled = NovaMotion.rememberAnimationsEnabled()

    var manualExpandOverride by remember(tab.id) { mutableStateOf(false) }
    var hintDismissedLocally by remember { mutableStateOf(false) }
    LaunchedEffect(isOmniboxCollapsed) {
        if (!isOmniboxCollapsed) {
            manualExpandOverride = false
        }
    }
    LaunchedEffect(isFindInPageVisible) {
        if (isFindInPageVisible) {
            manualExpandOverride = false
        }
    }

    val effectiveCollapsed = isOmniboxCollapsed &&
        !manualExpandOverride &&
        !isFindInPageVisible &&
        !isControlCenterVisible

    val targetHeight = if (effectiveCollapsed) {
        NovaDimensions.OmniboxCollapsedHeight
    } else {
        NovaDimensions.OmniboxExpandedHeight
    }
    val animatedHeight by animateDpAsState(
        targetValue = targetHeight,
        animationSpec = if (animationsEnabled) {
            spring(dampingRatio = 0.85f, stiffness = 400f)
        } else {
            snap()
        },
        label = "omnibox_height"
    )

    val deliberateHorizontalThresholdPx = with(density) { 18.dp.toPx() }
    val previewThresholdPx = with(density) { 24.dp.toPx() }
    val switchThresholdPx = with(density) { 56.dp.toPx() }
    val verticalOpenThresholdPx = with(density) { 36.dp.toPx() }
    val maxVisualShiftPx = with(density) { 44.dp.toPx() }

    val currentOnGetAdjacentTab by rememberUpdatedState(onGetAdjacentTab)
    val currentOnSwitchAdjacentTab by rememberUpdatedState(onSwitchAdjacentTab)
    val currentOnOpenTabOverview by rememberUpdatedState(onOpenTabOverview)
    val currentOnDismissGestureHint by rememberUpdatedState(onDismissGestureHint)

    var dragOffsetX by remember(tab.id) { mutableFloatStateOf(0f) }
    var isDraggingHorizontal by remember(tab.id) { mutableStateOf(false) }
    var previewAdjacentTab by remember(tab.id) { mutableStateOf<TabSession?>(null) }
    var previewDelta by remember(tab.id) { mutableIntStateOf(0) }

    val animatedDragOffset by animateFloatAsState(
        targetValue = if (isDraggingHorizontal) (dragOffsetX * 0.35f).coerceIn(-maxVisualShiftPx, maxVisualShiftPx) else 0f,
        animationSpec = if (isDraggingHorizontal) snap() else NovaMotion.gentleSpring(animationsEnabled),
        label = "omnibox_drag_offset"
    )

    val displayHost = remember(tab.url) {
        BrowserUrlUtils.extractDisplayHost(tab.url).ifBlank { tab.url }
    }
    val securityIconTint = when {
        tab.sslErrorMessage != null || tab.pendingSafeBrowsingUrl != null -> glass.errorColor
        tab.isSecureHttps && tab.securityCheckStatus == SecurityCheckStatus.VERIFIED_SAFE -> glass.successColor
        !tab.isSecureHttps -> glass.warningColor
        else -> MaterialTheme.colorScheme.primary
    }
    val securityIcon = if (tab.isSecureHttps && tab.sslErrorMessage == null) {
        Icons.Outlined.Lock
    } else {
        Icons.Outlined.WarningAmber
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 640.dp)
            .background(Color.Transparent),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val adjacentPreview = previewAdjacentTab

        // One-time subtle dismissible gesture micro-hint pill
        AnimatedVisibility(
            visible = showGestureHint && !hintDismissedLocally && !effectiveCollapsed && adjacentPreview == null,
            enter = if (animationsEnabled) NovaMotion.overlayFadeEnter(true) else EnterTransition.None,
            exit = if (animationsEnabled) NovaMotion.overlayFadeExit(true) else ExitTransition.None
        ) {
            Surface(
                shape = CircleShape,
                color = if (tab.isIncognito) {
                    PrivateOledSurfaceHigh.copy(alpha = 0.94f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f)
                },
                contentColor = if (tab.isIncognito) AmoledOnSurface else MaterialTheme.colorScheme.onSurface,
                border = BorderStroke(
                    1.dp,
                    if (tab.isIncognito) {
                        PrivateSecurityAccent.copy(alpha = 0.4f)
                    } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                    }
                ),
                tonalElevation = NovaElevation.level2,
                onClick = {
                    hintDismissedLocally = true
                    onDismissGestureHint()
                },
                modifier = Modifier
                    .padding(bottom = 6.dp)
                    .defaultMinSize(minHeight = 32.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("omnibox_gesture_hint")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = NovaSpacing.md, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(NovaSpacing.xs)
                ) {
                    Text(
                        text = "Swipe ↔ switch tabs • Swipe ↑ all tabs",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (tab.isIncognito) AmoledOnSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Dismiss gesture hint",
                        tint = if (tab.isIncognito) PrivateSecurityAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        // Floating glassmorphic/tonal adjacent-tab preview badge shown past 24.dp horizontal drag
        if (adjacentPreview != null) {
            val readyToSwitch = abs(dragOffsetX) >= switchThresholdPx
            Surface(
                shape = CircleShape,
                color = if (readyToSwitch) {
                    if (tab.isIncognito) PrivateOledSurfaceHigh.copy(alpha = 0.96f) else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.96f)
                } else {
                    surfaceColor.copy(alpha = 0.92f)
                },
                contentColor = if (readyToSwitch) {
                    if (tab.isIncognito) PrivateSecurityAccent else MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    contentColor
                },
                border = if (readyToSwitch) {
                    BorderStroke(1.5.dp, if (tab.isIncognito) PrivateSecurityAccent else MaterialTheme.colorScheme.primary)
                } else null,
                tonalElevation = NovaElevation.level3,
                modifier = Modifier
                    .padding(bottom = 6.dp)
                    .widthIn(max = 280.dp)
                    .testTag("omnibox_adjacent_tab_preview")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = NovaSpacing.md, vertical = NovaSpacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(NovaSpacing.xs)
                ) {
                    if (previewDelta < 0) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    when {
                        adjacentPreview.isIncognito -> {
                            Icon(
                                imageVector = Icons.Outlined.VisibilityOff,
                                contentDescription = null,
                                tint = PrivateSecurityAccent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        adjacentPreview.favicon != null -> {
                            Image(
                                bitmap = adjacentPreview.favicon.asImageBitmap(),
                                contentDescription = null,
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                            )
                        }
                        else -> {
                            Icon(
                                imageVector = Icons.Outlined.Public,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    val adjLabel = adjacentPreview.title.ifBlank {
                        BrowserUrlUtils.extractDisplayHost(adjacentPreview.url).ifBlank {
                            if (adjacentPreview.isIncognito) "Private Tab" else "New Tab"
                        }
                    }
                    Text(
                        text = adjLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (previewDelta > 0) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }

        // Single touch-slop-locked gesture container + 48.dp hit-target wrapper when collapsed
        Box(
            modifier = Modifier
                .then(if (effectiveCollapsed) Modifier else Modifier.fillMaxWidth())
                .defaultMinSize(minHeight = NovaDimensions.MinTouchTarget)
                .background(Color.Transparent)
                .offset { IntOffset(animatedDragOffset.roundToInt(), 0) }
                .pointerInput(tab.id) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        var lockedAxis = OmniboxGestureAxis.NONE
                        var hasFiredHorizontalHaptic = false
                        var hasFiredVerticalTrigger = false

                        val slopChange = awaitTouchSlopOrCancellation(down.id) { change, over ->
                            val absX = abs(over.x)
                            val absY = abs(over.y)
                            if (absX > absY * 1.35f) {
                                lockedAxis = OmniboxGestureAxis.HORIZONTAL
                                change.consume()
                            } else if (over.y < 0f && absY > absX) {
                                lockedAxis = OmniboxGestureAxis.VERTICAL_UP
                                change.consume()
                            }
                        }

                        if (slopChange != null && lockedAxis != OmniboxGestureAxis.NONE) {
                            when (lockedAxis) {
                                OmniboxGestureAxis.HORIZONTAL -> {
                                    var engagedHorizontal = false
                                    val initialDx = slopChange.position.x - down.position.x
                                    if (abs(initialDx) >= deliberateHorizontalThresholdPx) {
                                        engagedHorizontal = true
                                        isDraggingHorizontal = true
                                        dragOffsetX = initialDx
                                        val initialDelta = if (initialDx < 0f) 1 else -1
                                        previewDelta = initialDelta
                                        val initialAdj = currentOnGetAdjacentTab(initialDelta)
                                        previewAdjacentTab = if (abs(initialDx) >= previewThresholdPx) initialAdj else null
                                        if (initialAdj != null && abs(initialDx) >= switchThresholdPx) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            hasFiredHorizontalHaptic = true
                                        }
                                    }

                                    val completed = drag(slopChange.id) { change ->
                                        change.consume()
                                        val netDx = change.position.x - down.position.x
                                        if (!engagedHorizontal && abs(netDx) >= deliberateHorizontalThresholdPx) {
                                            engagedHorizontal = true
                                            isDraggingHorizontal = true
                                        }
                                        if (engagedHorizontal) {
                                            dragOffsetX = netDx
                                            val delta = if (netDx < 0f) 1 else -1
                                            previewDelta = delta
                                            val adj = currentOnGetAdjacentTab(delta)
                                            previewAdjacentTab = if (abs(netDx) >= previewThresholdPx) adj else null
                                            if (adj != null && abs(netDx) >= switchThresholdPx) {
                                                if (!hasFiredHorizontalHaptic) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    hasFiredHorizontalHaptic = true
                                                }
                                            } else if (abs(netDx) < switchThresholdPx * 0.85f) {
                                                hasFiredHorizontalHaptic = false
                                            }
                                        }
                                    }

                                    val finalDx = dragOffsetX
                                    val finalDelta = if (finalDx < 0f) 1 else -1
                                    if (engagedHorizontal &&
                                        completed &&
                                        abs(finalDx) >= switchThresholdPx &&
                                        currentOnGetAdjacentTab(finalDelta) != null
                                    ) {
                                        if (currentOnSwitchAdjacentTab(finalDelta)) {
                                            hintDismissedLocally = true
                                            currentOnDismissGestureHint()
                                        }
                                    }
                                    isDraggingHorizontal = false
                                    dragOffsetX = 0f
                                    previewAdjacentTab = null
                                    previewDelta = 0
                                }

                                OmniboxGestureAxis.VERTICAL_UP -> {
                                    val initialUp = -(slopChange.position.y - down.position.y)
                                    if (initialUp >= verticalOpenThresholdPx) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        hasFiredVerticalTrigger = true
                                        hintDismissedLocally = true
                                        currentOnDismissGestureHint()
                                        currentOnOpenTabOverview()
                                    }
                                    drag(slopChange.id) { change ->
                                        change.consume()
                                        val upDistance = -(change.position.y - down.position.y)
                                        if (!hasFiredVerticalTrigger && upDistance >= verticalOpenThresholdPx) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            hasFiredVerticalTrigger = true
                                            hintDismissedLocally = true
                                            currentOnDismissGestureHint()
                                            currentOnOpenTabOverview()
                                        }
                                    }
                                }

                                OmniboxGestureAxis.NONE -> Unit
                            }
                        }
                    }
                }
                .then(
                    if (effectiveCollapsed) {
                        Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                manualExpandOverride = true
                                onExpandOmnibox()
                            }
                        )
                    } else {
                        Modifier
                    }
                )
                .testTag("nova_gesture_omnibox"),
            contentAlignment = Alignment.BottomCenter
        ) {
            if (effectiveCollapsed) {
                Surface(
                    shape = CircleShape,
                    color = surfaceColor,
                    contentColor = contentColor,
                    border = if (tab.isIncognito) BorderStroke(1.dp, PrivateSecurityAccent.copy(alpha = 0.45f)) else null,
                    tonalElevation = NovaElevation.level2,
                    shadowElevation = 3.dp,
                    modifier = Modifier
                        .widthIn(min = 164.dp, max = 300.dp)
                        .height(animatedHeight)
                        .testTag("nova_gesture_omnibox_pill")
                ) {
                    // Collapsed 28.dp slim status pill (inside >= 48.dp outer clickable Box)
                    Box(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = NovaSpacing.md),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = securityIcon,
                                contentDescription = "Site security status",
                                tint = securityIconTint,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = displayHost.ifBlank { if (tab.isIncognito) "Private" else "NOVA" },
                                style = OmniboxCollapsedDomainStyle,
                                color = contentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (tab.isLoading) {
                            LinearProgressIndicator(
                                progress = { (tab.progress / 100f).coerceIn(0.05f, 1f) },
                                color = if (tab.isIncognito) PrivateSecurityAccent else MaterialTheme.colorScheme.primary,
                                trackColor = Color.Transparent,
                                strokeCap = StrokeCap.Round,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .height(2.dp)
                            )
                        }
                    }
                }
            } else {
                // Arc Search / Spatial M3 Detached Split Floating Dock (56.dp tall)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = surfaceColor,
                        contentColor = contentColor,
                        border = if (tab.isIncognito) BorderStroke(1.dp, PrivateSecurityAccent.copy(alpha = 0.45f)) else null,
                        tonalElevation = NovaElevation.level2,
                        shadowElevation = 3.dp,
                        modifier = Modifier
                            .weight(1f)
                            .height(animatedHeight)
                            .testTag("nova_gesture_omnibox_pill")
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = onOpenSecurityInfo,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("address_security_button")
                                ) {
                                    Icon(
                                        imageVector = securityIcon,
                                        contentDescription = "Site security status",
                                        tint = securityIconTint,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .widthIn(min = 48.dp)
                                        .defaultMinSize(minHeight = NovaDimensions.MinTouchTarget)
                                        .minimumInteractiveComponentSize()
                                        .clip(MaterialTheme.shapes.medium)
                                        .clickable(onClick = onFocusAddressBar)
                                        .padding(horizontal = 4.dp, vertical = 4.dp)
                                        .testTag("address_bar_pill"),
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = displayHost,
                                        style = OmniboxDomainStyle,
                                        color = contentColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (tab.isIncognito || tab.isDesktopMode || tab.isReaderMode || (activeProfile != null && !activeProfile.isDefault)) {
                                        Text(
                                            text = buildList {
                                                if (tab.isIncognito) add("Private")
                                                else if (activeProfile != null && !activeProfile.isDefault) add(activeProfile.name)
                                                if (tab.isDesktopMode) add("Desktop")
                                                if (tab.isReaderMode) add("Reader")
                                            }.joinToString(" • "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (tab.isIncognito) PrivateSecurityAccent else MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                if (scheduledRefreshState?.enabled == true) {
                                    val badgeLabel = if (scheduledRefreshState.pauseReason == ScheduledRefreshPauseReason.NONE) {
                                        "${scheduledRefreshState.remainingSeconds}s"
                                    } else {
                                        "Paused"
                                    }
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(CircleShape)
                                            .clickable(onClick = onOpenScheduledRefresh)
                                            .testTag("browser_scheduled_refresh_badge"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Surface(
                                            shape = MaterialTheme.shapes.small,
                                            color = MaterialTheme.colorScheme.primaryContainer
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Timer,
                                                    contentDescription = "Scheduled refresh status",
                                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = badgeLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (tab.isLoading) {
                                LinearProgressIndicator(
                                    progress = { (tab.progress / 100f).coerceIn(0.05f, 1f) },
                                    color = if (tab.isIncognito) PrivateSecurityAccent else MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.secondaryContainer,
                                    strokeCap = StrokeCap.Round,
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .height(3.dp)
                                )
                            }
                        }
                    }

                    // Detached Circular Tab Counter Button
                    Surface(
                        shape = CircleShape,
                        color = if (tab.isIncognito) {
                            PrivateOledSurfaceHigh
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        },
                        contentColor = if (tab.isIncognito) PrivateSecurityAccent else MaterialTheme.colorScheme.onPrimaryContainer,
                        tonalElevation = NovaElevation.level2,
                        shadowElevation = 3.dp,
                        onClick = onOpenTabOverview,
                        modifier = Modifier
                            .size(animatedHeight)
                            .minimumInteractiveComponentSize()
                            .semantics { contentDescription = "Tabs, $tabCount open" }
                            .testTag("browser_tabs_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = if (tabCount > 99) "99+" else tabCount.toString(),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Detached Circular Coral/Primary Control Center Hub
                    Surface(
                        shape = CircleShape,
                        color = if (tab.isIncognito) {
                            PrivateOledSurfaceHigh
                        } else {
                            MaterialTheme.colorScheme.tertiaryContainer
                        },
                        contentColor = if (tab.isIncognito) AmoledOnSurface else MaterialTheme.colorScheme.onTertiaryContainer,
                        tonalElevation = NovaElevation.level2,
                        shadowElevation = 3.dp,
                        onClick = onOpenControlCenter,
                        modifier = Modifier
                            .size(animatedHeight)
                            .minimumInteractiveComponentSize()
                            .testTag("browser_more_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.MoreVert,
                                contentDescription = "Open Control Center",
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SecurityInterstitialCard(
    icon: ImageVector,
    accentColor: Color,
    title: String,
    subtitle: String,
    primaryButtonText: String,
    onPrimaryClick: () -> Unit,
    secondaryButtonText: String?,
    onSecondaryClick: (() -> Unit)?,
    tertiaryText: String? = null,
    onTertiaryClick: (() -> Unit)? = null
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(NovaSpacing.xxl),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            tonalElevation = NovaElevation.level1,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
        ) {
            Column(modifier = Modifier.padding(NovaSpacing.xxl), horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(shape = CircleShape, color = accentColor.copy(alpha = 0.14f), modifier = Modifier.size(64.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(imageVector = icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(32.dp))
                    }
                }
                Spacer(modifier = Modifier.height(NovaSpacing.lg))
                Text(text = title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(10.dp))
                Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(NovaSpacing.xxl))
                Button(
                    onClick = onPrimaryClick,
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor,
                        contentColor = contrastOn(accentColor)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                ) {
                    Text(primaryButtonText)
                }
                if (secondaryButtonText != null && onSecondaryClick != null) {
                    Spacer(modifier = Modifier.height(NovaSpacing.sm))
                    OutlinedButton(
                        onClick = onSecondaryClick,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                    ) { Text(secondaryButtonText) }
                }
                if (tertiaryText != null && onTertiaryClick != null) {
                    Spacer(modifier = Modifier.height(NovaSpacing.xs))
                    TextButton(
                        onClick = onTertiaryClick,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) { Text(tertiaryText) }
                }
            }
        }
    }
}

@Composable
fun OmniboxOverlay(
    query: String,
    suggestions: List<OmniboxSuggestion>,
    searchShortcuts: List<SearchShortcut> = SearchShortcutRegistry.DEFAULT_SHORTCUTS,
    onQueryChange: (String) -> Unit,
    onSubmitQuery: (String) -> Unit,
    onOpenQrScanner: () -> Unit,
    onDismiss: () -> Unit
) {
    val focusRequester = remember { FocusRequester() }
    val enabledShortcuts = remember(searchShortcuts) { searchShortcuts.filter { it.isEnabled } }
    val detectedPrefix = remember(query, enabledShortcuts) {
        BrowserUrlUtils.detectShortcutPrefix(query, enabledShortcuts)
    }

    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = NovaSpacing.lg, vertical = NovaSpacing.md)
                .widthIn(max = 640.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                tonalElevation = NovaElevation.level2,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = NovaSpacing.sm, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Close search")
                    }
                    OutlinedTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        placeholder = { Text("Search, URL, or shortcut (yt: ...)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                        keyboardActions = KeyboardActions(onGo = { onSubmitQuery(query) }),
                        colors = novaOutlinedTextFieldColors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(focusRequester)
                            .testTag("omnibox_text_field")
                    )
                    if (query.isNotEmpty()) {
                        IconButton(
                            onClick = { onQueryChange("") },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Outlined.Close, contentDescription = "Clear text")
                        }
                    } else {
                        IconButton(
                            onClick = onOpenQrScanner,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Outlined.QrCodeScanner, contentDescription = "Scan QR")
                        }
                    }
                }
            }

            if (enabledShortcuts.isNotEmpty()) {
                Spacer(modifier = Modifier.height(NovaSpacing.sm))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(NovaSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    enabledShortcuts.forEach { shortcut ->
                        val isActiveShortcut = detectedPrefix?.first?.id == shortcut.id
                        FilterChip(
                            selected = isActiveShortcut,
                            onClick = {
                                val rest = detectedPrefix?.second ?: query.trim()
                                onQueryChange("${shortcut.keyword}: $rest")
                            },
                            label = {
                                Text(
                                    text = "${shortcut.keyword}: ${shortcut.label}",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            modifier = Modifier.testTag("omnibox_shortcut_${shortcut.keyword}")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(NovaSpacing.md))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(NovaSpacing.sm),
                modifier = Modifier.fillMaxSize()
            ) {
                if (detectedPrefix != null) {
                    val (shortcut, shortcutQuery) = detectedPrefix
                    item {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                            onClick = { if (shortcutQuery.isNotBlank()) onSubmitQuery(query) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = MaterialTheme.shapes.extraSmall,
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = "${shortcut.keyword}:",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = if (shortcutQuery.isNotBlank()) {
                                        "Search ${shortcut.label} for \"$shortcutQuery\""
                                    } else {
                                        "Type query after ${shortcut.keyword}: to search ${shortcut.label}"
                                    },
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                } else if (query.isNotBlank()) {
                    item {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            onClick = { onSubmitQuery(query) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Outlined.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(NovaSpacing.md))
                                Text(
                                    text = "Go to \"$query\"",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                items(suggestions) { item ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                        onClick = { onSubmitQuery(item.url ?: item.text) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (item.isHistoryOrBookmark) Icons.Outlined.History else Icons.Outlined.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(NovaSpacing.md))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.text,
                                    style = MaterialTheme.typography.bodyLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!item.url.isNullOrBlank()) {
                                    Text(
                                        text = item.url,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
