package com.example

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import com.example.ui.theme.AccentPalette
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.AmoledDisabledText
import com.example.ui.theme.AmoledOnSurface
import com.example.ui.theme.AmoledOnSurfaceVariant
import com.example.ui.theme.AmoledOutline
import com.example.ui.theme.AmoledPlaceholderText
import com.example.ui.theme.AmoledSolidDialogBg
import com.example.ui.theme.AmoledSurface
import com.example.ui.theme.AmoledSurfaceVariant
import com.example.ui.theme.AmoledTertiaryText
import com.example.ui.theme.DangerRoseDark
import com.example.ui.theme.DangerRoseLight
import com.example.ui.theme.IncognitoAccent
import com.example.ui.theme.IncognitoBg
import com.example.ui.theme.IncognitoOpaqueSurface
import com.example.ui.theme.IncognitoSolidDialogBg
import com.example.ui.theme.LightOnSurface
import com.example.ui.theme.LightOnSurfaceVariant
import com.example.ui.theme.LightSolidDialogBg
import com.example.ui.theme.PrivateOledBackground
import com.example.ui.theme.PrivateOledSurface
import com.example.ui.theme.PrivateOledSurfaceHigh
import com.example.ui.theme.PrivateSecurityAccent
import com.example.ui.theme.SecureEmeraldDark
import com.example.ui.theme.SecureEmeraldLight
import com.example.ui.theme.WarningAmberDark
import com.example.ui.theme.WarningAmberLight
import com.example.ui.theme.WarningContainerDark
import com.example.ui.theme.blendAccentContainer
import com.example.ui.theme.contrastOn
import com.example.ui.theme.resolveAdaptiveAccent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeContrastTest {

    private fun contrastRatio(fg: Color, bg: Color): Float {
        val l1 = fg.luminance()
        val l2 = bg.luminance()
        val lighter = maxOf(l1, l2)
        val darker = minOf(l1, l2)
        return (lighter + 0.05f) / (darker + 0.05f)
    }

    @Test
    fun `dark mode surface hierarchy and text levels meet WCAG contrast`() {
        val darkSurfaces = listOf(AmoledBlack, AmoledSurface, AmoledSolidDialogBg, AmoledSurfaceVariant)
        darkSurfaces.forEach { bg ->
            assertTrue("Primary text on $bg", contrastRatio(AmoledOnSurface, bg) >= 10f)
            assertTrue("Secondary text on $bg", contrastRatio(AmoledOnSurfaceVariant, bg) >= 6.5f)
            assertTrue("Tertiary text on $bg", contrastRatio(AmoledTertiaryText, bg) >= 4.0f)
            assertTrue("Placeholder text on $bg", contrastRatio(AmoledPlaceholderText, bg) >= 4.0f)
            assertTrue("Disabled text clearly visible yet subdued on $bg", contrastRatio(AmoledDisabledText, bg) >= 3.0f)
            assertTrue("Semantic error on $bg", contrastRatio(DangerRoseDark, bg) >= 4.5f)
            assertTrue("Semantic warning on $bg", contrastRatio(WarningAmberDark, bg) >= 4.5f)
            assertTrue("Semantic success on $bg", contrastRatio(SecureEmeraldDark, bg) >= 4.5f)
        }
        assertTrue("Outline boundary >= 3.0 on AmoledSurface", contrastRatio(AmoledOutline, AmoledSurface) >= 3.0f)
        assertTrue("Outline boundary >= 3.0 on AmoledSolidDialogBg", contrastRatio(AmoledOutline, AmoledSolidDialogBg) >= 3.0f)
        assertEquals(1.0f, AmoledSurface.alpha, 0.001f)
        assertEquals(1.0f, AmoledSolidDialogBg.alpha, 0.001f)
    }

    @Test
    fun `all 21 accent palettes meet WCAG AA contrast in both dark and light mode`() {
        AccentPalette.entries.forEach { palette ->
            val darkAccent = palette.primaryDark
            val darkOnAccent = contrastOn(darkAccent)
            val darkContainer = lerp(Color(0xFF0B111E), palette.containerDark, 0.62f)
            val darkOnContainer = contrastOn(darkContainer)

            assertTrue("${palette.name} dark accent on surface >= 4.5", contrastRatio(darkAccent, AmoledSurface) >= 4.5f)
            assertTrue("${palette.name} dark onAccent contrast >= 4.5", contrastRatio(darkOnAccent, darkAccent) >= 4.5f)
            assertTrue("${palette.name} dark onContainer contrast >= 4.5", contrastRatio(darkOnContainer, darkContainer) >= 4.5f)
            assertTrue("${palette.name} dark accent inside accentSoft >= 4.5", contrastRatio(darkAccent, darkContainer) >= 4.5f)

            val lightAccent = palette.primaryLight
            val lightOnAccent = contrastOn(lightAccent)
            val lightOnContainer = contrastOn(palette.containerLight)
            assertTrue("${palette.name} light onAccent >= 3.0", contrastRatio(lightOnAccent, lightAccent) >= 3.0f)
            assertTrue("${palette.name} light onContainer >= 4.5", contrastRatio(lightOnContainer, palette.containerLight) >= 4.5f)
        }
    }

    @Test
    fun `custom adaptive accents incognito and light semantic colors maintain accessible contrast`() {
        listOf(Color(0xFF000000), Color(0xFF0A192F), Color(0xFF4A044E), Color(0xFFFACC15)).forEach { raw ->
            val darkAdapted = resolveAdaptiveAccent(raw, isDark = true)
            val darkCont = blendAccentContainer(darkAdapted, isDark = true)
            assertTrue("Dark adapted $raw on surface >= 4.5", contrastRatio(darkAdapted, AmoledSurface) >= 4.5f)
            assertTrue("Dark adapted $raw onContainer >= 4.5", contrastRatio(contrastOn(darkCont), darkCont) >= 4.5f)
            assertTrue("Dark adapted $raw onPrimary >= 4.5", contrastRatio(contrastOn(darkAdapted), darkAdapted) >= 4.5f)

            val lightAdapted = resolveAdaptiveAccent(raw, isDark = false)
            assertTrue("Light adapted $raw on white >= 3.0", contrastRatio(lightAdapted, LightSolidDialogBg) >= 3.0f)
        }

        // Incognito tokens
        assertTrue(contrastRatio(AmoledOnSurface, IncognitoBg) >= 12f)
        assertTrue(contrastRatio(AmoledOnSurface, IncognitoOpaqueSurface) >= 12f)
        assertTrue(contrastRatio(AmoledOnSurface, IncognitoSolidDialogBg) >= 12f)
        assertTrue(contrastRatio(contrastOn(IncognitoAccent), IncognitoAccent) >= 4.5f)
        assertEquals(1.0f, IncognitoOpaqueSurface.alpha, 0.001f)
        assertEquals(1.0f, IncognitoSolidDialogBg.alpha, 0.001f)

        // Light mode primary/semantic contrast preserved
        assertTrue(contrastRatio(LightOnSurface, LightSolidDialogBg) >= 12f)
        assertTrue(contrastRatio(LightOnSurfaceVariant, LightSolidDialogBg) >= 7f)
        assertTrue(contrastRatio(DangerRoseLight, LightSolidDialogBg) >= 4.5f)
        assertTrue(contrastRatio(WarningAmberLight, LightSolidDialogBg) >= 4.5f)
        assertTrue(contrastRatio(SecureEmeraldLight, LightSolidDialogBg) >= 4.5f)
    }

    @Test
    fun `private OLED #090B0E surfaces secondary labels URLs and sleeping badges meet WCAG AA`() {
        val privateSurfaces = listOf(PrivateOledBackground, PrivateOledSurface, PrivateOledSurfaceHigh)
        privateSurfaces.forEach { bg ->
            assertTrue("Primary text on $bg >= 12:1", contrastRatio(AmoledOnSurface, bg) >= 12f)
            assertTrue("Secondary label / URL on $bg >= 7:1", contrastRatio(AmoledOnSurfaceVariant, bg) >= 7f)
            assertTrue("Tertiary metadata on $bg >= 4.5:1", contrastRatio(AmoledTertiaryText, bg) >= 4.5f)
            assertTrue("Private accent on $bg >= 4.5:1", contrastRatio(PrivateSecurityAccent, bg) >= 4.5f)
        }
        // Sleeping tab badge in Private OLED mode
        assertTrue(
            "Sleeping tab badge text on warningContainer >= 4.5:1",
            contrastRatio(WarningAmberDark, WarningContainerDark) >= 4.5f
        )
    }
}
