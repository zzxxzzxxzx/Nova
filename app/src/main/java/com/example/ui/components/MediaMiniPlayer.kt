package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Forward10
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Replay10
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.browser.BrowserUrlUtils
import com.example.browser.TabSession
import com.example.ui.theme.LocalNovaGlass

@Composable
fun MediaMiniPlayer(
    activeTab: TabSession?,
    allTabs: List<TabSession>,
    onTogglePlay: (tabId: String, currentPlaying: Boolean) -> Unit,
    onSeek: (tabId: String, deltaSeconds: Int) -> Unit,
    onJumpToTab: (tabId: String) -> Unit,
    onDismiss: (tabId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalNovaGlass.current
    val playingTab = allTabs.firstOrNull { it.isMediaPlaying && !it.isHomePage }
        ?: if (activeTab != null && activeTab.isMediaPlaying && !activeTab.isHomePage) activeTab else null

    AnimatedVisibility(
        visible = playingTab != null,
        enter = slideInVertically(initialOffsetY = { it }),
        exit = slideOutVertically(targetOffsetY = { it }),
        modifier = modifier
    ) {
        if (playingTab != null) {
            val infiniteTransition = rememberInfiniteTransition(label = "pulse")
            val pulseAlpha by infiniteTransition.animateFloat(
                initialValue = 0.4f,
                targetValue = 1.0f,
                animationSpec = infiniteRepeatable(
                    animation = tween(1000),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "pulseAlpha"
            )

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .testTag("browser_mini_player"),
                color = glass.glassSurface,
                tonalElevation = 6.dp,
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Left: Pulse dot + Title & Host
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onJumpToTab(playingTab.id) }
                            .padding(end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(glass.accent)
                                .alpha(pulseAlpha)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            Icons.Outlined.GraphicEq,
                            contentDescription = null,
                            tint = glass.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = playingTab.title.ifBlank { "Playing media" },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = BrowserUrlUtils.extractDisplayHost(playingTab.url),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Right: -10s, Play/Pause, +10s, Close
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { onSeek(playingTab.id, -10) },
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("mini_player_rewind_btn")
                        ) {
                            Icon(Icons.Outlined.Replay10, contentDescription = "Rewind 10s", modifier = Modifier.size(20.dp))
                        }

                        IconButton(
                            onClick = { onTogglePlay(playingTab.id, playingTab.isMediaPlaying) },
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("mini_player_play_pause_btn")
                        ) {
                            Icon(
                                if (playingTab.isMediaPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                contentDescription = if (playingTab.isMediaPlaying) "Pause" else "Play",
                                tint = glass.accent,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        IconButton(
                            onClick = { onSeek(playingTab.id, 10) },
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("mini_player_forward_btn")
                        ) {
                            Icon(Icons.Outlined.Forward10, contentDescription = "Forward 10s", modifier = Modifier.size(20.dp))
                        }

                        IconButton(
                            onClick = { onDismiss(playingTab.id) },
                            modifier = Modifier
                                .size(32.dp)
                                .testTag("mini_player_close_btn")
                        ) {
                            Icon(Icons.Outlined.Close, contentDescription = "Dismiss", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}
