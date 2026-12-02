package com.example.ui.screens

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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FindInPage
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.theme.NovaElevation
import com.example.ui.theme.NovaSpacing
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.outlined.AutoAwesomeMotion
import androidx.compose.material.icons.outlined.Compare
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material.icons.outlined.Timer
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
import com.example.data.settings.AddressBarPosition
import com.example.data.settings.BrowserSettings
import com.example.data.settings.SearchShortcut
import com.example.data.settings.SearchShortcutRegistry
import com.example.data.settings.ToolbarAction
import com.example.data.settings.ToolbarLayoutStyle
import com.example.security.SecurityCheckStatus
import com.example.security.SecurityRiskLevel
import com.example.ui.theme.GlassCard
import com.example.ui.theme.LocalNovaGlass
import com.example.ui.theme.contrastOn
import com.example.ui.theme.novaOutlinedTextFieldColors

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
    onDismissAutomationStatus: () -> Unit = {}
) {
    val context = LocalContext.current
    val glass = LocalNovaGlass.current
    val density = LocalDensity.current
    val compactHeight = LocalConfiguration.current.screenHeightDp < 480
    var showOverflowMenu by remember { mutableStateOf(false) }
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

    val addressBarContent: @Composable () -> Unit = {
        Column(modifier = Modifier.fillMaxWidth()) {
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
                        TextButton(onClick = onRestoreUntranslated) { Text("Show Original") }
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
                        TextButton(onClick = onReloadOrStop) { Text("Reload") }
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

            AnimatedVisibility(visible = isFindInPageVisible) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    tonalElevation = NovaElevation.level2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = NovaSpacing.md, vertical = NovaSpacing.xs)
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
                        IconButton(onClick = { onFindNext(false) }) {
                            Icon(Icons.Outlined.KeyboardArrowUp, contentDescription = "Previous match")
                        }
                        IconButton(onClick = { onFindNext(true) }) {
                            Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = "Next match")
                        }
                        IconButton(onClick = onCloseFindInPage) {
                            Icon(Icons.Outlined.Close, contentDescription = "Close find")
                        }
                    }
                }
            }

            val orderedEnabledActions = remember(settings.toolbarActionOrder, settings.toolbarActions) {
                settings.toolbarActionOrder.filter { it in settings.toolbarActions }
            }
            val isSplitBar = settings.toolbarLayoutStyle == ToolbarLayoutStyle.SPLIT_BAR && !compactHeight
            val splitBarActions = remember(orderedEnabledActions, isSplitBar) {
                if (isSplitBar) orderedEnabledActions.take(settings.toolbarLayoutStyle.maxQuickActions) else emptyList()
            }

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f)),
                tonalElevation = NovaElevation.level2,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = NovaSpacing.md, vertical = 6.dp)
            ) {
                Column {
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val showInlineBack = !isSplitBar && maxWidth >= 340.dp
                        val maxQuickActions = when {
                            isSplitBar -> 0
                            compactHeight || maxWidth < 360.dp -> minOf(1, settings.toolbarLayoutStyle.maxQuickActions)
                            else -> settings.toolbarLayoutStyle.maxQuickActions
                        }
                        val inlineActions = orderedEnabledActions.take(maxQuickActions)
                        val visibleActions = if (isSplitBar) splitBarActions else inlineActions

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = NovaSpacing.xs, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (showInlineBack) {
                                IconButton(
                                    onClick = onGoBack,
                                    enabled = tab.canGoBack,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("browser_back_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                        contentDescription = "Back",
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            IconButton(
                                onClick = {
                                    onRefreshSiteCookieInspection()
                                    showSecurityInfoDialog = true
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("address_security_button")
                            ) {
                                val iconTint = when {
                                    tab.sslErrorMessage != null || tab.pendingSafeBrowsingUrl != null -> glass.errorColor
                                    tab.isSecureHttps && tab.securityCheckStatus == SecurityCheckStatus.VERIFIED_SAFE -> glass.successColor
                                    !tab.isSecureHttps -> glass.warningColor
                                    else -> MaterialTheme.colorScheme.primary
                                }
                                Icon(
                                    imageVector = if (tab.isSecureHttps && tab.sslErrorMessage == null) Icons.Outlined.Lock else Icons.Outlined.WarningAmber,
                                    contentDescription = "Site security status",
                                    tint = iconTint,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .widthIn(min = 96.dp)
                                    .clip(MaterialTheme.shapes.medium)
                                    .clickable(onClick = onFocusAddressBar)
                                    .padding(horizontal = 6.dp, vertical = 6.dp)
                                    .testTag("address_bar_pill")
                            ) {
                                Text(
                                    text = BrowserUrlUtils.extractDisplayHost(tab.url).ifBlank { tab.url },
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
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
                                        color = MaterialTheme.colorScheme.primary,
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
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier
                                        .clip(MaterialTheme.shapes.small)
                                        .clickable(onClick = onOpenScheduledRefresh)
                                        .padding(horizontal = 2.dp)
                                        .testTag("browser_scheduled_refresh_badge")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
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

                            inlineActions.forEach { action ->
                                ToolbarQuickActionButton(
                                    action = action,
                                    tab = tab,
                                    isBookmarked = isBookmarked,
                                    accentColor = MaterialTheme.colorScheme.primary,
                                    onReloadOrStop = onReloadOrStop,
                                    onToggleReaderMode = onToggleReaderMode,
                                    onVoiceControl = onVoiceControl,
                                    onToggleBookmark = onToggleBookmark,
                                    onShare = shareCurrentUrl,
                                    onOpenTabTimeline = onOpenTabTimeline,
                                    onToggleDesktopMode = onToggleDesktopMode,
                                    onOpenFindInPage = onOpenFindInPage,
                                    onOpenTranslate = onOpenTranslate,
                                    onNewTab = { onCreateNewTab(tab.isIncognito) },
                                    onOpenDownloads = onOpenDownloads
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable(onClick = onOpenTabOverview)
                                    .padding(6.dp)
                                    .testTag("browser_tabs_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    modifier = Modifier.size(24.dp),
                                    shape = RoundedCornerShape(7.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                    border = BorderStroke(1.6.dp, MaterialTheme.colorScheme.onSurfaceVariant)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = if (tabCount > 99) "99+" else tabCount.toString(),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            Box {
                                IconButton(
                                    onClick = { showOverflowMenu = true },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("browser_more_button")
                                ) {
                                    Icon(Icons.Outlined.MoreVert, contentDescription = "Browser menu", modifier = Modifier.size(21.dp))
                                }
                                DropdownMenu(
                                    expanded = showOverflowMenu,
                                    onDismissRequest = { showOverflowMenu = false },
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                ) {
                                    if (!isSplitBar) {
                                        // Compact navigation strip replacing redundant Back/Forward/Home menu item
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 8.dp, vertical = 2.dp),
                                            horizontalArrangement = Arrangement.SpaceEvenly,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            IconButton(
                                                onClick = { showOverflowMenu = false; onGoBack() },
                                                enabled = tab.canGoBack,
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", modifier = Modifier.size(20.dp))
                                            }
                                            IconButton(
                                                onClick = { showOverflowMenu = false; onGoForward() },
                                                enabled = tab.canGoForward,
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = "Forward", modifier = Modifier.size(20.dp))
                                            }
                                            if (ToolbarAction.RELOAD !in visibleActions) {
                                                IconButton(
                                                    onClick = { showOverflowMenu = false; onReloadOrStop() },
                                                    modifier = Modifier.minimumInteractiveComponentSize()
                                                ) {
                                                    Icon(
                                                        imageVector = if (tab.isLoading) Icons.Outlined.Close else Icons.Outlined.Refresh,
                                                        contentDescription = if (tab.isLoading) "Stop" else "Reload",
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                            }
                                            IconButton(
                                                onClick = { showOverflowMenu = false; onGoHome() },
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Icon(Icons.Outlined.Home, contentDescription = "Home", modifier = Modifier.size(20.dp))
                                            }
                                        }
                                        HorizontalDivider()
                                    }
                                    if (ToolbarAction.BOOKMARK !in visibleActions) {
                                        DropdownMenuItem(
                                            text = { Text(if (isBookmarked) "Remove Bookmark" else "Bookmark Page") },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                                    contentDescription = null,
                                                    tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            },
                                            onClick = { showOverflowMenu = false; onToggleBookmark() }
                                        )
                                    }
                                    if (ToolbarAction.TAB_HISTORY !in visibleActions) {
                                        DropdownMenuItem(
                                            text = { Text("Tab History Timeline") },
                                            leadingIcon = { Icon(Icons.Outlined.Timeline, null) },
                                            onClick = { showOverflowMenu = false; onOpenTabTimeline() }
                                        )
                                    }
                                    if (ToolbarAction.READER_MODE !in visibleActions) {
                                        DropdownMenuItem(
                                            text = { Text(if (tab.isReaderMode) "Exit Reader Mode" else "Reader Mode") },
                                            leadingIcon = { Icon(Icons.AutoMirrored.Outlined.MenuBook, null) },
                                            onClick = { showOverflowMenu = false; onToggleReaderMode() }
                                        )
                                    }
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                    Text(
                                        text = "Page tools",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Page Tools (Outline & Tables)") },
                                        leadingIcon = { Icon(Icons.Outlined.Insights, null) },
                                        onClick = { showOverflowMenu = false; onOpenPageIntelligence() }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(if (isTtsSpeaking) "Stop Reading Aloud" else "Read Page Aloud") },
                                        leadingIcon = { Icon(if (isTtsSpeaking) Icons.Outlined.Stop else Icons.Outlined.RecordVoiceOver, null) },
                                        onClick = {
                                            showOverflowMenu = false
                                            if (isTtsSpeaking) onStopReading() else onReadAloud()
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Save to Reading List") },
                                        leadingIcon = { Icon(Icons.Outlined.BookmarkAdd, null) },
                                        onClick = { showOverflowMenu = false; onSaveToReadingList() }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Full-Page Screenshot") },
                                        leadingIcon = { Icon(Icons.Outlined.CameraAlt, null) },
                                        onClick = { showOverflowMenu = false; onCaptureFullScreenshot() }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Export as PDF") },
                                        leadingIcon = { Icon(Icons.Outlined.PictureAsPdf, null) },
                                        onClick = { showOverflowMenu = false; onExportPdf() }
                                    )
                                    DropdownMenuItem(
                                        text = {
                                            val refreshSuffix = if (scheduledRefreshState?.enabled == true) {
                                                if (scheduledRefreshState.pauseReason == ScheduledRefreshPauseReason.NONE) {
                                                    " (${scheduledRefreshState.remainingSeconds}s)"
                                                } else " (Paused)"
                                            } else ""
                                            Text("Scheduled Refresh$refreshSuffix")
                                        },
                                        leadingIcon = { Icon(Icons.Outlined.Timer, null) },
                                        onClick = { showOverflowMenu = false; onOpenScheduledRefresh() },
                                        modifier = Modifier.testTag("menu_scheduled_refresh")
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Compare Pages") },
                                        leadingIcon = { Icon(Icons.Outlined.Compare, null) },
                                        onClick = { showOverflowMenu = false; onOpenPageComparison() },
                                        modifier = Modifier.testTag("menu_compare_pages")
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Web Automation") },
                                        leadingIcon = { Icon(Icons.Outlined.AutoAwesomeMotion, null) },
                                        onClick = { showOverflowMenu = false; onOpenAutomation() },
                                        modifier = Modifier.testTag("menu_web_automation")
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Clipboard Manager") },
                                        leadingIcon = { Icon(Icons.Outlined.ContentPaste, null) },
                                        onClick = { showOverflowMenu = false; onOpenClipboardManager() },
                                        modifier = Modifier.testTag("menu_clipboard_manager")
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Image & Reverse Search") },
                                        leadingIcon = { Icon(Icons.Outlined.Image, null) },
                                        onClick = { showOverflowMenu = false; onOpenImageSearch(null) },
                                        modifier = Modifier.testTag("menu_image_search")
                                    )
                                    if (ToolbarAction.DESKTOP_MODE !in visibleActions) {
                                        DropdownMenuItem(
                                            text = { Text(if (tab.isDesktopMode) "Mobile Site" else "Desktop Site") },
                                            leadingIcon = { Icon(Icons.Outlined.DesktopWindows, null) },
                                            onClick = { showOverflowMenu = false; onToggleDesktopMode() }
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = { Text("Website Compatibility") },
                                        leadingIcon = { Icon(Icons.Outlined.Tune, null) },
                                        onClick = { showOverflowMenu = false; onOpenSiteCompatibility() },
                                        modifier = Modifier.testTag("menu_site_compatibility")
                                    )
                                    if (ToolbarAction.FIND_IN_PAGE !in visibleActions) {
                                        DropdownMenuItem(
                                            text = { Text("Find in Page") },
                                            leadingIcon = { Icon(Icons.Outlined.FindInPage, null) },
                                            onClick = { showOverflowMenu = false; onOpenFindInPage() }
                                        )
                                    }
                                    if (ToolbarAction.TRANSLATE !in visibleActions) {
                                        DropdownMenuItem(
                                            text = { Text("Translate Page") },
                                            leadingIcon = { Icon(Icons.Outlined.Translate, null) },
                                            onClick = { showOverflowMenu = false; onOpenTranslate() }
                                        )
                                    }
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                    Text(
                                        text = "Share & copy",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Copy URL") },
                                        leadingIcon = { Icon(Icons.Outlined.ContentCopy, null) },
                                        onClick = {
                                            showOverflowMenu = false
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            cm.setPrimaryClip(ClipData.newPlainText("URL", tab.url))
                                            onRecordCopiedText(tab.url)
                                            onShowToast("URL copied")
                                        }
                                    )
                                    if (ToolbarAction.SHARE !in visibleActions) {
                                        DropdownMenuItem(
                                            text = { Text("Share Webpage") },
                                            leadingIcon = { Icon(Icons.Outlined.Share, null) },
                                            onClick = { showOverflowMenu = false; shareCurrentUrl() }
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = { Text("Share QR Code") },
                                        leadingIcon = { Icon(Icons.Outlined.QrCode2, null) },
                                        onClick = { showOverflowMenu = false; onOpenQrShare() },
                                        modifier = Modifier.testTag("menu_share_qr_code")
                                    )
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                    Text(
                                        text = "Tabs & library",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                    )
                                    if (ToolbarAction.NEW_TAB !in visibleActions || tab.isIncognito) {
                                        DropdownMenuItem(
                                            text = { Text("New Tab") },
                                            leadingIcon = { Icon(Icons.Outlined.Add, null) },
                                            onClick = { showOverflowMenu = false; onCreateNewTab(false) }
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = { Text("New Incognito Tab") },
                                        leadingIcon = { Icon(Icons.Outlined.VisibilityOff, null) },
                                        onClick = { showOverflowMenu = false; onCreateNewTab(true) }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Reading List") },
                                        leadingIcon = { Icon(Icons.AutoMirrored.Outlined.MenuBook, null) },
                                        onClick = { showOverflowMenu = false; onOpenReadingList() }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Notes & Web Clips") },
                                        leadingIcon = { Icon(Icons.Outlined.EditNote, null) },
                                        onClick = { showOverflowMenu = false; onOpenNotes() }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Bookmarks") },
                                        leadingIcon = { Icon(Icons.Outlined.Bookmarks, null) },
                                        onClick = { showOverflowMenu = false; onOpenBookmarks() }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("History") },
                                        leadingIcon = { Icon(Icons.Outlined.History, null) },
                                        onClick = { showOverflowMenu = false; onOpenHistory() }
                                    )
                                    if (ToolbarAction.DOWNLOADS !in visibleActions) {
                                        DropdownMenuItem(
                                            text = { Text("Downloads") },
                                            leadingIcon = { Icon(Icons.Outlined.Download, null) },
                                            onClick = { showOverflowMenu = false; onOpenDownloads() }
                                        )
                                    }
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                    Text(
                                        text = "Security & settings",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Security Dashboard") },
                                        leadingIcon = { Icon(Icons.Outlined.Shield, null) },
                                        onClick = { showOverflowMenu = false; onOpenSecurityDashboard() }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Settings") },
                                        leadingIcon = { Icon(Icons.Outlined.Settings, null) },
                                        onClick = { showOverflowMenu = false; onOpenSettings() }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("NOVA Diagnostics") },
                                        leadingIcon = { Icon(Icons.Outlined.BugReport, null) },
                                        onClick = { showOverflowMenu = false; onOpenDiagnostics() }
                                    )
                                }
                            }
                        }
                    }

                    if (isSplitBar) {
                        HorizontalDivider(
                            thickness = 0.75.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = NovaSpacing.sm, vertical = 2.dp)
                                .testTag("browser_split_action_bar"),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = onGoBack,
                                enabled = tab.canGoBack,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", modifier = Modifier.size(20.dp))
                            }
                            IconButton(
                                onClick = onGoForward,
                                enabled = tab.canGoForward,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = "Forward", modifier = Modifier.size(20.dp))
                            }
                            splitBarActions.forEach { action ->
                                ToolbarQuickActionButton(
                                    action = action,
                                    tab = tab,
                                    isBookmarked = isBookmarked,
                                    accentColor = MaterialTheme.colorScheme.primary,
                                    onReloadOrStop = onReloadOrStop,
                                    onToggleReaderMode = onToggleReaderMode,
                                    onVoiceControl = onVoiceControl,
                                    onToggleBookmark = onToggleBookmark,
                                    onShare = shareCurrentUrl,
                                    onOpenTabTimeline = onOpenTabTimeline,
                                    onToggleDesktopMode = onToggleDesktopMode,
                                    onOpenFindInPage = onOpenFindInPage,
                                    onOpenTranslate = onOpenTranslate,
                                    onNewTab = { onCreateNewTab(tab.isIncognito) },
                                    onOpenDownloads = onOpenDownloads
                                )
                            }
                            IconButton(
                                onClick = onGoHome,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Outlined.Home, contentDescription = "Home", modifier = Modifier.size(20.dp))
                            }
                        }
                    }

                    if (tab.isLoading) {
                        LinearProgressIndicator(
                            progress = { (tab.progress / 100f).coerceIn(0.05f, 1f) },
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.5.dp)
                        )
                    }
                }
            }
        }
    }

    val isTopBar = settings.addressBarPosition == AddressBarPosition.TOP

    Column(
        modifier = Modifier
            .fillMaxSize()
            .then(if (isInPipMode) Modifier else Modifier.statusBarsPadding().navigationBarsPadding())
    ) {
        if (isTopBar && !isInPipMode) {
            addressBarContent()
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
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
                        AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { viewCtx ->
                                FrameLayout(viewCtx).apply {
                                    layoutParams = ViewGroup.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT
                                    )
                                    val configureLongPress: (WebView?) -> Unit = { webView ->
                                        webView?.setOnLongClickListener { v ->
                                            val wv = v as? WebView ?: return@setOnLongClickListener false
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
                                    val attached = webViewPool.attachWebViewToContainer(
                                        tabId = tab.id,
                                        isIncognito = tab.isIncognito,
                                        isDesktopMode = tab.isDesktopMode,
                                        container = this,
                                        hostContext = viewCtx,
                                        profileId = tab.profileId
                                    )
                                    if (attached) {
                                        configureLongPress(webViewPool.getExistingWebView(tab.id, tab.isIncognito))
                                    }
                                }
                            },
                            update = { container ->
                                val attached = webViewPool.attachWebViewToContainer(
                                    tabId = tab.id,
                                    isIncognito = tab.isIncognito,
                                    isDesktopMode = tab.isDesktopMode,
                                    container = container,
                                    hostContext = container.context,
                                    profileId = tab.profileId
                                )
                                if (attached) {
                                    webViewPool.getExistingWebView(tab.id, tab.isIncognito)?.setOnLongClickListener { v ->
                                        val wv = v as? WebView ?: return@setOnLongClickListener false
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
                            },
                            onRelease = { container ->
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

                    // Edge Swipe Navigation Zones (non-intrusive 24dp edges)
                    if (settings.swipeNavigationEnabled && !isInPipMode) {
                        val thresholdPx = with(density) { 64.dp.toPx() }
                        var leftDrag by remember { mutableFloatStateOf(0f) }
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .width(20.dp)
                                .height(240.dp)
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
                                .width(20.dp)
                                .height(240.dp)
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

        if (!isTopBar && !isInPipMode) {
            addressBarContent()
        }
    }

    // Site Security & TLS Certificate Inspector Dialog
    if (showSecurityInfoDialog) {
        val host = BrowserUrlUtils.extractDisplayHost(tab.url)
        AlertDialog(
            onDismissRequest = { showSecurityInfoDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            icon = {
                Icon(
                    imageVector = if (tab.isSecureHttps && tab.sslErrorMessage == null) Icons.Outlined.Lock else Icons.Outlined.WarningAmber,
                    contentDescription = null,
                    tint = if (tab.isSecureHttps) MaterialTheme.colorScheme.primary else glass.warningColor
                )
            },
            title = { Text(host.ifBlank { "Site Security" }, style = MaterialTheme.typography.headlineSmall) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Ad & Tracker Blocker")
                        Switch(checked = !isSiteAdBlockExcepted, onCheckedChange = { onToggleSiteAdBlockException(tab.url) })
                    }
                    val normalizedDomain = remember(tab.url) { SmartDesktopResolver.normalizeDomain(tab.url) }
                    val siteRule = remember(siteDesktopPreferences, normalizedDomain) {
                        siteDesktopPreferences.firstOrNull { it.domain == normalizedDomain }
                    }
                    if (normalizedDomain.isNotBlank()) {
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
                            Switch(
                                checked = settings.antiFingerprintingEnabled && !(siteRule?.antiFingerprintException ?: false),
                                enabled = settings.antiFingerprintingEnabled,
                                onCheckedChange = { onToggleSiteAntiFingerprintException(normalizedDomain) }
                            )
                        }
                        if (siteCookieInspection != null && siteCookieInspection.isSupportedSiteUrl) {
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
                                    enabled = siteCookieInspection.cookieCount > 0
                                ) {
                                    Text("Clear")
                                }
                            }
                        }
                    }
                    if (normalizedDomain.isNotBlank()) {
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
                            Switch(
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
                            Switch(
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
                    if (tab.url.isNotBlank()) {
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
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showSecurityInfoDialog = false },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) { Text("Close") }
            }
        )
    }

    longPressedImageUrl?.let { imageUrl ->
        AlertDialog(
            onDismissRequest = { longPressedImageUrl = null },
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
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(primaryButtonText)
                }
                if (secondaryButtonText != null && onSecondaryClick != null) {
                    Spacer(modifier = Modifier.height(NovaSpacing.sm))
                    OutlinedButton(
                        onClick = onSecondaryClick,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(secondaryButtonText) }
                }
                if (tertiaryText != null && onTertiaryClick != null) {
                    Spacer(modifier = Modifier.height(NovaSpacing.xs))
                    TextButton(onClick = onTertiaryClick) { Text(tertiaryText) }
                }
            }
        }
    }
}

@Composable
private fun ToolbarQuickActionButton(
    action: ToolbarAction,
    tab: TabSession,
    isBookmarked: Boolean,
    accentColor: Color,
    onReloadOrStop: () -> Unit,
    onToggleReaderMode: () -> Unit,
    onVoiceControl: () -> Unit,
    onToggleBookmark: () -> Unit,
    onShare: () -> Unit,
    onOpenTabTimeline: () -> Unit,
    onToggleDesktopMode: () -> Unit,
    onOpenFindInPage: () -> Unit,
    onOpenTranslate: () -> Unit,
    onNewTab: () -> Unit,
    onOpenDownloads: () -> Unit
) {
    when (action) {
        ToolbarAction.RELOAD -> {
            IconButton(
                onClick = onReloadOrStop,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = if (tab.isLoading) Icons.Outlined.Close else Icons.Outlined.Refresh,
                    contentDescription = if (tab.isLoading) "Stop loading" else "Reload",
                    modifier = Modifier.size(21.dp)
                )
            }
        }
        ToolbarAction.READER_MODE -> {
            IconButton(
                onClick = onToggleReaderMode,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                    contentDescription = "Reader mode",
                    tint = if (tab.isReaderMode) accentColor else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(21.dp)
                )
            }
        }
        ToolbarAction.VOICE_CONTROL -> {
            IconButton(
                onClick = onVoiceControl,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(Icons.Outlined.Mic, contentDescription = "Voice command", modifier = Modifier.size(21.dp))
            }
        }
        ToolbarAction.BOOKMARK -> {
            IconButton(
                onClick = onToggleBookmark,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                    contentDescription = "Bookmark",
                    tint = if (isBookmarked) accentColor else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(21.dp)
                )
            }
        }
        ToolbarAction.SHARE -> {
            IconButton(
                onClick = onShare,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(Icons.Outlined.Share, contentDescription = "Share", modifier = Modifier.size(21.dp))
            }
        }
        ToolbarAction.TAB_HISTORY -> {
            IconButton(
                onClick = onOpenTabTimeline,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(Icons.Outlined.Timeline, contentDescription = "Tab history timeline", modifier = Modifier.size(21.dp))
            }
        }
        ToolbarAction.DESKTOP_MODE -> {
            IconButton(
                onClick = onToggleDesktopMode,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = Icons.Outlined.DesktopWindows,
                    contentDescription = "Toggle desktop mode",
                    tint = if (tab.isDesktopMode) accentColor else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(21.dp)
                )
            }
        }
        ToolbarAction.FIND_IN_PAGE -> {
            IconButton(
                onClick = onOpenFindInPage,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(Icons.Outlined.FindInPage, contentDescription = "Find in page", modifier = Modifier.size(21.dp))
            }
        }
        ToolbarAction.TRANSLATE -> {
            IconButton(
                onClick = onOpenTranslate,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = Icons.Outlined.Translate,
                    contentDescription = "Translate page",
                    tint = if (tab.isTranslated) accentColor else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(21.dp)
                )
            }
        }
        ToolbarAction.NEW_TAB -> {
            IconButton(
                onClick = onNewTab,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "New tab", modifier = Modifier.size(21.dp))
            }
        }
        ToolbarAction.DOWNLOADS -> {
            IconButton(
                onClick = onOpenDownloads,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(Icons.Outlined.Download, contentDescription = "Downloads", modifier = Modifier.size(21.dp))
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
