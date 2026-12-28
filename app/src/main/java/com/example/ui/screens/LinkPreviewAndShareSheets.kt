package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ImageSearch
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.browser.BrowserUrlUtils
import com.example.browser.QrCodeGenerator
import com.example.browser.SmartLinkPreviewState
import com.example.security.SecurityRiskLevel
import com.example.ui.theme.LocalNovaGlass
import com.example.ui.theme.contrastOn

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SmartLinkPreviewDialog(
    state: SmartLinkPreviewState,
    onOpenCurrentTab: (String) -> Unit,
    onOpenNewTab: (url: String, incognito: Boolean) -> Unit,
    onCopyLink: (String) -> Unit,
    onReverseImageSearch: ((String) -> Unit)? = null,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val glass = LocalNovaGlass.current
    val targetUrl = state.finalUrl.ifBlank { state.url }
    val displayHost = remember(targetUrl) { BrowserUrlUtils.extractDisplayHost(targetUrl).ifBlank { targetUrl } }
    val canOpenSafely = !state.isBlockedScheme && BrowserUrlUtils.isAllowedWebUrl(targetUrl)
    val isHttps = targetUrl.startsWith("https://", ignoreCase = true)

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        icon = {
            Icon(
                imageVector = when {
                    state.isBlockedScheme || state.riskLevel == SecurityRiskLevel.DANGEROUS -> Icons.Outlined.WarningAmber
                    isHttps -> Icons.Outlined.Lock
                    else -> Icons.Outlined.Link
                },
                contentDescription = null,
                tint = when {
                    state.isBlockedScheme || state.riskLevel == SecurityRiskLevel.DANGEROUS -> MaterialTheme.colorScheme.error
                    state.riskLevel == SecurityRiskLevel.SUSPICIOUS -> glass.warningColor
                    isHttps -> glass.successColor
                    else -> MaterialTheme.colorScheme.primary
                }
            )
        },
        title = {
            Text(
                text = displayHost,
                style = MaterialTheme.typography.headlineSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("link_preview_host")
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Metadata card
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        when {
                            state.isLoading -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = glass.accent
                                    )
                                    Text(
                                        text = "Fetching link preview safely...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            state.errorMessage != null -> {
                                Text(
                                    text = state.errorMessage,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (state.isBlockedScheme || state.riskLevel == SecurityRiskLevel.DANGEROUS) {
                                        glass.errorColor
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }

                            else -> {
                                Text(
                                    text = state.title.ifBlank { displayHost },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("link_preview_title")
                                )
                                if (state.description.isNotBlank()) {
                                    Text(
                                        text = state.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (state.isUnsupportedContent) {
                                    Text(
                                        text = "Preview skipped for non-HTML file (${state.contentType.ifBlank { "binary" }}). Opening will view or download it.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = glass.accent
                                    )
                                }
                            }
                        }

                        if (state.wasRedirected && state.finalUrl.isNotBlank() && state.finalUrl != state.url) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = glass.accentSoft,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Redirects to: ${state.finalUrl}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = glass.accent,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                )
                            }
                        }

                        Text(
                            text = state.url,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                state.safetyWarning?.let { warning ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (state.riskLevel == SecurityRiskLevel.DANGEROUS) {
                            glass.errorColor.copy(alpha = 0.14f)
                        } else {
                            glass.warningContainer.copy(alpha = 0.72f)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = warning,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (state.riskLevel == SecurityRiskLevel.DANGEROUS) {
                                glass.errorColor
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                // Actions
                if (canOpenSafely) {
                    Button(
                        onClick = { onOpenCurrentTab(targetUrl) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = glass.accent,
                            contentColor = contrastOn(glass.accent)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("link_preview_open_button")
                    ) {
                        Icon(Icons.Outlined.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Open Link")
                    }
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (canOpenSafely) {
                        OutlinedButton(
                            onClick = { onOpenNewTab(targetUrl, false) },
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("link_preview_new_tab_button")
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.OpenInNew, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("New Tab", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onOpenNewTab(targetUrl, true) },
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("link_preview_incognito_button")
                        ) {
                            Icon(Icons.Outlined.VisibilityOff, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Incognito", maxLines = 1)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("Link", targetUrl))
                            onCopyLink(targetUrl)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("link_preview_copy_button")
                    ) {
                        Icon(Icons.Outlined.ContentCopy, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy Link")
                    }
                    TextButton(
                        onClick = {
                            val send = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                if (state.title.isNotBlank()) putExtra(Intent.EXTRA_SUBJECT, state.title)
                                putExtra(Intent.EXTRA_TEXT, targetUrl)
                            }
                            runCatching {
                                context.startActivity(Intent.createChooser(send, "Share link"))
                            }
                            onDismiss()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("link_preview_share_button")
                    ) {
                        Icon(Icons.Outlined.Share, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share")
                    }
                }

                val linkedImage = state.imageUrl
                if (!linkedImage.isNullOrBlank() && onReverseImageSearch != null) {
                    HorizontalDivider()
                    TextButton(
                        onClick = { onReverseImageSearch(linkedImage) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(Icons.Outlined.ImageSearch, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Reverse Search Linked Image")
                    }
                }

                if (state.errorMessage != null && !state.isBlockedScheme && state.riskLevel != SecurityRiskLevel.DANGEROUS) {
                    TextButton(
                        onClick = onRetry,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.Refresh, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Retry Preview")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) { Text("Close") }
        }
    )
}

@Composable
fun QrShareDialog(
    url: String,
    pageTitle: String,
    onCopyLink: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val glass = LocalNovaGlass.current
    val qrResult = remember(url) {
        QrCodeGenerator.generateQrBitmap(content = url, sizePx = 640)
    }
    val qrBitmap = qrResult.getOrNull()
    val errorMsg = qrResult.exceptionOrNull()?.localizedMessage
    val host = remember(url) { BrowserUrlUtils.extractDisplayHost(url).ifBlank { url } }
    var isSaving by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        icon = { Icon(Icons.Outlined.QrCode2, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text("Share QR Code", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (qrBitmap != null) {
                    // Always keep a crisp high-contrast white quiet-zone container so dark-mode screens scan reliably
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, glass.glassBorder),
                        modifier = Modifier
                            .widthIn(max = 240.dp)
                            .fillMaxWidth(0.78f)
                            .aspectRatio(1f)
                            .testTag("qr_share_bitmap_card")
                    ) {
                        Box(
                            modifier = Modifier.padding(14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                bitmap = qrBitmap.asImageBitmap(),
                                contentDescription = "QR code for $host",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    if (pageTitle.isNotBlank()) {
                        Text(
                            text = pageTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = url,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (!isSaving) {
                                    isSaving = true
                                    val saved = QrCodeGenerator.saveQrBitmapToPictures(context, qrBitmap, url)
                                    isSaving = false
                                    saved.onSuccess {
                                        onShowMessage("QR image saved to Pictures")
                                    }.onFailure { err ->
                                        onShowMessage(err.localizedMessage ?: "Could not save QR image")
                                    }
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("qr_share_save_button")
                        ) {
                            Icon(Icons.Outlined.Download, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save", maxLines = 1)
                        }

                        Button(
                            onClick = {
                                QrCodeGenerator.createShareQrIntent(context, qrBitmap, url, pageTitle)
                                    .onSuccess { intent ->
                                        runCatching {
                                            context.startActivity(Intent.createChooser(intent, "Share QR Code"))
                                        }.onFailure {
                                            onShowMessage("No share target available")
                                        }
                                    }
                                    .onFailure { err ->
                                        onShowMessage(err.localizedMessage ?: "Failed to prepare QR share")
                                    }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = glass.accent,
                                contentColor = contrastOn(glass.accent)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("qr_share_send_button")
                        ) {
                            Icon(Icons.Outlined.Share, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share QR", maxLines = 1)
                        }
                    }

                    TextButton(
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("URL", url))
                            onCopyLink(url)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("qr_share_copy_button")
                    ) {
                        Icon(Icons.Outlined.ContentCopy, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy Link")
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = glass.warningContainer.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMsg ?: "This page address cannot be encoded as a QR code.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) { Text("Done") }
        }
    )
}
