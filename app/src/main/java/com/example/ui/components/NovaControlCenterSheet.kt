package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.material.icons.outlined.FindInPage
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.browser.BrowserUrlUtils
import com.example.browser.ScheduledRefreshPauseReason
import com.example.browser.ScheduledRefreshTabState
import com.example.browser.TabSession
import com.example.ui.theme.LocalNovaGlass
import com.example.ui.theme.NovaElevation
import com.example.ui.theme.NovaSpacing
import com.example.ui.theme.OledPrivateBackground
import com.example.ui.theme.OledPrivateSurface

private val BentoTileShape = RoundedCornerShape(20.dp)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NovaControlCenterSheet(
    tab: TabSession,
    isBookmarked: Boolean,
    isSiteAdBlockExcepted: Boolean,
    adBlockerEnabled: Boolean,
    isTtsSpeaking: Boolean,
    scheduledRefreshState: ScheduledRefreshTabState?,
    onDismiss: () -> Unit,
    onGoBack: () -> Unit,
    onGoForward: () -> Unit,
    onReloadOrStop: () -> Unit,
    onToggleBookmark: () -> Unit,
    onGoHome: () -> Unit,
    onShare: () -> Unit,
    onCopyUrl: () -> Unit,
    onOpenQrShare: () -> Unit,
    onToggleSiteAdBlockException: (String) -> Unit,
    onToggleDesktopMode: () -> Unit,
    onToggleReaderMode: () -> Unit,
    onOpenFindInPage: () -> Unit,
    onOpenTranslate: () -> Unit,
    onOpenTabTimeline: () -> Unit,
    onOpenPageIntelligence: () -> Unit,
    onSaveToReadingList: () -> Unit,
    onReadAloud: () -> Unit,
    onStopReading: () -> Unit,
    onCaptureFullScreenshot: () -> Unit,
    onExportPdf: () -> Unit,
    onOpenScheduledRefresh: () -> Unit,
    onOpenPageComparison: () -> Unit,
    onOpenAutomation: () -> Unit,
    onOpenClipboardManager: () -> Unit,
    onOpenImageSearch: () -> Unit,
    onOpenSiteCompatibility: () -> Unit,
    onCreateNewTab: (Boolean) -> Unit,
    onOpenReadingList: () -> Unit,
    onOpenNotes: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenSecurityDashboard: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDiagnostics: () -> Unit
) {
    val glass = LocalNovaGlass.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val host = remember(tab.url) {
        BrowserUrlUtils.extractDisplayHost(tab.url).ifBlank { tab.url }
    }
    val tabBlockedTotal = tab.adsBlocked + tab.trackersBlocked
    val isShieldActiveForSite = adBlockerEnabled && !isSiteAdBlockExcepted

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = { BottomSheetDefaults.DragHandle() },
        containerColor = if (tab.isIncognito) OledPrivateBackground else MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = NovaSpacing.lg)
                    .padding(bottom = NovaSpacing.xl)
                    .testTag("browser_control_center_sheet"),
                verticalArrangement = Arrangement.spacedBy(NovaSpacing.md)
            ) {
                // Active Page Identity Header + Quick Nav Capsule
                Surface(
                    shape = BentoTileShape,
                    color = if (tab.isIncognito) OledPrivateSurface else MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(NovaSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(NovaSpacing.sm)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(NovaSpacing.sm)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (tab.isSecureHttps && tab.sslErrorMessage == null) {
                                    glass.successContainer
                                } else {
                                    glass.warningContainer
                                },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (tab.isSecureHttps && tab.sslErrorMessage == null) {
                                            Icons.Outlined.Lock
                                        } else {
                                            Icons.Outlined.WarningAmber
                                        },
                                        contentDescription = null,
                                        tint = if (tab.isSecureHttps && tab.sslErrorMessage == null) {
                                            glass.successColor
                                        } else {
                                            glass.warningColor
                                        },
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tab.title.ifBlank { host.ifBlank { "Current Page" } },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = buildString {
                                        if (tab.isIncognito) append("Private • ")
                                        append(host.ifBlank { tab.url })
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { onDismiss(); onGoBack() },
                                enabled = tab.canGoBack,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                            }
                            IconButton(
                                onClick = { onDismiss(); onGoForward() },
                                enabled = tab.canGoForward,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = "Forward")
                            }
                            IconButton(
                                onClick = { onDismiss(); onReloadOrStop() },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = if (tab.isLoading) Icons.Outlined.Close else Icons.Outlined.Refresh,
                                    contentDescription = if (tab.isLoading) "Stop" else "Reload"
                                )
                            }
                            IconButton(
                                onClick = { onDismiss(); onToggleBookmark() },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                    contentDescription = if (isBookmarked) "Remove Bookmark" else "Bookmark Page",
                                    tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            IconButton(
                                onClick = { onDismiss(); onGoHome() },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Outlined.Home, contentDescription = "Home")
                            }
                            IconButton(
                                onClick = { onDismiss(); onShare() },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Outlined.Share, contentDescription = "Share Webpage")
                            }
                        }
                    }
                }

                // Bento Quick Toggles (2x2 Grid)
                Text(
                    text = "Quick Controls",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = NovaSpacing.xs)
                )

                Column(verticalArrangement = Arrangement.spacedBy(NovaSpacing.sm)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(NovaSpacing.sm)
                    ) {
                        BentoQuickToggleCard(
                            title = "AdBlock",
                            subtitle = when {
                                !adBlockerEnabled -> "Off globally"
                                isSiteAdBlockExcepted -> "Paused on site"
                                tabBlockedTotal > 0 -> "$tabBlockedTotal blocked"
                                else -> "Shield Active"
                            },
                            icon = Icons.Outlined.Shield,
                            selected = isShieldActiveForSite,
                            onClick = { onToggleSiteAdBlockException(tab.url) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("control_center_adblock_toggle")
                        )
                        BentoQuickToggleCard(
                            title = if (tab.isDesktopMode) "Desktop Site" else "Mobile Site",
                            subtitle = if (tab.isDesktopMode) "Desktop layout on" else "Tap for desktop",
                            icon = Icons.Outlined.DesktopWindows,
                            selected = tab.isDesktopMode,
                            onClick = { onDismiss(); onToggleDesktopMode() },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("control_center_desktop_toggle")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(NovaSpacing.sm)
                    ) {
                        BentoQuickToggleCard(
                            title = "Reader Mode",
                            subtitle = if (tab.isReaderMode) "Reading view on" else "Clean article view",
                            icon = Icons.AutoMirrored.Outlined.MenuBook,
                            selected = tab.isReaderMode,
                            onClick = { onDismiss(); onToggleReaderMode() },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("control_center_reader_toggle")
                        )
                        BentoQuickToggleCard(
                            title = "Find in Page",
                            subtitle = "Search text on page",
                            icon = Icons.Outlined.FindInPage,
                            selected = false,
                            onClick = { onDismiss(); onOpenFindInPage() },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("control_center_find_toggle")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(NovaSpacing.sm)
                    ) {
                        BentoQuickToggleCard(
                            title = "New Tab",
                            subtitle = "Open normal tab",
                            icon = Icons.Outlined.Add,
                            selected = false,
                            onClick = { onDismiss(); onCreateNewTab(false) },
                            modifier = Modifier.weight(1f)
                        )
                        BentoQuickToggleCard(
                            title = "New Private Tab",
                            subtitle = "Isolated OLED mode",
                            icon = Icons.Outlined.VisibilityOff,
                            selected = tab.isIncognito,
                            onClick = { onDismiss(); onCreateNewTab(true) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Page Tools Bento Grid
                Text(
                    text = "Page & Power Tools",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = NovaSpacing.xs)
                )

                val refreshSubtitle = if (scheduledRefreshState?.enabled == true) {
                    if (scheduledRefreshState.pauseReason == ScheduledRefreshPauseReason.NONE) {
                        "Active • ${scheduledRefreshState.remainingSeconds}s"
                    } else {
                        "Paused"
                    }
                } else {
                    "Auto-reload timer"
                }

                val pageTools = listOf(
                    ControlCenterToolItem(
                        title = "Page Outline",
                        subtitle = "Insights & tables",
                        icon = Icons.Outlined.Insights,
                        onClick = { onDismiss(); onOpenPageIntelligence() }
                    ),
                    ControlCenterToolItem(
                        title = if (isTtsSpeaking) "Stop Audio" else "Read Aloud",
                        subtitle = if (isTtsSpeaking) "Speaking page" else "Listen to article",
                        icon = if (isTtsSpeaking) Icons.Outlined.Stop else Icons.Outlined.RecordVoiceOver,
                        onClick = {
                            onDismiss()
                            if (isTtsSpeaking) onStopReading() else onReadAloud()
                        }
                    ),
                    ControlCenterToolItem(
                        title = "Translate",
                        subtitle = if (tab.isTranslated) "Translated" else "Translate page",
                        icon = Icons.Outlined.Translate,
                        onClick = { onDismiss(); onOpenTranslate() }
                    ),
                    ControlCenterToolItem(
                        title = "Tab Timeline",
                        subtitle = "Back/forward tree",
                        icon = Icons.Outlined.Timeline,
                        onClick = { onDismiss(); onOpenTabTimeline() }
                    ),
                    ControlCenterToolItem(
                        title = "Save to Reading",
                        subtitle = "Read later offline",
                        icon = Icons.Outlined.BookmarkAdd,
                        onClick = { onDismiss(); onSaveToReadingList() }
                    ),
                    ControlCenterToolItem(
                        title = "Screenshot",
                        subtitle = "Full-page capture",
                        icon = Icons.Outlined.CameraAlt,
                        onClick = { onDismiss(); onCaptureFullScreenshot() }
                    ),
                    ControlCenterToolItem(
                        title = "Export PDF",
                        subtitle = "Save page document",
                        icon = Icons.Outlined.PictureAsPdf,
                        onClick = { onDismiss(); onExportPdf() }
                    ),
                    ControlCenterToolItem(
                        title = "Auto Refresh",
                        subtitle = refreshSubtitle,
                        icon = Icons.Outlined.Timer,
                        testTag = "menu_scheduled_refresh",
                        onClick = { onDismiss(); onOpenScheduledRefresh() }
                    ),
                    ControlCenterToolItem(
                        title = "Compare Pages",
                        subtitle = "Split-pane diff",
                        icon = Icons.Outlined.Compare,
                        testTag = "menu_compare_pages",
                        onClick = { onDismiss(); onOpenPageComparison() }
                    ),
                    ControlCenterToolItem(
                        title = "Web Automation",
                        subtitle = "Workflows & macros",
                        icon = Icons.Outlined.AutoAwesomeMotion,
                        testTag = "menu_web_automation",
                        onClick = { onDismiss(); onOpenAutomation() }
                    ),
                    ControlCenterToolItem(
                        title = "Clipboard",
                        subtitle = "Saved clips & URLs",
                        icon = Icons.Outlined.ContentPaste,
                        testTag = "menu_clipboard_manager",
                        onClick = { onDismiss(); onOpenClipboardManager() }
                    ),
                    ControlCenterToolItem(
                        title = "Image Search",
                        subtitle = "Reverse image lookup",
                        icon = Icons.Outlined.Image,
                        testTag = "menu_image_search",
                        onClick = { onDismiss(); onOpenImageSearch() }
                    ),
                    ControlCenterToolItem(
                        title = "Compatibility",
                        subtitle = "Per-site overrides",
                        icon = Icons.Outlined.Tune,
                        testTag = "menu_site_compatibility",
                        onClick = { onDismiss(); onOpenSiteCompatibility() }
                    ),
                    ControlCenterToolItem(
                        title = "Share QR",
                        subtitle = "Generate QR code",
                        icon = Icons.Outlined.QrCode2,
                        testTag = "menu_share_qr_code",
                        onClick = { onDismiss(); onOpenQrShare() }
                    ),
                    ControlCenterToolItem(
                        title = "Copy URL",
                        subtitle = "Copy active address",
                        icon = Icons.Outlined.ContentCopy,
                        onClick = { onDismiss(); onCopyUrl() }
                    )
                )

                Column(verticalArrangement = Arrangement.spacedBy(NovaSpacing.sm)) {
                    pageTools.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(NovaSpacing.sm)
                        ) {
                            pair.forEach { item ->
                                BentoActionTile(
                                    item = item,
                                    isIncognito = tab.isIncognito,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                // Library & Browser Destinations
                Text(
                    text = "Library & System",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = NovaSpacing.xs)
                )

                val libraryItems = listOf(
                    ControlCenterToolItem("Bookmarks", "Saved sites", Icons.Outlined.Bookmarks) { onDismiss(); onOpenBookmarks() },
                    ControlCenterToolItem("History", "Recent visits", Icons.Outlined.History) { onDismiss(); onOpenHistory() },
                    ControlCenterToolItem("Downloads", "Files & media", Icons.Outlined.Download) { onDismiss(); onOpenDownloads() },
                    ControlCenterToolItem("Reading List", "Saved articles", Icons.AutoMirrored.Outlined.MenuBook) { onDismiss(); onOpenReadingList() },
                    ControlCenterToolItem("Notes & Clips", "Highlights", Icons.Outlined.EditNote) { onDismiss(); onOpenNotes() },
                    ControlCenterToolItem("Security", "Shield & posture", Icons.Outlined.Shield) { onDismiss(); onOpenSecurityDashboard() },
                    ControlCenterToolItem("Settings", "Preferences", Icons.Outlined.Settings) { onDismiss(); onOpenSettings() },
                    ControlCenterToolItem("Diagnostics", "Health & logs", Icons.Outlined.BugReport) { onDismiss(); onOpenDiagnostics() }
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(NovaSpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(NovaSpacing.sm)
                ) {
                    libraryItems.forEach { item ->
                        Surface(
                            onClick = item.onClick,
                            shape = RoundedCornerShape(16.dp),
                            color = if (tab.isIncognito) OledPrivateSurface else MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Medium,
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

private data class ControlCenterToolItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val testTag: String? = null,
    val onClick: () -> Unit
)

@Composable
private fun BentoQuickToggleCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = BentoTileShape,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        contentColor = if (selected) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        border = BorderStroke(
            1.dp,
            if (selected) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            }
        ),
        tonalElevation = if (selected) NovaElevation.level2 else NovaElevation.level0,
        modifier = modifier.heightIn(min = 64.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = if (selected) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainer
                },
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun BentoActionTile(
    item: ControlCenterToolItem,
    isIncognito: Boolean,
    modifier: Modifier = Modifier
) {
    val taggedModifier = if (item.testTag != null) modifier.testTag(item.testTag) else modifier
    Surface(
        onClick = item.onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (isIncognito) OledPrivateSurface else MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = taggedModifier.heightIn(min = 56.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(PaddingValues(horizontal = 12.dp, vertical = 10.dp)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = item.icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
