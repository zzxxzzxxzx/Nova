package com.example.automation

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class AutomationActionType(
    val label: String,
    val description: String,
    val requiresUrl: Boolean = false,
    val requiresSelector: Boolean = false,
    val requiresText: Boolean = false,
    val requiresDuration: Boolean = false,
    val supportsScrollY: Boolean = false
) {
    OPEN_URL(
        label = "Open URL",
        description = "Navigate the active tab to an HTTP/HTTPS URL on an approved domain.",
        requiresUrl = true
    ),
    NAVIGATE_BACK(
        label = "Navigate Back",
        description = "Go back one entry in the current tab's history."
    ),
    NAVIGATE_FORWARD(
        label = "Navigate Forward",
        description = "Go forward one entry in the current tab's history."
    ),
    RELOAD_PAGE(
        label = "Reload Page",
        description = "Reload the current page and wait for completion."
    ),
    WAIT_FOR_PAGE_LOAD(
        label = "Wait for Page Load",
        description = "Wait until the active tab finishes loading."
    ),
    WAIT_DURATION(
        label = "Wait Duration",
        description = "Pause execution for a configured number of milliseconds.",
        requiresDuration = true
    ),
    CLICK_ELEMENT(
        label = "Click Element",
        description = "Click the first visible element matching a CSS selector.",
        requiresSelector = true
    ),
    ENTER_TEXT(
        label = "Enter Text",
        description = "Enter non-sensitive text into an input matching a CSS selector.",
        requiresSelector = true,
        requiresText = true
    ),
    SCROLL(
        label = "Scroll Page / Element",
        description = "Scroll smoothly to a CSS selector or vertical pixel offset.",
        supportsScrollY = true
    ),
    READ_TEXT(
        label = "Read Visible Text",
        description = "Read visible text from an element matching a CSS selector.",
        requiresSelector = true
    ),
    CHECK_ELEMENT_EXISTS(
        label = "Check Element Exists",
        description = "Verify whether an element matching a CSS selector is present on the page.",
        requiresSelector = true
    )
}

enum class AutomationFailurePolicy(val label: String) {
    STOP("Stop Workflow"),
    CONTINUE("Continue on Failure")
}

enum class AutomationRunStatus(val label: String) {
    IDLE("Idle"),
    RUNNING("Running"),
    PAUSED("Paused"),
    AWAITING_CONFIRMATION("Confirmation Required"),
    COMPLETED("Completed"),
    FAILED("Failed"),
    CANCELLED("Cancelled")
}

data class AutomationStep(
    val id: String = UUID.randomUUID().toString(),
    val actionType: AutomationActionType = AutomationActionType.WAIT_FOR_PAGE_LOAD,
    val targetUrl: String = "",
    val selector: String = "",
    val inputText: String = "",
    val durationMs: Long = 1000L,
    val scrollY: Int = 500,
    val timeoutMs: Long = 10000L,
    val delayAfterMs: Long = 250L,
    val onFailure: AutomationFailurePolicy = AutomationFailurePolicy.STOP
) {
    fun summary(): String = when (actionType) {
        AutomationActionType.OPEN_URL -> targetUrl.ifBlank { "No URL configured" }
        AutomationActionType.NAVIGATE_BACK -> "History back"
        AutomationActionType.NAVIGATE_FORWARD -> "History forward"
        AutomationActionType.RELOAD_PAGE -> "Reload current tab"
        AutomationActionType.WAIT_FOR_PAGE_LOAD -> "Wait until loaded (${timeoutMs}ms max)"
        AutomationActionType.WAIT_DURATION -> "${durationMs}ms"
        AutomationActionType.CLICK_ELEMENT -> selector.ifBlank { "No selector" }
        AutomationActionType.ENTER_TEXT -> "${selector.ifBlank { "?" }} <- \"${inputText.take(24)}\""
        AutomationActionType.SCROLL -> if (selector.isNotBlank()) "To $selector" else "To Y = ${scrollY}px"
        AutomationActionType.READ_TEXT -> "Read $selector"
        AutomationActionType.CHECK_ELEMENT_EXISTS -> "Exists $selector"
    }
}

data class AutomationStepLog(
    val stepIndex: Int,
    val actionLabel: String,
    val succeeded: Boolean,
    val message: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class AutomationExecutionState(
    val runId: String = "",
    val workflowId: String = "",
    val workflowName: String = "",
    val tabId: String = "",
    val profileId: String = "default",
    val isIncognito: Boolean = false,
    val status: AutomationRunStatus = AutomationRunStatus.IDLE,
    val currentStepIndex: Int = 0,
    val totalSteps: Int = 0,
    val currentActionLabel: String = "",
    val extractedResult: String? = null,
    val lastError: String? = null,
    val pendingConfirmationPrompt: String? = null,
    val stepLogs: List<AutomationStepLog> = emptyList(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    val isActive: Boolean
        get() = status == AutomationRunStatus.RUNNING ||
            status == AutomationRunStatus.PAUSED ||
            status == AutomationRunStatus.AWAITING_CONFIRMATION
}

object AutomationStepCodec {
    fun encode(steps: List<AutomationStep>): String {
        val arr = JSONArray()
        steps.forEach { step ->
            val obj = JSONObject()
                .put("id", step.id)
                .put("actionType", step.actionType.name)
                .put("targetUrl", step.targetUrl)
                .put("selector", step.selector)
                .put("inputText", step.inputText)
                .put("durationMs", step.durationMs)
                .put("scrollY", step.scrollY)
                .put("timeoutMs", step.timeoutMs)
                .put("delayAfterMs", step.delayAfterMs)
                .put("onFailure", step.onFailure.name)
            arr.put(obj)
        }
        return arr.toString()
    }

    fun decode(rawJson: String?): List<AutomationStep> {
        val trimmed = rawJson?.trim().orEmpty()
        if (trimmed.isBlank() || trimmed == "[]") return emptyList()
        return runCatching {
            val arr = JSONArray(trimmed)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val action = runCatching {
                        AutomationActionType.valueOf(obj.optString("actionType", ""))
                    }.getOrNull() ?: continue
                    val failurePolicy = runCatching {
                        AutomationFailurePolicy.valueOf(obj.optString("onFailure", AutomationFailurePolicy.STOP.name))
                    }.getOrDefault(AutomationFailurePolicy.STOP)
                    add(
                        AutomationStep(
                            id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                            actionType = action,
                            targetUrl = obj.optString("targetUrl", ""),
                            selector = obj.optString("selector", ""),
                            inputText = obj.optString("inputText", ""),
                            durationMs = obj.optLong("durationMs", 1000L).coerceIn(100L, 30000L),
                            scrollY = obj.optInt("scrollY", 500).coerceIn(0, 50000),
                            timeoutMs = obj.optLong("timeoutMs", 10000L).coerceIn(1000L, 60000L),
                            delayAfterMs = obj.optLong("delayAfterMs", 250L).coerceIn(0L, 10000L),
                            onFailure = failurePolicy
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
