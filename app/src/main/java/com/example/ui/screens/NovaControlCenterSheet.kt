@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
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
import androidx.compose.material.icons.outlined.SystemUpdate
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import com.example.ui.theme.NovaMotion
import com.example.ui.theme.NovaPrivateOledTheme
import com.example.ui.theme.NovaSpacing
import com.example.ui.theme.novaClickable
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
    onInspectSecurity: () -> Unit,
    hasUpdateAvailable: Boolean = false,
    onOpenUpdateSheet: () -> Unit = {}
) {
    val sheetContent: @Composable () -> Unit = {
        val context = LocalContext.current
        val animationsEnabled = NovaMotion.rememberAnimationsEnabled()
        var showMoreTools by remember { mutableStateOf(false) }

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
            // Compact Header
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
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    onClick = { showMoreTools = !showMoreTools },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 36.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("control_center_more_tools_toggle")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (showMoreTools) "Less" else "More",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Icon(
                            imageVector = if (showMoreTools) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                            contentDescription = if (showMoreTools) "Hide extra tools" else "Show extra tools",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // TIER 1 (Top Row — 4 High-Frequency Toggles, 56.dp height):
            // AdBlock (live badge), Translate, Reader Mode, Desktop Site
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
                            translateTile(Modifier.weight(1f))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(NovaSpacing.sm)
                        ) {
                            readerTile(Modifier.weight(1f))
                            desktopTile(Modifier.weight(1f))
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(NovaSpacing.sm)
                    ) {
                        adBlockTile(Modifier.weight(1f))
                        translateTile(Modifier.weight(1f))
                        readerTile(Modifier.weight(1f))
                        desktopTile(Modifier.weight(1f))
                    }
                }
            }

            // TIER 2 (Middle Section — Compact 4-Column Tool Strip + Secondary Automation/Notes Row)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(NovaSpacing.sm)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(NovaSpacing.sm)
                ) {
                    CompactControlToolTile(
                        label = if (tab.findTotalMatches > 0) "Find (${tab.findTotalMatches})" else "Find",
                        icon = Icons.Outlined.FindInPage,
                        highlighted = tab.findTotalMatches > 0,
                        onClick = { onDismiss(); onOpenFindInPage() },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("control_center_tool_find")
                    )
                    CompactControlToolTile(
                        label = "Share / QR",
                        icon = Icons.Outlined.QrCode2,
                        onClick = { onDismiss(); onOpenQrShare() },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("control_center_tool_qr_share")
                    )
                    CompactControlToolTile(
                        label = if (isBookmarked) "Saved" else "Bookmark",
                        icon = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                        highlighted = isBookmarked,
                        onClick = { onToggleBookmark() },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("control_center_tool_bookmarks")
                    )
                    CompactControlToolTile(
                        label = "Downloads",
                        icon = Icons.Outlined.Download,
                        onClick = { onDismiss(); onOpenDownloads() },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("control_center_tool_downloads")
                    )
                }

                // Secondary Row: Web Automation + Page Notes & Intelligence
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(NovaSpacing.sm)
                ) {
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
                        modifier = Modifier
                            .weight(1f)
                            .testTag("control_center_tool_automation")
                    )
                    NovaBentoToolTile(
                        label = "Page Notes",
                        icon = Icons.Outlined.Insights,
                        subtitle = "Intel & Notes",
                        onClick = {
                            onDismiss()
                            onOpenPageIntelligence()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("control_center_tool_page_intel")
                    )
                }

                // Expandable Utility Strip — all remaining browser actions without cluttering default view
                AnimatedVisibility(
                    visible = showMoreTools,
                    enter = if (animationsEnabled) fadeIn() + expandVertically() else EnterTransition.None,
                    exit = if (animationsEnabled) fadeOut() + shrinkVertically() else ExitTransition.None
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("control_center_utility_strip"),
                        verticalArrangement = Arrangement.spacedBy(NovaSpacing.sm)
                    ) {
                        Text(
                            text = "Tabs & library",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(NovaSpacing.sm),
                            verticalArrangement = Arrangement.spacedBy(NovaSpacing.sm)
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
                            label = "All Bookmarks",
                            icon = Icons.Outlined.Bookmarks,
                            onClick = { onDismiss(); onOpenBookmarks() }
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
                            label = "Reading List",
                            icon = Icons.AutoMirrored.Outlined.MenuBook,
                            onClick = { onDismiss(); onOpenReadingList() }
                        )
                        ControlCenterUtilityChip(
                            label = "Save to Reading List",
                            icon = Icons.Outlined.BookmarkAdd,
                            onClick = { onDismiss(); onSaveToReadingList() }
                        )
                        }
                        Text(
                            text = "This page",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(NovaSpacing.sm),
                            verticalArrangement = Arrangement.spacedBy(NovaSpacing.sm)
                        ) {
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
                            label = "Tab Timeline",
                            icon = Icons.Outlined.Timeline,
                            onClick = { onDismiss(); onOpenTabTimeline() }
                        )
                        ControlCenterUtilityChip(
                            label = "Scheduled Refresh",
                            icon = Icons.Outlined.Timer,
                            onClick = { onDismiss(); onOpenScheduledRefresh() }
                        )
                        }
                        Text(
                            text = "Tools",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(NovaSpacing.sm),
                            verticalArrangement = Arrangement.spacedBy(NovaSpacing.sm)
                        ) {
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
                        if (hasUpdateAvailable) {
                            ControlCenterUtilityChip(
                                label = "Update Available",
                                icon = Icons.Outlined.SystemUpdate,
                                highlighted = true,
                                onClick = { onDismiss(); onOpenUpdateSheet() },
                                modifier = Modifier.testTag("control_center_action_update")
                            )
                        }
                        ControlCenterUtilityChip(
                            label = "Diagnostics",
                            icon = Icons.Outlined.BugReport,
                            onClick = { onDismiss(); onOpenDiagnostics() }
                        )
                        }
                    }
                }
            }

            // TIER 3 (Bottom Ergonomic Action Row — closest to thumb):
            // Interactive IdnSecurityEngine Site Security status bar + Back, Forward, Reload, Home, Settings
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

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("control_center_bottom_action_row")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = NovaSpacing.sm, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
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
                            modifier = Modifier.size(21.dp)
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
                            modifier = Modifier.size(21.dp)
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
                            modifier = Modifier.size(21.dp)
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
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    IconButton(
                        onClick = { onDismiss(); onOpenSettings() },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("control_center_nav_settings")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = if (hasUpdateAvailable) "Settings (Update available)" else "Settings",
                                modifier = Modifier.size(21.dp)
                            )
                            if (hasUpdateAvailable) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                        .border(
                                            width = 1.5.dp,
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            shape = CircleShape
                                        )
                                        .testTag("control_center_settings_update_dot")
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val sheetAlpha = (settings.surfaceTransparency.coerceIn(0.35f, 1.00f) + 0.08f).coerceAtMost(1.0f)

    if (tab.isIncognito) {
        NovaPrivateOledTheme {
            NovaModalBottomSheet(
                onDismissRequest = onDismiss,
                containerColor = PrivateOledSurfaceLow.copy(alpha = sheetAlpha),
                contentColor = AmoledOnSurface,
                surfaceTransparency = settings.surfaceTransparency
            ) {
                sheetContent()
            }
        }
    } else {
        NovaModalBottomSheet(
            onDismissRequest = onDismiss,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = sheetAlpha),
            surfaceTransparency = settings.surfaceTransparency
        ) {
            sheetContent()
        }
    }
}

@Composable
private fun CompactControlToolTile(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false
) {
    val shape = RoundedCornerShape(16.dp)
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
    val borderColor = if (highlighted) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    }

    Surface(
        modifier = modifier
            .defaultMinSize(minHeight = 56.dp)
            .minimumInteractiveComponentSize()
            .clip(shape)
            .novaClickable(onClick = onClick),
        shape = shape,
        color = containerColor,
        contentColor = contentColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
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
