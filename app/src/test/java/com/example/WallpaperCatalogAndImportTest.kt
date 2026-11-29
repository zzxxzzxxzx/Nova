package com.example

import com.example.ui.wallpaper.WallpaperCatalog
import com.example.ui.wallpaper.WallpaperCategory
import com.example.ui.wallpaper.WallpaperImageUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WallpaperCatalogAndImportTest {

    @Test
    fun `wallpaper catalog contains all 18 categories, 57 presets, and preserves legacy ids`() {
        val nonAllCategories = WallpaperCategory.entries.filter { it != WallpaperCategory.ALL }
        assertEquals(18, nonAllCategories.size)
        assertEquals(57, WallpaperCatalog.presets.size)

        val expectedLabels = setOf(
            "Minimalist", "Abstract", "Nature", "Landscapes", "Ocean",
            "Mountains", "Architecture", "Geometric", "Gradient", "Dark AMOLED",
            "Artistic", "Pastel", "Futuristic", "Space", "Texture",
            "Monochrome", "Japanese-Inspired", "Urban"
        )
        assertEquals(expectedLabels, nonAllCategories.map { it.label }.toSet())

        // Unique IDs
        val ids = WallpaperCatalog.presets.map { it.id }
        assertEquals(ids.size, ids.distinct().size)

        // Every category has at least 2 presets (>= 3 primary across catalog)
        nonAllCategories.forEach { category ->
            val count = WallpaperCatalog.presets.count { category in it.categories }
            assertTrue("Category ${category.label} has only $count presets", count >= 3)
        }

        // Non-empty palettes for both light & dark modes
        WallpaperCatalog.presets.forEach { preset ->
            assertTrue("${preset.id} colors must not be empty", preset.colors.isNotEmpty())
            assertTrue("${preset.id} darkColors must not be empty", preset.darkColors.isNotEmpty())
        }

        // Legacy preset IDs preserved
        val legacyIds = setOf(
            "AURORA_LAVENDER",
            "OCEAN_MIST",
            "OBSIDIAN_NIGHT",
            "ALPINE_DUSK",
            "PURE_SKY_GRADIENT"
        )
        legacyIds.forEach { id ->
            assertEquals(id, WallpaperCatalog.findById(id).id)
        }
    }

    @Test
    fun `wallpaper image utils computes sample size, scaled bounds, MIME filtering, and magic headers`() {
        assertEquals(1, WallpaperImageUtils.computeSampleSize(1080, 1920))
        assertEquals(2, WallpaperImageUtils.computeSampleSize(4320, 3240))
        assertEquals(4, WallpaperImageUtils.computeSampleSize(8640, 6480))

        assertEquals(1080 to 1920, WallpaperImageUtils.computeScaledDimensions(1080, 1920))
        assertEquals(2160 to 1080, WallpaperImageUtils.computeScaledDimensions(4320, 2160))

        assertTrue(WallpaperImageUtils.isRejectedNonImageMime("application/pdf"))
        assertTrue(WallpaperImageUtils.isRejectedNonImageMime("video/mp4"))
        assertFalse(WallpaperImageUtils.isRejectedNonImageMime("image/png"))
        assertFalse(WallpaperImageUtils.isRejectedNonImageMime("image/heic"))
        assertFalse(WallpaperImageUtils.isRejectedNonImageMime("application/octet-stream"))
        assertFalse(WallpaperImageUtils.isRejectedNonImageMime(null))

        assertEquals("jpeg", WallpaperImageUtils.sniffImageFormat(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte())))
        assertEquals("png", WallpaperImageUtils.sniffImageFormat(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)))
        assertEquals("gif", WallpaperImageUtils.sniffImageFormat("GIF89a".toByteArray()))
        assertEquals("webp", WallpaperImageUtils.sniffImageFormat("RIFF\u0000\u0000\u0000\u0000WEBP".toByteArray()))
        assertEquals("bmp", WallpaperImageUtils.sniffImageFormat("BM\u0000\u0000".toByteArray()))
        assertEquals("heic", WallpaperImageUtils.sniffImageFormat("\u0000\u0000\u0000\u0018ftypheic".toByteArray()))
        assertNull(WallpaperImageUtils.sniffImageFormat("%PDF-1.7".toByteArray()))
    }
}
