package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesomeMotion
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Compare
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FindInPage
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.automation.AutomationExecutionState
import com.example.browser.BrowserUrlUtils
import com.example.browser.TabSession
import com.example.data.settings.BrowserSettings
import com.example.security.IdnSecurityEngine
import com.example.security.SiteCookieInspection
import com.example.ui.components.NovaBentoToolTile
import com.example.ui.components.NovaModalBottomSheet
import com.example.ui.components.NovaQuickToggleTile
import com.example.ui.components.NovaSecurityShieldPill
import com.example.ui.theme.AmoledOnSurface
import com.example.ui.theme.NovaDimensions
import com.example.ui.theme.NovaPrivateOledTheme
import com.example.ui.theme.NovaSpacing
import com.example.ui.theme.PrivateOledSurfaceLow

@Composable
fun NovaControlCenterSheet(
    tab: TabSession,
    settings: BrowserSettings,
    isBookmarked: Boolean,
    isSiteAdBlockExcepted: Boolean,
    isTtsSpeaking: Boolean,
    siteCookieInspection: SiteCookieInspection?,
    automationExecutionState: AutomationExecutionState,
    onDismiss: () -> Unit,
    onGoBack: () -> Unit,
    onGoForward: () -> Unit,
    onReloadOrStop: () -> Unit,
    onGoHome: () -> Unit,
    onToggleSiteAdBlockException: (String) -> Unit,
    onToggleDesktopMode: () -> Unit,
    onToggleReaderMode: () -> Unit,
    onOpenTranslate: () -> Unit,
    onRestoreUntranslated: () -> Unit,
    onOpenAutomation: () -> Unit,
    onOpenPageIntelligence: () -> Unit,
    onOpenNotes: () -> Unit,
    onOpenFindInPage: () -> Unit,
    onOpenQrShare: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenHistory: () -> Unit,
    onCreateNewTab: (Boolean) -> Unit,
    onToggleBookmark: () -> Unit,
    onShareCurrentUrl: () -> Unit,
    onRecordCopiedText: (String) -> Unit,
    onShowToast: (String) -> Unit,
    onReadAloud: () -> Unit,
    onStopReading: () -> Unit,
    onSaveToReadingList: () -> Unit,
    onOpenReadingList: () -> Unit,
    onOpenTabTimeline: () -> Unit,
    onCaptureFullScreenshot: () -> Unit,
    onExportPdf: () -> Unit,
    onOpenScheduledRefresh: () -> Unit,
    onOpenPageComparison: () -> Unit,
    onOpenClipboardManager: () -> Unit,
    onOpenImageSearch: (String?) -> Unit,
    onOpenSiteCompatibility: () -> Unit,
    onOpenSecurityDashboard: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onInspectSecurity: () -> Unit
) {
    val sheetContent: @Composable () -> Unit = {
        val context = LocalContext.current
        val displayHost = remember(tab.url) { BrowserUrlUtils.extractDisplayHost(tab.url) }
        val idnResult = remember(displayHost) { IdnSecurityEngine.analyzeHost(displayHost) }
        val effectiveRisk = remember(idnResult.riskLevel, tab.securityRiskLevel) {
            maxOf(idnResult.riskLevel, tab.securityRiskLevel)
        }
        val isAdBlockActive = settings.adBlockerEnabled && !isSiteAdBlockExcepted
        val blockedCount = (tab.adsBlocked + tab.trackersBlocked).coerceAtLeast(0)
        val isAutomationActiveOnTab = automationExecutionState.isActive &&
            automationExecutionState.tabId == tab.id
        val cookieStatus = when {
            tab.isIncognito -> "Private isolated"
            siteCookieInspection != null -> "${siteCookieInspection.cookieCount} cookies"
            else -> "0 cookies"
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)
                )
                .padding(bottom = NovaSpacing.md),
            verticalArrangement = Arrangement.spacedBy(NovaSpacing.md)
        ) {
            // Compact Header with Host & Quick Navigation Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (tab.isIncognito) "Private Control Center" else "Control Center",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (displayHost.isNotBlank()) {
                        Text(
                            text = displayHost,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onDismiss(); onGoBack() },
                        enabled = tab.canGoBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("control_center_nav_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = { onDismiss(); onGoForward() },
                        enabled = tab.canGoForward,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("control_center_nav_forward")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                            contentDescription = "Forward",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = { onDismiss(); onReloadOrStop() },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("control_center_nav_reload")
                    ) {
                        Icon(
                            imageVector = if (tab.isLoading) Icons.Outlined.Close else Icons.Outlined.Refresh,
                            contentDescription = if (tab.isLoading) "Stop" else "Reload",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = { onDismiss(); onGoHome() },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("control_center_nav_home")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Home,
                            contentDescription = "Home",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Top Row — 4 Quick Toggle Tiles (4-col or 2x2 on narrow <340.dp)
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val isNarrow = maxWidth < 340.dp
                val adBlockTile: @Composable (Modifier) -> Unit = { mod ->
                    NovaQuickToggleTile(
                        label = "AdBlock",
                        icon = Icons.Outlined.Shield,
                        checked = isAdBlockActive,
                        badgeText = blockedCount.toString(),
                        onClick = { onToggleSiteAdBlockException(tab.url) },
                        modifier = mod
                            .semantics { contentDescription = "AdBlock" }
                            .testTag("control_center_toggle_adblock")
                    )
                }
                val desktopTile: @Composable (Modifier) -> Unit = { mod ->
                    NovaQuickToggleTile(
                        label = if (isNarrow) "Desktop Site" else "Desktop",
                        icon = Icons.Outlined.DesktopWindows,
                        checked = tab.isDesktopMode,
                        onClick = onToggleDesktopMode,
                        modifier = mod
                            .semantics { contentDescription = "Desktop Site" }
                            .testTag("control_center_toggle_desktop")
                    )
                }
                val readerTile: @Composable (Modifier) -> Unit = { mod ->
                    NovaQuickToggleTile(
                        label = if (isNarrow) "Reader Mode" else "Reader",
                        icon = Icons.AutoMirrored.Outlined.MenuBook,
                        checked = tab.isReaderMode,
                        onClick = onToggleReaderMode,
                        modifier = mod
                            .semantics { contentDescription = "Reader Mode" }
                            .testTag("control_center_toggle_reader")
                    )
                }
                val translateTile: @Composable (Modifier) -> Unit = { mod ->
                    NovaQuickToggleTile(
                        label = "Translate",
                        icon = Icons.Outlined.Translate,
                        checked = tab.isTranslated,
                        onClick = {
                            if (tab.isTranslated) {
                                onRestoreUntranslated()
                            } else {
                                onDismiss()
                                onOpenTranslate()
                            }
                        },
                        modifier = mod
                            .semantics { contentDescription = "Quick Translate" }
                            .testTag("control_center_toggle_translate")
                    )
                }

                if (isNarrow) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(NovaSpacing.sm)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(NovaSpacing.sm)
                        ) {
                            adBlockTile(Modifier.weight(1f))
                            desktopTile(Modifier.weight(1f))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(NovaSpacing.sm)
                        ) {
                            readerTile(Modifier.weight(1f))
                            translateTile(Modifier.weight(1f))
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(NovaSpacing.sm)
                    ) {
                        adBlockTile(Modifier.weight(1f))
                        desktopTile(Modifier.weight(1f))
                        readerTile(Modifier.weight(1f))
                        translateTile(Modifier.weight(1f))
                    }
                }
            }

            // Middle — 6-Item Bento Tool Grid
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val columns = if (maxWidth < 340.dp) 2 else 3
                val bentoTools = listOf<@Composable (Modifier) -> Unit>(
                    { mod ->
                        NovaBentoToolTile(
                            label = "Web Automation",
                            icon = Icons.Outlined.AutoAwesomeMotion,
                            isActive = isAutomationActiveOnTab,
                            statusLabel = if (isAutomationActiveOnTab) {
                                automationExecutionState.workflowName.ifBlank {
                                    automationExecutionState.status.label
                                }
                            } else {
                                null
                            },
                            subtitle = if (!isAutomationActiveOnTab) "Workflows" else null,
                            onClick = {
                                onDismiss()
                                onOpenAutomation()
                            },
                            modifier = mod.testTag("control_center_tool_automation")
                        )
                    },
                    { mod ->
                        NovaBentoToolTile(
                            label = "Page Intel",
                            icon = Icons.Outlined.Insights,
                            subtitle = "Outline & Notes",
                            onClick = {
                                onDismiss()
                                onOpenPageIntelligence()
                            },
                            modifier = mod.testTag("control_center_tool_page_intel")
                        )
                    },
                    { mod ->
                        NovaBentoToolTile(
                            label = "Find in Page",
                            icon = Icons.Outlined.FindInPage,
                            subtitle = if (tab.findTotalMatches > 0) {
                                "${tab.findTotalMatches} matches"
                            } else {
                                "Search text"
                            },
                            onClick = {
                                onDismiss()
                                onOpenFindInPage()
                            },
                            modifier = mod.testTag("control_center_tool_find")
                        )
                    },
                    { mod ->
                        NovaBentoToolTile(
                            label = "QR Share",
                            icon = Icons.Outlined.QrCode2,
                            subtitle = "Share link",
                            onClick = {
                                onDismiss()
                                onOpenQrShare()
                            },
                            modifier = mod.testTag("control_center_tool_qr_share")
                        )
                    },
                    { mod ->
                        NovaBentoToolTile(
                            label = "Downloads",
                            icon = Icons.Outlined.Download,
                            subtitle = "Files & Media",
                            onClick = {
                                onDismiss()
                                onOpenDownloads()
                            },
                            modifier = mod.testTag("control_center_tool_downloads")
                        )
                    },
                    { mod ->
                        NovaBentoToolTile(
                            label = "Bookmarks",
                            icon = Icons.Outlined.Bookmarks,
                            subtitle = "Saved & History",
                            onClick = {
                                onDismiss()
                                onOpenBookmarks()
                            },
                            modifier = mod.testTag("control_center_tool_bookmarks")
                        )
                    }
                )

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(NovaSpacing.sm)
                ) {
                    bentoTools.chunked(columns).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(NovaSpacing.sm)
                        ) {
                            rowItems.forEach { itemComposable ->
                                itemComposable(Modifier.weight(1f))
                            }
                            repeat(columns - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // Secondary Compact Utility Strip — all remaining wired browser actions
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .testTag("control_center_utility_strip"),
                horizontalArrangement = Arrangement.spacedBy(NovaSpacing.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ControlCenterUtilityChip(
                    label = "New Tab",
                    icon = Icons.Outlined.Add,
                    onClick = { onDismiss(); onCreateNewTab(false) }
                )
                ControlCenterUtilityChip(
                    label = "New Private Tab",
                    icon = Icons.Outlined.VisibilityOff,
                    onClick = { onDismiss(); onCreateNewTab(true) }
                )
                ControlCenterUtilityChip(
                    label = if (isBookmarked) "Bookmarked" else "Bookmark",
                    icon = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                    highlighted = isBookmarked,
                    onClick = { onToggleBookmark() }
                )
                ControlCenterUtilityChip(
                    label = "History",
                    icon = Icons.Outlined.History,
                    onClick = { onDismiss(); onOpenHistory() },
                    modifier = Modifier.testTag("control_center_action_history")
                )
                ControlCenterUtilityChip(
                    label = "Notes",
                    icon = Icons.Outlined.EditNote,
                    onClick = { onDismiss(); onOpenNotes() },
                    modifier = Modifier.testTag("control_center_action_notes")
                )
                ControlCenterUtilityChip(
                    label = "Copy URL",
                    icon = Icons.Outlined.ContentCopy,
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("URL", tab.url))
                        onRecordCopiedText(tab.url)
                        onShowToast("URL copied")
                        onDismiss()
                    }
                )
                ControlCenterUtilityChip(
                    label = "Share",
                    icon = Icons.Outlined.Share,
                    onClick = { onDismiss(); onShareCurrentUrl() }
                )
                ControlCenterUtilityChip(
                    label = if (isTtsSpeaking) "Stop Reading" else "Read Aloud",
                    icon = if (isTtsSpeaking) Icons.Outlined.Stop else Icons.Outlined.RecordVoiceOver,
                    highlighted = isTtsSpeaking,
                    onClick = {
                        onDismiss()
                        if (isTtsSpeaking) onStopReading() else onReadAloud()
                    }
                )
                ControlCenterUtilityChip(
                    label = "Save to Reading List",
                    icon = Icons.Outlined.BookmarkAdd,
                    onClick = { onDismiss(); onSaveToReadingList() }
                )
                ControlCenterUtilityChip(
                    label = "Reading List",
                    icon = Icons.AutoMirrored.Outlined.MenuBook,
                    onClick = { onDismiss(); onOpenReadingList() }
                )
                ControlCenterUtilityChip(
                    label = "Tab Timeline",
                    icon = Icons.Outlined.Timeline,
                    onClick = { onDismiss(); onOpenTabTimeline() }
                )
                ControlCenterUtilityChip(
                    label = "Screenshot",
                    icon = Icons.Outlined.CameraAlt,
                    onClick = { onDismiss(); onCaptureFullScreenshot() }
                )
                ControlCenterUtilityChip(
                    label = "Export PDF",
                    icon = Icons.Outlined.PictureAsPdf,
                    onClick = { onDismiss(); onExportPdf() }
                )
                ControlCenterUtilityChip(
                    label = "Scheduled Refresh",
                    icon = Icons.Outlined.Timer,
                    onClick = { onDismiss(); onOpenScheduledRefresh() }
                )
                ControlCenterUtilityChip(
                    label = "Compare Pages",
                    icon = Icons.Outlined.Compare,
                    onClick = { onDismiss(); onOpenPageComparison() }
                )
                ControlCenterUtilityChip(
                    label = "Clipboard",
                    icon = Icons.Outlined.ContentPaste,
                    onClick = { onDismiss(); onOpenClipboardManager() }
                )
                ControlCenterUtilityChip(
                    label = "Image Search",
                    icon = Icons.Outlined.Image,
                    onClick = { onDismiss(); onOpenImageSearch(null) }
                )
                ControlCenterUtilityChip(
                    label = "Site Compatibility",
                    icon = Icons.Outlined.Tune,
                    onClick = { onDismiss(); onOpenSiteCompatibility() }
                )
                ControlCenterUtilityChip(
                    label = "Security Dashboard",
                    icon = Icons.Outlined.Security,
                    onClick = { onDismiss(); onOpenSecurityDashboard() }
                )
                ControlCenterUtilityChip(
                    label = "Settings",
                    icon = Icons.Outlined.Settings,
                    onClick = { onDismiss(); onOpenSettings() }
                )
                ControlCenterUtilityChip(
                    label = "Diagnostics",
                    icon = Icons.Outlined.BugReport,
                    onClick = { onDismiss(); onOpenDiagnostics() }
                )
            }

            // Bottom — Interactive IdnSecurityEngine Shield Pill
            NovaSecurityShieldPill(
                riskLevel = effectiveRisk,
                trackerCount = tab.trackersBlocked,
                cookieStatus = cookieStatus,
                hostLabel = displayHost.ifBlank { null },
                onClick = {
                    onDismiss()
                    onInspectSecurity()
                },
                modifier = Modifier.testTag("control_center_security_pill")
            )
        }
    }

    if (tab.isIncognito) {
        NovaPrivateOledTheme {
            NovaModalBottomSheet(
                onDismissRequest = onDismiss,
                containerColor = PrivateOledSurfaceLow,
                contentColor = AmoledOnSurface
            ) {
                sheetContent()
            }
        }
    } else {
        NovaModalBottomSheet(
            onDismissRequest = onDismiss
        ) {
            sheetContent()
        }
    }
}

@Composable
private fun ControlCenterUtilityChip(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false
) {
    val containerColor = if (highlighted) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val contentColor = if (highlighted) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor,
        modifier = modifier
            .defaultMinSize(minHeight = NovaDimensions.MinTouchTarget)
            .minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = NovaSpacing.md, vertical = NovaSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(NovaSpacing.xs)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
