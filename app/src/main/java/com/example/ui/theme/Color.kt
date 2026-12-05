package com.example.ui.theme

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

// NOVA Oceanic Blue (Primary Brand Accent)
val OceanBluePrimary = Color(0xFF0284C7)
val OceanBlueBright = Color(0xFF0EA5E9)
val OceanBlueSoft = Color(0xFFE0F2FE)
val OceanBlueDeep = Color(0xFF0369A1)

// Material 3 Minimal Light Neutral Surfaces (Deep Navy Typography + Neutral Slate Layers)
val NovaLightBackground = Color(0xFFF8FAFC)
val NovaLightSurface = Color(0xFFFFFFFF)
val NovaLightSurfaceContainerLowest = Color(0xFFFFFFFF)
val NovaLightSurfaceContainerLow = Color(0xFFF4F7FA)
val NovaLightSurfaceContainer = Color(0xFFEEF2F6)
val NovaLightSurfaceContainerHigh = Color(0xFFE7EDF4)
val NovaLightSurfaceContainerHighest = Color(0xFFDDE5EE)
val NovaLightOutline = Color(0xFF94A3B8)
val NovaLightOutlineVariant = Color(0xFFD6DFE9)

// Legacy Light Glass constants (mapped to clean Material 3 neutral surfaces for compatibility)
val LightGlassBgStart = Color(0xFFF8FAFC)
val LightGlassBgMid = Color(0xFFF4F7FA)
val LightGlassBgEnd = Color(0xFFEEF2F6)
val LightGlassSurface = Color(0xFFF4F7FA)
val LightGlassSurfaceElevated = Color(0xFFFFFFFF)
val LightGlassBorder = Color(0xFFD6DFE9)
val LightOnSurface = Color(0xFF0F172A) // Deep Navy typography
val LightOnSurfaceVariant = Color(0xFF475569)
val LightTertiaryText = Color(0xFF64748B)
val LightPlaceholderText = Color(0xFF64748B)
val LightDisabledText = Color(0xFF94A3B8)
val LightSolidDialogBg = Color(0xFFFFFFFF)

// Dark Neutral & AMOLED Palette (layered dark slate hierarchy with high-contrast legibility)
val AmoledBlack = Color(0xFF000000)
val AmoledSurface = Color(0xFF111827)
val AmoledSurfaceVariant = Color(0xFF243044)
val AmoledGlassSurface = Color(0xFF111827)
val AmoledGlassSurfaceElevated = Color(0xFF182235)
val AmoledGlassBorder = Color(0xFF2B384E)
val AmoledOnSurface = Color(0xFFF8FAFC)
val AmoledOnSurfaceVariant = Color(0xFFCBD5E1)
val AmoledTertiaryText = Color(0xFF94A3B8)
val AmoledPlaceholderText = Color(0xFF94A3B8)
val AmoledDisabledText = Color(0xFF7B8798)
val AmoledOutline = Color(0xFF64748B)
val AmoledOutlineVariant = Color(0xFF334155)
val AmoledSolidDialogBg = Color(0xFF182235)

// Incognito Material 3 Dark Palette (NOVA UI 3.0 OLED-dark #090B0E base)
val OledPrivateBackground = Color(0xFF090B0E)
val OledPrivateSurface = Color(0xFF12151C)
val OledPrivateSurfaceHigh = Color(0xFF1A1F2B)
val IncognitoBg = Color(0xFF090B0E)
val IncognitoSurface = Color(0xFF12151C)
val IncognitoOpaqueSurface = Color(0xFF12151C)
val IncognitoAccent = Color(0xFFA78BFA)
val IncognitoBorder = Color(0xFF332D54)
val IncognitoSolidDialogBg = Color(0xFF1A1F2B)

// NOVA UI 3.0 Private Mode OLED Tokens
val PrivateOledBackground = Color(0xFF090B0E)
val PrivateOledSurfaceLow = Color(0xFF101318)
val PrivateOledSurface = Color(0xFF141820)
val PrivateOledSurfaceHigh = Color(0xFF1B212C)
val PrivateOledBorder = Color(0xFF2D3342)
val PrivateSecurityAccent = Color(0xFFA78BFA)

// Semantic Status Colors (legacy constants kept for compatibility; prefer LocalNovaGlass semantic tokens in UI)
val SecureEmerald = Color(0xFF10B981)
val WarningAmber = Color(0xFFF59E0B)
val DangerRose = Color(0xFFEF4444)

// Theme-adaptive Semantic Tokens (WCAG AA >= 4.5:1 on both dark slate cards and light frosted cards)
val SecureEmeraldDark = Color(0xFF34D399)
val SecureEmeraldLight = Color(0xFF047857)
val SecureContainerDark = Color(0xFF064E3B)
val SecureContainerLight = Color(0xFFD1FAE5)

val WarningAmberDark = Color(0xFFFBBF24)
val WarningAmberLight = Color(0xFFB45309)
val WarningContainerDark = Color(0xFF451A03)
val WarningContainerLight = Color(0xFFFEF3C7)

val DangerRoseDark = Color(0xFFF87171)
val DangerRoseLight = Color(0xFFDC2626)
val DangerContainerDark = Color(0xFF450A0A)
val DangerContainerLight = Color(0xFFFEE2E2)

/**
 * Computes an accessible foreground color (dark ink or white) over any accent or surface color.
 * Threshold 0.25f ensures all bright dark-mode accents (L >= 0.29) receive crisp dark ink (>= 5.9:1),
 * while deep containers and rich light-mode primaries keep white foregrounds.
 */
fun contrastOn(background: Color): Color {
    return if (background.luminance() > 0.25f) Color(0xFF0F172A) else Color.White
}

/**
 * Generates an opaque tonal container color for custom or preset accent colors.
 */
fun blendAccentContainer(accent: Color, isDark: Boolean): Color {
    val base = if (isDark) Color(0xFF0B111E) else Color(0xFFFFFFFF)
    val fraction = if (isDark) 0.24f else 0.18f
    return lerp(base, accent, fraction)
}

/**
 * Applies a subtle site-derived tonal tint (8–12% opacity) onto a Material 3 chrome surface.
 * Preserves foreground contrast and stays neutral in Private browsing mode.
 */
fun blendSiteTint(
    baseSurface: Color,
    siteColor: Color?,
    isDark: Boolean,
    isIncognito: Boolean
): Color {
    if (siteColor == null || isIncognito) return baseSurface
    val tintFraction = if (isDark) 0.12f else 0.09f
    return lerp(baseSurface, siteColor.copy(alpha = 1f), tintFraction)
}

/**
 * Generates an adaptive dark or light variant for a user-supplied custom HEX accent color
 * so primary highlights remain legible against both Light Glass and Dark AMOLED surfaces.
 */
fun resolveAdaptiveAccent(rawColor: Color, isDark: Boolean): Color {
    val lum = rawColor.luminance()
    return if (isDark) {
        if (lum >= 0.28f) {
            rawColor
        } else {
            var low = 0f
            var high = 0.85f
            repeat(10) {
                val mid = (low + high) * 0.5f
                if (lerp(rawColor, Color(0xFFF8FAFC), mid).luminance() < 0.28f) {
                    low = mid
                } else {
                    high = mid
                }
            }
            lerp(rawColor, Color(0xFFF8FAFC), high)
        }
    } else {
        if (lum <= 0.30f) {
            rawColor
        } else {
            var low = 0f
            var high = 0.75f
            repeat(10) {
                val mid = (low + high) * 0.5f
                if (lerp(rawColor, Color(0xFF0F172A), mid).luminance() > 0.29f) {
                    low = mid
                } else {
                    high = mid
                }
            }
            lerp(rawColor, Color(0xFF0F172A), high)
        }
    }
}

/**
 * Tints a base Material 3 container color by 8%–12% toward the active site's theme/dominant color.
 */
fun computeSiteTintedContainer(
    baseContainer: Color,
    siteTintColor: Color?,
    tintFraction: Float = 0.10f
): Color {
    if (siteTintColor == null) return baseContainer
    val clamped = tintFraction.coerceIn(0.08f, 0.12f)
    return lerp(baseContainer, siteTintColor.copy(alpha = 1f), clamped)
}

/**
 * Samples a downscaled grid of favicon pixels, skipping transparent, near-white, and near-black
 * pixels, and returns an adaptive dominant color suitable for subtle 8–12% chrome tinting.
 */
fun extractDominantSiteColor(bitmap: Bitmap?): Color? {
    if (bitmap == null || bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) return null
    return runCatching {
        val width = bitmap.width
        val height = bitmap.height
        val stepX = (width / 24).coerceAtLeast(1)
        val stepY = (height / 24).coerceAtLeast(1)
        val hsv = FloatArray(3)
        val bucketScores = HashMap<Int, Float>()
        val bucketSumR = HashMap<Int, Int>()
        val bucketSumG = HashMap<Int, Int>()
        val bucketSumB = HashMap<Int, Int>()
        val bucketCounts = HashMap<Int, Int>()

        var y = 0
        while (y < height) {
            var x = 0
            while (x < width) {
                val pixel = bitmap.getPixel(x, y)
                val alpha = AndroidColor.alpha(pixel)
                if (alpha >= 128) {
                    val r = AndroidColor.red(pixel)
                    val g = AndroidColor.green(pixel)
                    val b = AndroidColor.blue(pixel)
                    val nearWhite = r > 238 && g > 238 && b > 238
                    val nearBlack = r < 18 && g < 18 && b < 18
                    if (!nearWhite && !nearBlack) {
                        AndroidColor.colorToHSV(pixel, hsv)
                        if (hsv[2] >= 0.10f && !(hsv[1] < 0.08f && hsv[2] > 0.88f)) {
                            val bucket = ((r ushr 4) shl 8) or ((g ushr 4) shl 4) or (b ushr 4)
                            val weight = 1f + hsv[1] * 2.5f
                            bucketScores[bucket] = (bucketScores[bucket] ?: 0f) + weight
                            bucketSumR[bucket] = (bucketSumR[bucket] ?: 0) + r
                            bucketSumG[bucket] = (bucketSumG[bucket] ?: 0) + g
                            bucketSumB[bucket] = (bucketSumB[bucket] ?: 0) + b
                            bucketCounts[bucket] = (bucketCounts[bucket] ?: 0) + 1
                        }
                    }
                }
                x += stepX
            }
            y += stepY
        }

        val topBucket = bucketScores.maxByOrNull { it.value }?.key ?: return@runCatching null
        val count = bucketCounts[topBucket] ?: return@runCatching null
        if (count <= 0) return@runCatching null
        val avgR = (bucketSumR[topBucket] ?: 0) / count
        val avgG = (bucketSumG[topBucket] ?: 0) / count
        val avgB = (bucketSumB[topBucket] ?: 0) / count
        Color(red = avgR, green = avgG, blue = avgB)
    }.getOrNull()
}

/**
 * Parses a CSS `<meta name="theme-color">` content value (#RGB, #RRGGBB, #RRGGBBAA, rgb(), rgba(),
 * or standard CSS color names) into an opaque Compose [Color], or null if invalid/transparent.
 */
fun parseCssThemeColor(raw: String?): Color? {
    val trimmed = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val lower = trimmed.lowercase()
    if (lower == "transparent" || lower == "inherit" || lower == "initial" || lower == "none") {
        return null
    }
    if (lower.startsWith("#")) {
        val hex = lower.substring(1)
        val parsedInt = when (hex.length) {
            3 -> {
                val r = "${hex[0]}${hex[0]}"
                val g = "${hex[1]}${hex[1]}"
                val b = "${hex[2]}${hex[2]}"
                runCatching { AndroidColor.parseColor("#$r$g$b") }.getOrNull()
            }
            4 -> {
                val r = "${hex[0]}${hex[0]}"
                val g = "${hex[1]}${hex[1]}"
                val b = "${hex[2]}${hex[2]}"
                val a = "${hex[3]}${hex[3]}"
                val parsed = runCatching { AndroidColor.parseColor("#$a$r$g$b") }.getOrNull()
                parsed?.takeIf { AndroidColor.alpha(it) > 0 }
            }
            6 -> runCatching { AndroidColor.parseColor("#$hex") }.getOrNull()
            8 -> {
                // CSS #RRGGBBAA -> Android #AARRGGBB
                val rrggbb = hex.substring(0, 6)
                val aa = hex.substring(6, 8)
                val parsed = runCatching { AndroidColor.parseColor("#$aa$rrggbb") }.getOrNull()
                parsed?.takeIf { AndroidColor.alpha(it) > 0 }
            }
            else -> null
        } ?: return null
        return Color(parsedInt).copy(alpha = 1f)
    }

    val rgbMatch = Regex(
        "^rgba?\\(\\s*(\\d{1,3})\\s*,\\s*(\\d{1,3})\\s*,\\s*(\\d{1,3})(?:\\s*,\\s*([0-9]*\\.?[0-9]+))?\\s*\\)$"
    ).matchEntire(lower)
    if (rgbMatch != null) {
        val r = rgbMatch.groupValues[1].toIntOrNull()?.coerceIn(0, 255) ?: return null
        val g = rgbMatch.groupValues[2].toIntOrNull()?.coerceIn(0, 255) ?: return null
        val b = rgbMatch.groupValues[3].toIntOrNull()?.coerceIn(0, 255) ?: return null
        val aStr = rgbMatch.groupValues[4]
        if (aStr.isNotEmpty()) {
            val alpha = aStr.toFloatOrNull() ?: return null
            if (alpha <= 0f) return null
        }
        return Color(red = r, green = g, blue = b)
    }

    val named = runCatching { AndroidColor.parseColor(lower) }.getOrNull() ?: return null
    if (AndroidColor.alpha(named) <= 0) return null
    return Color(named).copy(alpha = 1f)
}

enum class AccentPalette(
    val label: String,
    val primaryLight: Color,
    val primaryDark: Color,
    val containerLight: Color,
    val containerDark: Color
) {
    OCEAN_BLUE(
        label = "NOVA Blue",
        primaryLight = Color(0xFF0284C7),
        primaryDark = Color(0xFF38BDF8),
        containerLight = Color(0xFFE0F2FE),
        containerDark = Color(0xFF0C4A6E)
    ),
    OCEAN_CYAN(
        label = "Ocean Cyan",
        primaryLight = Color(0xFF0891B2),
        primaryDark = Color(0xFF22D3EE),
        containerLight = Color(0xFFCFFAFE),
        containerDark = Color(0xFF164E63)
    ),
    SKY_BLUE(
        label = "Sky Blue",
        primaryLight = Color(0xFF0EA5E9),
        primaryDark = Color(0xFF7DD3FC),
        containerLight = Color(0xFFE0F2FE),
        containerDark = Color(0xFF075985)
    ),
    DEEP_NAVY(
        label = "Deep Navy",
        primaryLight = Color(0xFF1D4ED8),
        primaryDark = Color(0xFF60A5FA),
        containerLight = Color(0xFFDBEAFE),
        containerDark = Color(0xFF1E3A8A)
    ),
    PURPLE(
        label = "Purple",
        primaryLight = Color(0xFF7C3AED),
        primaryDark = Color(0xFFA78BFA),
        containerLight = Color(0xFFEDE9FE),
        containerDark = Color(0xFF4C1D95)
    ),
    LAVENDER(
        label = "Lavender",
        primaryLight = Color(0xFF8B5CF6),
        primaryDark = Color(0xFFC4B5FD),
        containerLight = Color(0xFFF3E8FF),
        containerDark = Color(0xFF5B21B6)
    ),
    VIOLET(
        label = "Violet",
        primaryLight = Color(0xFF9333EA),
        primaryDark = Color(0xFFC084FC),
        containerLight = Color(0xFFFAE8FF),
        containerDark = Color(0xFF581C87)
    ),
    ROYAL_INDIGO(
        label = "Indigo",
        primaryLight = Color(0xFF4F46E5),
        primaryDark = Color(0xFF818CF8),
        containerLight = Color(0xFFE0E7FF),
        containerDark = Color(0xFF312E81)
    ),
    PINK(
        label = "Pink",
        primaryLight = Color(0xFFDB2777),
        primaryDark = Color(0xFFF472B6),
        containerLight = Color(0xFFFCE7F3),
        containerDark = Color(0xFF831843)
    ),
    ROSE_QUARTZ(
        label = "Rose",
        primaryLight = Color(0xFFE11D48),
        primaryDark = Color(0xFFFB7185),
        containerLight = Color(0xFFFFE4E6),
        containerDark = Color(0xFF881337)
    ),
    CORAL(
        label = "Coral",
        primaryLight = Color(0xFFF43F5E),
        primaryDark = Color(0xFFFDA4AF),
        containerLight = Color(0xFFFFE4E6),
        containerDark = Color(0xFF9F1239)
    ),
    RED(
        label = "Red",
        primaryLight = Color(0xFFDC2626),
        primaryDark = Color(0xFFF87171),
        containerLight = Color(0xFFFEE2E2),
        containerDark = Color(0xFF7F1D1D)
    ),
    ORANGE(
        label = "Orange",
        primaryLight = Color(0xFFEA580C),
        primaryDark = Color(0xFFFB923C),
        containerLight = Color(0xFFFFEDD5),
        containerDark = Color(0xFF7C2D12)
    ),
    AMBER_GOLD(
        label = "Amber",
        primaryLight = Color(0xFFD97706),
        primaryDark = Color(0xFFFBBF24),
        containerLight = Color(0xFFFEF3C7),
        containerDark = Color(0xFF78350F)
    ),
    YELLOW(
        label = "Yellow",
        primaryLight = Color(0xFFCA8A04),
        primaryDark = Color(0xFFFACC15),
        containerLight = Color(0xFFFEF9C3),
        containerDark = Color(0xFF713F12)
    ),
    LIME(
        label = "Lime",
        primaryLight = Color(0xFF65A30D),
        primaryDark = Color(0xFFA3E635),
        containerLight = Color(0xFFECFCCB),
        containerDark = Color(0xFF365314)
    ),
    GREEN(
        label = "Green",
        primaryLight = Color(0xFF16A34A),
        primaryDark = Color(0xFF4ADE80),
        containerLight = Color(0xFFDCFCE7),
        containerDark = Color(0xFF14532D)
    ),
    EMERALD_TEAL(
        label = "Emerald",
        primaryLight = Color(0xFF059669),
        primaryDark = Color(0xFF34D399),
        containerLight = Color(0xFFD1FAE5),
        containerDark = Color(0xFF064E3B)
    ),
    MINT(
        label = "Mint",
        primaryLight = Color(0xFF10B981),
        primaryDark = Color(0xFF6EE7B7),
        containerLight = Color(0xFFD1FAE5),
        containerDark = Color(0xFF065F46)
    ),
    TEAL(
        label = "Teal",
        primaryLight = Color(0xFF0D9488),
        primaryDark = Color(0xFF2DD4BF),
        containerLight = Color(0xFFCCFBF1),
        containerDark = Color(0xFF134E4A)
    ),
    GRAPHITE(
        label = "Graphite",
        primaryLight = Color(0xFF475569),
        primaryDark = Color(0xFFCBD5E1),
        containerLight = Color(0xFFE2E8F0),
        containerDark = Color(0xFF334155)
    )
}
