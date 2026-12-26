package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.InstallMobile
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.ui.components.NovaLinearProgress
import com.example.ui.components.NovaModalBottomSheet
import com.example.ui.theme.NovaSpacing
import com.example.update.GitHubReleaseInfo
import com.example.update.GitHubUpdateManager
import com.example.update.UpdateState
import kotlin.math.roundToInt

@Composable
fun UpdateAvailableSheet(
    updateState: UpdateState,
    surfaceTransparency: Float,
    onDownloadAndInstall: () -> Unit,
    onSkipVersion: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val release: GitHubReleaseInfo? = when (updateState) {
        is UpdateState.Available -> updateState.release
        is UpdateState.Downloading -> updateState.release
        is UpdateState.ReadyToInstall -> updateState.release
        is UpdateState.Error -> updateState.release
        else -> null
    }

    val sheetAlpha = (surfaceTransparency.coerceIn(0.35f, 1.00f) + 0.08f).coerceAtMost(1.0f)

    NovaModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = sheetAlpha),
        surfaceTransparency = surfaceTransparency,
        modifier = Modifier.testTag("update_available_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = NovaSpacing.md),
            verticalArrangement = Arrangement.spacedBy(NovaSpacing.md)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(NovaSpacing.md)
            ) {
                Surface(
                    shape = CircleShape,
                    color = when (updateState) {
                        is UpdateState.Error -> MaterialTheme.colorScheme.errorContainer
                        is UpdateState.ReadyToInstall -> MaterialTheme.colorScheme.tertiaryContainer
                        else -> MaterialTheme.colorScheme.primaryContainer
                    },
                    contentColor = when (updateState) {
                        is UpdateState.Error -> MaterialTheme.colorScheme.onErrorContainer
                        is UpdateState.ReadyToInstall -> MaterialTheme.colorScheme.onTertiaryContainer
                        else -> MaterialTheme.colorScheme.onPrimaryContainer
                    },
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = when (updateState) {
                            is UpdateState.Error -> Icons.Outlined.ErrorOutline
                            is UpdateState.ReadyToInstall -> Icons.Outlined.InstallMobile
                            is UpdateState.Downloading -> Icons.Outlined.Download
                            else -> Icons.Outlined.SystemUpdate
                        },
                        contentDescription = null,
                        modifier = Modifier
                            .padding(10.dp)
                            .size(24.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(NovaSpacing.xs)
                    ) {
                        Text(
                            text = when (updateState) {
                                is UpdateState.Downloading -> "Downloading Update"
                                is UpdateState.ReadyToInstall -> "Ready to Install"
                                is UpdateState.Error -> "Update Error"
                                else -> "Update Available"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (release?.isPreRelease == true) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            ) {
                                Text(
                                    text = "Pre-release",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = release?.releaseName?.ifBlank { "NOVA Browser" } ?: "NOVA Browser",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Version & Size Badge Row
            if (release != null) {
                val currentLabel = "v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})"
                val newBuildSuffix = if (release.buildNumber > 0) " (Build ${release.buildNumber})" else ""
                val newLabel = "v${release.versionName}$newBuildSuffix"

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = NovaSpacing.md, vertical = NovaSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.NewReleases,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = newLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (release.apkSizeBytes > 0L) {
                                Text(
                                    text = GitHubUpdateManager.formatMegabytes(release.apkSizeBytes),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            text = "Current: $currentLabel",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Scrollable Release Notes
            if (release != null) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Release Notes",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = release.body.ifBlank {
                                "Includes the latest NOVA Browser performance, privacy, and stability improvements."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 64.dp, max = 210.dp)
                                .verticalScroll(rememberScrollState())
                                .padding(NovaSpacing.md)
                        )
                    }
                }
            }

            // Live Download Progress
            if (updateState is UpdateState.Downloading) {
                val percent = (updateState.progress.coerceIn(0f, 1f) * 100f).roundToInt()
                val downloadedStr = GitHubUpdateManager.formatMegabytes(updateState.bytesDownloaded)
                val totalStr = if (updateState.totalBytes > 0L) {
                    GitHubUpdateManager.formatMegabytes(updateState.totalBytes)
                } else {
                    null
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("update_download_progress"),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    NovaLinearProgress(
                        progress = if (updateState.totalBytes > 0L) updateState.progress else null,
                        height = 6.dp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (totalStr != null) "$downloadedStr / $totalStr" else "$downloadedStr downloaded",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (updateState.totalBytes > 0L) "$percent%" else "Downloading…",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Error Banner
            if (updateState is UpdateState.Error) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = updateState.message,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = NovaSpacing.md, vertical = NovaSpacing.sm)
                    )
                }
            }

            // Primary Action Button
            val isDownloading = updateState is UpdateState.Downloading
            val primaryLabel = when (updateState) {
                is UpdateState.ReadyToInstall -> "Install Now"
                is UpdateState.Downloading -> "Downloading…"
                is UpdateState.Error -> "Retry Download"
                else -> "Download & Install"
            }

            Button(
                onClick = onDownloadAndInstall,
                enabled = !isDownloading,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("update_primary_action_button")
            ) {
                if (isDownloading) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                } else {
                    Icon(
                        imageVector = if (updateState is UpdateState.ReadyToInstall) {
                            Icons.Outlined.InstallMobile
                        } else {
                            Icons.Outlined.Download
                        },
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = primaryLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Secondary Action Row: Skip Version & Later
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(NovaSpacing.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (release != null && release.buildNumber > 0 && !isDownloading && updateState !is UpdateState.ReadyToInstall) {
                    OutlinedButton(
                        onClick = { onSkipVersion(release.buildNumber) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("update_skip_version_button")
                    ) {
                        Text(
                            text = "Skip Version",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                TextButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("update_later_button")
                ) {
                    Text(
                        text = if (isDownloading) "Hide" else "Later",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            Spacer(modifier = Modifier.height(2.dp))
        }
    }
}
