package com.example.media

import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BrightnessMedium
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material.icons.outlined.VolumeDown
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun NovaFullscreenHost(
    customView: View,
    title: String,
    host: String,
    onExitFullscreen: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val localView = LocalView.current
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager }

    var showControls by remember { mutableStateOf(true) }
    var hudText by remember { mutableStateOf<String?>(null) }
    var hudIcon by remember { mutableStateOf(Icons.Outlined.VolumeUp) }
    var hudVisible by remember { mutableStateOf(false) }

    // Orientation state
    var isLandscape by remember { mutableStateOf(false) }

    // Brightness (0.0f .. 1.0f)
    var currentBrightness by remember {
        val windowBrightness = activity?.window?.attributes?.screenBrightness ?: -1f
        mutableFloatStateOf(if (windowBrightness >= 0f) windowBrightness else 0.5f)
    }

    // Auto-hide controls timer
    LaunchedEffect(showControls) {
        if (showControls) {
            delay(3000L)
            showControls = false
        }
    }

    // Auto-hide HUD timer
    LaunchedEffect(hudVisible, hudText) {
        if (hudVisible) {
            delay(1200L)
            hudVisible = false
        }
    }

    // Handle system bars and restore orientation + brightness on exit
    DisposableEffect(Unit) {
        val window = activity?.window
        val initialBrightness = window?.attributes?.screenBrightness
            ?: android.view.WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        val controller = if (window != null) WindowCompat.getInsetsController(window, localView) else null
        if (controller != null) {
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }

        onDispose {
            controller?.show(WindowInsetsCompat.Type.systemBars())
            if (window != null) {
                val lp = window.attributes
                lp.screenBrightness = initialBrightness
                window.attributes = lp
            }
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    BackHandler {
        onExitFullscreen()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = {
                        showControls = !showControls
                    }
                )
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val isLeftSide = change.position.x < size.width / 2f
                        if (isLeftSide) {
                            // Brightness drag
                            val delta = -dragAmount.y / 400f
                            val nextBrightness = (currentBrightness + delta).coerceIn(0.05f, 1.0f)
                            currentBrightness = nextBrightness
                            activity?.window?.let { w ->
                                val lp = w.attributes
                                lp.screenBrightness = nextBrightness
                                w.attributes = lp
                            }
                            hudText = "Brightness ${(nextBrightness * 100).roundToInt()}%"
                            hudIcon = Icons.Outlined.BrightnessMedium
                            hudVisible = true
                        } else {
                            // Volume drag
                            if (audioManager != null) {
                                val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                                val currentVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                                val delta = if (dragAmount.y < -8) 1 else if (dragAmount.y > 8) -1 else 0
                                if (delta != 0) {
                                    val nextVol = (currentVol + delta).coerceIn(0, maxVol)
                                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, nextVol, 0)
                                    val pct = (nextVol.toFloat() / maxVol.toFloat() * 100).roundToInt()
                                    hudText = "Volume $pct%"
                                    hudIcon = if (pct > 50) Icons.Outlined.VolumeUp else Icons.Outlined.VolumeDown
                                    hudVisible = true
                                }
                            }
                        }
                    }
                )
            }
    ) {
        // Embed the actual HTML5 video CustomView
        androidx.compose.runtime.key(customView) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = {
                    (customView.parent as? ViewGroup)?.removeView(customView)
                    customView
                },
                update = { view ->
                    if (customView.parent !== view.parent) {
                        (customView.parent as? ViewGroup)?.removeView(customView)
                    }
                }
            )
        }

        // Gesture HUD indicator (Volume / Brightness)
        AnimatedVisibility(
            visible = hudVisible && hudText != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.Black.copy(alpha = 0.75f),
                contentColor = Color.White
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(hudIcon, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(hudText.orEmpty(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Overlay Header with Title, Rotate, and Exit buttons
        AnimatedVisibility(
            visible = showControls,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color.Black.copy(alpha = 0.55f),
                contentColor = Color.White
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onExitFullscreen) {
                            Icon(Icons.Outlined.Close, contentDescription = "Exit Fullscreen", tint = Color.White)
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text(
                                text = title.ifBlank { "Playing Video" },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (host.isNotBlank()) {
                                Text(
                                    text = host,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.7f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Orientation toggle button
                    IconButton(
                        onClick = {
                            isLandscape = !isLandscape
                            activity?.requestedOrientation = if (isLandscape) {
                                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                            } else {
                                ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                            }
                        }
                    ) {
                        Icon(
                            Icons.Outlined.ScreenRotation,
                            contentDescription = "Toggle Orientation",
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }
}
