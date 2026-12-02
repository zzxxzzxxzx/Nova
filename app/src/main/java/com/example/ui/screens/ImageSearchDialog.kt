package com.example.ui.screens

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.browser.ImageSearchEngine
import com.example.browser.ImageSearchProvider
import com.example.browser.ReverseSearchProvider
import com.example.ui.theme.LocalNovaGlass
import kotlinx.coroutines.launch

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun ImageSearchDialog(
    initialImageUrl: String? = null,
    onDismiss: () -> Unit,
    onPerformSearch: (targetUrl: String) -> Unit
) {
    val context = LocalContext.current
    val glass = LocalNovaGlass.current
    val coroutineScope = rememberCoroutineScope()

    var selectedTabIndex by remember { mutableIntStateOf(if (!initialImageUrl.isNullOrBlank()) 1 else 0) }

    // Tab 0: Text Search
    var textQuery by remember { mutableStateOf("") }
    var textSearchProvider by remember { mutableStateOf(ImageSearchProvider.GOOGLE) }

    // Tab 1: Reverse Search
    var reverseProvider by remember { mutableStateOf(ReverseSearchProvider.GOOGLE_LENS) }
    var inputImageUrl by remember { mutableStateOf(initialImageUrl.orEmpty()) }
    var pickedImageUri by remember { mutableStateOf<Uri?>(null) }
    var isProcessingImage by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            pickedImageUri = uri
            inputImageUrl = ""
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        title = {
            Text(
                "Image Search",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.testTag("image_search_dialog_title")
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                PrimaryTabRow(
                    selectedTabIndex = selectedTabIndex,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Tab(
                        selected = selectedTabIndex == 0,
                        onClick = { selectedTabIndex = 0 },
                        text = { Text("Find Images") },
                        modifier = Modifier.testTag("image_search_tab_text")
                    )
                    Tab(
                        selected = selectedTabIndex == 1,
                        onClick = { selectedTabIndex = 1 },
                        text = { Text("Reverse Search") },
                        modifier = Modifier.testTag("image_search_tab_reverse")
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (selectedTabIndex == 0) {
                    // Search by Text
                    OutlinedTextField(
                        value = textQuery,
                        onValueChange = { textQuery = it },
                        label = { Text("Search images") },
                        placeholder = { Text("e.g. minimalist architecture") },
                        leadingIcon = { Icon(Icons.Outlined.Search, null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("image_search_query_input")
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Text("Engine Provider:", style = MaterialTheme.typography.labelMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ImageSearchProvider.entries.forEach { provider ->
                            val isSelected = provider == textSearchProvider
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(MaterialTheme.shapes.small)
                                    .clickable { textSearchProvider = provider },
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        provider.displayName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                    )
                                    if (isSelected) {
                                        Icon(Icons.Outlined.Check, null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Reverse Image Search
                    Text("Search by image file or image link:", style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("pick_image_reverse_search_btn")
                    ) {
                        Icon(Icons.Outlined.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (pickedImageUri != null) "Image Selected (Change)" else "Pick Image from Device")
                    }

                    if (pickedImageUri != null) {
                        Text(
                            "Selected: ${pickedImageUri?.lastPathSegment.orEmpty().takeLast(25)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text("Or paste image URL:", style = MaterialTheme.typography.labelSmall)
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = inputImageUrl,
                        onValueChange = {
                            inputImageUrl = it
                            if (it.isNotBlank()) pickedImageUri = null
                        },
                        placeholder = { Text("https://example.com/photo.jpg") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reverse_search_url_input")
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Text("Reverse Search Provider:", style = MaterialTheme.typography.labelMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ReverseSearchProvider.entries.forEach { provider ->
                            val isSelected = provider == reverseProvider
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(MaterialTheme.shapes.small)
                                    .clickable { reverseProvider = provider },
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        provider.displayName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                    )
                                    if (isSelected) {
                                        Icon(Icons.Outlined.Check, null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Disclosure banner
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceContainerHighest
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.Info, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                ImageSearchEngine.DISCLOSURE_NOTICE,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (selectedTabIndex == 0) {
                        if (textQuery.isNotBlank()) {
                            val url = ImageSearchEngine.buildQuerySearchUrl(textSearchProvider, textQuery)
                            onPerformSearch(url)
                            onDismiss()
                        }
                    } else {
                        if (inputImageUrl.isNotBlank()) {
                            val url = ImageSearchEngine.buildReverseSearchByUrl(reverseProvider, inputImageUrl)
                            onPerformSearch(url)
                            onDismiss()
                        } else if (pickedImageUri != null) {
                            coroutineScope.launch {
                                isProcessingImage = true
                                ImageSearchEngine.scaleAndCompressImage(context, pickedImageUri!!)
                                    .onSuccess { scaledFile ->
                                        // Open provider search landing where image can be inspected
                                        val landing = ImageSearchEngine.buildProviderUploadLandingUrl(reverseProvider)
                                        isProcessingImage = false
                                        onPerformSearch(landing)
                                        onDismiss()
                                    }
                                    .onFailure {
                                        isProcessingImage = false
                                        val landing = ImageSearchEngine.buildProviderUploadLandingUrl(reverseProvider)
                                        onPerformSearch(landing)
                                        onDismiss()
                                    }
                            }
                        }
                    }
                },
                enabled = !isProcessingImage && (
                    (selectedTabIndex == 0 && textQuery.isNotBlank()) ||
                    (selectedTabIndex == 1 && (inputImageUrl.isNotBlank() || pickedImageUri != null))
                ),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("image_search_action_btn")
            ) {
                if (isProcessingImage) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Preparing...")
                } else {
                    Text(if (selectedTabIndex == 0) "Search Images" else "Reverse Search")
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text("Cancel")
            }
        }
    )
}
