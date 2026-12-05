package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.settings.BrowserSettings
import com.example.data.settings.TransparencyPreset
import com.example.data.settings.WallpaperAlignment
import com.example.data.settings.WallpaperScaleMode
import com.example.ui.components.NovaCard
import com.example.ui.components.NovaTopAppBar
import com.example.ui.theme.LocalNovaGlass
import com.example.ui.theme.NovaContentMaxWidth
import com.example.ui.theme.NovaOrbLogo
import com.example.ui.wallpaper.CustomWallpaperStorage
import com.example.ui.wallpaper.HomepageWallpaperCanvas
import com.example.ui.wallpaper.WallpaperCatalog
import com.example.ui.wallpaper.WallpaperCategory
import com.example.ui.wallpaper.WallpaperPresetArtLayer
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WallpaperStudioScreen(
    settings: BrowserSettings,
    onSelectPreset: (String) -> Unit,
    onCustomWallpaperImported: (String) -> Unit,
    onUpdateAdjustments: (
        scale: Float?,
        offsetX: Float?,
        offsetY: Float?,
        brightness: Float?,
        dimAlpha: Float?,
        blurDp: Float?,
        overlayOpacity: Float?
    ) -> Unit,
    onApplyDraft: (BrowserSettings) -> Unit = {},
    onClearCustomWallpaper: () -> Unit = {},
    onApplyTransparencyPreset: (TransparencyPreset) -> Unit,
    onUpdateTransparency: (lightAlpha: Float?, darkAlpha: Float?) -> Unit,
    onResetWallpaperDefaults: () -> Unit,
    onShowToast: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val glass = LocalNovaGlass.current
    val scope = rememberCoroutineScope()
    var selectedCategory by remember { mutableStateOf(WallpaperCategory.ALL) }
    var isImporting by remember { mutableStateOf(false) }

    var draftSettings by remember { mutableStateOf(settings) }
    LaunchedEffect(
        settings.wallpaperPresetId,
        settings.wallpaperCustomPath,
        settings.wallpaperScale,
        settings.wallpaperScaleMode,
        settings.wallpaperAlignment,
        settings.wallpaperOffsetX,
        settings.wallpaperOffsetY,
        settings.wallpaperBrightness,
        settings.wallpaperDimAlpha,
        settings.wallpaperBlurDp,
        settings.wallpaperOverlayOpacity
    ) {
        draftSettings = settings
    }

    val hasPendingChanges = remember(draftSettings, settings) {
        draftSettings.wallpaperPresetId != settings.wallpaperPresetId ||
            draftSettings.wallpaperCustomPath != settings.wallpaperCustomPath ||
            abs(draftSettings.wallpaperScale - settings.wallpaperScale) > 0.005f ||
            draftSettings.wallpaperScaleMode != settings.wallpaperScaleMode ||
            draftSettings.wallpaperAlignment != settings.wallpaperAlignment ||
            abs(draftSettings.wallpaperOffsetX - settings.wallpaperOffsetX) > 0.005f ||
            abs(draftSettings.wallpaperOffsetY - settings.wallpaperOffsetY) > 0.005f ||
            abs(draftSettings.wallpaperBrightness - settings.wallpaperBrightness) > 0.005f ||
            abs(draftSettings.wallpaperDimAlpha - settings.wallpaperDimAlpha) > 0.005f ||
            abs(draftSettings.wallpaperBlurDp - settings.wallpaperBlurDp) > 0.1f ||
            abs(draftSettings.wallpaperOverlayOpacity - settings.wallpaperOverlayOpacity) > 0.005f
    }

    val effectivePreviewSettings = remember(draftSettings, settings.uiOpacityLight, settings.uiOpacityDark) {
        draftSettings.copy(
            uiOpacityLight = settings.uiOpacityLight,
            uiOpacityDark = settings.uiOpacityDark
        )
    }

    val filteredPresets = remember(selectedCategory) {
        if (selectedCategory == WallpaperCategory.ALL) {
            WallpaperCatalog.presets
        } else {
            WallpaperCatalog.presets.filter { selectedCategory in it.categories }
        }
    }

    val customThumbBitmap by produceState<Bitmap?>(
        initialValue = null,
        draftSettings.wallpaperCustomPath
    ) {
        value = if (CustomWallpaperStorage.hasImportedWallpaper(draftSettings.wallpaperCustomPath)) {
            CustomWallpaperStorage.loadBitmapSafe(draftSettings.wallpaperCustomPath)
        } else null
    }

    fun handleImportedUri(uri: android.net.Uri?) {
        if (uri == null) return
        isImporting = true
        scope.launch {
            val res = CustomWallpaperStorage.importFromUri(context, uri)
            isImporting = false
            res.onSuccess { savedPath ->
                draftSettings = draftSettings.copy(
                    wallpaperCustomPath = savedPath,
                    wallpaperPresetId = "CUSTOM_PHOTO",
                    wallpaperScale = 1.0f,
                    wallpaperScaleMode = WallpaperScaleMode.COVER,
                    wallpaperAlignment = WallpaperAlignment.CENTER,
                    wallpaperOffsetX = 0.0f,
                    wallpaperOffsetY = 0.0f
                )
                onShowToast("Custom wallpaper loaded in preview — tap Apply Wallpaper to save")
            }.onFailure { err ->
                onShowToast(err.localizedMessage ?: "Failed to import image")
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> handleImportedUri(uri) }

    val safDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> handleImportedUri(uri) }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            NovaTopAppBar(
                title = "Wallpaper Studio",
                subtitle = "${WallpaperCatalog.presets.size} wallpapers • ${WallpaperCategory.entries.size - 1} categories",
                onNavigateBack = onBack,
                navigationIconModifier = Modifier.testTag("wallpaper_studio_back_button"),
                actions = {
                    TextButton(
                        onClick = {
                            onResetWallpaperDefaults()
                            onApplyTransparencyPreset(TransparencyPreset.DEFAULT)
                            draftSettings = settings.copy(
                                wallpaperPresetId = "AURORA_LAVENDER",
                                wallpaperScale = 1.0f,
                                wallpaperScaleMode = WallpaperScaleMode.COVER,
                                wallpaperAlignment = WallpaperAlignment.CENTER,
                                wallpaperOffsetX = 0.0f,
                                wallpaperOffsetY = 0.0f,
                                wallpaperBrightness = 1.0f,
                                wallpaperDimAlpha = 0.14f,
                                wallpaperBlurDp = 0.0f,
                                wallpaperOverlayOpacity = 0.18f
                            )
                            onShowToast("Default homepage wallpaper restored")
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("wallpaper_reset_button")
                    ) {
                        Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Default")
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = NovaContentMaxWidth)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Interactive Live Homepage Preview (supports drag pan directly)
                NovaCard(shape = RoundedCornerShape(24.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Live Homepage Preview",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                val sourceLabel = if (draftSettings.wallpaperPresetId == "CUSTOM_PHOTO") {
                                    "Source: Imported Custom Wallpaper"
                                } else {
                                    "Source: Built-In (${WallpaperCatalog.findById(draftSettings.wallpaperPresetId).title})"
                                }
                                Text(
                                    text = sourceLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "Drag to reposition",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(230.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .pointerInput(draftSettings.wallpaperOffsetX, draftSettings.wallpaperOffsetY) {
                                    detectDragGestures { change, dragAmount ->
                                        change.consume()
                                        val nextX = (draftSettings.wallpaperOffsetX + (dragAmount.x / 320f)).coerceIn(-1f, 1f)
                                        val nextY = (draftSettings.wallpaperOffsetY + (dragAmount.y / 320f)).coerceIn(-1f, 1f)
                                        draftSettings = draftSettings.copy(
                                            wallpaperOffsetX = nextX,
                                            wallpaperOffsetY = nextY
                                        )
                                    }
                                },
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                HomepageWallpaperCanvas(
                                    settings = effectivePreviewSettings,
                                    isIncognito = false,
                                    modifier = Modifier.fillMaxSize()
                                )

                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        NovaOrbLogo(size = 28.dp)
                                        Text(
                                            text = "NOVA",
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                shadow = if (glass.isDark) {
                                                    Shadow(Color(0xCC000000), Offset(0f, 1.5f), 5f)
                                                } else null
                                            ),
                                            color = MaterialTheme.colorScheme.onBackground,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
                                        modifier = Modifier.fillMaxWidth(0.9f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                Icons.Outlined.Search,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "Search or type URL",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(0.9f),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.80f),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                text = "Bookmarks",
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                maxLines = 1
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.80f),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                text = "Incognito",
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (hasPendingChanges) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("wallpaper_pending_banner")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Previewing unapplied changes",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = { draftSettings = settings },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("wallpaper_discard_button")
                                        ) {
                                            Text("Discard")
                                        }
                                        Button(
                                            onClick = {
                                                onApplyDraft(draftSettings)
                                                onSelectPreset(draftSettings.wallpaperPresetId)
                                                if (draftSettings.wallpaperPresetId == "CUSTOM_PHOTO" &&
                                                    draftSettings.wallpaperCustomPath != settings.wallpaperCustomPath
                                                ) {
                                                    onCustomWallpaperImported(draftSettings.wallpaperCustomPath)
                                                }
                                                onUpdateAdjustments(
                                                    draftSettings.wallpaperScale,
                                                    draftSettings.wallpaperOffsetX,
                                                    draftSettings.wallpaperOffsetY,
                                                    draftSettings.wallpaperBrightness,
                                                    draftSettings.wallpaperDimAlpha,
                                                    draftSettings.wallpaperBlurDp,
                                                    draftSettings.wallpaperOverlayOpacity
                                                )
                                                onShowToast("Homepage wallpaper applied")
                                            },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("wallpaper_apply_button")
                                        ) {
                                            Text("Apply Wallpaper")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Section 1: Imported Custom Wallpaper (Clearly Distinguished)
                NovaCard(shape = RoundedCornerShape(22.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Image, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "My Imported Wallpaper",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Stored securely inside NOVA app storage • No broad permissions needed",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        if (customThumbBitmap != null) {
                            val isCustomActive = draftSettings.wallpaperPresetId == "CUSTOM_PHOTO"
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                border = if (isCustomActive) {
                                    BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                                } else {
                                    BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                },
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        draftSettings = draftSettings.copy(wallpaperPresetId = "CUSTOM_PHOTO")
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Image(
                                        bitmap = customThumbBitmap!!.asImageBitmap(),
                                        contentDescription = "Imported custom wallpaper",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Imported Photo",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = if (isCustomActive) "Selected in preview" else "Tap to preview imported photo",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isCustomActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    TextButton(
                                        onClick = {
                                            onClearCustomWallpaper()
                                            draftSettings = draftSettings.copy(
                                                wallpaperCustomPath = "",
                                                wallpaperPresetId = if (draftSettings.wallpaperPresetId == "CUSTOM_PHOTO") {
                                                    "AURORA_LAVENDER"
                                                } else draftSettings.wallpaperPresetId
                                            )
                                            onShowToast("Removed custom wallpaper")
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("wallpaper_remove_custom_button")
                                    ) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove", modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Remove")
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                enabled = !isImporting,
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("wallpaper_choose_custom_button")
                            ) {
                                Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isImporting) "Importing..." else "Photo Picker", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    runCatching { safDocumentLauncher.launch(arrayOf("image/*")) }
                                        .onFailure { onShowToast("File browser unavailable on this device") }
                                },
                                enabled = !isImporting,
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("wallpaper_saf_custom_button")
                            ) {
                                Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Browse Files", maxLines = 1)
                            }
                        }
                    }
                }

                // Section 2: Built-In Categorized Wallpaper Library
                NovaCard(shape = RoundedCornerShape(22.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Wallpaper, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "Built-In Wallpaper Library",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "${filteredPresets.size} wallpapers in ${selectedCategory.label}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            WallpaperCategory.entries.forEach { cat ->
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = cat },
                                    label = { Text(cat.label) },
                                    modifier = Modifier.testTag("wallpaper_category_${cat.name.lowercase()}")
                                )
                            }
                        }

                        val chunked = filteredPresets.chunked(2)
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            chunked.forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    pair.forEach { preset ->
                                        val isSelected = draftSettings.wallpaperPresetId == preset.id
                                        Surface(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(114.dp)
                                                .clip(RoundedCornerShape(16.dp))
                                                .clickable {
                                                    draftSettings = draftSettings.copy(wallpaperPresetId = preset.id)
                                                }
                                                .testTag("wallpaper_preset_${preset.id.lowercase()}"),
                                            shape = RoundedCornerShape(16.dp),
                                            border = if (isSelected) {
                                                BorderStroke(2.5.dp, MaterialTheme.colorScheme.primary)
                                            } else {
                                                BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                            }
                                        ) {
                                            Box(modifier = Modifier.fillMaxSize()) {
                                                WallpaperPresetArtLayer(
                                                    preset = preset,
                                                    isDark = glass.isDark,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                                Surface(
                                                    modifier = Modifier
                                                        .align(Alignment.BottomCenter)
                                                        .fillMaxWidth(),
                                                    color = Color.Black.copy(alpha = 0.56f)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(
                                                                text = preset.title,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                fontWeight = FontWeight.SemiBold,
                                                                color = Color.White,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                            Text(
                                                                text = preset.categories.firstOrNull()?.label ?: "Built-In",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = Color.White.copy(alpha = 0.78f),
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                        if (isSelected) {
                                                            Icon(
                                                                Icons.Outlined.Check,
                                                                contentDescription = "Selected",
                                                                tint = Color.White,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    if (pair.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }

                // Crop, Framing, Scaling, Alignment & Readability Adjustments
                NovaCard(shape = RoundedCornerShape(22.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Framing & Readability",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            TextButton(
                                onClick = {
                                    draftSettings = draftSettings.copy(
                                        wallpaperScale = 1.0f,
                                        wallpaperScaleMode = WallpaperScaleMode.COVER,
                                        wallpaperAlignment = WallpaperAlignment.CENTER,
                                        wallpaperOffsetX = 0.0f,
                                        wallpaperOffsetY = 0.0f
                                    )
                                },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Outlined.CenterFocusStrong, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Center Frame")
                            }
                        }

                        Text("Scaling Mode", style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            WallpaperScaleMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = draftSettings.wallpaperScaleMode == mode,
                                    onClick = { draftSettings = draftSettings.copy(wallpaperScaleMode = mode) },
                                    label = { Text(mode.label) }
                                )
                            }
                        }

                        Text("Alignment Anchor", style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            WallpaperAlignment.entries.forEach { align ->
                                FilterChip(
                                    selected = draftSettings.wallpaperAlignment == align,
                                    onClick = { draftSettings = draftSettings.copy(wallpaperAlignment = align) },
                                    label = { Text(align.label) }
                                )
                            }
                        }

                        StudioSliderRow(
                            label = "Zoom / Crop Scale",
                            valueLabel = String.format("%.2fx", draftSettings.wallpaperScale),
                            value = draftSettings.wallpaperScale,
                            range = 1.0f..2.5f,
                            onValueChange = { draftSettings = draftSettings.copy(wallpaperScale = it) }
                        )
                        StudioSliderRow(
                            label = "Brightness",
                            valueLabel = "${(draftSettings.wallpaperBrightness * 100f).roundToInt()}%",
                            value = draftSettings.wallpaperBrightness,
                            range = 0.45f..1.35f,
                            onValueChange = { draftSettings = draftSettings.copy(wallpaperBrightness = it) }
                        )
                        StudioSliderRow(
                            label = "Overlay Darkness",
                            valueLabel = "${(draftSettings.wallpaperDimAlpha * 100f).roundToInt()}%",
                            value = draftSettings.wallpaperDimAlpha,
                            range = 0f..0.75f,
                            onValueChange = { draftSettings = draftSettings.copy(wallpaperDimAlpha = it) }
                        )
                        StudioSliderRow(
                            label = "Wallpaper Blur",
                            valueLabel = "${draftSettings.wallpaperBlurDp.roundToInt()} dp",
                            value = draftSettings.wallpaperBlurDp,
                            range = 0f..24f,
                            onValueChange = { draftSettings = draftSettings.copy(wallpaperBlurDp = it) }
                        )
                        StudioSliderRow(
                            label = "Adaptive Theme Veil",
                            valueLabel = "${(draftSettings.wallpaperOverlayOpacity * 100f).roundToInt()}%",
                            value = draftSettings.wallpaperOverlayOpacity,
                            range = 0f..0.65f,
                            onValueChange = { draftSettings = draftSettings.copy(wallpaperOverlayOpacity = it) }
                        )
                    }
                }

                // Global UI Transparency Controls
                NovaCard(shape = RoundedCornerShape(22.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Global UI Surface Transparency",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Adjusts glass opacity across NOVA surfaces while preserving crisp text, icons, and webpage content.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TransparencyPreset.entries.forEach { preset ->
                                val isPresetActive =
                                    abs(settings.uiOpacityLight - preset.lightAlpha) < 0.02f &&
                                        abs(settings.uiOpacityDark - preset.darkAlpha) < 0.02f
                                FilterChip(
                                    selected = isPresetActive,
                                    onClick = { onApplyTransparencyPreset(preset) },
                                    label = { Text(preset.label) },
                                    modifier = Modifier.testTag("transparency_preset_${preset.name.lowercase()}")
                                )
                            }
                        }

                        StudioSliderRow(
                            label = "Light Theme Surface Opacity",
                            valueLabel = "${(settings.uiOpacityLight * 100f).roundToInt()}%",
                            value = settings.uiOpacityLight,
                            range = 0.45f..0.96f,
                            onValueChange = { onUpdateTransparency(it, null) }
                        )
                        StudioSliderRow(
                            label = "Dark Theme Surface Opacity",
                            valueLabel = "${(settings.uiOpacityDark * 100f).roundToInt()}%",
                            value = settings.uiOpacityDark,
                            range = 0.42f..0.96f,
                            onValueChange = { onUpdateTransparency(null, it) }
                        )

                        OutlinedButton(
                            onClick = { onApplyTransparencyPreset(TransparencyPreset.DEFAULT) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text("Reset UI Transparency to Default")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun StudioSliderRow(
    label: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range
        )
    }
}
