package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.browser.BrowserUrlUtils
import com.example.browser.TabSession
import com.example.ui.theme.LocalNovaGlass
import com.example.ui.theme.NovaElevation
import com.example.ui.theme.NovaMotion
import com.example.ui.theme.NovaSpacing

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
    val smoothAnimations = LocalNovaGlass.current.smoothAnimations
    val playingTab = allTabs.firstOrNull { (it.isMediaPlaying || it.hasActiveMediaSession) && !it.isHomePage && !it.isSuspended }
        ?: if (activeTab != null && (activeTab.isMediaPlaying || activeTab.hasActiveMediaSession) && !activeTab.isHomePage && !activeTab.isSuspended) activeTab else null

    val enterAnim = if (smoothAnimations) {
        slideInVertically(animationSpec = tween(200, easing = NovaMotion.EaseOutStrong), initialOffsetY = { it / 2 }) + fadeIn(tween(200, easing = NovaMotion.EaseOutStrong))
    } else {
        EnterTransition.None
    }
    val exitAnim = if (smoothAnimations) {
        slideOutVertically(animationSpec = tween(150, easing = NovaMotion.StandardAccelerate), targetOffsetY = { it / 2 }) + fadeOut(tween(150, easing = NovaMotion.StandardAccelerate))
    } else {
        ExitTransition.None
    }

    AnimatedVisibility(
        visible = playingTab != null,
        enter = enterAnim,
        exit = exitAnim,
        modifier = modifier
    ) {
        if (playingTab != null) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = NovaSpacing.md, vertical = NovaSpacing.xs)
                    .testTag("browser_mini_player"),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f)),
                tonalElevation = NovaElevation.level2
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = NovaSpacing.md, end = NovaSpacing.xs, top = NovaSpacing.xs, bottom = NovaSpacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .clickable { onJumpToTab(playingTab.id) }
                            .padding(horizontal = NovaSpacing.xs, vertical = NovaSpacing.xs),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.GraphicEq,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(NovaSpacing.md))
                        Column {
                            Text(
                                text = playingTab.title.ifBlank { "Playing media" },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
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

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { onSeek(playingTab.id, -10) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("mini_player_rewind_btn")
                        ) {
                            Icon(Icons.Outlined.Replay10, contentDescription = "Rewind 10s", modifier = Modifier.size(20.dp))
                        }

                        IconButton(
                            onClick = { onTogglePlay(playingTab.id, playingTab.isMediaPlaying) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("mini_player_play_pause_btn")
                        ) {
                            Icon(
                                imageVector = if (playingTab.isMediaPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                contentDescription = if (playingTab.isMediaPlaying) "Pause" else "Play",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        IconButton(
                            onClick = { onSeek(playingTab.id, 10) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("mini_player_forward_btn")
                        ) {
                            Icon(Icons.Outlined.Forward10, contentDescription = "Forward 10s", modifier = Modifier.size(20.dp))
                        }

                        IconButton(
                            onClick = { onDismiss(playingTab.id) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("mini_player_close_btn")
                        ) {
                            Icon(Icons.Outlined.Close, contentDescription = "Dismiss", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}
