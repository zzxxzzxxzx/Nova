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
 * Neutral app-wide canvas for secondary screens (Settings, Bookmarks, History, Downloads, Diagnostics, etc.)
 * and browser container behind opaque WebViews, preserving clean Light Glass & Dark AMOLED separation
 * without leaking Homepage custom wallpaper onto unrelated screens.
 */
@Composable
fun NovaGlassBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val glass = LocalNovaGlass.current
    val backgroundBrush = when {
        glass.isIncognito -> Brush.verticalGradient(
            colors = listOf(
                Color(0xFF0A0816),
                Color(0xFF130F26),
                Color(0xFF07060F)
            )
        )
        glass.isDark -> Brush.verticalGradient(
            colors = listOf(
                Color(0xFF05070D),
                Color(0xFF0B111E),
                Color(0xFF06080F)
            )
        )
        else -> Brush.linearGradient(
            colors = listOf(
                Color(0xFFF2F6FC),
                Color(0xFFE9F1FA),
                Color(0xFFF6F9FE)
            ),
            start = Offset(0f, 0f),
            end = Offset(900f, 1600f)
        )
    }

    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(backgroundBrush)
        ) {
            content()
        }
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    elevated: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val glass = LocalNovaGlass.current
    val bgColor = if (elevated) glass.glassSurfaceElevated else glass.glassSurface

    // Shadow omitted on translucent glass surfaces because HWUI shadow geometry tessellates
    // into polygonal halos visible behind circular and pill-shaped glass containers.
    val cardModifier = modifier.clip(shape)

    Surface(
        modifier = if (onClick != null) cardModifier.clickable(onClick = onClick) else cardModifier,
        shape = shape,
        color = bgColor,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, glass.glassBorder),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Box(content = content)
    }
}

@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    tint: Color = MaterialTheme.colorScheme.onSurface
) {
    val glass = LocalNovaGlass.current
    Surface(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = glass.glassSurfaceElevated,
        contentColor = tint,
        border = BorderStroke(1.dp, glass.glassBorder),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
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
    accent: Color = LocalNovaGlass.current.accent
) {
    val isIncognito = LocalNovaGlass.current.isIncognito
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val radius = minOf(w, h) * 0.45f
        val center = Offset(w / 2f, h / 2f)

        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(
                    accent.copy(alpha = 0.25f),
                    accent.copy(alpha = 0.08f)
                )
            ),
            radius = radius * 1.08f,
            center = center
        )
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(
                    accent,
                    if (isIncognito) Color(0xFF7C3AED) else Color(0xFF38BDF8)
                )
            ),
            radius = radius * 0.88f,
            center = center
        )

        val strokeWidth = w * 0.095f
        val leftX = center.x - radius * 0.32f
        val rightX = center.x + radius * 0.32f
        val topY = center.y - radius * 0.34f
        val bottomY = center.y + radius * 0.34f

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
            color = Color.White.copy(alpha = 0.92f),
            radius = w * 0.055f,
            center = Offset(center.x + radius * 0.62f, center.y - radius * 0.62f)
        )
    }
}
