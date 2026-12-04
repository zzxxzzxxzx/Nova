package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FindInPage
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.browser.BrowserUrlUtils
import com.example.browser.ScheduledRefreshPauseReason
import com.example.browser.ScheduledRefreshTabState
import com.example.browser.TabSession
import com.example.data.db.BrowserProfileEntity
import com.example.data.settings.BrowserSettings
import com.example.data.settings.ToolbarAction
import com.example.data.settings.ToolbarLayoutStyle
import com.example.security.SecurityCheckStatus
import com.example.ui.theme.LocalNovaGlass
import com.example.ui.theme.NovaChromeTokens
import com.example.ui.theme.NovaElevation
import com.example.ui.theme.NovaMotion
import com.example.ui.theme.NovaSpacing
import com.example.ui.theme.blendSiteTint
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Lightweight, allocation-free extractor that resolves an active page's accent tint
 * from `<meta name="theme-color">` first, falling back to a sampled favicon dominant tone.
 */
object SiteChromeColorExtractor {

    fun resolveSiteColor(themeColorArgb: Int?, favicon: Bitmap?): Color? {
        if (themeColorArgb != null) {
            val alpha = android.graphics.Color.alpha(themeColorArgb)
            if (alpha >= 128) {
                return Color(themeColorArgb).copy(alpha = 1f)
            }
        }
        return extractDominantFaviconColor(favicon)
    }

    private fun extractDominantFaviconColor(bitmap: Bitmap?): Color? {
        if (bitmap == null || bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) {
            return null
        }
        return runCatching {
            val cols = min(8, bitmap.width)
            val rows = min(8, bitmap.height)
            val stepX = max(1, bitmap.width / cols)
            val stepY = max(1, bitmap.height / rows)

            var rSum = 0.0
            var gSum = 0.0
            var bSum = 0.0
            var weightSum = 0.0

            var y = stepY / 2
            while (y < bitmap.height) {
                var x = stepX / 2
                while (x < bitmap.width) {
                    val pixel = bitmap.getPixel(x, y)
                    val a = android.graphics.Color.alpha(pixel)
                    if (a >= 180) {
                        val r = android.graphics.Color.red(pixel)
                        val g = android.graphics.Color.green(pixel)
                        val b = android.graphics.Color.blue(pixel)
                        val maxC = max(r, max(g, b))
                        val minC = min(r, min(g, b))
                        val saturation = if (maxC == 0) 0f else (maxC - minC).toFloat() / maxC.toFloat()
                        val brightness = maxC / 255f
                        // Skip near-pure white, near-pure black, and dull neutral grays
                        if (saturation >= 0.22f && brightness in 0.16f..0.95f) {
                            val w = (saturation * saturation + 0.25f).toDouble()
                            rSum += r * w
                            gSum += g * w
                            bSum += b * w
                            weightSum += w
                        }
                    }
                    x += stepX
                }
                y += stepY
            }

            if (weightSum <= 0.0) null else Color(
                red = (rSum / weightSum).toInt().coerceIn(0, 255),
                green = (gSum / weightSum).toInt().coerceIn(0, 255),
                blue = (bSum / weightSum).toInt().coerceIn(0, 255)
            )
        }.getOrNull()
    }
}

/**
 * State holder managing scroll-driven collapse/expand hysteresis for [NovaGestureOmnibox].
 */
@Stable
class OmniboxScrollState(initialCollapsed: Boolean = false) {
    var isCollapsed by mutableStateOf(initialCollapsed)
        private set

    private var accumulatedDeltaY: Int = 0

    fun onWebViewScroll(scrollY: Int, oldScrollY: Int, maxScrollY: Int) {
        val dy = scrollY - oldScrollY
        if (dy == 0) return

        // Always keep chrome expanded at top or bottom of the page
        val atTop = scrollY <= NovaChromeTokens.TopZonePx
        val atBottom = maxScrollY > NovaChromeTokens.TopZonePx &&
            scrollY >= (maxScrollY - NovaChromeTokens.TopZonePx)
        if (atTop || atBottom) {
            if (isCollapsed) isCollapsed = false
            accumulatedDeltaY = 0
            return
        }

        // Reset hysteresis accumulator when scroll direction reverses
        if ((dy > 0 && accumulatedDeltaY < 0) || (dy < 0 && accumulatedDeltaY > 0)) {
            accumulatedDeltaY = 0
        }
        accumulatedDeltaY += dy

        if (!isCollapsed && accumulatedDeltaY >= NovaChromeTokens.ScrollCollapseDeltaPx) {
            isCollapsed = true
            accumulatedDeltaY = 0
        } else if (isCollapsed && accumulatedDeltaY <= -NovaChromeTokens.ScrollExpandDeltaPx) {
            isCollapsed = false
            accumulatedDeltaY = 0
        }
    }

    fun expand() {
        isCollapsed = false
        accumulatedDeltaY = 0
    }
}

@Composable
fun rememberOmniboxScrollState(tabId: String): OmniboxScrollState {
    return remember(tabId) { OmniboxScrollState(initialCollapsed = false) }
}

private enum class OmniboxDragAxis {
    NONE,
    HORIZONTAL,
    VERTICAL
}

/**
 * NOVA UI 3.0 Gesture-First Floating Omnibox.
 *
 * Capabilities:
 * - Dynamic scroll collapse (`56.dp` expanded pill <-> `28.dp` floating status pill).
 * - Horizontal drag to preview & switch adjacent tabs within the active isolated session (Normal or Private).
 * - Vertical pull (upward when bottom-anchored, downward when top-anchored) to launch Tab Overview.
 * - Dynamic site-tinted chrome (8–12% tonal blend from `<meta name="theme-color">` or favicon color).
 * - Preserves all NOVA test tags, customizable toolbar actions, split-bar mode, and 48dp touch targets.
 */
@Composable
fun NovaGestureOmnibox(
    tab: TabSession,
    sessionTabs: List<TabSession>,
    tabCount: Int,
    isCollapsed: Boolean,
    isBottomAnchored: Boolean,
    isBookmarked: Boolean,
    siteThemeColor: Color?,
    settings: BrowserSettings,
    activeProfile: BrowserProfileEntity?,
    scheduledRefreshState: ScheduledRefreshTabState?,
    animationsEnabled: Boolean,
    compactHeight: Boolean,
    onExpand: () -> Unit,
    onFocusAddressBar: () -> Unit,
    onOpenSecurityInfo: () -> Unit,
    onGoBack: () -> Unit,
    onGoForward: () -> Unit,
    onGoHome: () -> Unit,
    onReloadOrStop: () -> Unit,
    onToggleReaderMode: () -> Unit,
    onVoiceControl: () -> Unit,
    onToggleBookmark: () -> Unit,
    onShare: () -> Unit,
    onOpenTabTimeline: () -> Unit,
    onToggleDesktopMode: () -> Unit,
    onOpenFindInPage: () -> Unit,
    onOpenTranslate: () -> Unit,
    onCreateNewTab: (Boolean) -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenScheduledRefresh: () -> Unit,
    onOpenTabOverview: () -> Unit,
    onSwitchToTab: (String) -> Unit,
    onOpenOverflowMenu: () -> Unit,
    overflowMenuContent: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalNovaGlass.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current

    // Strictly enforce Normal vs. Private session isolation for horizontal tab switching
    val isolatedSessionTabs = remember(sessionTabs, tab.isIncognito) {
        sessionTabs.filter { it.isIncognito == tab.isIncognito }
    }
    val currentTabsState by rememberUpdatedState(isolatedSessionTabs)
    val currentTabIdState by rememberUpdatedState(tab.id)
    val currentOnSwitchToTab by rememberUpdatedState(onSwitchToTab)
    val currentOnOpenTabOverview by rememberUpdatedState(onOpenTabOverview)

    val swipeTabThresholdPx = with(density) { NovaChromeTokens.SwipeTabThreshold.toPx() }
    val swipeDrawerThresholdPx = with(density) { NovaChromeTokens.SwipeDrawerThreshold.toPx() }
    val dragAxisSlopPx = with(density) { NovaChromeTokens.DragAxisSlop.toPx() }
    val maxHorizontalShiftPx = with(density) { 26.dp.toPx() }
    val maxVerticalShiftPx = with(density) { 18.dp.toPx() }

    var activeDragAxis by remember { mutableStateOf(OmniboxDragAxis.NONE) }
    var rawDragX by remember { mutableFloatStateOf(0f) }
    var rawDragY by remember { mutableFloatStateOf(0f) }
    var hapticTriggeredForDrag by remember { mutableStateOf(false) }

    val currentIndex = remember(isolatedSessionTabs, tab.id) {
        isolatedSessionTabs.indexOfFirst { it.id == tab.id }
    }
    val previewTargetTab: TabSession? = remember(activeDragAxis, rawDragX, currentIndex, isolatedSessionTabs) {
        if (activeDragAxis != OmniboxDragAxis.HORIZONTAL || currentIndex < 0) {
            null
        } else if (rawDragX > dragAxisSlopPx) {
            isolatedSessionTabs.getOrNull(currentIndex - 1)
        } else if (rawDragX < -dragAxisSlopPx) {
            isolatedSessionTabs.getOrNull(currentIndex + 1)
        } else {
            null
        }
    }
    val isHorizontalCommitReady = activeDragAxis == OmniboxDragAxis.HORIZONTAL &&
        previewTargetTab != null &&
        abs(rawDragX) >= swipeTabThresholdPx

    val isVerticalPullActive = activeDragAxis == OmniboxDragAxis.VERTICAL &&
        ((isBottomAnchored && rawDragY < -dragAxisSlopPx) || (!isBottomAnchored && rawDragY > dragAxisSlopPx))
    val isVerticalCommitReady = activeDragAxis == OmniboxDragAxis.VERTICAL &&
        ((isBottomAnchored && rawDragY <= -swipeDrawerThresholdPx) ||
            (!isBottomAnchored && rawDragY >= swipeDrawerThresholdPx))

    val targetTranslationX = when {
        !animationsEnabled || activeDragAxis != OmniboxDragAxis.HORIZONTAL -> 0f
        previewTargetTab != null -> (rawDragX * 0.28f).coerceIn(-maxHorizontalShiftPx, maxHorizontalShiftPx)
        else -> (rawDragX * 0.08f).coerceIn(-maxHorizontalShiftPx * 0.35f, maxHorizontalShiftPx * 0.35f)
    }
    val targetTranslationY = when {
        !animationsEnabled || !isVerticalPullActive -> 0f
        isBottomAnchored -> (rawDragY * 0.26f).coerceIn(-maxVerticalShiftPx, 0f)
        else -> (rawDragY * 0.26f).coerceIn(0f, maxVerticalShiftPx)
    }
    val animatedTranslationX by animateFloatAsState(
        targetValue = targetTranslationX,
        animationSpec = NovaMotion.fastSpec(animationsEnabled && activeDragAxis == OmniboxDragAxis.NONE),
        label = "omnibox_drag_tx"
    )
    val animatedTranslationY by animateFloatAsState(
        targetValue = targetTranslationY,
        animationSpec = NovaMotion.fastSpec(animationsEnabled && activeDragAxis == OmniboxDragAxis.NONE),
        label = "omnibox_drag_ty"
    )

    val targetPillContainer = blendSiteTint(
        baseSurface = MaterialTheme.colorScheme.surfaceContainerHigh,
        siteColor = siteThemeColor,
        isDark = glass.isDark,
        isIncognito = tab.isIncognito
    )
    val pillContainerColor by animateColorAsState(
        targetValue = targetPillContainer,
        animationSpec = NovaMotion.fastSpec(animationsEnabled),
        label = "omnibox_pill_color"
    )

    val targetBorderColor = blendSiteTint(
        baseSurface = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f),
        siteColor = siteThemeColor,
        isDark = glass.isDark,
        isIncognito = tab.isIncognito
    )
    val pillBorderColor by animateColorAsState(
        targetValue = targetBorderColor,
        animationSpec = NovaMotion.fastSpec(animationsEnabled),
        label = "omnibox_border_color"
    )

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
    val displayHost = remember(tab.url) {
        BrowserUrlUtils.extractDisplayHost(tab.url).ifBlank { tab.url }
    }

    val gestureModifier = Modifier.pointerInput(isBottomAnchored) {
        detectDragGestures(
            onDragStart = {
                activeDragAxis = OmniboxDragAxis.NONE
                rawDragX = 0f
                rawDragY = 0f
                hapticTriggeredForDrag = false
            },
            onDragCancel = {
                activeDragAxis = OmniboxDragAxis.NONE
                rawDragX = 0f
                rawDragY = 0f
                hapticTriggeredForDrag = false
            },
            onDragEnd = {
                val tabsNow = currentTabsState
                val idxNow = tabsNow.indexOfFirst { it.id == currentTabIdState }
                when (activeDragAxis) {
                    OmniboxDragAxis.HORIZONTAL -> {
                        if (idxNow >= 0 && abs(rawDragX) >= swipeTabThresholdPx) {
                            val target = if (rawDragX > 0f) {
                                tabsNow.getOrNull(idxNow - 1)
                            } else {
                                tabsNow.getOrNull(idxNow + 1)
                            }
                            if (target != null && target.id != currentTabIdState) {
                                currentOnSwitchToTab(target.id)
                            }
                        }
                    }
                    OmniboxDragAxis.VERTICAL -> {
                        val openDrawer = (isBottomAnchored && rawDragY <= -swipeDrawerThresholdPx) ||
                            (!isBottomAnchored && rawDragY >= swipeDrawerThresholdPx)
                        if (openDrawer) {
                            currentOnOpenTabOverview()
                        }
                    }
                    OmniboxDragAxis.NONE -> Unit
                }
                activeDragAxis = OmniboxDragAxis.NONE
                rawDragX = 0f
                rawDragY = 0f
                hapticTriggeredForDrag = false
            },
            onDrag = { change, dragAmount ->
                rawDragX += dragAmount.x
                rawDragY += dragAmount.y

                if (activeDragAxis == OmniboxDragAxis.NONE) {
                    val absX = abs(rawDragX)
                    val absY = abs(rawDragY)
                    if (absX > dragAxisSlopPx || absY > dragAxisSlopPx) {
                        activeDragAxis = if (absX >= absY) {
                            OmniboxDragAxis.HORIZONTAL
                        } else {
                            OmniboxDragAxis.VERTICAL
                        }
                    }
                }

                if (activeDragAxis != OmniboxDragAxis.NONE) {
                    change.consume()
                }

                val tabsNow = currentTabsState
                val idxNow = tabsNow.indexOfFirst { it.id == currentTabIdState }
                val crossedThreshold = when (activeDragAxis) {
                    OmniboxDragAxis.HORIZONTAL -> {
                        val hasAdjacent = if (rawDragX > 0f) idxNow > 0 else idxNow in 0 until tabsNow.lastIndex
                        hasAdjacent && abs(rawDragX) >= swipeTabThresholdPx
                    }
                    OmniboxDragAxis.VERTICAL -> {
                        (isBottomAnchored && rawDragY <= -swipeDrawerThresholdPx) ||
                            (!isBottomAnchored && rawDragY >= swipeDrawerThresholdPx)
                    }
                    OmniboxDragAxis.NONE -> false
                }
                if (crossedThreshold && !hapticTriggeredForDrag) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    hapticTriggeredForDrag = true
                } else if (!crossedThreshold && hapticTriggeredForDrag) {
                    hapticTriggeredForDrag = false
                }
            }
        )
    }

    val gesturePreviewOverlay: @Composable () -> Unit = {
        val showPreview = previewTargetTab != null || isVerticalPullActive
        AnimatedVisibility(
            visible = showPreview,
            enter = if (animationsEnabled) {
                fadeIn(NovaMotion.fastSpec(true)) + slideInVertically(NovaMotion.fastSpec(true)) {
                    if (isBottomAnchored) it / 2 else -it / 2
                }
            } else {
                fadeIn(NovaMotion.fastSpec(false))
            },
            exit = if (animationsEnabled) {
                fadeOut(NovaMotion.fastSpec(true)) + slideOutVertically(NovaMotion.fastSpec(true)) {
                    if (isBottomAnchored) it / 2 else -it / 2
                }
            } else {
                fadeOut(NovaMotion.fastSpec(false))
            }
        ) {
            if (previewTargetTab != null) {
                AdjacentTabGesturePreviewChip(
                    targetTab = previewTargetTab,
                    isPrevious = rawDragX > 0f,
                    isCommitReady = isHorizontalCommitReady,
                    modifier = Modifier.padding(
                        bottom = if (isBottomAnchored) NovaSpacing.xs else 0.dp,
                        top = if (!isBottomAnchored) NovaSpacing.xs else 0.dp
                    )
                )
            } else if (isVerticalPullActive) {
                TabDrawerGestureHintChip(
                    tabCount = tabCount,
                    isIncognito = tab.isIncognito,
                    isCommitReady = isVerticalCommitReady,
                    isBottomAnchored = isBottomAnchored,
                    modifier = Modifier.padding(
                        bottom = if (isBottomAnchored) NovaSpacing.xs else 0.dp,
                        top = if (!isBottomAnchored) NovaSpacing.xs else 0.dp
                    )
                )
            }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (isBottomAnchored) {
            gesturePreviewOverlay()
        }

        AnimatedContent(
            targetState = isCollapsed,
            transitionSpec = {
                if (!animationsEnabled) {
                    fadeIn(NovaMotion.fastSpec(false)) togetherWith fadeOut(NovaMotion.fastSpec(false))
                } else {
                    (fadeIn(NovaMotion.fastSpec(true)) + scaleIn(
                        initialScale = 0.94f,
                        animationSpec = NovaMotion.fastSpec(true)
                    )) togetherWith (fadeOut(NovaMotion.fastSpec(true)) + scaleOut(
                        targetScale = 0.94f,
                        animationSpec = NovaMotion.fastSpec(true)
                    ))
                }
            },
            contentAlignment = Alignment.Center,
            label = "nova_omnibox_collapse_transition"
        ) { collapsed ->
            if (collapsed) {
                // Collapsed 28.dp visual capsule wrapped in a 48.dp minimum touch target
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .graphicsLayer {
                            translationX = animatedTranslationX
                            translationY = animatedTranslationY
                        }
                        .then(gestureModifier)
                        .clickable(onClick = onExpand)
                        .padding(horizontal = NovaChromeTokens.OmniboxHorizontalMargin, vertical = 4.dp)
                        .testTag("address_bar_pill"),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        color = pillContainerColor,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        border = BorderStroke(1.dp, pillBorderColor),
                        tonalElevation = NovaElevation.level2,
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .height(NovaChromeTokens.CollapsedOmniboxHeight)
                            .widthIn(min = 148.dp, max = NovaChromeTokens.CollapsedPillMaxWidth)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = securityIcon,
                                    contentDescription = "Site security status",
                                    tint = securityIconTint,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = displayHost,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (tab.isIncognito) {
                                    Icon(
                                        imageVector = Icons.Outlined.VisibilityOff,
                                        contentDescription = "Private tab",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                            if (tab.isLoading) {
                                LinearProgressIndicator(
                                    progress = { (tab.progress / 100f).coerceIn(0.05f, 1f) },
                                    color = MaterialTheme.colorScheme.primary,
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
                }
            } else {
                val orderedEnabledActions = remember(settings.toolbarActionOrder, settings.toolbarActions) {
                    settings.toolbarActionOrder.filter { it in settings.toolbarActions }
                }
                val isSplitBar = settings.toolbarLayoutStyle == ToolbarLayoutStyle.SPLIT_BAR && !compactHeight
                val splitBarActions = remember(orderedEnabledActions, isSplitBar) {
                    if (isSplitBar) orderedEnabledActions.take(settings.toolbarLayoutStyle.maxQuickActions) else emptyList()
                }
                val pillShape = if (isSplitBar) RoundedCornerShape(26.dp) else CircleShape

                Surface(
                    shape = pillShape,
                    color = pillContainerColor,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    border = BorderStroke(1.dp, pillBorderColor),
                    tonalElevation = NovaElevation.level2,
                    shadowElevation = 3.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = NovaChromeTokens.OmniboxMaxWidth)
                        .padding(
                            horizontal = NovaChromeTokens.OmniboxHorizontalMargin,
                            vertical = 6.dp
                        )
                        .graphicsLayer {
                            translationX = animatedTranslationX
                            translationY = animatedTranslationY
                        }
                        .then(gestureModifier)
                ) {
                    Column {
                        if (isBottomAnchored && !compactHeight) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(28.dp)
                                        .height(2.5.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.24f))
                                )
                            }
                        }

                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = NovaChromeTokens.ExpandedOmniboxHeight)
                        ) {
                            val showInlineBack = !isSplitBar && maxWidth >= 340.dp
                            val maxQuickActions = when {
                                isSplitBar -> 0
                                compactHeight || maxWidth < 360.dp -> minOf(1, settings.toolbarLayoutStyle.maxQuickActions)
                                else -> settings.toolbarLayoutStyle.maxQuickActions
                            }
                            val inlineActions = orderedEnabledActions.take(maxQuickActions)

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
                                        .widthIn(min = 96.dp)
                                        .clip(MaterialTheme.shapes.medium)
                                        .clickable(onClick = onFocusAddressBar)
                                        .padding(horizontal = 6.dp, vertical = 6.dp)
                                        .testTag("address_bar_pill")
                                ) {
                                    Text(
                                        text = displayHost,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (tab.isIncognito || tab.isDesktopMode || tab.isReaderMode ||
                                        (activeProfile != null && !activeProfile.isDefault)
                                    ) {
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
                                        onShare = onShare,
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
                                        onClick = onOpenOverflowMenu,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("browser_more_button")
                                    ) {
                                        Icon(
                                            Icons.Outlined.MoreVert,
                                            contentDescription = "Browser menu",
                                            modifier = Modifier.size(21.dp)
                                        )
                                    }
                                    overflowMenuContent()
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
                                    Icon(
                                        Icons.AutoMirrored.Outlined.ArrowBack,
                                        contentDescription = "Back",
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                IconButton(
                                    onClick = onGoForward,
                                    enabled = tab.canGoForward,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Outlined.ArrowForward,
                                        contentDescription = "Forward",
                                        modifier = Modifier.size(20.dp)
                                    )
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
                                        onShare = onShare,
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

        if (!isBottomAnchored) {
            gesturePreviewOverlay()
        }
    }
}

@Composable
private fun AdjacentTabGesturePreviewChip(
    targetTab: TabSession,
    isPrevious: Boolean,
    isCommitReady: Boolean,
    modifier: Modifier = Modifier
) {
    val containerColor = if (isCommitReady) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHighest
    }
    val contentColor = if (isCommitReady) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val label = remember(targetTab.title, targetTab.url, targetTab.isHomePage, targetTab.isIncognito) {
        when {
            targetTab.isHomePage && targetTab.isIncognito -> "Private Home"
            targetTab.isHomePage -> "NOVA Home"
            targetTab.title.isNotBlank() -> targetTab.title
            else -> BrowserUrlUtils.extractDisplayHost(targetTab.url).ifBlank { "Tab" }
        }
    }

    Surface(
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor,
        border = BorderStroke(
            width = 1.dp,
            color = if (isCommitReady) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
            else MaterialTheme.colorScheme.outlineVariant
        ),
        tonalElevation = NovaElevation.level3,
        shadowElevation = 4.dp,
        modifier = modifier
            .widthIn(max = 280.dp)
            .testTag("omnibox_tab_swipe_preview")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (isPrevious) {
                Icon(
                    imageVector = Icons.Outlined.ChevronLeft,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }

            val favicon = targetTab.favicon
            if (favicon != null && !favicon.isRecycled) {
                Image(
                    bitmap = favicon.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                )
            } else {
                Icon(
                    imageVector = if (targetTab.isIncognito) Icons.Outlined.VisibilityOff else Icons.Outlined.Public,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp)
                )
            }

            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (isCommitReady) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )

            if (!isPrevious) {
                Icon(
                    imageVector = Icons.Outlined.ChevronRight,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun TabDrawerGestureHintChip(
    tabCount: Int,
    isIncognito: Boolean,
    isCommitReady: Boolean,
    isBottomAnchored: Boolean,
    modifier: Modifier = Modifier
) {
    val containerColor = if (isCommitReady) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHighest
    }
    val contentColor = if (isCommitReady) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val sessionLabel = if (isIncognito) "Private Tabs" else "Tabs"
    val hintText = if (isCommitReady) {
        "Release for $sessionLabel ($tabCount)"
    } else if (isBottomAnchored) {
        "Pull up for $sessionLabel"
    } else {
        "Pull down for $sessionLabel"
    }

    Surface(
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor,
        border = BorderStroke(
            width = 1.dp,
            color = if (isCommitReady) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
            else MaterialTheme.colorScheme.outlineVariant
        ),
        tonalElevation = NovaElevation.level3,
        shadowElevation = 4.dp,
        modifier = modifier.testTag("omnibox_drawer_swipe_hint")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Layers,
                contentDescription = null,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = hintText,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isCommitReady) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@Composable
internal fun ToolbarQuickActionButton(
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
