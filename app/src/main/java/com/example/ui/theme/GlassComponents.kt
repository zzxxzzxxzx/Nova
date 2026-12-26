package com.example.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.remember
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val PressEase = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)

@Composable
private fun rememberPressScale(source: MutableInteractionSource): Float {
    val pressed by source.collectIsPressedAsState()
    val animate = NovaMotion.rememberAnimationsEnabled()
    val scale by animateFloatAsState(
        targetValue = if (pressed && animate) 0.97f else 1f,
        animationSpec = tween(durationMillis = if (animate) 140 else 0, easing = PressEase),
        label = "nova_press_scale"
    )
    return scale
}

/** Clickable with a subtle 0.97 press scale so pressable surfaces feel responsive. */
fun Modifier.novaClickable(enabled: Boolean = true, onClick: () -> Unit): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val scale = rememberPressScale(source)
    this
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .clickable(interactionSource = source, indication = LocalIndication.current, enabled = enabled, onClick = onClick)
}

/** Toggleable (Role.Switch) variant with press scale, announces checked state to TalkBack. */
fun Modifier.novaToggleable(checked: Boolean, enabled: Boolean = true, onToggle: () -> Unit): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val scale = rememberPressScale(source)
    this
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .toggleable(
            value = checked,
            interactionSource = source,
            indication = LocalIndication.current,
            enabled = enabled,
            role = Role.Switch,
            onValueChange = { onToggle() }
        )
}

/**
 * Measured height of the floating bottom chrome (omnibox / home dock / find bar), so snackbars
 * and the media mini player stack above it instead of guessing fixed dp offsets.
 */
@Stable
class BottomChromeState {
    var heightPx by mutableIntStateOf(0)
}

val LocalBottomChrome = staticCompositionLocalOf { BottomChromeState() }

@Composable
fun Modifier.reportBottomChrome(): Modifier {
    val state = LocalBottomChrome.current
    DisposableEffect(state) { onDispose { state.heightPx = 0 } }
    return this.onSizeChanged { state.heightPx = it.height }
}

/** Height of the reported bottom chrome. Pass subtractNavBar when the parent already applies nav insets. */
@Composable
fun rememberBottomChromeInset(subtractNavBar: Boolean): Dp {
    val state = LocalBottomChrome.current
    val density = LocalDensity.current
    val navPx = if (subtractNavBar) WindowInsets.navigationBars.getBottom(density) else 0
    return with(density) { (state.heightPx - navPx).coerceAtLeast(0).toDp() }
}

/**
 * Clean Material 3 neutral background canvas for screens and WebView host containers.
 * Replaces legacy gradient backgrounds with MaterialTheme.colorScheme.background.
 */
@Composable
fun NovaGlassBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            content()
        }
    }
}

/**
 * Material 3 tonal surface container (backwards-compatible wrapper for existing screens).
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    elevated: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val containerColor = if (elevated) {
        MaterialTheme.colorScheme.surfaceContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f)
    val cardModifier = modifier.clip(shape)

    Surface(
        modifier = if (onClick != null) cardModifier.clickable(onClick = onClick) else cardModifier,
        shape = shape,
        color = containerColor,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = if (elevated) NovaElevation.level1 else NovaElevation.level0,
        shadowElevation = NovaElevation.level0
    ) {
        Box(content = content)
    }
}

@Composable
fun NovaOrbLogo(
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    accent: Color = MaterialTheme.colorScheme.primary
) {
    val isIncognito = LocalNovaGlass.current.isIncognito
    val secondaryTone = if (isIncognito) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val radius = minOf(w, h) * 0.44f
        val center = Offset(w / 2f, h / 2f)

        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(accent, secondaryTone)
            ),
            radius = radius,
            center = center
        )

        val strokeWidth = w * 0.095f
        val leftX = center.x - radius * 0.34f
        val rightX = center.x + radius * 0.34f
        val topY = center.y - radius * 0.36f
        val bottomY = center.y + radius * 0.36f

        val nPath = Path().apply {
            moveTo(leftX, bottomY)
            lineTo(leftX, topY)
            lineTo(rightX, bottomY)
            lineTo(rightX, topY)
        }
        drawPath(
            path = nPath,
            color = Color.White,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
        )

        drawCircle(
            color = Color.White.copy(alpha = 0.94f),
            radius = w * 0.055f,
            center = Offset(center.x + radius * 0.62f, center.y - radius * 0.62f)
        )
    }
}
