package com.example.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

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

/**
 * Material 3 circular tonal icon button with guaranteed >= 48.dp touch target via M3 semantics.
 */
@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    tint: Color = MaterialTheme.colorScheme.onSurface
) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(size)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = tint,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        tonalElevation = NovaElevation.level1,
        shadowElevation = NovaElevation.level0
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun NovaOrbLogo(
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    accent: Color = MaterialTheme.colorScheme.primary
) {
    val isIncognito = LocalNovaGlass.current.isIncognito
    val secondaryTone = if (isIncognito) Color(0xFF7C3AED) else Color(0xFF38BDF8)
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
