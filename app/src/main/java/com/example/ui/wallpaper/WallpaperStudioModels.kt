package com.example.ui.wallpaper

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.settings.BrowserSettings
import com.example.data.settings.WallpaperAlignment
import com.example.data.settings.WallpaperScaleMode
import com.example.ui.theme.LocalNovaGlass
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

enum class WallpaperCategory(val label: String) {
    ALL("All"),
    MINIMALIST("Minimalist"),
    ABSTRACT("Abstract"),
    NATURE("Nature"),
    LANDSCAPES("Landscapes"),
    OCEAN("Ocean"),
    MOUNTAINS("Mountains"),
    ARCHITECTURE("Architecture"),
    GEOMETRIC("Geometric"),
    GRADIENTS("Gradient"),
    DARK_AMOLED("Dark AMOLED"),
    ARTISTIC("Artistic"),
    SOFT_PASTEL("Pastel"),
    FUTURISTIC("Futuristic"),
    SPACE("Space"),
    TEXTURE("Texture"),
    MONOCHROME("Monochrome"),
    JAPANESE("Japanese-Inspired"),
    URBAN("Urban")
}

enum class WallpaperArtStyle {
    DRAWABLE,
    MINIMAL_ZEN,
    ABSTRACT_RIBBONS,
    NATURE_CANOPY,
    LANDSCAPE_HORIZON,
    COASTAL_OCEAN,
    ALPINE_MOUNTAINS,
    ARCHITECTURAL_ATRIUM,
    MESH_GRADIENT,
    AMOLED_VOID,
    GEOMETRIC_PRISM,
    ARTISTIC_STROKES,
    PASTEL_CLOUDWASH,
    FUTURISTIC_CYBER,
    COSMIC_SPACE,
    SURFACE_TEXTURE,
    MONOCHROME_NOIR,
    JAPANESE_UKIYO,
    URBAN_SKYLINE
}

data class WallpaperPresetItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val categories: Set<WallpaperCategory>,
    val artStyle: WallpaperArtStyle,
    @DrawableRes val drawableRes: Int = 0,
    val colors: List<Color>,
    val darkColors: List<Color> = colors,
    val accentHint: Color = Color(0xFF0284C7),
    val variant: Int = 0
)

object WallpaperCatalog {
    val presets: List<WallpaperPresetItem> = listOf(
        // Bundled High-Res Artwork
        WallpaperPresetItem(
            id = "AURORA_LAVENDER",
            title = "Aurora Lavender",
            subtitle = "Silk atmospheric waves",
            categories = setOf(WallpaperCategory.ABSTRACT, WallpaperCategory.SOFT_PASTEL),
            artStyle = WallpaperArtStyle.DRAWABLE,
            drawableRes = R.drawable.img_wallpaper_aurora,
            colors = listOf(Color(0xFFE0E7FF), Color(0xFFF3E8FF), Color(0xFFBAE6FD)),
            darkColors = listOf(Color(0xFF17132B), Color(0xFF1E1B4B), Color(0xFF090D16)),
            accentHint = Color(0xFF8B5CF6)
        ),
        WallpaperPresetItem(
            id = "OCEAN_MIST",
            title = "Ocean Mist",
            subtitle = "Translucent coastal breeze",
            categories = setOf(WallpaperCategory.OCEAN, WallpaperCategory.NATURE),
            artStyle = WallpaperArtStyle.DRAWABLE,
            drawableRes = R.drawable.img_wallpaper_ocean,
            colors = listOf(Color(0xFFCCFBF1), Color(0xFFBAE6FD), Color(0xFFE0F2FE)),
            darkColors = listOf(Color(0xFF071E26), Color(0xFF0C2D48), Color(0xFF050A12)),
            accentHint = Color(0xFF0284C7)
        ),
        WallpaperPresetItem(
            id = "OBSIDIAN_NIGHT",
            title = "Obsidian Night",
            subtitle = "Deep contrast midnight glass",
            categories = setOf(WallpaperCategory.DARK_AMOLED, WallpaperCategory.MINIMALIST),
            artStyle = WallpaperArtStyle.DRAWABLE,
            drawableRes = R.drawable.img_wallpaper_amoled,
            colors = listOf(Color(0xFF090D16), Color(0xFF111827), Color(0xFF030712)),
            darkColors = listOf(Color(0xFF05070C), Color(0xFF0E1424), Color(0xFF020408)),
            accentHint = Color(0xFF38BDF8)
        ),

        // Minimalist
        WallpaperPresetItem(
            id = "PURE_SKY_GRADIENT",
            title = "Nordic Frost",
            subtitle = "Clean cool horizon",
            categories = setOf(WallpaperCategory.MINIMALIST, WallpaperCategory.GRADIENTS),
            artStyle = WallpaperArtStyle.MINIMAL_ZEN,
            colors = listOf(Color(0xFFF0F7FF), Color(0xFFDCEBFF), Color(0xFF93C5FD)),
            darkColors = listOf(Color(0xFF080D1A), Color(0xFF111B33), Color(0xFF1E3A5F)),
            accentHint = Color(0xFF0EA5E9),
            variant = 0
        ),
        WallpaperPresetItem(
            id = "MINIMAL_STONE",
            title = "Alabaster Pebble",
            subtitle = "Warm architectural clay",
            categories = setOf(WallpaperCategory.MINIMALIST),
            artStyle = WallpaperArtStyle.MINIMAL_ZEN,
            colors = listOf(Color(0xFFF8F6F2), Color(0xFFEAE4DC), Color(0xFFC2B8AD)),
            darkColors = listOf(Color(0xFF141311), Color(0xFF211F1C), Color(0xFF3D3832)),
            accentHint = Color(0xFF78716C),
            variant = 1
        ),
        WallpaperPresetItem(
            id = "ZEN_ECLIPSE",
            title = "Zen Horizon",
            subtitle = "Balanced hairline ring",
            categories = setOf(WallpaperCategory.MINIMALIST, WallpaperCategory.DARK_AMOLED),
            artStyle = WallpaperArtStyle.MINIMAL_ZEN,
            colors = listOf(Color(0xFFEEF2F6), Color(0xFFDDE5EE), Color(0xFF64748B)),
            darkColors = listOf(Color(0xFF030508), Color(0xFF0B111C), Color(0xFF38BDF8)),
            accentHint = Color(0xFF475569),
            variant = 2
        ),

        // Abstract
        WallpaperPresetItem(
            id = "SILK_RIBBONS",
            title = "Cobalt Flow",
            subtitle = "Layered luminous ribbons",
            categories = setOf(WallpaperCategory.ABSTRACT),
            artStyle = WallpaperArtStyle.ABSTRACT_RIBBONS,
            colors = listOf(Color(0xFFDBEAFE), Color(0xFF60A5FA), Color(0xFF1D4ED8), Color(0xFF93C5FD)),
            darkColors = listOf(Color(0xFF091326), Color(0xFF1E3A8A), Color(0xFF38BDF8), Color(0xFF0F172A)),
            accentHint = Color(0xFF2563EB),
            variant = 0
        ),
        WallpaperPresetItem(
            id = "SOLAR_FLARE_RIBBON",
            title = "Solar Prism",
            subtitle = "Amber & coral sweeps",
            categories = setOf(WallpaperCategory.ABSTRACT, WallpaperCategory.ARTISTIC),
            artStyle = WallpaperArtStyle.ABSTRACT_RIBBONS,
            colors = listOf(Color(0xFFFFF7ED), Color(0xFFFDBA74), Color(0xFFFB7185), Color(0xFFF59E0B)),
            darkColors = listOf(Color(0xFF1F0C08), Color(0xFF7C2D12), Color(0xFFBE123C), Color(0xFFF59E0B)),
            accentHint = Color(0xFFEA580C),
            variant = 1
        ),
        WallpaperPresetItem(
            id = "NEBULA_SILK",
            title = "Ultraviolet Wave",
            subtitle = "Fluid plum & cyan folds",
            categories = setOf(WallpaperCategory.ABSTRACT, WallpaperCategory.GRADIENTS),
            artStyle = WallpaperArtStyle.ABSTRACT_RIBBONS,
            colors = listOf(Color(0xFFF5F3FF), Color(0xFFC084FC), Color(0xFF06B6D4), Color(0xFF7C3AED)),
            darkColors = listOf(Color(0xFF0D061A), Color(0xFF581C87), Color(0xFF0E7490), Color(0xFF04070F)),
            accentHint = Color(0xFF7C3AED),
            variant = 2
        ),

        // Nature
        WallpaperPresetItem(
            id = "FOREST_SILHOUETTE",
            title = "Misty Pines",
            subtitle = "Layered evergreen valley",
            categories = setOf(WallpaperCategory.NATURE, WallpaperCategory.LANDSCAPES),
            artStyle = WallpaperArtStyle.NATURE_CANOPY,
            colors = listOf(Color(0xFFECFDF5), Color(0xFFA7F3D0), Color(0xFF10B981), Color(0xFF064E3B)),
            darkColors = listOf(Color(0xFF041C16), Color(0xFF064E3B), Color(0xFF022C22), Color(0xFF020B08)),
            accentHint = Color(0xFF10B981),
            variant = 0
        ),
        WallpaperPresetItem(
            id = "AUTUMN_GROVE",
            title = "Cedar Canopy",
            subtitle = "Golden sunlit foliage",
            categories = setOf(WallpaperCategory.NATURE),
            artStyle = WallpaperArtStyle.NATURE_CANOPY,
            colors = listOf(Color(0xFFFEF3C7), Color(0xFFFDE68A), Color(0xFFD97706), Color(0xFF78350F)),
            darkColors = listOf(Color(0xFF1A1006), Color(0xFF451A03), Color(0xFF78350F), Color(0xFF140B04)),
            accentHint = Color(0xFFD97706),
            variant = 1
        ),
        WallpaperPresetItem(
            id = "BAMBOO_DEW",
            title = "Jade Bamboo",
            subtitle = "Morning mist over stalks",
            categories = setOf(WallpaperCategory.NATURE, WallpaperCategory.MINIMALIST),
            artStyle = WallpaperArtStyle.NATURE_CANOPY,
            colors = listOf(Color(0xFFF0FDF4), Color(0xFFDCFCE7), Color(0xFF22C55E), Color(0xFF14532D)),
            darkColors = listOf(Color(0xFF03140A), Color(0xFF0B2E19), Color(0xFF15803D), Color(0xFF020B05)),
            accentHint = Color(0xFF16A34A),
            variant = 2
        ),

        // Landscapes
        WallpaperPresetItem(
            id = "DESERT_DUNES",
            title = "Sahara Dunes",
            subtitle = "Sculpted terracotta sand",
            categories = setOf(WallpaperCategory.LANDSCAPES),
            artStyle = WallpaperArtStyle.LANDSCAPE_HORIZON,
            colors = listOf(Color(0xFFFFEDD5), Color(0xFFFDBA74), Color(0xFFEA580C), Color(0xFF9A3412)),
            darkColors = listOf(Color(0xFF1F0E08), Color(0xFF431407), Color(0xFF9A3412), Color(0xFF170804)),
            accentHint = Color(0xFFEA580C),
            variant = 0
        ),
        WallpaperPresetItem(
            id = "TWILIGHT_MEADOW",
            title = "Twilight Steppe",
            subtitle = "Violet dusk rolling hills",
            categories = setOf(WallpaperCategory.LANDSCAPES, WallpaperCategory.SOFT_PASTEL),
            artStyle = WallpaperArtStyle.LANDSCAPE_HORIZON,
            colors = listOf(Color(0xFFFDE68A), Color(0xFFF9A8D4), Color(0xFF8B5CF6), Color(0xFF4C1D95)),
            darkColors = listOf(Color(0xFF130B24), Color(0xFF3B0764), Color(0xFF6D28D9), Color(0xFF0A0514)),
            accentHint = Color(0xFF8B5CF6),
            variant = 1
        ),
        WallpaperPresetItem(
            id = "ARCTIC_FJORD",
            title = "Arctic Fjord",
            subtitle = "Glacial dawn over cliffs",
            categories = setOf(WallpaperCategory.LANDSCAPES, WallpaperCategory.OCEAN),
            artStyle = WallpaperArtStyle.LANDSCAPE_HORIZON,
            colors = listOf(Color(0xFFE0F2FE), Color(0xFF7DD3FC), Color(0xFF0369A1), Color(0xFF0F172A)),
            darkColors = listOf(Color(0xFF030B14), Color(0xFF0C2438), Color(0xFF0369A1), Color(0xFF02060B)),
            accentHint = Color(0xFF0284C7),
            variant = 2
        ),

        // Ocean
        WallpaperPresetItem(
            id = "CYBER_TEAL",
            title = "Deep Abyss",
            subtitle = "Bioluminescent sea currents",
            categories = setOf(WallpaperCategory.OCEAN, WallpaperCategory.DARK_AMOLED),
            artStyle = WallpaperArtStyle.COASTAL_OCEAN,
            colors = listOf(Color(0xFF0B2E36), Color(0xFF0F5257), Color(0xFF14B8A6), Color(0xFF041418)),
            darkColors = listOf(Color(0xFF030D10), Color(0xFF07262E), Color(0xFF0D9488), Color(0xFF020608)),
            accentHint = Color(0xFF14B8A6),
            variant = 0
        ),
        WallpaperPresetItem(
            id = "CORAL_REEF",
            title = "Lagoon Shallows",
            subtitle = "Turquoise sunlight ripples",
            categories = setOf(WallpaperCategory.OCEAN, WallpaperCategory.GRADIENTS),
            artStyle = WallpaperArtStyle.COASTAL_OCEAN,
            colors = listOf(Color(0xFFECFEFF), Color(0xFF67E8F9), Color(0xFF06B6D4), Color(0xFF0E7490)),
            darkColors = listOf(Color(0xFF041820), Color(0xFF083344), Color(0xFF0E7490), Color(0xFF020D12)),
            accentHint = Color(0xFF06B6D4),
            variant = 1
        ),
        WallpaperPresetItem(
            id = "PACIFIC_SWELL",
            title = "Pacific Swell",
            subtitle = "Indigo midnight surf",
            categories = setOf(WallpaperCategory.OCEAN),
            artStyle = WallpaperArtStyle.COASTAL_OCEAN,
            colors = listOf(Color(0xFFE0E7FF), Color(0xFF38BDF8), Color(0xFF1E40AF), Color(0xFF0F172A)),
            darkColors = listOf(Color(0xFF040914), Color(0xFF0F2557), Color(0xFF1D4ED8), Color(0xFF020409)),
            accentHint = Color(0xFF2563EB),
            variant = 2
        ),

        // Mountains
        WallpaperPresetItem(
            id = "ALPINE_DUSK",
            title = "Alpine Dusk",
            subtitle = "Warm alpenglow peaks",
            categories = setOf(WallpaperCategory.MOUNTAINS, WallpaperCategory.LANDSCAPES),
            artStyle = WallpaperArtStyle.ALPINE_MOUNTAINS,
            colors = listOf(Color(0xFFFDE68A), Color(0xFFFCA5A5), Color(0xFF6366F1), Color(0xFF1E1B4B)),
            darkColors = listOf(Color(0xFF1E1B4B), Color(0xFF312E81), Color(0xFF111827), Color(0xFF030712)),
            accentHint = Color(0xFF6366F1),
            variant = 0
        ),
        WallpaperPresetItem(
            id = "SNOW_SUMMITS",
            title = "Glacier Ridge",
            subtitle = "Crisp snow-dusted crests",
            categories = setOf(WallpaperCategory.MOUNTAINS, WallpaperCategory.MINIMALIST),
            artStyle = WallpaperArtStyle.ALPINE_MOUNTAINS,
            colors = listOf(Color(0xFFF8FAFC), Color(0xFFBAE6FD), Color(0xFF0284C7), Color(0xFF0F172A)),
            darkColors = listOf(Color(0xFF070D18), Color(0xFF1E293B), Color(0xFF334155), Color(0xFF020408)),
            accentHint = Color(0xFF0284C7),
            variant = 1
        ),
        WallpaperPresetItem(
            id = "VOLCANIC_SIERRA",
            title = "Volcanic Sierra",
            subtitle = "Crimson obsidian crags",
            categories = setOf(WallpaperCategory.MOUNTAINS, WallpaperCategory.DARK_AMOLED),
            artStyle = WallpaperArtStyle.ALPINE_MOUNTAINS,
            colors = listOf(Color(0xFFFEE2E2), Color(0xFFF87171), Color(0xFF991B1B), Color(0xFF1C1917)),
            darkColors = listOf(Color(0xFF140709), Color(0xFF450A0A), Color(0xFF7F1D1D), Color(0xFF090405)),
            accentHint = Color(0xFFDC2626),
            variant = 2
        ),

        // Architecture
        WallpaperPresetItem(
            id = "GEOMETRIC_GLASS",
            title = "Glass Atrium",
            subtitle = "Daylight steel & sky facets",
            categories = setOf(WallpaperCategory.ARCHITECTURE, WallpaperCategory.GEOMETRIC),
            artStyle = WallpaperArtStyle.ARCHITECTURAL_ATRIUM,
            colors = listOf(Color(0xFFF8FAFC), Color(0xFFCBD5E1), Color(0xFF64748B), Color(0xFF0EA5E9)),
            darkColors = listOf(Color(0xFF090D16), Color(0xFF1E293B), Color(0xFF334155), Color(0xFF38BDF8)),
            accentHint = Color(0xFF0284C7),
            variant = 0
        ),
        WallpaperPresetItem(
            id = "BRUTALIST_SAND",
            title = "Brutalist Concrete",
            subtitle = "Diagonal gallery shadows",
            categories = setOf(WallpaperCategory.ARCHITECTURE, WallpaperCategory.MINIMALIST),
            artStyle = WallpaperArtStyle.ARCHITECTURAL_ATRIUM,
            colors = listOf(Color(0xFFF5F5F4), Color(0xFFD6D3D1), Color(0xFF78716C), Color(0xFFA8A29E)),
            darkColors = listOf(Color(0xFF0C0A09), Color(0xFF1C1917), Color(0xFF44403C), Color(0xFF292524)),
            accentHint = Color(0xFF57534E),
            variant = 1
        ),
        WallpaperPresetItem(
            id = "NEON_SKYLINE",
            title = "Monolith Towers",
            subtitle = "Nocturnal glass reflections",
            categories = setOf(WallpaperCategory.ARCHITECTURE, WallpaperCategory.DARK_AMOLED),
            artStyle = WallpaperArtStyle.ARCHITECTURAL_ATRIUM,
            colors = listOf(Color(0xFF0F172A), Color(0xFF1E1B4B), Color(0xFF38BDF8), Color(0xFFA855F7)),
            darkColors = listOf(Color(0xFF03050A), Color(0xFF0F172A), Color(0xFF22D3EE), Color(0xFF8B5CF6)),
            accentHint = Color(0xFF38BDF8),
            variant = 2
        ),

        // Gradients
        WallpaperPresetItem(
            id = "WARM_SAND",
            title = "Sunset Peach",
            subtitle = "Velvet apricot & rose",
            categories = setOf(WallpaperCategory.GRADIENTS, WallpaperCategory.SOFT_PASTEL),
            artStyle = WallpaperArtStyle.MESH_GRADIENT,
            colors = listOf(Color(0xFFFFF7ED), Color(0xFFFED7AA), Color(0xFFFDA4AF)),
            darkColors = listOf(Color(0xFF1E1210), Color(0xFF4A1D18), Color(0xFF2B1224)),
            accentHint = Color(0xFFF43F5E),
            variant = 0
        ),
        WallpaperPresetItem(
            id = "EMERALD_GLOW",
            title = "Emerald Mint",
            subtitle = "Luminous botanical blend",
            categories = setOf(WallpaperCategory.GRADIENTS, WallpaperCategory.NATURE),
            artStyle = WallpaperArtStyle.MESH_GRADIENT,
            colors = listOf(Color(0xFFECFDF5), Color(0xFF6EE7B7), Color(0xFF06B6D4)),
            darkColors = listOf(Color(0xFF031914), Color(0xFF064E3B), Color(0xFF0C4A6E)),
            accentHint = Color(0xFF059669),
            variant = 1
        ),
        WallpaperPresetItem(
            id = "TWILIGHT_SPECTRUM",
            title = "Indigo Silk",
            subtitle = "Smooth sapphire to magenta",
            categories = setOf(WallpaperCategory.GRADIENTS, WallpaperCategory.ABSTRACT),
            artStyle = WallpaperArtStyle.MESH_GRADIENT,
            colors = listOf(Color(0xFFE0E7FF), Color(0xFF818CF8), Color(0xFFEC4899)),
            darkColors = listOf(Color(0xFF0B0E24), Color(0xFF312E81), Color(0xFF831843)),
            accentHint = Color(0xFF6366F1),
            variant = 2
        ),

        // Dark AMOLED
        WallpaperPresetItem(
            id = "AMOLED_STARFIELD",
            title = "Deep Cosmos",
            subtitle = "True black nebula stardust",
            categories = setOf(WallpaperCategory.DARK_AMOLED, WallpaperCategory.ABSTRACT),
            artStyle = WallpaperArtStyle.AMOLED_VOID,
            colors = listOf(Color(0xFF000000), Color(0xFF1E1B4B), Color(0xFF38BDF8)),
            darkColors = listOf(Color(0xFF000000), Color(0xFF170B3B), Color(0xFF0EA5E9)),
            accentHint = Color(0xFF8B5CF6),
            variant = 0
        ),
        WallpaperPresetItem(
            id = "AMOLED_CARBON",
            title = "Carbon Pulse",
            subtitle = "Pitch black emerald ember",
            categories = setOf(WallpaperCategory.DARK_AMOLED, WallpaperCategory.MINIMALIST),
            artStyle = WallpaperArtStyle.AMOLED_VOID,
            colors = listOf(Color(0xFF000000), Color(0xFF064E3B), Color(0xFF10B981)),
            darkColors = listOf(Color(0xFF000000), Color(0xFF042F2E), Color(0xFF2DD4BF)),
            accentHint = Color(0xFF10B981),
            variant = 1
        ),
        WallpaperPresetItem(
            id = "AMOLED_CRIMSON",
            title = "Eclipse Ember",
            subtitle = "Pure black ruby corona",
            categories = setOf(WallpaperCategory.DARK_AMOLED),
            artStyle = WallpaperArtStyle.AMOLED_VOID,
            colors = listOf(Color(0xFF000000), Color(0xFF450A0A), Color(0xFFF43F5E)),
            darkColors = listOf(Color(0xFF000000), Color(0xFF3B0712), Color(0xFFFB7185)),
            accentHint = Color(0xFFE11D48),
            variant = 2
        ),

        // Geometric
        WallpaperPresetItem(
            id = "BAUHAUS_CUBES",
            title = "Bauhaus Grid",
            subtitle = "Precision cobalt & ochre",
            categories = setOf(WallpaperCategory.GEOMETRIC, WallpaperCategory.ARTISTIC),
            artStyle = WallpaperArtStyle.GEOMETRIC_PRISM,
            colors = listOf(Color(0xFFF8FAFC), Color(0xFF0284C7), Color(0xFFF59E0B), Color(0xFF1E293B)),
            darkColors = listOf(Color(0xFF090D16), Color(0xFF38BDF8), Color(0xFFFBBF24), Color(0xFF1E293B)),
            accentHint = Color(0xFF0284C7),
            variant = 0
        ),
        WallpaperPresetItem(
            id = "CRYSTAL_SHARDS",
            title = "Quartz Facets",
            subtitle = "Refracted cyan polygons",
            categories = setOf(WallpaperCategory.GEOMETRIC, WallpaperCategory.ABSTRACT),
            artStyle = WallpaperArtStyle.GEOMETRIC_PRISM,
            colors = listOf(Color(0xFFECFEFF), Color(0xFFA5F3FC), Color(0xFF0891B2), Color(0xFF164E63)),
            darkColors = listOf(Color(0xFF041016), Color(0xFF083344), Color(0xFF22D3EE), Color(0xFF0F172A)),
            accentHint = Color(0xFF0891B2),
            variant = 1
        ),
        WallpaperPresetItem(
            id = "MONO_RADIAL",
            title = "Concentric Rings",
            subtitle = "Precision slate compass",
            categories = setOf(WallpaperCategory.GEOMETRIC, WallpaperCategory.MINIMALIST),
            artStyle = WallpaperArtStyle.GEOMETRIC_PRISM,
            colors = listOf(Color(0xFFF1F5F9), Color(0xFFCBD5E1), Color(0xFF475569), Color(0xFF0F172A)),
            darkColors = listOf(Color(0xFF04060A), Color(0xFF1E293B), Color(0xFF64748B), Color(0xFF94A3B8)),
            accentHint = Color(0xFF475569),
            variant = 2
        ),

        // Artistic
        WallpaperPresetItem(
            id = "TERRACOTTA_BRUSH",
            title = "Terracotta Gouache",
            subtitle = "Painterly clay & sage strokes",
            categories = setOf(WallpaperCategory.ARTISTIC),
            artStyle = WallpaperArtStyle.ARTISTIC_STROKES,
            colors = listOf(Color(0xFFFAF5EF), Color(0xFFEA580C), Color(0xFF65A30D), Color(0xFF7C2D12)),
            darkColors = listOf(Color(0xFF18110D), Color(0xFFC2410C), Color(0xFF4D7C0F), Color(0xFF431407)),
            accentHint = Color(0xFFEA580C),
            variant = 0
        ),
        WallpaperPresetItem(
            id = "INK_WASH",
            title = "Sumi Indigo",
            subtitle = "Expressive inkwash blooms",
            categories = setOf(WallpaperCategory.ARTISTIC, WallpaperCategory.ABSTRACT),
            artStyle = WallpaperArtStyle.ARTISTIC_STROKES,
            colors = listOf(Color(0xFFF8FAFC), Color(0xFF334155), Color(0xFF1D4ED8), Color(0xFF94A3B8)),
            darkColors = listOf(Color(0xFF060911), Color(0xFF1E3A8A), Color(0xFF60A5FA), Color(0xFF0F172A)),
            accentHint = Color(0xFF1D4ED8),
            variant = 1
        ),
        WallpaperPresetItem(
            id = "BOTANICAL_GOLD",
            title = "Kintsugi Gold",
            subtitle = "Ink silk with gold leaf arcs",
            categories = setOf(WallpaperCategory.ARTISTIC, WallpaperCategory.DARK_AMOLED),
            artStyle = WallpaperArtStyle.ARTISTIC_STROKES,
            colors = listOf(Color(0xFF111827), Color(0xFFF59E0B), Color(0xFFFDE68A), Color(0xFF1E293B)),
            darkColors = listOf(Color(0xFF05070C), Color(0xFFD97706), Color(0xFFFCD34D), Color(0xFF111827)),
            accentHint = Color(0xFFD97706),
            variant = 2
        ),

        // Soft Pastel
        WallpaperPresetItem(
            id = "BLUSH_CLOUD",
            title = "Blush Cotton",
            subtitle = "Airy rose & cream clouds",
            categories = setOf(WallpaperCategory.SOFT_PASTEL, WallpaperCategory.MINIMALIST),
            artStyle = WallpaperArtStyle.PASTEL_CLOUDWASH,
            colors = listOf(Color(0xFFFFF1F2), Color(0xFFFECDD3), Color(0xFFFDE68A), Color(0xFFFBCFE8)),
            darkColors = listOf(Color(0xFF1D1016), Color(0xFF4C0519), Color(0xFF701A75), Color(0xFF18111E)),
            accentHint = Color(0xFFF43F5E),
            variant = 0
        ),
        WallpaperPresetItem(
            id = "MINT_SORBET",
            title = "Matcha Whisper",
            subtitle = "Soft pistachio & sky haze",
            categories = setOf(WallpaperCategory.SOFT_PASTEL, WallpaperCategory.GRADIENTS),
            artStyle = WallpaperArtStyle.PASTEL_CLOUDWASH,
            colors = listOf(Color(0xFFECFDF5), Color(0xFFA7F3D0), Color(0xFFBAE6FD), Color(0xFFFEF9C3)),
            darkColors = listOf(Color(0xFF071A15), Color(0xFF064E3B), Color(0xFF0C4A6E), Color(0xFF091318)),
            accentHint = Color(0xFF10B981),
            variant = 1
        ),
        WallpaperPresetItem(
            id = "PERIWINKLE_DREAM",
            title = "Periwinkle Mist",
            subtitle = "Dreamy lilac & powder blue",
            categories = setOf(WallpaperCategory.SOFT_PASTEL, WallpaperCategory.ABSTRACT),
            artStyle = WallpaperArtStyle.PASTEL_CLOUDWASH,
            colors = listOf(Color(0xFFEEF2FF), Color(0xFFC7D2FE), Color(0xFFDDD6FE), Color(0xFFE0F2FE)),
            darkColors = listOf(Color(0xFF0E1024), Color(0xFF312E81), Color(0xFF4C1D95), Color(0xFF0C192C)),
            accentHint = Color(0xFF6366F1),
            variant = 2
        ),

        // Futuristic
        WallpaperPresetItem(
            id = "SYNTH_HORIZON",
            title = "Neon Horizon",
            subtitle = "Synthwave laser grid",
            categories = setOf(WallpaperCategory.FUTURISTIC, WallpaperCategory.DARK_AMOLED),
            artStyle = WallpaperArtStyle.FUTURISTIC_CYBER,
            colors = listOf(Color(0xFF1A103D), Color(0xFF3B0764), Color(0xFFEC4899), Color(0xFF22D3EE)),
            darkColors = listOf(Color(0xFF090416), Color(0xFF230645), Color(0xFFDB2777), Color(0xFF06B6D4)),
            accentHint = Color(0xFFEC4899),
            variant = 0
        ),
        WallpaperPresetItem(
            id = "ORBITAL_HUD",
            title = "Orbital Telemetry",
            subtitle = "Precision holographic arcs",
            categories = setOf(WallpaperCategory.FUTURISTIC, WallpaperCategory.GEOMETRIC),
            artStyle = WallpaperArtStyle.FUTURISTIC_CYBER,
            colors = listOf(Color(0xFF071324), Color(0xFF0F2942), Color(0xFF38BDF8), Color(0xFF2DD4BF)),
            darkColors = listOf(Color(0xFF02070F), Color(0xFF081B2E), Color(0xFF0EA5E9), Color(0xFF14B8A6)),
            accentHint = Color(0xFF0EA5E9),
            variant = 1
        ),
        WallpaperPresetItem(
            id = "QUANTUM_BEAMS",
            title = "Quantum Array",
            subtitle = "Luminous cybernetic columns",
            categories = setOf(WallpaperCategory.FUTURISTIC, WallpaperCategory.ABSTRACT),
            artStyle = WallpaperArtStyle.FUTURISTIC_CYBER,
            colors = listOf(Color(0xFF0B1120), Color(0xFF1E1B4B), Color(0xFFA855F7), Color(0xFF38BDF8)),
            darkColors = listOf(Color(0xFF03050A), Color(0xFF0F172A), Color(0xFF8B5CF6), Color(0xFF22D3EE)),
            accentHint = Color(0xFF8B5CF6),
            variant = 2
        ),

        // Space
        WallpaperPresetItem(
            id = "SOLAR_ECLIPSE",
            title = "Total Eclipse",
            subtitle = "Golden solar corona",
            categories = setOf(WallpaperCategory.SPACE, WallpaperCategory.DARK_AMOLED),
            artStyle = WallpaperArtStyle.COSMIC_SPACE,
            colors = listOf(Color(0xFF050814), Color(0xFF1E293B), Color(0xFF94A3B8), Color(0xFFFBBF24)),
            darkColors = listOf(Color(0xFF000000), Color(0xFF0F172A), Color(0xFF64748B), Color(0xFFF59E0B)),
            accentHint = Color(0xFFF59E0B),
            variant = 0
        ),
        WallpaperPresetItem(
            id = "SATURN_ORBIT",
            title = "Ringed Giant",
            subtitle = "Distant planetary rings",
            categories = setOf(WallpaperCategory.SPACE),
            artStyle = WallpaperArtStyle.COSMIC_SPACE,
            colors = listOf(Color(0xFF0F172A), Color(0xFF312E81), Color(0xFF818CF8), Color(0xFFFDE68A)),
            darkColors = listOf(Color(0xFF040711), Color(0xFF1E1B4B), Color(0xFF6366F1), Color(0xFFFBBF24)),
            accentHint = Color(0xFF6366F1),
            variant = 1
        ),
        WallpaperPresetItem(
            id = "ORION_NEBULA",
            title = "Orion Constellation",
            subtitle = "Stardust veil & starlight",
            categories = setOf(WallpaperCategory.SPACE, WallpaperCategory.GRADIENTS),
            artStyle = WallpaperArtStyle.COSMIC_SPACE,
            colors = listOf(Color(0xFF090D16), Color(0xFF1E1B4B), Color(0xFFC084FC), Color(0xFF38BDF8)),
            darkColors = listOf(Color(0xFF020409), Color(0xFF170B3B), Color(0xFFA855F7), Color(0xFF0EA5E9)),
            accentHint = Color(0xFFA855F7),
            variant = 2
        ),

        // Texture
        WallpaperPresetItem(
            id = "TOPO_CONTOUR",
            title = "Topographic Lines",
            subtitle = "Tactile elevation contours",
            categories = setOf(WallpaperCategory.TEXTURE, WallpaperCategory.MINIMALIST),
            artStyle = WallpaperArtStyle.SURFACE_TEXTURE,
            colors = listOf(Color(0xFFF4F1EA), Color(0xFFE2DDD3), Color(0xFF9E9484), Color(0xFF57534E)),
            darkColors = listOf(Color(0xFF12110F), Color(0xFF211F1B), Color(0xFF44403C), Color(0xFFA8A29E)),
            accentHint = Color(0xFF78716C),
            variant = 0
        ),
        WallpaperPresetItem(
            id = "CARBON_WEAVE",
            title = "Linen Crosshatch",
            subtitle = "Woven architectural fabric",
            categories = setOf(WallpaperCategory.TEXTURE, WallpaperCategory.ARCHITECTURE),
            artStyle = WallpaperArtStyle.SURFACE_TEXTURE,
            colors = listOf(Color(0xFFEEF2F6), Color(0xFFDCE3EC), Color(0xFF94A3B8), Color(0xFF334155)),
            darkColors = listOf(Color(0xFF090D14), Color(0xFF151E2E), Color(0xFF334155), Color(0xFF94A3B8)),
            accentHint = Color(0xFF475569),
            variant = 1
        ),
        WallpaperPresetItem(
            id = "TERRAZZO_STONE",
            title = "Venetian Terrazzo",
            subtitle = "Mineral stone mosaic chips",
            categories = setOf(WallpaperCategory.TEXTURE, WallpaperCategory.ARTISTIC),
            artStyle = WallpaperArtStyle.SURFACE_TEXTURE,
            colors = listOf(Color(0xFFFAF6F0), Color(0xFFEA580C), Color(0xFF0D9488), Color(0xFF475569)),
            darkColors = listOf(Color(0xFF14110E), Color(0xFFC2410C), Color(0xFF14B8A6), Color(0xFF94A3B8)),
            accentHint = Color(0xFF0D9488),
            variant = 2
        ),

        // Monochrome
        WallpaperPresetItem(
            id = "NOIR_CHIAROSCURO",
            title = "Noir Planes",
            subtitle = "Sharp tonal light & shadow",
            categories = setOf(WallpaperCategory.MONOCHROME, WallpaperCategory.MINIMALIST),
            artStyle = WallpaperArtStyle.MONOCHROME_NOIR,
            colors = listOf(Color(0xFFF8FAFC), Color(0xFFCBD5E1), Color(0xFF475569), Color(0xFF0F172A)),
            darkColors = listOf(Color(0xFF050608), Color(0xFF1E242E), Color(0xFF475569), Color(0xFFE2E8F0)),
            accentHint = Color(0xFF475569),
            variant = 0
        ),
        WallpaperPresetItem(
            id = "HALFTONE_GRAY",
            title = "Halftone Rhythm",
            subtitle = "Editorial monochrome matrix",
            categories = setOf(WallpaperCategory.MONOCHROME, WallpaperCategory.GEOMETRIC),
            artStyle = WallpaperArtStyle.MONOCHROME_NOIR,
            colors = listOf(Color(0xFFF3F4F6), Color(0xFFD1D5DB), Color(0xFF6B7280), Color(0xFF111827)),
            darkColors = listOf(Color(0xFF060709), Color(0xFF1F2937), Color(0xFF6B7280), Color(0xFFE5E7EB)),
            accentHint = Color(0xFF6B7280),
            variant = 1
        ),
        WallpaperPresetItem(
            id = "MONO_STEPS",
            title = "Gallery Steps",
            subtitle = "Minimalist grayscale terrace",
            categories = setOf(WallpaperCategory.MONOCHROME, WallpaperCategory.ARCHITECTURE),
            artStyle = WallpaperArtStyle.MONOCHROME_NOIR,
            colors = listOf(Color(0xFFFAFAFA), Color(0xFFD4D4D8), Color(0xFF71717A), Color(0xFF18181B)),
            darkColors = listOf(Color(0xFF050506), Color(0xFF27272A), Color(0xFF71717A), Color(0xFFE4E4E7)),
            accentHint = Color(0xFF52525B),
            variant = 2
        ),

        // Japanese-Inspired
        WallpaperPresetItem(
            id = "KYOTO_TORII",
            title = "Misty Torii",
            subtitle = "Shrine gate at sunrise",
            categories = setOf(WallpaperCategory.JAPANESE, WallpaperCategory.MINIMALIST),
            artStyle = WallpaperArtStyle.JAPANESE_UKIYO,
            colors = listOf(Color(0xFFFEF3C7), Color(0xFFFDE68A), Color(0xFFDC2626), Color(0xFF1E293B)),
            darkColors = listOf(Color(0xFF0D0B14), Color(0xFF1E1B2E), Color(0xFFEF4444), Color(0xFF020617)),
            accentHint = Color(0xFFDC2626),
            variant = 0
        ),
        WallpaperPresetItem(
            id = "FUJI_WOODBLOCK",
            title = "Crimson Fuji",
            subtitle = "Ukiyo-e mountain & wave",
            categories = setOf(WallpaperCategory.JAPANESE, WallpaperCategory.ARTISTIC),
            artStyle = WallpaperArtStyle.JAPANESE_UKIYO,
            colors = listOf(Color(0xFFF8F4EC), Color(0xFFE2D9C8), Color(0xFFB91C1C), Color(0xFF1E3A5F)),
            darkColors = listOf(Color(0xFF0A0E17), Color(0xFF162033), Color(0xFFDC2626), Color(0xFF030712)),
            accentHint = Color(0xFFB91C1C),
            variant = 1
        ),
        WallpaperPresetItem(
            id = "SAKURA_TWILIGHT",
            title = "Sakura Breeze",
            subtitle = "Drifting cherry blossoms",
            categories = setOf(WallpaperCategory.JAPANESE, WallpaperCategory.SOFT_PASTEL),
            artStyle = WallpaperArtStyle.JAPANESE_UKIYO,
            colors = listOf(Color(0xFFFFF1F2), Color(0xFFFCE7F3), Color(0xFFF43F5E), Color(0xFF334155)),
            darkColors = listOf(Color(0xFF140B14), Color(0xFF291426), Color(0xFFFB7185), Color(0xFFCBD5E1)),
            accentHint = Color(0xFFF43F5E),
            variant = 2
        ),

        // Urban
        WallpaperPresetItem(
            id = "METROPOLIS_DUSK",
            title = "Metro Dusk",
            subtitle = "Illuminated tower silhouette",
            categories = setOf(WallpaperCategory.URBAN, WallpaperCategory.ARCHITECTURE),
            artStyle = WallpaperArtStyle.URBAN_SKYLINE,
            colors = listOf(Color(0xFF1E1B4B), Color(0xFF312E81), Color(0xFFFBBF24), Color(0xFF090D16)),
            darkColors = listOf(Color(0xFF050711), Color(0xFF0F172A), Color(0xFFF59E0B), Color(0xFF020408)),
            accentHint = Color(0xFFF59E0B),
            variant = 0
        ),
        WallpaperPresetItem(
            id = "RAINY_AVENUE",
            title = "Midnight Rain",
            subtitle = "Neon street bokeh & mist",
            categories = setOf(WallpaperCategory.URBAN, WallpaperCategory.FUTURISTIC),
            artStyle = WallpaperArtStyle.URBAN_SKYLINE,
            colors = listOf(Color(0xFF0F172A), Color(0xFFEC4899), Color(0xFF38BDF8), Color(0xFF020617)),
            darkColors = listOf(Color(0xFF04070F), Color(0xFFDB2777), Color(0xFF0EA5E9), Color(0xFF020408)),
            accentHint = Color(0xFF38BDF8),
            variant = 1
        ),
        WallpaperPresetItem(
            id = "HARBOR_BRIDGE",
            title = "Bay Crossing",
            subtitle = "Suspension cables at twilight",
            categories = setOf(WallpaperCategory.URBAN, WallpaperCategory.LANDSCAPES),
            artStyle = WallpaperArtStyle.URBAN_SKYLINE,
            colors = listOf(Color(0xFFFFEDD5), Color(0xFFFDBA74), Color(0xFFEA580C), Color(0xFF1E293B)),
            darkColors = listOf(Color(0xFF090D18), Color(0xFF1E293B), Color(0xFFF97316), Color(0xFF020408)),
            accentHint = Color(0xFFEA580C),
            variant = 2
        )
    )

    fun findById(id: String): WallpaperPresetItem =
        presets.firstOrNull { it.id == id } ?: presets.first()
}

object CustomWallpaperStorage {
    private const val DIR_NAME = "wallpapers"

    // Lightweight LruCache keyed by path to prevent redundant bitmap decoding across recompositions
    private val memoryCache = object : LruCache<String, Bitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    suspend fun importFromUri(context: Context, uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver

            // Best-effort persistable grant for SAF URIs (Photo Picker URIs are ephemeral and safely ignore this)
            runCatching {
                resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            val reportedMime = runCatching { resolver.getType(uri) }.getOrNull()
            if (WallpaperImageUtils.isRejectedNonImageMime(reportedMime)) {
                error("Selected file is not an image (${reportedMime ?: "unknown"}).")
            }

            // Copy URI payload once to a local cache temp file so single-use Document/PhotoPicker streams
            // never fail on multiple passes (bounds + full decode + EXIF inspection).
            val tempFile = File.createTempFile("wallpaper_import_", ".tmp", context.cacheDir)
            try {
                val inputStream = runCatching { resolver.openInputStream(uri) }.getOrNull()
                    ?: runCatching { resolver.openAssetFileDescriptor(uri, "r")?.createInputStream() }.getOrNull()
                    ?: error("Unable to open selected image. Try picking from Gallery or Browse Files.")

                var totalCopied = 0L
                inputStream.use { input ->
                    FileOutputStream(tempFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            totalCopied += read
                            if (totalCopied > WallpaperImageUtils.MAX_IMPORT_BYTES) {
                                error("Selected image exceeds maximum supported size (48 MB).")
                            }
                            output.write(buffer, 0, read)
                        }
                    }
                }

                if (!tempFile.exists() || tempFile.length() <= 0L) {
                    error("Selected image file is empty.")
                }

                val header = ByteArray(32)
                val headerLen = runCatching {
                    FileInputStream(tempFile).use { it.read(header) }
                }.getOrDefault(0).coerceAtLeast(0)
                val sniffedFormat = WallpaperImageUtils.sniffImageFormat(header, headerLen)

                val finalBitmap = decodeScaledFileBitmap(tempFile)
                    ?: error(
                        if (sniffedFormat == null && reportedMime.isNullOrBlank()) {
                            "Selected file is not a valid image."
                        } else {
                            "Unable to decode selected ${sniffedFormat?.uppercase() ?: "image"} file."
                        }
                    )

                val outDir = File(context.filesDir, DIR_NAME).apply { mkdirs() }
                outDir.listFiles()?.filter { it.isFile && it.name.startsWith("custom_wallpaper") }?.forEach { old ->
                    memoryCache.remove(old.absolutePath)
                    runCatching { old.delete() }
                }
                val preserveAlpha = finalBitmap.hasAlpha()
                val ext = if (preserveAlpha) "png" else "jpg"
                val compressFmt = if (preserveAlpha) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
                val outFile = File(outDir, "custom_wallpaper_${System.currentTimeMillis()}.$ext")
                FileOutputStream(outFile).use { fos ->
                    finalBitmap.compress(compressFmt, 92, fos)
                }
                memoryCache.put(outFile.absolutePath, finalBitmap)
                outFile.absolutePath
            } finally {
                runCatching { tempFile.delete() }
            }
        }
    }

    private fun decodeScaledFileBitmap(file: File): Bitmap? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val decoded = runCatching {
                val source = ImageDecoder.createSource(file)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    // Software allocator avoids hardware-bitmap restrictions on Pixel/Compress/Compose Canvas
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val (targetW, targetH) = WallpaperImageUtils.computeScaledDimensions(
                        info.size.width,
                        info.size.height,
                        WallpaperImageUtils.MAX_DIMENSION_PX
                    )
                    decoder.setTargetSize(targetW, targetH)
                }
            }.getOrNull()
            if (decoded != null) return decoded
        }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = WallpaperImageUtils.computeSampleSize(
                bounds.outWidth,
                bounds.outHeight,
                WallpaperImageUtils.MAX_DIMENSION_PX
            )
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val rawBitmap = BitmapFactory.decodeFile(file.absolutePath, decodeOpts) ?: return null
        val orientation = runCatching {
            ExifInterface(file.absolutePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val oriented = applyExifOrientation(rawBitmap, orientation)
        if (oriented !== rawBitmap) {
            rawBitmap.recycle()
        }
        return oriented
    }

    suspend fun loadBitmapSafe(path: String): Bitmap? = withContext(Dispatchers.IO) {
        if (path.isBlank()) return@withContext null
        memoryCache.get(path)?.takeIf { !it.isRecycled }?.let { return@withContext it }
        val file = File(path)
        if (!file.exists()) return@withContext null
        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            val opts = BitmapFactory.Options().apply {
                inSampleSize = WallpaperImageUtils.computeSampleSize(
                    bounds.outWidth,
                    bounds.outHeight,
                    WallpaperImageUtils.MAX_DIMENSION_PX
                )
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeFile(file.absolutePath, opts)?.also { bmp ->
                memoryCache.put(path, bmp)
            }
        }.getOrNull()
    }

    fun hasImportedWallpaper(path: String): Boolean =
        path.isNotBlank() && File(path).exists()

    fun deleteCustomWallpaper(context: Context, path: String) {
        if (path.isNotBlank()) {
            memoryCache.remove(path)
            runCatching { File(path).delete() }
        }
        val outDir = File(context.filesDir, DIR_NAME)
        if (outDir.exists()) {
            outDir.listFiles()?.forEach { runCatching { it.delete() } }
        }
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            else -> return bitmap
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }
}

@Composable
fun HomepageWallpaperCanvas(
    settings: BrowserSettings,
    isIncognito: Boolean,
    modifier: Modifier = Modifier
) {
    val glass = LocalNovaGlass.current

    if (isIncognito) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF0A0816), Color(0xFF15102B), Color(0xFF06050D))
                    )
                )
        )
        return
    }

    val brightness = settings.wallpaperBrightness.coerceIn(0.45f, 1.4f)
    val brightnessMatrix = ColorMatrix().apply {
        setToScale(brightness, brightness, brightness, 1f)
    }
    val brightnessFilter = ColorFilter.colorMatrix(brightnessMatrix)

    val blurMod = if (settings.wallpaperBlurDp > 0.5f && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.blur(settings.wallpaperBlurDp.dp)
    } else Modifier

    val transformMod = Modifier.graphicsLayer {
        val s = settings.wallpaperScale.coerceIn(1f, 2.5f)
        scaleX = s
        scaleY = s
        translationX = settings.wallpaperOffsetX * size.width * 0.28f
        translationY = settings.wallpaperOffsetY * size.height * 0.28f
    }

    val contentScale = when (settings.wallpaperScaleMode) {
        WallpaperScaleMode.COVER -> ContentScale.Crop
        WallpaperScaleMode.FIT -> ContentScale.Fit
    }
    val imageAlignment = when (settings.wallpaperAlignment) {
        WallpaperAlignment.TOP -> Alignment.TopCenter
        WallpaperAlignment.CENTER -> Alignment.Center
        WallpaperAlignment.BOTTOM -> Alignment.BottomCenter
    }

    val customBitmapState = produceState<Bitmap?>(initialValue = null, settings.wallpaperCustomPath, settings.wallpaperPresetId) {
        value = if (settings.wallpaperPresetId == "CUSTOM_PHOTO") {
            CustomWallpaperStorage.loadBitmapSafe(settings.wallpaperCustomPath)
        } else null
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(if (glass.isDark) Color(0xFF040710) else Color(0xFFEAF2FC))
    ) {
        val customBmp = customBitmapState.value
        val preset = WallpaperCatalog.findById(settings.wallpaperPresetId)
        val customAvgLuminance = remember(customBmp) {
            if (customBmp == null) 0f else estimateBitmapLuminance(customBmp)
        }

        Box(modifier = Modifier.fillMaxSize().then(blurMod)) {
            if (settings.wallpaperPresetId == "CUSTOM_PHOTO" && customBmp != null) {
                Image(
                    bitmap = customBmp.asImageBitmap(),
                    contentDescription = null,
                    contentScale = contentScale,
                    alignment = imageAlignment,
                    colorFilter = brightnessFilter,
                    modifier = Modifier.fillMaxSize().then(transformMod)
                )
            } else {
                WallpaperPresetArtLayer(
                    preset = preset,
                    isDark = glass.isDark,
                    brightness = brightness,
                    colorFilter = brightnessFilter,
                    contentScale = contentScale,
                    alignment = imageAlignment,
                    modifier = Modifier.fillMaxSize().then(transformMod)
                )
            }
        }

        // Fallback subtle frost tint on API < 31 if blur is enabled
        if (settings.wallpaperBlurDp > 0.5f && Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            val frostAlpha = (settings.wallpaperBlurDp / 24f) * 0.22f
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background((if (glass.isDark) Color.Black else Color.White).copy(alpha = frostAlpha))
            )
        }

        // User-controlled dim overlay
        if (settings.wallpaperDimAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = settings.wallpaperDimAlpha.coerceIn(0f, 0.75f)))
            )
        }

        // Adaptive Dark Mode readability scrim for bright user-imported photos (keeps dark photos untouched)
        if (glass.isDark && settings.wallpaperPresetId == "CUSTOM_PHOTO" && customBmp != null) {
            val effectiveBrightness = (customAvgLuminance * brightness).coerceIn(0f, 1.5f)
            if (effectiveBrightness > 0.30f) {
                val adaptiveAlpha = ((effectiveBrightness - 0.24f) * 0.58f).coerceIn(0.16f, 0.44f)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF040710).copy(alpha = (adaptiveAlpha + 0.14f).coerceAtMost(0.56f)),
                                    Color(0xFF040710).copy(alpha = adaptiveAlpha),
                                    Color(0xFF040710).copy(alpha = (adaptiveAlpha * 0.85f).coerceAtLeast(0.14f))
                                )
                            )
                        )
                )
            }
        }

        // Theme-adaptive readability overlay
        if (settings.wallpaperOverlayOpacity > 0.01f) {
            val overlayColor = if (glass.isDark) Color(0xFF040710) else Color(0xFFF6FAFF)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(overlayColor.copy(alpha = settings.wallpaperOverlayOpacity.coerceIn(0f, 0.65f)))
            )
        }
    }
}

private fun estimateBitmapLuminance(bitmap: Bitmap): Float {
    val w = bitmap.width
    val h = bitmap.height
    if (w <= 0 || h <= 0) return 0f
    var sum = 0.0
    var count = 0
    val stepX = (w / 8).coerceAtLeast(1)
    val stepY = (h / 8).coerceAtLeast(1)
    var y = stepY / 2
    while (y < h) {
        var x = stepX / 2
        while (x < w) {
            val px = bitmap.getPixel(x, y)
            val r = android.graphics.Color.red(px) / 255.0
            val g = android.graphics.Color.green(px) / 255.0
            val b = android.graphics.Color.blue(px) / 255.0
            sum += 0.2126 * r + 0.7152 * g + 0.0722 * b
            count++
            x += stepX
        }
        y += stepY
    }
    return if (count > 0) (sum / count).toFloat() else 0f
}

@Composable
fun WallpaperPresetArtLayer(
    preset: WallpaperPresetItem,
    isDark: Boolean,
    brightness: Float = 1.0f,
    colorFilter: ColorFilter? = null,
    contentScale: ContentScale = ContentScale.Crop,
    alignment: Alignment = Alignment.Center,
    modifier: Modifier = Modifier
) {
    val rawPalette = if (isDark) preset.darkColors else preset.colors
    val palette = if (brightness == 1.0f) {
        rawPalette
    } else {
        rawPalette.map { c ->
            Color(
                red = (c.red * brightness).coerceIn(0f, 1f),
                green = (c.green * brightness).coerceIn(0f, 1f),
                blue = (c.blue * brightness).coerceIn(0f, 1f),
                alpha = c.alpha
            )
        }
    }
    val v = preset.variant

    when (preset.artStyle) {
        WallpaperArtStyle.DRAWABLE -> {
            val isBrightDrawableInDark = isDark && preset.id != "OBSIDIAN_NIGHT"
            val effectiveFilter = if (isBrightDrawableInDark) {
                val darkScale = (brightness * 0.28f).coerceIn(0.12f, 0.55f)
                ColorFilter.colorMatrix(
                    ColorMatrix().apply {
                        setToScale(darkScale, darkScale, (darkScale * 1.1f).coerceAtMost(0.65f), 1f)
                    }
                )
            } else {
                colorFilter
            }
            Box(modifier = modifier.fillMaxSize()) {
                Image(
                    painter = painterResource(id = preset.drawableRes),
                    contentDescription = preset.title,
                    contentScale = contentScale,
                    alignment = alignment,
                    colorFilter = effectiveFilter,
                    modifier = Modifier.fillMaxSize()
                )
                if (isBrightDrawableInDark) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = palette.map { it.copy(alpha = 0.56f) }
                                )
                            )
                    )
                }
            }
        }

        else -> {
            VectorWallpaperCanvas(
                artStyle = preset.artStyle,
                palette = palette,
                variant = v,
                modifier = modifier
            )
        }
    }
}
