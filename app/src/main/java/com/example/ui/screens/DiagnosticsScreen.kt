package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.diagnostics.CheckHealthStatus
import com.example.diagnostics.DiagnosticCategory
import com.example.diagnostics.DiagnosticCheckItem
import com.example.diagnostics.DiagnosticDomain
import com.example.diagnostics.DiagnosticEntry
import com.example.diagnostics.DiagnosticSeverity
import com.example.diagnostics.DiagnosticsRunner
import com.example.diagnostics.FullDiagnosticReport
import com.example.ui.components.NovaCard
import com.example.ui.components.NovaTopAppBar
import com.example.ui.theme.LocalNovaGlass
import com.example.ui.theme.NovaContentMaxWidth
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiagnosticsScreen(
    report: FullDiagnosticReport?,
    isRunningDiagnostics: Boolean,
    entries: List<DiagnosticEntry>,
    onRunDiagnostics: () -> Unit,
    onClearLogs: () -> Unit,
    onShowToast: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var selectedDomain by remember { mutableStateOf<DiagnosticDomain?>(null) }
    var selectedCategory by remember { mutableStateOf<DiagnosticCategory?>(null) }
    var showExportConfirmDialog by remember { mutableStateOf(false) }

    val timeFormatter = remember { SimpleDateFormat("HH:mm:ss", Locale.US) }
    val dateTimeFormatter = remember { SimpleDateFormat("MMM d, HH:mm:ss", Locale.US) }

    LaunchedEffect(Unit) {
        if (report == null && !isRunningDiagnostics) {
            onRunDiagnostics()
        }
    }

    val filteredChecks = remember(report, selectedDomain) {
        val list = report?.checks ?: emptyList()
        if (selectedDomain == null) list else list.filter { it.domain == selectedDomain }
    }

    val filteredEntries = remember(entries, selectedCategory) {
        if (selectedCategory == null) entries else entries.filter { it.category == selectedCategory }
    }

    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            NovaTopAppBar(
                title = "NOVA Diagnostics",
                onNavigateBack = onBack,
                navigationIconModifier = Modifier.testTag("diagnostics_back_button"),
                scrollBehavior = scrollBehavior,
                actions = {
                    IconButton(
                        onClick = onRunDiagnostics,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("diagnostics_refresh_button")
                    ) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "Refresh diagnostics")
                    }
                    IconButton(
                        onClick = { showExportConfirmDialog = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("diagnostics_export_button")
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = "Export diagnostic report")
                    }
                    IconButton(
                        onClick = onClearLogs,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("diagnostics_clear_button")
                    ) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Clear logs")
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
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = NovaContentMaxWidth)
                    .padding(horizontal = 16.dp)
                    .testTag("diagnostics_list"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Overall Health Summary Card + Run Diagnostics CTA
                item {
                    val overall = report?.overallStatus ?: CheckHealthStatus.HEALTHY
                    val tint = statusColor(overall)
                    val healthyCount = report?.checks?.count { it.status == CheckHealthStatus.HEALTHY } ?: 0
                    val totalCount = report?.checks?.size ?: 0

                    NovaCard(
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = tint.copy(alpha = 0.16f),
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = statusIcon(overall),
                                            contentDescription = overall.label,
                                            tint = tint,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = when {
                                            isRunningDiagnostics -> "Running System Checks..."
                                            report == null -> "Diagnostics Ready"
                                            else -> "Overall Health: ${overall.label}"
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    val sub = if (report != null) {
                                        "$healthyCount of $totalCount checks healthy • Run at ${dateTimeFormatter.format(Date(report.generatedAtMillis))}"
                                    } else {
                                        "On-device read-only inspection of runtime, memory, WebView, display, network, and privacy."
                                    }
                                    Text(
                                        text = sub,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = onRunDiagnostics,
                                    enabled = !isRunningDiagnostics,
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("diagnostics_run_button")
                                ) {
                                    if (isRunningDiagnostics) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Scanning...")
                                    } else {
                                        Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Run Diagnostics")
                                    }
                                }
                                OutlinedButton(
                                    onClick = { showExportConfirmDialog = true },
                                    enabled = report != null && !isRunningDiagnostics,
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Export Report")
                                }
                            }
                        }
                    }
                }

                // Last Fatal Crash Recovery Card if present
                if (!report?.snapshot?.lastFatalCrashSummary.isNullOrBlank()) {
                    val snap = report.snapshot
                    item {
                        NovaCard(
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val glass = LocalNovaGlass.current
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = glass.errorColor)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Last Captured Fatal Crash",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = glass.errorColor
                                    )
                                }
                                if (snap.lastFatalCrashTimestamp > 0L) {
                                    Text(
                                        text = dateTimeFormatter.format(Date(snap.lastFatalCrashTimestamp)),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = snap.lastFatalCrashSummary.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                // Domain Filter Strip
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedDomain == null,
                            onClick = { selectedDomain = null },
                            label = { Text("All Checks (${report?.checks?.size ?: 0})") }
                        )
                        DiagnosticDomain.entries.forEach { domain ->
                            FilterChip(
                                selected = selectedDomain == domain,
                                onClick = { selectedDomain = if (selectedDomain == domain) null else domain },
                                label = { Text(domain.title) }
                            )
                        }
                    }
                }

                // Individual Check Cards
                items(filteredChecks, key = { it.id }) { check ->
                    DiagnosticCheckCard(check = check)
                }

                // Event Log Stream Section Header + Category Filters
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Runtime Event Buffer (${filteredEntries.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            label = { Text("All (${entries.size})") }
                        )
                        DiagnosticCategory.entries.forEach { cat ->
                            val count = entries.count { it.category == cat }
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                                label = { Text("${cat.label} ($count)") }
                            )
                        }
                    }
                }

                if (filteredEntries.isEmpty()) {
                    item {
                        NovaCard(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                            val glass = LocalNovaGlass.current
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(Icons.Outlined.Info, contentDescription = null, tint = glass.accent, modifier = Modifier.size(26.dp))
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "No diagnostic events recorded yet",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Medium
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "WebView renderer events, Chromium errors, network issues, and GPU warnings appear here sanitized without URL queries or private tab data.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(filteredEntries, key = { it.id }) { entry ->
                        DiagnosticEntryCard(
                            entry = entry,
                            timeText = timeFormatter.format(Date(entry.timestamp))
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(24.dp)) }
            }
        }
    }

    if (showExportConfirmDialog && report != null) {
        val exportText = remember(report, entries) {
            DiagnosticsRunner.buildSanitizedExportText(report, entries)
        }
        AlertDialog(
            onDismissRequest = { showExportConfirmDialog = false },
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            title = { Text("Export Sanitized Diagnostic Report?") },
            text = {
                Text(
                    "This report contains system capabilities, memory/display telemetry, and sanitized diagnostic events. Browsing history, private tab URLs/titles, cookies, and query parameters are strictly excluded."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showExportConfirmDialog = false
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "NOVA Browser Diagnostic Report")
                            putExtra(Intent.EXTRA_TEXT, exportText)
                        }
                        context.startActivity(Intent.createChooser(send, "Share Diagnostic Report"))
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("diagnostics_confirm_share")
                ) { Text("Share") }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            showExportConfirmDialog = false
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("NOVA Diagnostics", exportText))
                            onShowToast("Sanitized report copied")
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("diagnostics_confirm_copy")
                    ) { Text("Copy") }
                    TextButton(
                        onClick = { showExportConfirmDialog = false },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) { Text("Cancel") }
                }
            }
        )
    }
}

@Composable
private fun DiagnosticCheckCard(check: DiagnosticCheckItem) {
    val tint = statusColor(check.status)
    var expanded by remember { mutableStateOf(check.status != CheckHealthStatus.HEALTHY) }

    NovaCard(
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded }
            .testTag("diagnostic_check_${check.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                ) {
                    Icon(
                        imageVector = statusIcon(check.status),
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = check.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = check.domain.title,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = tint.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = check.status.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = tint,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Text(
                text = check.summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            AnimatedVisibility(visible = expanded && (check.details.isNotBlank() || check.remediation != null)) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (check.details.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = check.details,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                    check.remediation?.let { hint ->
                        Text(
                            text = "Suggested action: $hint",
                            style = MaterialTheme.typography.labelSmall,
                            color = tint,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun statusColor(status: CheckHealthStatus): androidx.compose.ui.graphics.Color {
    val glass = LocalNovaGlass.current
    return when (status) {
        CheckHealthStatus.HEALTHY -> glass.successColor
        CheckHealthStatus.WARNING -> glass.warningColor
        CheckHealthStatus.ERROR -> glass.errorColor
        CheckHealthStatus.NOT_AVAILABLE -> glass.warningColor
    }
}

private fun statusIcon(status: CheckHealthStatus) = when (status) {
    CheckHealthStatus.HEALTHY -> Icons.Outlined.CheckCircle
    CheckHealthStatus.WARNING -> Icons.Outlined.WarningAmber
    CheckHealthStatus.ERROR -> Icons.Outlined.ErrorOutline
    CheckHealthStatus.NOT_AVAILABLE -> Icons.Outlined.Info
}

@Composable
private fun DiagnosticEntryCard(entry: DiagnosticEntry, timeText: String) {
    val glass = LocalNovaGlass.current
    val tint = when (entry.severity) {
        DiagnosticSeverity.FATAL, DiagnosticSeverity.ERROR -> glass.errorColor
        DiagnosticSeverity.WARNING -> glass.warningColor
        DiagnosticSeverity.INFO -> glass.successColor
    }
    var expanded by remember { mutableStateOf(false) }

    NovaCard(
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded }
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = tint.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = "${entry.severity.label} • ${entry.category.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = tint,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Text(
                    text = "$timeText • ${entry.threadName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = entry.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            if (entry.detail.isNotBlank()) {
                Text(
                    text = entry.detail,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = if (expanded) 20 else 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
