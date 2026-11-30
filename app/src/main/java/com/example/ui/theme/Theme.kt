package com.example.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Shapes
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.settings.ThemeMode
import com.example.data.settings.TransparencyPreset
import com.example.data.settings.UiDensity
import com.example.data.settings.WallpaperOption

data class NovaGlassTokens(
    val isDark: Boolean,
    val isIncognito: Boolean,
    val glassSurface: Color,
    val glassSurfaceElevated: Color,
    val glassBorder: Color,
    val accent: Color,
    val onAccent: Color,
    val accentSoft: Color,
    val onAccentSoft: Color,
    val solidDialogBg: Color,
    val surfaceElevated: Color,
    val secondaryText: Color,
    val tertiaryText: Color,
    val placeholderText: Color,
    val disabledText: Color,
    val dividerColor: Color,
    val successColor: Color,
    val warningColor: Color,
    val errorColor: Color,
    val successContainer: Color,
    val warningContainer: Color,
    val errorContainer: Color,
    val compactMode: Boolean,
    val smoothAnimations: Boolean,
    val uiOpacity: Float,
    val wallpaperOption: WallpaperOption
)

val LocalNovaGlass = staticCompositionLocalOf {
    NovaGlassTokens(
        isDark = false,
        isIncognito = false,
        glassSurface = LightGlassSurface,
        glassSurfaceElevated = LightGlassSurfaceElevated,
        glassBorder = LightGlassBorder,
        accent = OceanBluePrimary,
        onAccent = Color.White,
        accentSoft = OceanBlueSoft,
        onAccentSoft = Color(0xFF0C4A6E),
        solidDialogBg = LightSolidDialogBg,
        surfaceElevated = Color(0xFFF8FAFC),
        secondaryText = LightOnSurfaceVariant,
        tertiaryText = LightTertiaryText,
        placeholderText = LightPlaceholderText,
        disabledText = LightDisabledText,
        dividerColor = Color(0xFFCBD5E1),
        successColor = SecureEmeraldLight,
        warningColor = WarningAmberLight,
        errorColor = DangerRoseLight,
        successContainer = SecureContainerLight,
        warningContainer = WarningContainerLight,
        errorContainer = DangerContainerLight,
        compactMode = false,
        smoothAnimations = true,
        uiOpacity = TransparencyPreset.DEFAULT.lightAlpha,
        wallpaperOption = WallpaperOption.AURORA
    )
}

private val NovaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun NovaBrowserTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    dynamicColor: Boolean = false,
    accentPalette: AccentPalette = AccentPalette.OCEAN_BLUE,
    customAccentHex: Long = 0L,
    uiDensity: UiDensity = UiDensity.COMFORTABLE,
    smoothAnimations: Boolean = true,
    uiOpacityLight: Float = TransparencyPreset.DEFAULT.lightAlpha,
    uiOpacityDark: Float = TransparencyPreset.DEFAULT.darkAlpha,
    wallpaperOption: WallpaperOption = WallpaperOption.AURORA,
    isIncognito: Boolean = false,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when {
        isIncognito -> true
        themeMode == ThemeMode.DARK_AMOLED -> true
        themeMode == ThemeMode.LIGHT -> false
        else -> systemDark
    }

    val clampedAlpha = if (useDark) {
        uiOpacityDark.coerceIn(0.42f, 0.98f)
    } else {
        uiOpacityLight.coerceIn(0.45f, 0.98f)
    }
    val elevatedAlpha = (clampedAlpha + 0.08f).coerceAtMost(0.98f)
    val borderAlpha = if (useDark) (0.28f + clampedAlpha * 0.16f) else (0.18f + clampedAlpha * 0.18f)

    val customPrimaryRaw = if (customAccentHex != 0L) Color(customAccentHex) else null
    val customPrimary = customPrimaryRaw?.let { resolveAdaptiveAccent(it, useDark) }
    val context = LocalContext.current

    val glassLightSurface = Color(0xFFFFFFFF).copy(alpha = clampedAlpha)
    val glassDarkSurface = AmoledSurface.copy(alpha = clampedAlpha)
    val glassIncognitoSurface = Color(0xFF18142C).copy(alpha = clampedAlpha.coerceAtLeast(0.76f))

    val baseScheme = when {
        isIncognito -> {
            val container = Color(0xFF281752)
            darkColorScheme(
                primary = IncognitoAccent,
                onPrimary = contrastOn(IncognitoAccent),
                primaryContainer = container,
                onPrimaryContainer = Color(0xFFEDE9FE),
                secondary = Color(0xFF38BDF8),
                onSecondary = contrastOn(Color(0xFF38BDF8)),
                secondaryContainer = container,
                onSecondaryContainer = Color(0xFFEDE9FE),
                tertiary = Color(0xFFC084FC),
                onTertiary = contrastOn(Color(0xFFC084FC)),
                tertiaryContainer = Color(0xFF3B1D6E),
                onTertiaryContainer = Color(0xFFF3E8FF),
                background = IncognitoBg,
                surface = IncognitoOpaqueSurface,
                surfaceContainerLowest = Color(0xFF090712),
                surfaceContainerLow = Color(0xFF110E21),
                surfaceContainer = Color(0xFF18142C),
                surfaceContainerHigh = IncognitoSolidDialogBg,
                surfaceContainerHighest = Color(0xFF28214D),
                surfaceVariant = Color(0xFF262044),
                onBackground = AmoledOnSurface,
                onSurface = AmoledOnSurface,
                onSurfaceVariant = Color(0xFFD8CCFF),
                outline = Color(0xFF8B79C9),
                outlineVariant = Color(0xFF3A3060),
                error = DangerRoseDark,
                onError = Color(0xFF0F172A),
                errorContainer = DangerContainerDark,
                onErrorContainer = Color(0xFFFEE2E2),
                inverseSurface = Color(0xFFF8FAFC),
                inverseOnSurface = Color(0xFF0F172A),
                inversePrimary = Color(0xFF6D28D9)
            )
        }

        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (useDark) {
                val dyn = dynamicDarkColorScheme(context)
                val resolvedPrimary = resolveAdaptiveAccent(dyn.primary, isDark = true)
                val resolvedContainer = lerp(Color(0xFF0B111E), dyn.primaryContainer, 0.62f)
                val resolvedSecContainer = lerp(Color(0xFF0B111E), dyn.secondaryContainer, 0.62f)
                dyn.copy(
                    primary = resolvedPrimary,
                    onPrimary = contrastOn(resolvedPrimary),
                    primaryContainer = resolvedContainer,
                    onPrimaryContainer = contrastOn(resolvedContainer),
                    onSecondary = contrastOn(dyn.secondary),
                    secondaryContainer = resolvedSecContainer,
                    onSecondaryContainer = contrastOn(resolvedSecContainer),
                    onTertiary = contrastOn(dyn.tertiary),
                    background = AmoledBlack,
                    surface = AmoledSurface,
                    surfaceContainerLowest = Color(0xFF060911),
                    surfaceContainerLow = Color(0xFF0F1623),
                    surfaceContainer = Color(0xFF151E2E),
                    surfaceContainerHigh = AmoledSolidDialogBg,
                    surfaceContainerHighest = Color(0xFF222E45),
                    surfaceVariant = AmoledSurfaceVariant,
                    onBackground = AmoledOnSurface,
                    onSurface = AmoledOnSurface,
                    onSurfaceVariant = AmoledOnSurfaceVariant,
                    outline = AmoledOutline,
                    outlineVariant = AmoledOutlineVariant,
                    error = DangerRoseDark,
                    onError = Color(0xFF0F172A),
                    errorContainer = DangerContainerDark,
                    onErrorContainer = Color(0xFFFEE2E2),
                    inverseSurface = Color(0xFFF8FAFC),
                    inverseOnSurface = Color(0xFF0F172A)
                )
            } else {
                val dyn = dynamicLightColorScheme(context)
                dyn.copy(
                    onPrimary = contrastOn(dyn.primary),
                    onPrimaryContainer = contrastOn(dyn.primaryContainer),
                    onSecondary = contrastOn(dyn.secondary),
                    onSecondaryContainer = contrastOn(dyn.secondaryContainer),
                    surface = Color(0xFFFFFFFF),
                    surfaceContainerLowest = Color(0xFFFFFFFF),
                    surfaceContainerLow = Color(0xFFF8FAFC),
                    surfaceContainer = Color(0xFFF1F5F9),
                    surfaceContainerHigh = LightSolidDialogBg,
                    surfaceContainerHighest = Color(0xFFE2E8F0),
                    onBackground = LightOnSurface,
                    onSurface = LightOnSurface,
                    onSurfaceVariant = LightOnSurfaceVariant,
                    outline = Color(0xFF94A3B8),
                    outlineVariant = Color(0xFFCBD5E1),
                    error = DangerRoseLight,
                    onError = Color.White,
                    errorContainer = DangerContainerLight,
                    onErrorContainer = Color(0xFF7F1D1D)
                )
            }
        }

        useDark -> {
            val primary = customPrimary ?: accentPalette.primaryDark
            val container = customPrimary?.let { blendAccentContainer(it, isDark = true) }
                ?: lerp(Color(0xFF0B111E), accentPalette.containerDark, 0.62f)
            val secondary = Color(0xFF38BDF8)
            darkColorScheme(
                primary = primary,
                onPrimary = contrastOn(primary),
                primaryContainer = container,
                onPrimaryContainer = contrastOn(container),
                secondary = secondary,
                onSecondary = contrastOn(secondary),
                secondaryContainer = container,
                onSecondaryContainer = contrastOn(container),
                tertiary = Color(0xFF6EE7B7),
                onTertiary = contrastOn(Color(0xFF6EE7B7)),
                tertiaryContainer = Color(0xFF064E3B),
                onTertiaryContainer = Color(0xFFD1FAE5),
                background = AmoledBlack,
                surface = AmoledSurface,
                surfaceContainerLowest = Color(0xFF060911),
                surfaceContainerLow = Color(0xFF0F1623),
                surfaceContainer = Color(0xFF151E2E),
                surfaceContainerHigh = AmoledSolidDialogBg,
                surfaceContainerHighest = Color(0xFF222E45),
                surfaceVariant = AmoledSurfaceVariant,
                onBackground = AmoledOnSurface,
                onSurface = AmoledOnSurface,
                onSurfaceVariant = AmoledOnSurfaceVariant,
                outline = AmoledOutline,
                outlineVariant = AmoledOutlineVariant,
                error = DangerRoseDark,
                onError = Color(0xFF0F172A),
                errorContainer = DangerContainerDark,
                onErrorContainer = Color(0xFFFEE2E2),
                inverseSurface = Color(0xFFF8FAFC),
                inverseOnSurface = Color(0xFF0F172A),
                inversePrimary = OceanBlueDeep
            )
        }

        else -> {
            val primary = customPrimary ?: accentPalette.primaryLight
            val container = customPrimary?.let { blendAccentContainer(it, isDark = false) }
                ?: accentPalette.containerLight
            lightColorScheme(
                primary = primary,
                onPrimary = contrastOn(primary),
                primaryContainer = container,
                onPrimaryContainer = contrastOn(container),
                secondary = OceanBlueBright,
                onSecondary = contrastOn(OceanBlueBright),
                secondaryContainer = container,
                onSecondaryContainer = contrastOn(container),
                tertiary = Color(0xFF0D9488),
                onTertiary = Color.White,
                tertiaryContainer = Color(0xFFCCFBF1),
                onTertiaryContainer = Color(0xFF134E4A),
                background = Color(0xFFF3F7FC),
                surface = Color(0xFFFFFFFF),
                surfaceContainerLowest = Color(0xFFFFFFFF),
                surfaceContainerLow = Color(0xFFF8FAFC),
                surfaceContainer = Color(0xFFF1F5F9),
                surfaceContainerHigh = LightSolidDialogBg,
                surfaceContainerHighest = Color(0xFFE2E8F0),
                surfaceVariant = Color(0xFFE2E8F0),
                onBackground = LightOnSurface,
                onSurface = LightOnSurface,
                onSurfaceVariant = LightOnSurfaceVariant,
                outline = Color(0xFF94A3B8),
                outlineVariant = Color(0xFFCBD5E1),
                error = DangerRoseLight,
                onError = Color.White,
                errorContainer = DangerContainerLight,
                onErrorContainer = Color(0xFF7F1D1D),
                inverseSurface = Color(0xFF0F172A),
                inverseOnSurface = Color(0xFFF8FAFC),
                inversePrimary = Color(0xFF38BDF8)
            )
        }
    }

    val resolvedAccent = if (isIncognito) IncognitoAccent else baseScheme.primary
    val resolvedAccentSoft = baseScheme.primaryContainer
    val glassTokens = NovaGlassTokens(
        isDark = useDark,
        isIncognito = isIncognito,
        glassSurface = when {
            isIncognito -> glassIncognitoSurface
            useDark -> glassDarkSurface
            else -> glassLightSurface
        },
        glassSurfaceElevated = when {
            isIncognito -> Color(0xFF201A3B).copy(alpha = elevatedAlpha.coerceAtLeast(0.84f))
            useDark -> Color(0xFF182235).copy(alpha = elevatedAlpha)
            else -> Color(0xFFFFFFFF).copy(alpha = elevatedAlpha)
        },
        glassBorder = when {
            isIncognito -> Color(0xFFA78BFA).copy(alpha = 0.42f)
            useDark -> Color(0xFF94A3B8).copy(alpha = borderAlpha)
            else -> Color(0xFF94A3B8).copy(alpha = borderAlpha)
        },
        accent = resolvedAccent,
        onAccent = contrastOn(resolvedAccent),
        accentSoft = resolvedAccentSoft,
        onAccentSoft = baseScheme.onPrimaryContainer,
        solidDialogBg = when {
            isIncognito -> IncognitoSolidDialogBg
            useDark -> AmoledSolidDialogBg
            else -> LightSolidDialogBg
        },
        surfaceElevated = when {
            isIncognito -> IncognitoSolidDialogBg
            useDark -> AmoledSolidDialogBg
            else -> Color(0xFFF8FAFC)
        },
        secondaryText = baseScheme.onSurfaceVariant,
        tertiaryText = if (useDark) AmoledTertiaryText else LightTertiaryText,
        placeholderText = if (useDark) AmoledPlaceholderText else LightPlaceholderText,
        disabledText = if (useDark) AmoledDisabledText else LightDisabledText,
        dividerColor = baseScheme.outlineVariant,
        successColor = if (useDark) SecureEmeraldDark else SecureEmeraldLight,
        warningColor = if (useDark) WarningAmberDark else WarningAmberLight,
        errorColor = if (useDark) DangerRoseDark else DangerRoseLight,
        successContainer = if (useDark) SecureContainerDark else SecureContainerLight,
        warningContainer = if (useDark) WarningContainerDark else WarningContainerLight,
        errorContainer = if (useDark) DangerContainerDark else DangerContainerLight,
        compactMode = uiDensity == UiDensity.COMPACT,
        smoothAnimations = smoothAnimations,
        uiOpacity = clampedAlpha,
        wallpaperOption = wallpaperOption
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        LaunchedEffect(view, useDark) {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !useDark
                    isAppearanceLightNavigationBars = !useDark
                }
            }
        }
    }

    CompositionLocalProvider(
        LocalNovaGlass provides glassTokens,
        LocalContentColor provides baseScheme.onBackground
    ) {
        MaterialTheme(
            colorScheme = baseScheme,
            typography = Typography,
            shapes = NovaShapes,
            content = content
        )
    }
}

@Composable
fun novaOutlinedTextFieldColors(
    focusedContainerColor: Color = Color.Transparent,
    unfocusedContainerColor: Color = Color.Transparent,
    focusedBorderColor: Color = LocalNovaGlass.current.accent,
    unfocusedBorderColor: Color = MaterialTheme.colorScheme.outline
): TextFieldColors {
    val glass = LocalNovaGlass.current
    return OutlinedTextFieldDefaults.colors(
        focusedTextColor = MaterialTheme.colorScheme.onSurface,
        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
        disabledTextColor = glass.disabledText,
        cursorColor = glass.accent,
        focusedContainerColor = focusedContainerColor,
        unfocusedContainerColor = unfocusedContainerColor,
        disabledContainerColor = focusedContainerColor.copy(alpha = 0.5f),
        focusedBorderColor = focusedBorderColor,
        unfocusedBorderColor = unfocusedBorderColor,
        disabledBorderColor = MaterialTheme.colorScheme.outlineVariant,
        focusedLabelColor = glass.accent,
        unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
        focusedPlaceholderColor = glass.placeholderText,
        unfocusedPlaceholderColor = glass.placeholderText,
        focusedLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unfocusedLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        focusedTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unfocusedTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        errorBorderColor = glass.errorColor,
        errorLabelColor = glass.errorColor,
        errorSupportingTextColor = glass.errorColor,
        errorCursorColor = glass.errorColor
    )
}
