package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalNovaGlass

@Composable
fun TranslatePageDialog(
    currentUrl: String,
    onSelectLanguage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val glass = LocalNovaGlass.current
    val languages = listOf(
        "en" to "English",
        "es" to "Spanish",
        "fr" to "French",
        "de" to "German",
        "ja" to "Japanese",
        "zh-CN" to "Chinese (Simplified)",
        "ko" to "Korean",
        "ar" to "Arabic",
        "hi" to "Hindi",
        "pt" to "Portuguese",
        "th" to "Thai",
        "vi" to "Vietnamese"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = glass.solidDialogBg,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurface,
        icon = { Icon(Icons.Outlined.Translate, contentDescription = null, tint = glass.accent) },
        title = { Text("Translate Webpage") },
        text = {
            Column {
                Text(
                    text = "Source language is auto-detected. Select a target language to open this page via Google Translate:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyColumn(modifier = Modifier.height(280.dp)) {
                    items(languages) { (code, name) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectLanguage(code) }
                                .padding(vertical = 10.dp, horizontal = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(name, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                text = code.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = glass.accent
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
