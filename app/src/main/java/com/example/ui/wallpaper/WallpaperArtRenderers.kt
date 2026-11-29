package com.example.ui.wallpaper

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun VectorWallpaperCanvas(
    artStyle: WallpaperArtStyle,
    palette: List<Color>,
    variant: Int,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        when (artStyle) {
            WallpaperArtStyle.DRAWABLE -> drawRect(brush = Brush.verticalGradient(palette.take(2)))
            WallpaperArtStyle.MINIMAL_ZEN -> drawMinimalZen(palette, variant)
            WallpaperArtStyle.ABSTRACT_RIBBONS -> drawAbstractRibbons(palette, variant)
            WallpaperArtStyle.NATURE_CANOPY -> drawNatureCanopy(palette, variant)
            WallpaperArtStyle.LANDSCAPE_HORIZON -> drawLandscapeHorizon(palette, variant)
            WallpaperArtStyle.COASTAL_OCEAN -> drawCoastalOcean(palette, variant)
            WallpaperArtStyle.ALPINE_MOUNTAINS -> drawAlpineMountains(palette, variant)
            WallpaperArtStyle.ARCHITECTURAL_ATRIUM -> drawArchitecturalAtrium(palette, variant)
            WallpaperArtStyle.MESH_GRADIENT -> drawMeshGradient(palette, variant)
            WallpaperArtStyle.AMOLED_VOID -> drawAmoledVoid(palette, variant)
            WallpaperArtStyle.GEOMETRIC_PRISM -> drawGeometricPrism(palette, variant)
            WallpaperArtStyle.ARTISTIC_STROKES -> drawArtisticStrokes(palette, variant)
            WallpaperArtStyle.PASTEL_CLOUDWASH -> drawPastelCloudwash(palette, variant)
            WallpaperArtStyle.FUTURISTIC_CYBER -> drawFuturisticCyber(palette, variant)
            WallpaperArtStyle.COSMIC_SPACE -> drawCosmicSpace(palette, variant)
            WallpaperArtStyle.SURFACE_TEXTURE -> drawSurfaceTexture(palette, variant)
            WallpaperArtStyle.MONOCHROME_NOIR -> drawMonochromeNoir(palette, variant)
            WallpaperArtStyle.JAPANESE_UKIYO -> drawJapaneseUkiyo(palette, variant)
            WallpaperArtStyle.URBAN_SKYLINE -> drawUrbanSkyline(palette, variant)
        }
    }
}

private fun DrawScope.drawMinimalZen(palette: List<Color>, v: Int) {
    val w = size.width
    val h = size.height
    drawRect(brush = Brush.verticalGradient(palette.take(2)))
    val accent = palette.last()
    when (v) {
        0 -> {
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(accent.copy(alpha = 0.24f), Color.Transparent),
                    center = Offset(w * 0.5f, h * 0.34f),
                    radius = w * 0.65f
                ),
                center = Offset(w * 0.5f, h * 0.34f),
                radius = w * 0.65f
            )
        }
        1 -> {
            drawRoundRect(
                color = accent.copy(alpha = 0.24f),
                topLeft = Offset(w * 0.14f, h * 0.22f),
                size = Size(w * 0.72f, h * 0.52f),
                cornerRadius = CornerRadius(w * 0.18f, w * 0.18f)
            )
        }
        else -> {
            drawCircle(
                color = accent.copy(alpha = 0.34f),
                radius = minOf(w, h) * 0.28f,
                center = Offset(w * 0.5f, h * 0.45f),
                style = Stroke(width = 3f)
            )
            drawLine(
                color = accent.copy(alpha = 0.22f),
                start = Offset(0f, h * 0.45f),
                end = Offset(w, h * 0.45f),
                strokeWidth = 2f
            )
        }
    }
}

private fun DrawScope.drawAbstractRibbons(palette: List<Color>, v: Int) {
    val w = size.width
    val h = size.height
    drawRect(brush = Brush.linearGradient(palette.take(2)))
    when (v) {
        0 -> {
            val ribbon1 = Path().apply {
                moveTo(0f, h * 0.28f)
                cubicTo(w * 0.35f, h * 0.12f, w * 0.68f, h * 0.52f, w, h * 0.34f)
                lineTo(w, h * 0.58f)
                cubicTo(w * 0.64f, h * 0.72f, w * 0.30f, h * 0.36f, 0f, h * 0.50f)
                close()
            }
            drawPath(ribbon1, brush = Brush.horizontalGradient(listOf(palette[1], palette[2])), alpha = 0.56f)
            val ribbon2 = Path().apply {
                moveTo(0f, h * 0.56f)
                cubicTo(w * 0.42f, h * 0.78f, w * 0.72f, h * 0.40f, w, h * 0.68f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(ribbon2, color = palette.last().copy(alpha = 0.44f))
        }
        1 -> {
            // Layered solar orbs + diagonal prism sweep
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(palette[2].copy(alpha = 0.62f), Color.Transparent),
                    center = Offset(w * 0.72f, h * 0.28f),
                    radius = w * 0.56f
                ),
                center = Offset(w * 0.72f, h * 0.28f),
                radius = w * 0.56f
            )
            val sweep = Path().apply {
                moveTo(0f, h * 0.65f)
                lineTo(w, h * 0.22f)
                lineTo(w, h * 0.54f)
                lineTo(0f, h * 0.92f)
                close()
            }
            drawPath(sweep, color = palette[1].copy(alpha = 0.42f))
        }
        else -> {
            // Flowing vertical figure-eight silk folds
            listOf(0.22f, 0.52f, 0.78f).forEachIndexed { idx, xBase ->
                val fold = Path().apply {
                    moveTo(w * (xBase - 0.14f), 0f)
                    cubicTo(w * (xBase + 0.18f), h * 0.35f, w * (xBase - 0.20f), h * 0.65f, w * (xBase + 0.12f), h)
                    lineTo(w * (xBase + 0.26f), h)
                    cubicTo(w * (xBase - 0.04f), h * 0.65f, w * (xBase + 0.30f), h * 0.35f, w * xBase, 0f)
                    close()
                }
                drawPath(fold, color = palette[minOf(idx + 1, palette.lastIndex)].copy(alpha = 0.38f))
            }
        }
    }
}

private fun DrawScope.drawNatureCanopy(palette: List<Color>, v: Int) {
    val w = size.width
    val h = size.height
    drawRect(brush = Brush.verticalGradient(palette.take(2)))
    when (v) {
        1 -> {
            // Autumn dappled sunlit foliage canopies
            listOf(
                Triple(0.18f, 0.25f, 0.34f),
                Triple(0.75f, 0.20f, 0.38f),
                Triple(0.45f, 0.38f, 0.30f)
            ).forEachIndexed { i, (xf, yf, rf) ->
                drawCircle(
                    color = palette[minOf(i + 1, palette.lastIndex)].copy(alpha = 0.38f),
                    radius = w * rf,
                    center = Offset(w * xf, h * yf)
                )
            }
            drawRect(
                color = palette.last().copy(alpha = 0.72f),
                topLeft = Offset(0f, h * 0.80f),
                size = Size(w, h * 0.20f)
            )
        }
        2 -> {
            // Bamboo stalks & node rings
            listOf(0.18f, 0.34f, 0.72f, 0.86f).forEachIndexed { i, xf ->
                val stalkX = w * xf
                val endX = stalkX + (i - 1.5f) * 18f
                drawLine(
                    color = palette[2 + (i % 2)].copy(alpha = 0.45f),
                    start = Offset(stalkX, h),
                    end = Offset(endX, h * 0.14f),
                    strokeWidth = w * 0.026f,
                    cap = StrokeCap.Round
                )
            }
        }
        else -> {
            val mistBandColors = listOf(0.56f to 0.55f, 0.70f to 0.75f, 0.84f to 0.94f)
            mistBandColors.forEachIndexed { idx, (yFrac, alpha) ->
                val ridge = Path().apply {
                    moveTo(0f, h * yFrac)
                    var x = 0f
                    val step = w / 7f
                    var up = true
                    while (x <= w + step) {
                        val peakY = h * (yFrac - if (up) 0.055f else 0.01f)
                        lineTo(x, peakY)
                        x += step
                        up = !up
                    }
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                val color = palette.getOrElse(minOf(idx + 1, palette.lastIndex)) { Color(0xFF065F46) }
                drawPath(ridge, color = color.copy(alpha = alpha))
            }
        }
    }
}

private fun DrawScope.drawLandscapeHorizon(palette: List<Color>, v: Int) {
    val w = size.width
    val h = size.height
    drawRect(brush = Brush.verticalGradient(palette.take(2)))
    when (v) {
        1 -> {
            // Crescent moon & rolling steppe silhouettes
            drawCircle(
                color = palette.first().copy(alpha = 0.7f),
                radius = w * 0.12f,
                center = Offset(w * 0.76f, h * 0.24f)
            )
            drawCircle(
                color = palette[1].copy(alpha = 0.9f),
                radius = w * 0.10f,
                center = Offset(w * 0.80f, h * 0.22f)
            )
            val hill1 = Path().apply {
                moveTo(0f, h * 0.60f)
                cubicTo(w * 0.3f, h * 0.50f, w * 0.7f, h * 0.70f, w, h * 0.56f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(hill1, color = palette[2].copy(alpha = 0.78f))
            val hill2 = Path().apply {
                moveTo(0f, h * 0.78f)
                quadraticTo(w * 0.48f, h * 0.68f, w, h * 0.80f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(hill2, color = palette.last())
        }
        2 -> {
            // Arctic fjord cliffs + shimmering fjord water line
            val leftCliff = Path().apply {
                moveTo(0f, h * 0.38f)
                lineTo(w * 0.42f, h * 0.62f)
                lineTo(0f, h * 0.72f)
                close()
            }
            val rightCliff = Path().apply {
                moveTo(w, h * 0.34f)
                lineTo(w * 0.54f, h * 0.62f)
                lineTo(w, h * 0.74f)
                close()
            }
            drawPath(leftCliff, color = palette[2].copy(alpha = 0.85f))
            drawPath(rightCliff, color = palette.last().copy(alpha = 0.90f))
            drawRect(
                brush = Brush.verticalGradient(listOf(palette[1].copy(alpha = 0.45f), palette.last())),
                topLeft = Offset(0f, h * 0.64f),
                size = Size(w, h * 0.36f)
            )
        }
        else -> {
            drawCircle(
                color = palette.first().copy(alpha = 0.65f),
                radius = w * 0.16f,
                center = Offset(w * 0.28f, h * 0.34f)
            )
            val dune1 = Path().apply {
                moveTo(0f, h * 0.58f)
                quadraticTo(w * 0.45f, h * 0.48f, w, h * 0.62f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(dune1, color = palette[2].copy(alpha = 0.75f))
            val dune2 = Path().apply {
                moveTo(0f, h * 0.76f)
                quadraticTo(w * 0.6f, h * 0.64f, w, h * 0.72f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(dune2, color = palette.last())
        }
    }
}

private fun DrawScope.drawCoastalOcean(palette: List<Color>, v: Int) {
    val w = size.width
    val h = size.height
    drawRect(brush = Brush.verticalGradient(palette.take(2)))
    when (v) {
        1 -> {
            // Sunlight ripples & turquoise lagoon depth rings
            listOf(0.32f, 0.48f, 0.66f).forEachIndexed { idx, yf ->
                drawCircle(
                    color = palette[minOf(idx + 1, palette.lastIndex)].copy(alpha = 0.28f),
                    radius = w * (0.28f + idx * 0.18f),
                    center = Offset(w * 0.62f, h * yf)
                )
            }
            listOf(0.55f, 0.72f).forEachIndexed { idx, baseY ->
                val wave = Path().apply {
                    moveTo(0f, h * baseY)
                    quadraticTo(w * 0.5f, h * (baseY - 0.05f), w, h * (baseY + 0.02f))
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(wave, color = palette[minOf(idx + 2, palette.lastIndex)].copy(alpha = 0.65f))
            }
        }
        2 -> {
            // Midnight moonpath over dark surf
            drawCircle(
                color = Color.White.copy(alpha = 0.55f),
                radius = w * 0.09f,
                center = Offset(w * 0.5f, h * 0.26f)
            )
            for (i in 0..6) {
                val y = h * (0.50f + i * 0.06f)
                val halfW = w * (0.06f + i * 0.022f)
                drawLine(
                    color = palette[1].copy(alpha = 0.45f - i * 0.04f),
                    start = Offset(w * 0.5f - halfW, y),
                    end = Offset(w * 0.5f + halfW, y),
                    strokeWidth = 4f,
                    cap = StrokeCap.Round
                )
            }
        }
        else -> {
            listOf(0.46f, 0.60f, 0.74f).forEachIndexed { idx, baseY ->
                val wave = Path().apply {
                    moveTo(0f, h * baseY)
                    cubicTo(
                        w * 0.3f, h * (baseY - 0.05f + idx * 0.01f),
                        w * 0.7f, h * (baseY + 0.05f),
                        w, h * (baseY - 0.01f)
                    )
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(wave, color = palette[minOf(idx + 1, palette.lastIndex)].copy(alpha = 0.55f + idx * 0.14f))
            }
        }
    }
}

private fun DrawScope.drawAlpineMountains(palette: List<Color>, v: Int) {
    val w = size.width
    val h = size.height
    drawRect(brush = Brush.verticalGradient(palette.take(3)))
    drawCircle(
        color = palette.first().copy(alpha = 0.55f),
        radius = w * 0.18f,
        center = Offset(w * (0.68f - v * 0.18f), h * 0.28f)
    )
    val backRidge = Path().apply {
        moveTo(0f, h * 0.62f)
        lineTo(w * 0.25f, h * (0.46f + v * 0.03f))
        lineTo(w * 0.52f, h * 0.58f)
        lineTo(w * 0.80f, h * (0.42f + v * 0.02f))
        lineTo(w, h * 0.55f)
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    drawPath(backRidge, color = palette.getOrElse(2) { Color(0xFF4338CA) }.copy(alpha = 0.78f))
    val frontRidge = Path().apply {
        moveTo(0f, h * 0.74f)
        lineTo(w * 0.35f, h * 0.56f)
        lineTo(w * 0.64f, h * 0.70f)
        lineTo(w * 0.92f, h * 0.58f)
        lineTo(w, h * 0.66f)
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    drawPath(frontRidge, color = palette.last())
}

private fun DrawScope.drawArchitecturalAtrium(palette: List<Color>, v: Int) {
    val w = size.width
    val h = size.height
    drawRect(brush = Brush.linearGradient(palette.take(2)))
    when (v) {
        1 -> {
            // Brutalist arched gallery corridor
            drawCircle(
                color = palette[2].copy(alpha = 0.34f),
                radius = w * 0.38f,
                center = Offset(w * 0.5f, h * 0.42f)
            )
            drawRect(
                color = palette[2].copy(alpha = 0.34f),
                topLeft = Offset(w * 0.12f, h * 0.42f),
                size = Size(w * 0.76f, h * 0.58f)
            )
            drawRect(
                color = palette.last().copy(alpha = 0.38f),
                topLeft = Offset(w * 0.28f, h * 0.50f),
                size = Size(w * 0.44f, h * 0.50f)
            )
        }
        2 -> {
            // Monolith nocturnal towers + diagonal sky beam
            listOf(0.10f to 0.24f, 0.36f to 0.16f, 0.66f to 0.28f).forEachIndexed { idx, (xf, topFrac) ->
                drawRect(
                    color = palette[minOf(idx + 1, palette.lastIndex)].copy(alpha = 0.55f),
                    topLeft = Offset(w * xf, h * topFrac),
                    size = Size(w * 0.22f, h * (1f - topFrac))
                )
            }
        }
        else -> {
            val plane1 = Path().apply {
                moveTo(0f, 0f)
                lineTo(w * 0.72f, 0f)
                lineTo(w * 0.28f, h)
                lineTo(0f, h)
                close()
            }
            drawPath(plane1, color = palette.getOrElse(2) { Color.Gray }.copy(alpha = 0.28f))
            val plane2 = Path().apply {
                moveTo(w * 0.36f, 0f)
                lineTo(w, 0f)
                lineTo(w, h * 0.65f)
                close()
            }
            drawPath(plane2, color = palette.last().copy(alpha = 0.32f))
            for (i in 1..4) {
                val x = w * (0.18f * i)
                drawLine(
                    color = palette.last().copy(alpha = 0.16f),
                    start = Offset(x, 0f),
                    end = Offset(x * 0.75f, h),
                    strokeWidth = 2f
                )
            }
        }
    }
}

private fun DrawScope.drawMeshGradient(palette: List<Color>, v: Int) {
    val w = size.width
    val h = size.height
    drawRect(
        brush = Brush.linearGradient(
            colors = palette,
            start = Offset(0f, 0f),
            end = Offset(w, h)
        )
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(palette.last().copy(alpha = 0.45f), Color.Transparent),
            center = Offset(w * (0.25f + v * 0.25f), h * 0.28f),
            radius = w * 0.65f
        ),
        center = Offset(w * (0.25f + v * 0.25f), h * 0.28f),
        radius = w * 0.65f
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(palette[1].copy(alpha = 0.40f), Color.Transparent),
            center = Offset(w * 0.75f, h * 0.74f),
            radius = w * 0.55f
        ),
        center = Offset(w * 0.75f, h * 0.74f),
        radius = w * 0.55f
    )
}

private fun DrawScope.drawAmoledVoid(palette: List<Color>, v: Int) {
    val w = size.width
    val h = size.height
    drawRect(color = palette.first())
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(palette[1].copy(alpha = 0.75f), Color.Transparent),
            center = Offset(w * (0.30f + v * 0.2f), h * 0.32f),
            radius = w * 0.58f
        ),
        center = Offset(w * (0.30f + v * 0.2f), h * 0.32f),
        radius = w * 0.58f
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(palette.last().copy(alpha = 0.28f), Color.Transparent),
            center = Offset(w * 0.72f, h * 0.68f),
            radius = w * 0.48f
        ),
        center = Offset(w * 0.72f, h * 0.68f),
        radius = w * 0.48f
    )
    if (v == 0) {
        val starCoords = listOf(
            0.12f to 0.14f, 0.28f to 0.09f, 0.44f to 0.22f, 0.67f to 0.12f,
            0.85f to 0.19f, 0.18f to 0.42f, 0.54f to 0.48f, 0.79f to 0.39f,
            0.24f to 0.72f, 0.62f to 0.81f, 0.89f to 0.77f
        )
        starCoords.forEachIndexed { idx, (xf, yf) ->
            drawCircle(
                color = Color.White.copy(alpha = if (idx % 3 == 0) 0.75f else 0.45f),
                radius = if (idx % 4 == 0) 3.2f else 1.8f,
                center = Offset(w * xf, h * yf)
            )
        }
    }
}

private fun DrawScope.drawGeometricPrism(palette: List<Color>, v: Int) {
    val w = size.width
    val h = size.height
    drawRect(color = palette.first())
    when (v) {
        0 -> {
            drawCircle(
                color = palette[1].copy(alpha = 0.28f),
                radius = w * 0.32f,
                center = Offset(w * 0.24f, h * 0.28f)
            )
            rotate(18f, pivot = Offset(w * 0.72f, h * 0.62f)) {
                drawRoundRect(
                    color = palette[2].copy(alpha = 0.32f),
                    topLeft = Offset(w * 0.45f, h * 0.45f),
                    size = Size(w * 0.48f, w * 0.48f),
                    cornerRadius = CornerRadius(24f, 24f)
                )
            }
        }
        1 -> {
            val diamond = Path().apply {
                moveTo(w * 0.5f, h * 0.18f)
                lineTo(w * 0.88f, h * 0.52f)
                lineTo(w * 0.5f, h * 0.86f)
                lineTo(w * 0.12f, h * 0.52f)
                close()
            }
            drawPath(diamond, color = palette[1].copy(alpha = 0.45f))
            drawPath(diamond, color = palette[2].copy(alpha = 0.55f), style = Stroke(width = 3f))
        }
        else -> {
            val center = Offset(w * 0.5f, h * 0.48f)
            listOf(0.18f, 0.30f, 0.42f, 0.56f).forEachIndexed { i, frac ->
                drawCircle(
                    color = palette[minOf(i + 1, palette.lastIndex)].copy(alpha = 0.35f),
                    radius = minOf(w, h) * frac,
                    center = center,
                    style = Stroke(width = 4f)
                )
            }
        }
    }
}

private fun DrawScope.drawArtisticStrokes(palette: List<Color>, v: Int) {
    val w = size.width
    val h = size.height
    drawRect(color = palette.first())
    for (i in 0..4) {
        val angle = (i * 42 + v * 28).toDouble()
        val rad = Math.toRadians(angle)
        val cx = w * (0.25f + (i % 3) * 0.24f)
        val cy = h * (0.22f + i * 0.14f)
        val dx = cos(rad).toFloat() * w * 0.35f
        val dy = sin(rad).toFloat() * h * 0.15f
        drawLine(
            color = palette[1 + (i % (palette.size - 1))].copy(alpha = 0.36f),
            start = Offset(cx - dx, cy - dy),
            end = Offset(cx + dx, cy + dy),
            strokeWidth = w * (0.12f - i * 0.015f),
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawPastelCloudwash(palette: List<Color>, v: Int) {
    val w = size.width
    val h = size.height
    drawRect(brush = Brush.verticalGradient(palette.take(2)))
    val clouds = when (v) {
        1 -> listOf(Triple(0.75f, 0.22f, 0.48f), Triple(0.24f, 0.56f, 0.52f), Triple(0.66f, 0.80f, 0.44f))
        2 -> listOf(Triple(0.32f, 0.34f, 0.60f), Triple(0.78f, 0.62f, 0.42f), Triple(0.18f, 0.78f, 0.48f))
        else -> listOf(Triple(0.22f, 0.28f, 0.52f), Triple(0.76f, 0.42f, 0.46f), Triple(0.45f, 0.72f, 0.58f))
    }
    clouds.forEachIndexed { idx, (xf, yf, rf) ->
        val c = palette[minOf(idx + 1, palette.lastIndex)]
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(c.copy(alpha = 0.54f), Color.Transparent),
                center = Offset(w * xf, h * yf),
                radius = w * rf
            ),
            center = Offset(w * xf, h * yf),
            radius = w * rf
        )
    }
}

// --- New Categories ---

private fun DrawScope.drawFuturisticCyber(palette: List<Color>, v: Int) {
    val w = size.width
    val h = size.height
    drawRect(brush = Brush.verticalGradient(palette.take(2)))
    val neon = palette.last()
    val accent2 = palette.getOrElse(2) { neon }
    when (v) {
        0 -> {
            // Synthwave horizon sun + perspective grid
            drawCircle(
                brush = Brush.verticalGradient(listOf(neon.copy(alpha = 0.75f), accent2.copy(alpha = 0.25f))),
                radius = w * 0.24f,
                center = Offset(w * 0.5f, h * 0.46f)
            )
            val horizonY = h * 0.58f
            drawLine(neon.copy(alpha = 0.65f), Offset(0f, horizonY), Offset(w, horizonY), strokeWidth = 2.5f)
            for (i in 1..6) {
                val frac = i / 6f
                val y = horizonY + (h - horizonY) * (frac * frac)
                drawLine(neon.copy(alpha = 0.32f), Offset(0f, y), Offset(w, y), strokeWidth = 1.5f)
            }
            for (i in -3..3) {
                drawLine(
                    neon.copy(alpha = 0.30f),
                    Offset(w * 0.5f + i * w * 0.08f, horizonY),
                    Offset(w * 0.5f + i * w * 0.26f, h),
                    strokeWidth = 1.5f
                )
            }
        }
        1 -> {
            // Orbital HUD telemetry rings
            val center = Offset(w * 0.5f, h * 0.45f)
            listOf(0.18f, 0.29f, 0.40f).forEachIndexed { i, rf ->
                drawArc(
                    color = (if (i % 2 == 0) neon else accent2).copy(alpha = 0.48f),
                    startAngle = (i * 55f),
                    sweepAngle = 220f,
                    useCenter = false,
                    topLeft = Offset(center.x - w * rf, center.y - w * rf),
                    size = Size(w * rf * 2f, w * rf * 2f),
                    style = Stroke(width = 3.5f, cap = StrokeCap.Round)
                )
            }
        }
        else -> {
            // Quantum vertical light bars
            for (i in 0..7) {
                val x = w * (0.10f + i * 0.115f)
                val barTop = h * (0.18f + (i % 3) * 0.14f)
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(neon.copy(alpha = 0.45f), Color.Transparent)),
                    topLeft = Offset(x, barTop),
                    size = Size(w * 0.045f, h * 0.65f),
                    cornerRadius = CornerRadius(12f, 12f)
                )
            }
        }
    }
}

private fun DrawScope.drawCosmicSpace(palette: List<Color>, v: Int) {
    val w = size.width
    val h = size.height
    drawRect(brush = Brush.verticalGradient(palette.take(2)))
    val starPoints = listOf(
        0.10f to 0.12f, 0.24f to 0.20f, 0.38f to 0.08f, 0.61f to 0.14f,
        0.84f to 0.10f, 0.90f to 0.29f, 0.15f to 0.46f, 0.78f to 0.52f,
        0.22f to 0.76f, 0.49f to 0.84f, 0.86f to 0.79f, 0.65f to 0.66f
    )
    starPoints.forEachIndexed { idx, (xf, yf) ->
        drawCircle(
            color = Color.White.copy(alpha = if (idx % 3 == 0) 0.85f else 0.45f),
            radius = if (idx % 4 == 0) 3.0f else 1.6f,
            center = Offset(w * xf, h * yf)
        )
    }
    when (v) {
        0 -> {
            // Total solar eclipse corona
            val c = Offset(w * 0.5f, h * 0.38f)
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(palette.last().copy(alpha = 0.85f), palette[1].copy(alpha = 0.35f), Color.Transparent),
                    center = c,
                    radius = w * 0.36f
                ),
                center = c,
                radius = w * 0.36f
            )
            drawCircle(color = palette.first(), radius = w * 0.15f, center = c)
        }
        1 -> {
            // Ringed gas giant planet
            val c = Offset(w * 0.55f, h * 0.42f)
            drawCircle(
                brush = Brush.linearGradient(listOf(palette[2], palette.first())),
                radius = w * 0.20f,
                center = c
            )
            rotate(-22f, pivot = c) {
                drawOval(
                    color = palette.last().copy(alpha = 0.55f),
                    topLeft = Offset(c.x - w * 0.42f, c.y - w * 0.08f),
                    size = Size(w * 0.84f, w * 0.16f),
                    style = Stroke(width = 6f)
                )
            }
        }
        else -> {
            // Nebula cloud bloom + constellation lines
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(palette[2].copy(alpha = 0.55f), Color.Transparent),
                    center = Offset(w * 0.38f, h * 0.36f),
                    radius = w * 0.55f
                ),
                center = Offset(w * 0.38f, h * 0.36f),
                radius = w * 0.55f
            )
            val pts = listOf(Offset(w * 0.24f, h * 0.20f), Offset(w * 0.38f, h * 0.08f), Offset(w * 0.61f, h * 0.14f), Offset(w * 0.78f, h * 0.52f))
            for (i in 0 until pts.lastIndex) {
                drawLine(Color.White.copy(alpha = 0.28f), pts[i], pts[i + 1], strokeWidth = 1.6f)
            }
        }
    }
}

private fun DrawScope.drawSurfaceTexture(palette: List<Color>, v: Int) {
    val w = size.width
    val h = size.height
    drawRect(color = palette.first())
    val lineColor = palette.last()
    when (v) {
        0 -> {
            // Topographic elevation contour curves
            for (i in 1..6) {
                val baseY = h * (0.14f * i)
                val contour = Path().apply {
                    moveTo(0f, baseY)
                    cubicTo(w * 0.32f, baseY - h * 0.08f, w * 0.64f, baseY + h * 0.09f, w, baseY - h * 0.03f)
                }
                drawPath(contour, color = lineColor.copy(alpha = 0.26f), style = Stroke(width = 2.4f))
            }
        }
        1 -> {
            // Tactile diagonal cross-hatch weave
            val step = w / 12f
            var x = -h
            while (x < w + h) {
                drawLine(lineColor.copy(alpha = 0.14f), Offset(x, 0f), Offset(x + h * 0.5f, h), strokeWidth = 1.6f)
                drawLine(palette[1].copy(alpha = 0.20f), Offset(x + h * 0.5f, 0f), Offset(x, h), strokeWidth = 1.6f)
                x += step
            }
        }
        else -> {
            // Terrazzo organic mineral chips
            val chips = listOf(
                Triple(0.18f, 0.16f, 22f), Triple(0.48f, 0.22f, 16f), Triple(0.78f, 0.15f, 26f),
                Triple(0.28f, 0.44f, 18f), Triple(0.65f, 0.48f, 24f), Triple(0.15f, 0.72f, 25f),
                Triple(0.52f, 0.78f, 20f), Triple(0.84f, 0.68f, 17f)
            )
            chips.forEachIndexed { idx, (xf, yf, rad) ->
                val chipColor = palette[1 + (idx % (palette.size - 1))]
                rotate(idx * 35f, pivot = Offset(w * xf, h * yf)) {
                    drawRoundRect(
                        color = chipColor.copy(alpha = 0.48f),
                        topLeft = Offset(w * xf - rad, h * yf - rad * 0.6f),
                        size = Size(rad * 2f, rad * 1.2f),
                        cornerRadius = CornerRadius(8f, 8f)
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawMonochromeNoir(palette: List<Color>, v: Int) {
    val w = size.width
    val h = size.height
    drawRect(color = palette.first())
    val mid = palette.getOrElse(1) { Color.Gray }
    val contrast = palette.last()
    when (v) {
        0 -> {
            // Bold chiaroscuro diagonal planes
            val wedge = Path().apply {
                moveTo(0f, h * 0.15f)
                lineTo(w, h * 0.62f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(wedge, color = mid.copy(alpha = 0.52f))
            val slice = Path().apply {
                moveTo(w * 0.35f, 0f)
                lineTo(w, 0f)
                lineTo(w, h * 0.42f)
                close()
            }
            drawPath(slice, color = contrast.copy(alpha = 0.18f))
        }
        1 -> {
            // Halftone rhythmic dot matrix
            val cols = 8
            val rows = 14
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    val cx = w * ((c + 0.5f) / cols)
                    val cy = h * ((r + 0.5f) / rows)
                    val radius = (w / cols) * (0.08f + (r / rows.toFloat()) * 0.22f)
                    drawCircle(color = contrast.copy(alpha = 0.24f), radius = radius, center = Offset(cx, cy))
                }
            }
        }
        else -> {
            // Architectural stepped staircase silhouette
            for (step in 0..5) {
                val frac = step / 6f
                drawRect(
                    color = (if (step % 2 == 0) mid else contrast).copy(alpha = 0.32f),
                    topLeft = Offset(w * frac * 0.72f, h * (0.28f + frac * 0.62f)),
                    size = Size(w * (1f - frac * 0.72f), h * 0.14f)
                )
            }
        }
    }
}

private fun DrawScope.drawJapaneseUkiyo(palette: List<Color>, v: Int) {
    val w = size.width
    val h = size.height
    drawRect(brush = Brush.verticalGradient(palette.take(2)))
    val vermilion = palette.getOrElse(2) { Color(0xFFDC2626) }
    val ink = palette.last()
    when (v) {
        0 -> {
            // Sun disc + minimalist Torii gate over misty water
            drawCircle(color = vermilion.copy(alpha = 0.35f), radius = w * 0.18f, center = Offset(w * 0.5f, h * 0.42f))
            // Top kasagi beam
            drawLine(ink.copy(alpha = 0.85f), Offset(w * 0.26f, h * 0.44f), Offset(w * 0.74f, h * 0.44f), strokeWidth = 10f, cap = StrokeCap.Round)
            drawLine(ink.copy(alpha = 0.85f), Offset(w * 0.31f, h * 0.50f), Offset(w * 0.69f, h * 0.50f), strokeWidth = 6f)
            // Pillars
            drawLine(ink.copy(alpha = 0.85f), Offset(w * 0.37f, h * 0.44f), Offset(w * 0.35f, h * 0.74f), strokeWidth = 8f)
            drawLine(ink.copy(alpha = 0.85f), Offset(w * 0.63f, h * 0.44f), Offset(w * 0.65f, h * 0.74f), strokeWidth = 8f)
            drawRect(color = ink.copy(alpha = 0.22f), topLeft = Offset(0f, h * 0.74f), size = Size(w, h * 0.26f))
        }
        1 -> {
            // Mount Fuji peak + layered woodblock waves
            val fuji = Path().apply {
                moveTo(w * 0.12f, h * 0.66f)
                lineTo(w * 0.46f, h * 0.38f)
                lineTo(w * 0.54f, h * 0.38f)
                lineTo(w * 0.88f, h * 0.66f)
                close()
            }
            drawPath(fuji, color = vermilion.copy(alpha = 0.68f))
            val wave1 = Path().apply {
                moveTo(0f, h * 0.64f)
                cubicTo(w * 0.28f, h * 0.50f, w * 0.52f, h * 0.76f, w, h * 0.62f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(wave1, color = ink.copy(alpha = 0.82f))
        }
        else -> {
            // Twilight sakura branch + drifting petals
            drawLine(ink.copy(alpha = 0.75f), Offset(0f, h * 0.36f), Offset(w * 0.62f, h * 0.24f), strokeWidth = 5f, cap = StrokeCap.Round)
            drawLine(ink.copy(alpha = 0.65f), Offset(w * 0.28f, h * 0.30f), Offset(w * 0.46f, h * 0.18f), strokeWidth = 3.5f, cap = StrokeCap.Round)
            val petals = listOf(
                0.22f to 0.28f, 0.36f to 0.22f, 0.48f to 0.18f, 0.59f to 0.25f,
                0.68f to 0.38f, 0.44f to 0.46f, 0.74f to 0.58f, 0.30f to 0.64f
            )
            petals.forEachIndexed { idx, (xf, yf) ->
                drawCircle(
                    color = vermilion.copy(alpha = if (idx < 4) 0.72f else 0.48f),
                    radius = if (idx < 4) 11f else 7f,
                    center = Offset(w * xf, h * yf)
                )
            }
        }
    }
}

private fun DrawScope.drawUrbanSkyline(palette: List<Color>, v: Int) {
    val w = size.width
    val h = size.height
    drawRect(brush = Brush.verticalGradient(palette.take(2)))
    val bldg = palette.last()
    val light = palette.getOrElse(2) { Color(0xFFFBBF24) }
    when (v) {
        0 -> {
            // Skyline silhouettes + illuminated window grid
            val heights = listOf(0.56f, 0.44f, 0.62f, 0.38f, 0.50f, 0.46f)
            val colW = w / heights.size
            heights.forEachIndexed { i, topFrac ->
                val left = i * colW
                val top = h * topFrac
                drawRect(
                    color = bldg.copy(alpha = 0.88f),
                    topLeft = Offset(left + 2f, top),
                    size = Size(colW - 4f, h - top)
                )
                for (wy in 1..4) {
                    if ((i + wy) % 2 == 0) {
                        drawRect(
                            color = light.copy(alpha = 0.65f),
                            topLeft = Offset(left + colW * 0.3f, top + wy * 26f),
                            size = Size(colW * 0.38f, 10f)
                        )
                    }
                }
            }
        }
        1 -> {
            // Rainy neon avenue bokeh + light trails
            listOf(
                Triple(0.24f, 0.34f, 0.12f),
                Triple(0.68f, 0.28f, 0.15f),
                Triple(0.46f, 0.46f, 0.10f)
            ).forEachIndexed { idx, (xf, yf, rf) ->
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf((if (idx % 2 == 0) light else palette[1]).copy(alpha = 0.55f), Color.Transparent),
                        center = Offset(w * xf, h * yf),
                        radius = w * rf
                    ),
                    center = Offset(w * xf, h * yf),
                    radius = w * rf
                )
            }
            for (i in 0..4) {
                val x = w * (0.18f + i * 0.16f)
                drawLine(
                    color = light.copy(alpha = 0.25f),
                    start = Offset(x, h * 0.58f),
                    end = Offset(x, h * 0.92f),
                    strokeWidth = 6f,
                    cap = StrokeCap.Round
                )
            }
        }
        else -> {
            // Harbor suspension bridge towers & cables
            val leftPylonX = w * 0.26f
            val rightPylonX = w * 0.74f
            drawLine(bldg.copy(alpha = 0.88f), Offset(leftPylonX, h * 0.32f), Offset(leftPylonX, h * 0.78f), strokeWidth = 10f)
            drawLine(bldg.copy(alpha = 0.88f), Offset(rightPylonX, h * 0.32f), Offset(rightPylonX, h * 0.78f), strokeWidth = 10f)
            drawLine(bldg.copy(alpha = 0.85f), Offset(0f, h * 0.62f), Offset(w, h * 0.62f), strokeWidth = 7f)
            val mainCable = Path().apply {
                moveTo(0f, h * 0.54f)
                lineTo(leftPylonX, h * 0.32f)
                quadraticTo(w * 0.5f, h * 0.58f, rightPylonX, h * 0.32f)
                lineTo(w, h * 0.54f)
            }
            drawPath(mainCable, color = light.copy(alpha = 0.65f), style = Stroke(width = 3f))
            drawRect(color = bldg.copy(alpha = 0.65f), topLeft = Offset(0f, h * 0.74f), size = Size(w, h * 0.26f))
        }
    }
}
