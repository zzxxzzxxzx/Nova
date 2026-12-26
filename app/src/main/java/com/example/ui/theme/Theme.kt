package com.example.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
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

val NovaContentMaxWidth = 840.dp

/**
 * Material 3 spatial grid & elevation tokens for NOVA Browser.
 */
object NovaSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 20.dp
    val xxl = 24.dp
    val xxxl = 32.dp
}

object NovaElevation {
    val level0 = 0.dp
    val level1 = 1.dp
    val level2 = 3.dp
    val level3 = 6.dp
}

/**
 * Centralized NOVA UI 3.0 dimension & corner tokens.
 */
object NovaDimensions {
    val MinTouchTarget = 48.dp
    val OmniboxExpandedHeight = 56.dp
    val OmniboxCollapsedHeight = 28.dp
    val ControlCenterTileMinHeight = 56.dp
    val ControlCenterSquircleRadius = 20.dp
    val TabOverviewCardCornerRadius = 24.dp
}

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
        glassSurface = NovaLightSurfaceContainerLow,
        glassSurfaceElevated = NovaLightSurface,
        glassBorder = NovaLightOutlineVariant,
        accent = OceanBluePrimary,
        onAccent = Color.White,
        accentSoft = OceanBlueSoft,
        onAccentSoft = Color(0xFF0C4A6E),
        solidDialogBg = LightSolidDialogBg,
        surfaceElevated = NovaLightSurfaceContainerLow,
        secondaryText = LightOnSurfaceVariant,
        tertiaryText = LightTertiaryText,
        placeholderText = LightPlaceholderText,
        disabledText = LightDisabledText,
        dividerColor = NovaLightOutlineVariant,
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

val NovaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

/**
 * OLED-dark ColorScheme for Private mode tab overview and private chrome surfaces (#090B0E).
 */
fun privateOledColorScheme(): ColorScheme {
    val container = Color(0xFF281752)
    return darkColorScheme(
        primary = PrivateSecurityAccent,
        onPrimary = contrastOn(PrivateSecurityAccent),
        primaryContainer = container,
        onPrimaryContainer = Color(0xFFEDE9FE),
        secondary = Color(0xFF38BDF8),
        onSecondary = contrastOn(Color(0xFF38BDF8)),
        secondaryContainer = PrivateOledSurfaceHigh,
        onSecondaryContainer = AmoledOnSurface,
        tertiary = Color(0xFFC084FC),
        onTertiary = contrastOn(Color(0xFFC084FC)),
        tertiaryContainer = Color(0xFF3B1D6E),
        onTertiaryContainer = Color(0xFFF3E8FF),
        background = PrivateOledBackground,
        surface = PrivateOledSurface,
        surfaceContainerLowest = PrivateOledBackground,
        surfaceContainerLow = PrivateOledSurfaceLow,
        surfaceContainer = PrivateOledSurface,
        surfaceContainerHigh = PrivateOledSurfaceHigh,
        surfaceContainerHighest = Color(0xFF232B39),
        surfaceVariant = PrivateOledSurfaceHigh,
        onBackground = AmoledOnSurface,
        onSurface = AmoledOnSurface,
        onSurfaceVariant = AmoledOnSurfaceVariant,
        outline = Color(0xFF8B79C9),
        outlineVariant = PrivateOledBorder,
        error = DangerRoseDark,
        onError = Color(0xFF0F172A),
        errorContainer = DangerContainerDark,
        onErrorContainer = Color(0xFFFEE2E2),
        inverseSurface = Color(0xFFF8FAFC),
        inverseOnSurface = Color(0xFF0F172A),
        inversePrimary = Color(0xFF6D28D9)
    )
}

/**
 * Applies the OLED-dark Private theme subtree (safe even when the outer app is in Light mode).
 */
@Composable
fun NovaPrivateOledTheme(
    content: @Composable () -> Unit
) {
    val currentGlass = LocalNovaGlass.current
    val scheme = privateOledColorScheme()
    val privateGlass = currentGlass.copy(
        isDark = true,
        isIncognito = true,
        glassSurface = PrivateOledSurfaceLow,
        glassSurfaceElevated = PrivateOledSurface,
        glassBorder = PrivateOledBorder,
        accent = PrivateSecurityAccent,
        onAccent = contrastOn(PrivateSecurityAccent),
        accentSoft = scheme.primaryContainer,
        onAccentSoft = scheme.onPrimaryContainer,
        solidDialogBg = PrivateOledSurfaceHigh,
        surfaceElevated = PrivateOledSurfaceHigh,
        secondaryText = AmoledOnSurfaceVariant,
        tertiaryText = AmoledTertiaryText,
        placeholderText = AmoledPlaceholderText,
        disabledText = AmoledDisabledText,
        dividerColor = PrivateOledBorder,
        successColor = SecureEmeraldDark,
        warningColor = WarningAmberDark,
        errorColor = DangerRoseDark,
        successContainer = SecureContainerDark,
        warningContainer = WarningContainerDark,
        errorContainer = DangerContainerDark
    )
    CompositionLocalProvider(
        LocalNovaGlass provides privateGlass,
        LocalContentColor provides scheme.onBackground
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = Typography,
            shapes = NovaShapes,
            content = content
        )
    }
}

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
        uiOpacityDark.coerceIn(0.65f, 1.0f)
    } else {
        uiOpacityLight.coerceIn(0.65f, 1.0f)
    }

    val customPrimaryRaw = if (customAccentHex != 0L) Color(customAccentHex) else null
    val customPrimary = customPrimaryRaw?.let { resolveAdaptiveAccent(it, useDark) }
    val context = LocalContext.current

    // Dynamic color applies only when explicitly enabled, supported on Android 12+,
    // and not overridden by Incognito or a custom user HEX accent.
    val allowDynamicColor = dynamicColor &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        !isIncognito &&
        customAccentHex == 0L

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
                background = PrivateOledBackground,
                surface = PrivateOledSurface,
                surfaceContainerLowest = PrivateOledBackground,
                surfaceContainerLow = PrivateOledSurfaceLow,
                surfaceContainer = PrivateOledSurface,
                surfaceContainerHigh = PrivateOledSurfaceHigh,
                surfaceContainerHighest = Color(0xFF232B39),
                surfaceVariant = PrivateOledSurfaceHigh,
                onBackground = AmoledOnSurface,
                onSurface = AmoledOnSurface,
                onSurfaceVariant = AmoledOnSurfaceVariant,
                outline = Color(0xFF8B79C9),
                outlineVariant = PrivateOledBorder,
                error = DangerRoseDark,
                onError = Color(0xFF0F172A),
                errorContainer = DangerContainerDark,
                onErrorContainer = Color(0xFFFEE2E2),
                inverseSurface = Color(0xFFF8FAFC),
                inverseOnSurface = Color(0xFF0F172A),
                inversePrimary = Color(0xFF6D28D9)
            )
        }

        allowDynamicColor -> {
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
                    background = NovaLightBackground,
                    surface = NovaLightSurface,
                    surfaceContainerLowest = NovaLightSurfaceContainerLowest,
                    surfaceContainerLow = NovaLightSurfaceContainerLow,
                    surfaceContainer = NovaLightSurfaceContainer,
                    surfaceContainerHigh = NovaLightSurfaceContainerHigh,
                    surfaceContainerHighest = NovaLightSurfaceContainerHighest,
                    onBackground = LightOnSurface,
                    onSurface = LightOnSurface,
                    onSurfaceVariant = LightOnSurfaceVariant,
                    outline = NovaLightOutline,
                    outlineVariant = NovaLightOutlineVariant,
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
                background = NovaLightBackground,
                surface = NovaLightSurface,
                surfaceContainerLowest = NovaLightSurfaceContainerLowest,
                surfaceContainerLow = NovaLightSurfaceContainerLow,
                surfaceContainer = NovaLightSurfaceContainer,
                surfaceContainerHigh = NovaLightSurfaceContainerHigh,
                surfaceContainerHighest = NovaLightSurfaceContainerHighest,
                surfaceVariant = NovaLightSurfaceContainerHighest,
                onBackground = LightOnSurface,
                onSurface = LightOnSurface,
                onSurfaceVariant = LightOnSurfaceVariant,
                outline = NovaLightOutline,
                outlineVariant = NovaLightOutlineVariant,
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
    // Material 3 tonal surfaces replace translucent glassmorphism with clean solid/near-opaque layering.
    val glassTokens = NovaGlassTokens(
        isDark = useDark,
        isIncognito = isIncognito,
        glassSurface = baseScheme.surfaceContainerLow,
        glassSurfaceElevated = baseScheme.surfaceContainer,
        glassBorder = baseScheme.outlineVariant.copy(alpha = if (useDark) 0.72f else 0.85f),
        accent = resolvedAccent,
        onAccent = contrastOn(resolvedAccent),
        accentSoft = resolvedAccentSoft,
        onAccentSoft = baseScheme.onPrimaryContainer,
        solidDialogBg = when {
            isIncognito -> IncognitoSolidDialogBg
            useDark -> AmoledSolidDialogBg
            else -> LightSolidDialogBg
        },
        surfaceElevated = baseScheme.surfaceContainerHigh,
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

    val bottomChromeState = androidx.compose.runtime.remember { BottomChromeState() }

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
        LocalBottomChrome provides bottomChromeState,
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
