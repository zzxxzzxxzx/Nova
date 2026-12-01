package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.AutoAwesomeMotion
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.automation.AutomationActionType
import com.example.automation.AutomationExecutionState
import com.example.automation.AutomationFailurePolicy
import com.example.automation.AutomationRunStatus
import com.example.automation.AutomationSafetyPolicy
import com.example.automation.AutomationStep
import com.example.automation.AutomationStepCodec
import com.example.data.db.AutomationWorkflowEntity
import com.example.ui.theme.LocalNovaGlass
import com.example.ui.theme.novaOutlinedTextFieldColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkflowManagerScreen(
    workflows: List<AutomationWorkflowEntity>,
    executionState: AutomationExecutionState,
    activeTabDomain: String,
    activeProfileName: String,
    isIncognito: Boolean,
    onSaveWorkflow: (
        existingId: String?,
        name: String,
        description: String,
        enabled: Boolean,
        allowedDomainsRaw: String,
        steps: List<AutomationStep>
    ) -> String?,
    onToggleEnabled: (AutomationWorkflowEntity) -> Unit,
    onDuplicateWorkflow: (AutomationWorkflowEntity) -> Unit,
    onDeleteWorkflow: (String) -> Unit,
    onRunWorkflow: (AutomationWorkflowEntity) -> Unit,
    onPauseExecution: () -> Unit,
    onResumeExecution: () -> Unit,
    onCancelExecution: () -> Unit,
    onDismissExecutionStatus: () -> Unit,
    onOpenActiveTab: () -> Unit,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    val glass = LocalNovaGlass.current
    @Suppress("DEPRECATION")
    val clipboardManager = LocalClipboardManager.current

    var editingWorkflow by remember { mutableStateOf<AutomationWorkflowEntity?>(null) }
    var isCreatingNew by remember { mutableStateOf(false) }
    var pendingDeleteWorkflow by remember { mutableStateOf<AutomationWorkflowEntity?>(null) }

    val surfaceColor = MaterialTheme.colorScheme.background
    val cardBg = MaterialTheme.colorScheme.surface
    val borderColor = MaterialTheme.colorScheme.outlineVariant

    Scaffold(
        containerColor = surfaceColor,
        topBar = {
            Surface(
                color = cardBg,
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
                border = BorderStroke(1.dp, borderColor)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("automation_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text(
                                text = "Web Automation",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (isIncognito) {
                                    "Private Mode • Manual run only"
                                } else {
                                    "Profile: $activeProfileName"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Button(
                        onClick = {
                            if (isIncognito) {
                                onShowMessage("Switch to a Normal profile to create or edit workflows")
                            } else {
                                editingWorkflow = null
                                isCreatingNew = true
                            }
                        },
                        enabled = !isIncognito,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = glass.accent,
                            contentColor = glass.onAccent
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("automation_create_button")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("New")
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (executionState.status != AutomationRunStatus.IDLE) {
                    item(key = "execution_status_card") {
                        AutomationExecutionCard(
                            state = executionState,
                            onPause = onPauseExecution,
                            onResume = onResumeExecution,
                            onCancel = onCancelExecution,
                            onDismiss = onDismissExecutionStatus,
                            onViewTab = onOpenActiveTab,
                            onCopyOutput = { text ->
                                clipboardManager.setText(AnnotatedString(text))
                                onShowMessage("Copied extracted text")
                            }
                        )
                    }
                }

                item(key = "safety_notice") {
                    Surface(
                        color = cardBg,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, borderColor)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Security,
                                contentDescription = null,
                                tint = glass.accent,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = if (isIncognito) {
                                        "Private Session Boundary Active"
                                    } else {
                                        "Safe Manual Automation (Stage 1)"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (isIncognito) {
                                        "Workflows only run when manually started and stop automatically if this Private session closes. Saving or editing workflows is disabled in Private Mode."
                                    } else {
                                        "Workflows run only when you tap Run, stay restricted to approved domains, block password/payment inputs, and stop safely on unapproved redirects."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                if (workflows.isEmpty()) {
                    item(key = "empty_state") {
                        Surface(
                            color = cardBg,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, borderColor),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AutoAwesomeMotion,
                                    contentDescription = null,
                                    tint = glass.accent,
                                    modifier = Modifier.size(40.dp)
                                )
                                Text(
                                    text = "No workflows yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Create a reusable sequence of page navigation, waiting, scrolling, clicking, or text extraction steps restricted to trusted domains.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (!isIncognito) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Button(
                                        onClick = {
                                            editingWorkflow = null
                                            isCreatingNew = true
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = glass.accent,
                                            contentColor = glass.onAccent
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("automation_empty_create_button")
                                    ) {
                                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Create Workflow")
                                    }
                                }
                            }
                        }
                    }
                } else {
                    items(workflows, key = { it.id }) { workflow ->
                        WorkflowCard(
                            workflow = workflow,
                            isIncognito = isIncognito,
                            isAnyWorkflowActive = executionState.isActive,
                            isThisWorkflowRunning = executionState.isActive && executionState.workflowId == workflow.id,
                            onToggleEnabled = { onToggleEnabled(workflow) },
                            onRun = { onRunWorkflow(workflow) },
                            onEdit = {
                                editingWorkflow = workflow
                                isCreatingNew = true
                            },
                            onDuplicate = { onDuplicateWorkflow(workflow) },
                            onDelete = { pendingDeleteWorkflow = workflow }
                        )
                    }
                }
            }
        }
    }

    if (isCreatingNew) {
        WorkflowEditorDialog(
            initialWorkflow = editingWorkflow,
            activeTabDomain = activeTabDomain,
            onDismiss = {
                isCreatingNew = false
                editingWorkflow = null
            },
            onSave = { id, name, desc, enabled, domains, steps ->
                val error = onSaveWorkflow(id, name, desc, enabled, domains, steps)
                if (error == null) {
                    isCreatingNew = false
                    editingWorkflow = null
                }
                error
            }
        )
    }

    pendingDeleteWorkflow?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteWorkflow = null },
            containerColor = glass.solidDialogBg,
            title = { Text("Delete Workflow?") },
            text = {
                Text("Delete \"${target.name}\"? This removes all configured steps for this profile.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteWorkflow(target.id)
                        pendingDeleteWorkflow = null
                    },
                    modifier = Modifier.testTag("confirm_delete_workflow_button")
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteWorkflow = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WorkflowCard(
    workflow: AutomationWorkflowEntity,
    isIncognito: Boolean,
    isAnyWorkflowActive: Boolean,
    isThisWorkflowRunning: Boolean,
    onToggleEnabled: () -> Unit,
    onRun: () -> Unit,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    val glass = LocalNovaGlass.current
    val steps = remember(workflow.stepsJson) { AutomationStepCodec.decode(workflow.stepsJson) }
    val domains = remember(workflow.allowedDomains) { AutomationSafetyPolicy.parseAllowedDomains(workflow.allowedDomains) }
    val updatedLabel = remember(workflow.updatedAt) {
        SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(workflow.updatedAt))
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = if (isThisWorkflowRunning) 1.5.dp else 1.dp,
            color = if (isThisWorkflowRunning) glass.accent else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("workflow_card_${workflow.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = workflow.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (workflow.description.isNotBlank()) {
                        Text(
                            text = workflow.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = workflow.enabled,
                    onCheckedChange = { onToggleEnabled() },
                    enabled = !isIncognito,
                    modifier = Modifier.testTag("workflow_toggle_${workflow.id}")
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                domains.forEach { domain ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = domain,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Surface(
                    color = glass.accentSoft,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "${steps.size} ${if (steps.size == 1) "step" else "steps"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = glass.onAccentSoft,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = "Updated $updatedLabel",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Button(
                    onClick = onRun,
                    enabled = workflow.enabled && !isAnyWorkflowActive,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = glass.accent,
                        contentColor = glass.onAccent
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("workflow_run_${workflow.id}")
                ) {
                    Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isThisWorkflowRunning) "Running" else "Run")
                }

                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(
                        onClick = onEdit,
                        enabled = !isIncognito,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("workflow_edit_${workflow.id}")
                    ) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Edit workflow")
                    }
                    IconButton(
                        onClick = onDuplicate,
                        enabled = !isIncognito,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("workflow_duplicate_${workflow.id}")
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = "Duplicate workflow")
                    }
                    IconButton(
                        onClick = onDelete,
                        enabled = !isIncognito,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("workflow_delete_${workflow.id}")
                    ) {
                        Icon(
                            Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete workflow",
                            tint = if (isIncognito) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AutomationExecutionCard(
    state: AutomationExecutionState,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancel: () -> Unit,
    onDismiss: () -> Unit,
    onViewTab: () -> Unit,
    onCopyOutput: (String) -> Unit
) {
    val glass = LocalNovaGlass.current
    val statusColor = when (state.status) {
        AutomationRunStatus.RUNNING -> glass.accent
        AutomationRunStatus.PAUSED, AutomationRunStatus.AWAITING_CONFIRMATION -> glass.warningColor
        AutomationRunStatus.COMPLETED -> glass.successColor
        AutomationRunStatus.FAILED -> MaterialTheme.colorScheme.error
        AutomationRunStatus.CANCELLED, AutomationRunStatus.IDLE -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.5.dp, statusColor.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("automation_execution_status_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.workflowName.ifBlank { "Workflow Execution" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${state.status.label} • Step ${
                            (state.currentStepIndex + if (state.status == AutomationRunStatus.COMPLETED) 0 else 1)
                                .coerceAtMost(state.totalSteps.coerceAtLeast(1))
                        } of ${state.totalSteps}" + if (state.currentActionLabel.isNotBlank()) " (${state.currentActionLabel})" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = statusColor
                    )
                }
                if (!state.isActive) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("automation_dismiss_status_button")
                    ) {
                        Icon(Icons.Outlined.Close, contentDescription = "Dismiss status")
                    }
                }
            }

            if (state.totalSteps > 0) {
                val fraction = (state.currentStepIndex.toFloat() / state.totalSteps.toFloat()).coerceIn(0f, 1f)
                LinearProgressIndicator(
                    progress = { if (state.status == AutomationRunStatus.COMPLETED) 1f else fraction },
                    color = statusColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                )
            }

            state.lastError?.takeIf { it.isNotBlank() }?.let { err ->
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Outlined.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }

            state.extractedResult?.takeIf { it.isNotBlank() }?.let { extracted ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Extracted Output",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = extracted,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { onCopyOutput(extracted) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy extracted output")
                        }
                    }
                }
            }

            if (state.stepLogs.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    state.stepLogs.takeLast(4).forEach { log ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (log.succeeded) Icons.Outlined.CheckCircle else Icons.Outlined.ErrorOutline,
                                contentDescription = null,
                                tint = if (log.succeeded) glass.successColor else MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${log.stepIndex + 1}. ${log.actionLabel}: ${log.message}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (state.status == AutomationRunStatus.RUNNING) {
                    OutlinedButton(
                        onClick = onPause,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("automation_pause_button")
                    ) {
                        Icon(Icons.Outlined.Pause, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pause")
                    }
                } else if (state.status == AutomationRunStatus.PAUSED) {
                    Button(
                        onClick = onResume,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = glass.accent, contentColor = glass.onAccent),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("automation_resume_button")
                    ) {
                        Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Resume")
                    }
                }

                if (state.isActive) {
                    OutlinedButton(
                        onClick = onCancel,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("automation_cancel_button")
                    ) {
                        Icon(Icons.Outlined.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Stop")
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                TextButton(
                    onClick = onViewTab,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("automation_view_tab_button")
                ) {
                    Icon(Icons.Outlined.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Open Tab")
                }
            }
        }
    }
}

@Composable
private fun WorkflowEditorDialog(
    initialWorkflow: AutomationWorkflowEntity?,
    activeTabDomain: String,
    onDismiss: () -> Unit,
    onSave: (
        existingId: String?,
        name: String,
        description: String,
        enabled: Boolean,
        allowedDomainsRaw: String,
        steps: List<AutomationStep>
    ) -> String?
) {
    val glass = LocalNovaGlass.current
    var name by remember { mutableStateOf(initialWorkflow?.name ?: "") }
    var description by remember { mutableStateOf(initialWorkflow?.description ?: "") }
    var allowedDomains by remember {
        mutableStateOf(
            initialWorkflow?.allowedDomains?.ifBlank { activeTabDomain } ?: activeTabDomain
        )
    }
    var enabled by remember { mutableStateOf(initialWorkflow?.enabled ?: true) }
    val steps = remember {
        mutableStateListOf<AutomationStep>().apply {
            if (initialWorkflow != null) {
                addAll(AutomationStepCodec.decode(initialWorkflow.stepsJson))
            }
        }
    }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var editingStepIndex by remember { mutableStateOf<Int?>(null) }
    var showStepEditor by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = glass.solidDialogBg,
        title = {
            Text(
                text = if (initialWorkflow == null) "Create Workflow" else "Edit Workflow",
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                errorMessage?.let { err ->
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorMessage = null },
                    label = { Text("Workflow Name") },
                    singleLine = true,
                    colors = novaOutlinedTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("workflow_name_input")
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (optional)") },
                    maxLines = 2,
                    colors = novaOutlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = allowedDomains,
                    onValueChange = { allowedDomains = it; errorMessage = null },
                    label = { Text("Approved Domains (comma-separated)") },
                    placeholder = { Text("example.com, docs.example.com") },
                    singleLine = true,
                    colors = novaOutlinedTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("workflow_domains_input")
                )

                if (activeTabDomain.isNotBlank()) {
                    FilterChip(
                        selected = AutomationSafetyPolicy.parseAllowedDomains(allowedDomains).contains(activeTabDomain),
                        onClick = {
                            val existing = AutomationSafetyPolicy.parseAllowedDomains(allowedDomains)
                            if (activeTabDomain !in existing) {
                                allowedDomains = (existing + activeTabDomain).joinToString(", ")
                            }
                        },
                        label = { Text("Use current site: $activeTabDomain") }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Enabled", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = enabled, onCheckedChange = { enabled = it })
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Action Steps (${steps.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    TextButton(
                        onClick = {
                            editingStepIndex = null
                            showStepEditor = true
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("workflow_add_step_button")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Step")
                    }
                }

                if (steps.isEmpty()) {
                    Text(
                        text = "No steps added yet. Tap \"Add Step\" to build your workflow sequence.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    steps.forEachIndexed { index, step ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${index + 1}. ${step.actionType.label}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = step.summary(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (index > 0) {
                                    IconButton(
                                        onClick = {
                                            val item = steps.removeAt(index)
                                            steps.add(index - 1, item)
                                        },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(Icons.Outlined.ArrowUpward, contentDescription = "Move step up", modifier = Modifier.size(18.dp))
                                    }
                                }
                                if (index < steps.lastIndex) {
                                    IconButton(
                                        onClick = {
                                            val item = steps.removeAt(index)
                                            steps.add(index + 1, item)
                                        },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(Icons.Outlined.ArrowDownward, contentDescription = "Move step down", modifier = Modifier.size(18.dp))
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        editingStepIndex = index
                                        showStepEditor = true
                                    },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Edit step", modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = { steps.removeAt(index) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove step", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val err = onSave(
                        initialWorkflow?.id,
                        name,
                        description,
                        enabled,
                        allowedDomains,
                        steps.toList()
                    )
                    if (err != null) {
                        errorMessage = err
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = glass.accent, contentColor = glass.onAccent),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("workflow_save_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Cancel")
            }
        }
    )

    if (showStepEditor) {
        val existingStep = editingStepIndex?.let { idx -> steps.getOrNull(idx) }
        AutomationStepEditorDialog(
            initialStep = existingStep,
            onDismiss = {
                showStepEditor = false
                editingStepIndex = null
            },
            onConfirm = { savedStep ->
                val idx = editingStepIndex
                if (idx != null && idx in steps.indices) {
                    steps[idx] = savedStep
                } else {
                    steps.add(savedStep)
                }
                errorMessage = null
                showStepEditor = false
                editingStepIndex = null
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AutomationStepEditorDialog(
    initialStep: AutomationStep?,
    onDismiss: () -> Unit,
    onConfirm: (AutomationStep) -> Unit
) {
    val glass = LocalNovaGlass.current
    var selectedAction by remember { mutableStateOf(initialStep?.actionType ?: AutomationActionType.OPEN_URL) }
    var actionMenuExpanded by remember { mutableStateOf(false) }
    var targetUrl by remember { mutableStateOf(initialStep?.targetUrl ?: "https://") }
    var selector by remember { mutableStateOf(initialStep?.selector ?: "") }
    var inputText by remember { mutableStateOf(initialStep?.inputText ?: "") }
    var durationText by remember { mutableStateOf((initialStep?.durationMs ?: 1000L).toString()) }
    var scrollYText by remember { mutableStateOf((initialStep?.scrollY ?: 500).toString()) }
    var timeoutText by remember { mutableStateOf((initialStep?.timeoutMs ?: 10000L).toString()) }
    var delayAfterText by remember { mutableStateOf((initialStep?.delayAfterMs ?: 250L).toString()) }
    var failurePolicy by remember { mutableStateOf(initialStep?.onFailure ?: AutomationFailurePolicy.STOP) }
    var stepError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = glass.solidDialogBg,
        title = {
            Text(
                text = if (initialStep == null) "Add Action Step" else "Edit Action Step",
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                stepError?.let { err ->
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }

                ExposedDropdownMenuBox(
                    expanded = actionMenuExpanded,
                    onExpandedChange = { actionMenuExpanded = it }
                ) {
                    OutlinedTextField(
                        value = selectedAction.label,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Action Type") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = actionMenuExpanded) },
                        colors = novaOutlinedTextFieldColors(),
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = actionMenuExpanded,
                        onDismissRequest = { actionMenuExpanded = false }
                    ) {
                        AutomationActionType.entries.forEach { action ->
                            DropdownMenuItem(
                                text = { Text(action.label) },
                                onClick = {
                                    selectedAction = action
                                    actionMenuExpanded = false
                                    stepError = null
                                }
                            )
                        }
                    }
                }

                Text(
                    text = selectedAction.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (selectedAction.requiresUrl) {
                    OutlinedTextField(
                        value = targetUrl,
                        onValueChange = { targetUrl = it; stepError = null },
                        label = { Text("Target URL (https://...)") },
                        singleLine = true,
                        colors = novaOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (selectedAction.requiresSelector || selectedAction == AutomationActionType.SCROLL) {
                    OutlinedTextField(
                        value = selector,
                        onValueChange = { selector = it; stepError = null },
                        label = {
                            Text(
                                if (selectedAction == AutomationActionType.SCROLL) {
                                    "CSS Selector (optional; leave blank to scroll by Y)"
                                } else {
                                    "CSS Selector"
                                }
                            )
                        },
                        placeholder = { Text("button.submit, #search, h1") },
                        singleLine = true,
                        colors = novaOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (selectedAction.requiresText) {
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it; stepError = null },
                        label = { Text("Input Text (non-sensitive only)") },
                        colors = novaOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Safety rule: never store passwords, payment card details, or auth tokens.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (selectedAction.requiresDuration) {
                    OutlinedTextField(
                        value = durationText,
                        onValueChange = { durationText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Wait Duration (ms, 100–30000)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = novaOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (selectedAction.supportsScrollY && selector.isBlank()) {
                    OutlinedTextField(
                        value = scrollYText,
                        onValueChange = { scrollYText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Vertical Scroll Position (px)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = novaOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = timeoutText,
                        onValueChange = { timeoutText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Timeout (ms)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = novaOutlinedTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = delayAfterText,
                        onValueChange = { delayAfterText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Post-Delay (ms)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = novaOutlinedTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("On Step Failure", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AutomationFailurePolicy.entries.forEach { policy ->
                            FilterChip(
                                selected = failurePolicy == policy,
                                onClick = { failurePolicy = policy },
                                label = { Text(policy.label) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val candidate = AutomationStep(
                        id = initialStep?.id ?: UUID.randomUUID().toString(),
                        actionType = selectedAction,
                        targetUrl = targetUrl.trim(),
                        selector = selector.trim(),
                        inputText = inputText,
                        durationMs = (durationText.toLongOrNull() ?: 1000L).coerceIn(100L, 30000L),
                        scrollY = (scrollYText.toIntOrNull() ?: 500).coerceIn(0, 50000),
                        timeoutMs = (timeoutText.toLongOrNull() ?: 10000L).coerceIn(1000L, 60000L),
                        delayAfterMs = (delayAfterText.toLongOrNull() ?: 250L).coerceIn(0L, 10000L),
                        onFailure = failurePolicy
                    )
                    when {
                        selectedAction.requiresUrl &&
                            !candidate.targetUrl.startsWith("http://", ignoreCase = true) &&
                            !candidate.targetUrl.startsWith("https://", ignoreCase = true) -> {
                            stepError = "Enter a valid http:// or https:// URL."
                        }
                        selectedAction.requiresSelector && candidate.selector.isBlank() -> {
                            stepError = "Enter a CSS selector for this step."
                        }
                        selectedAction.requiresText && candidate.inputText.isEmpty() -> {
                            stepError = "Enter input text for this step."
                        }
                        AutomationSafetyPolicy.containsSensitiveData(candidate) -> {
                            stepError = "Sensitive fields or tokens cannot be stored in automation workflows."
                        }
                        else -> onConfirm(candidate)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = glass.accent, contentColor = glass.onAccent),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("step_confirm_button")
            ) {
                Text("Save Step")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Cancel")
            }
        }
    )
}
