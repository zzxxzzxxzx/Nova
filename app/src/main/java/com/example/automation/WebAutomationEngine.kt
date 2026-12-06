package com.example.automation

import com.example.browser.PageIntelligenceExtractor
import com.example.browser.TabSession
import com.example.data.db.AutomationWorkflowEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.UUID

interface AutomationWebDriver {
    fun getTabSnapshot(tabId: String): TabSession?
    suspend fun openUrl(tabId: String, url: String): Boolean
    suspend fun goBack(tabId: String): Boolean
    suspend fun goForward(tabId: String): Boolean
    suspend fun reload(tabId: String): Boolean
    suspend fun evaluateJs(tabId: String, isIncognito: Boolean, script: String): String?
    fun onNotification(message: String)
}

class WebAutomationEngine(
    parentScope: CoroutineScope,
    private val driver: AutomationWebDriver
) {
    private val engineScope = CoroutineScope(parentScope.coroutineContext + SupervisorJob() + Dispatchers.Default)

    private val _state = MutableStateFlow(AutomationExecutionState())
    val state: StateFlow<AutomationExecutionState> = _state.asStateFlow()

    private val isPausedFlow = MutableStateFlow(false)
    private val pageLoadSignal = MutableStateFlow(0L)

    private var activeJob: Job? = null
    private var activeRunId: String? = null
    private var activeAllowedDomains: List<String> = emptyList()
    private var confirmationDeferred: CompletableDeferred<Boolean>? = null

    fun startWorkflow(workflow: AutomationWorkflowEntity, targetTab: TabSession): Result<Unit> {
        if (!workflow.enabled) {
            return Result.failure(IllegalStateException("Enable this workflow before running it."))
        }
        val current = _state.value
        if (current.isActive) {
            return Result.failure(IllegalStateException("Another workflow is already active."))
        }
        if (targetTab.isRendererCrashed || targetTab.isSuspended) {
            return Result.failure(IllegalStateException("Target tab is not ready. Reload or wake the tab first."))
        }

        val steps = AutomationStepCodec.decode(workflow.stepsJson)
        val validationError = AutomationSafetyPolicy.validateWorkflow(
            name = workflow.name,
            allowedDomainsRaw = workflow.allowedDomains,
            steps = steps
        )
        if (validationError != null) {
            return Result.failure(IllegalArgumentException(validationError))
        }

        val allowedDomains = AutomationSafetyPolicy.parseAllowedDomains(workflow.allowedDomains)
        val firstStep = steps.first()
        if (!targetTab.isHomePage && targetTab.url.isNotBlank() &&
            firstStep.actionType != AutomationActionType.OPEN_URL &&
            !AutomationSafetyPolicy.isUrlApproved(targetTab.url, allowedDomains)
        ) {
            return Result.failure(
                IllegalStateException("Current page domain is outside this workflow's approved domains (${allowedDomains.joinToString()}).")
            )
        }

        val runId = UUID.randomUUID().toString()
        activeRunId = runId
        activeAllowedDomains = allowedDomains
        isPausedFlow.value = false
        confirmationDeferred?.cancel()
        confirmationDeferred = null

        _state.value = AutomationExecutionState(
            runId = runId,
            workflowId = workflow.id,
            workflowName = workflow.name,
            tabId = targetTab.id,
            profileId = targetTab.profileId,
            isIncognito = targetTab.isIncognito,
            status = AutomationRunStatus.RUNNING,
            currentStepIndex = 0,
            totalSteps = steps.size,
            currentActionLabel = firstStep.actionType.label,
            extractedResult = null,
            lastError = null,
            pendingConfirmationPrompt = null,
            stepLogs = emptyList()
        )

        activeJob = engineScope.launch {
            executeSteps(runId, targetTab.id, targetTab.isIncognito, allowedDomains, steps)
        }
        return Result.success(Unit)
    }

    fun pause() {
        val current = _state.value
        if (current.status != AutomationRunStatus.RUNNING) return
        isPausedFlow.value = true
        _state.update {
            it.copy(status = AutomationRunStatus.PAUSED, updatedAt = System.currentTimeMillis())
        }
    }

    fun resume() {
        val current = _state.value
        if (current.status != AutomationRunStatus.PAUSED) return
        isPausedFlow.value = false
        _state.update {
            it.copy(status = AutomationRunStatus.RUNNING, updatedAt = System.currentTimeMillis())
        }
    }

    fun confirmPendingAction(approved: Boolean) {
        val deferred = confirmationDeferred ?: return
        confirmationDeferred = null
        deferred.complete(approved)
    }

    fun cancel(reason: String = "Cancelled by user") {
        val current = _state.value
        if (!current.isActive) return
        activeRunId = null
        activeAllowedDomains = emptyList()
        isPausedFlow.value = false
        confirmationDeferred?.cancel()
        confirmationDeferred = null
        activeJob?.cancel(CancellationException(reason))
        activeJob = null
        _state.update {
            it.copy(
                status = AutomationRunStatus.CANCELLED,
                pendingConfirmationPrompt = null,
                lastError = reason,
                updatedAt = System.currentTimeMillis()
            )
        }
    }

    fun dismissCompletedOrFailedBanner() {
        val current = _state.value
        if (!current.isActive) {
            _state.value = AutomationExecutionState()
        }
    }

    fun onPageFinished(tabId: String, url: String) {
        pageLoadSignal.value = System.currentTimeMillis()
        val current = _state.value
        if (current.isActive && current.tabId == tabId) {
            if (url.isNotBlank() &&
                !url.equals("about:blank", ignoreCase = true) &&
                activeAllowedDomains.isNotEmpty() &&
                !AutomationSafetyPolicy.isUrlApproved(url, activeAllowedDomains)
            ) {
                failRun(current.runId, "Stopped safely: page navigated to an unapproved domain.")
            }
        }
    }

    fun onTabClosed(tabId: String) {
        val current = _state.value
        if (current.isActive && current.tabId == tabId) {
            cancel("Stopped safely because the target tab was closed.")
        }
    }

    fun onPrivateSessionEnded() {
        val current = _state.value
        if (current.isActive && current.isIncognito) {
            cancel("Stopped safely because the Private browsing session ended.")
        }
    }

    fun onProfileSwitched(newProfileId: String) {
        val current = _state.value
        if (current.isActive && !current.isIncognito && current.profileId != newProfileId) {
            cancel("Stopped safely because the active browser profile changed.")
        }
    }

    fun shutdown() {
        cancel("Automation engine shut down.")
        engineScope.cancel()
    }

    private suspend fun executeSteps(
        runId: String,
        tabId: String,
        isIncognito: Boolean,
        allowedDomains: List<String>,
        steps: List<AutomationStep>
    ) {
        try {
            for (index in steps.indices) {
                if (!engineScope.isActive || activeRunId != runId) return
                waitWhilePaused(runId)
                if (!engineScope.isActive || activeRunId != runId) return

                val step = steps[index]
                _state.update {
                    it.copy(
                        currentStepIndex = index,
                        currentActionLabel = step.actionType.label,
                        status = AutomationRunStatus.RUNNING,
                        updatedAt = System.currentTimeMillis()
                    )
                }

                // Verify tab still exists and hasn't drifted to unapproved domain or error block
                val tabBefore = driver.getTabSnapshot(tabId)
                    ?: throw IllegalStateException("Target tab is no longer open.")
                if (tabBefore.isRendererCrashed || tabBefore.sslErrorMessage != null ||
                    tabBefore.pendingSafeBrowsingUrl != null || tabBefore.pendingHttpUrl != null
                ) {
                    throw IllegalStateException("Stopped safely due to tab security or stability warning.")
                }

                if (step.actionType != AutomationActionType.OPEN_URL) {
                    if (tabBefore.isHomePage || !AutomationSafetyPolicy.isUrlApproved(tabBefore.url, allowedDomains)) {
                        throw IllegalStateException("Current page is not on an approved domain.")
                    }
                } else if (!AutomationSafetyPolicy.isUrlApproved(step.targetUrl, allowedDomains)) {
                    throw IllegalStateException("Target URL is not on an approved domain.")
                }

                // Check static sensitive action confirmation before step timeout
                var confirmedSensitive = false
                val staticPrompt = AutomationSafetyPolicy.requiresUserConfirmation(step)
                if (staticPrompt != null) {
                    val approved = requestUserConfirmation(runId, staticPrompt)
                    if (!approved) {
                        cancel("User declined sensitive step confirmation.")
                        return
                    }
                    confirmedSensitive = true
                }

                val outcome = runCatching {
                    withTimeout(step.timeoutMs.coerceIn(1000L, 60000L)) {
                        executeSingleStep(
                            runId = runId,
                            tabId = tabId,
                            isIncognito = isIncognito,
                            allowedDomains = allowedDomains,
                            step = step,
                            alreadyConfirmedSensitive = confirmedSensitive
                        )
                    }
                }

                if (!engineScope.isActive || activeRunId != runId) return

                val tabAfter = driver.getTabSnapshot(tabId)
                if (tabAfter != null && !tabAfter.isHomePage && tabAfter.url.isNotBlank() &&
                    !AutomationSafetyPolicy.isUrlApproved(tabAfter.url, allowedDomains)
                ) {
                    throw IllegalStateException("Stopped safely: target page moved to an unapproved domain.")
                }

                if (outcome.isSuccess) {
                    val result = outcome.getOrThrow()
                    appendLog(
                        AutomationStepLog(
                            stepIndex = index,
                            actionLabel = step.actionType.label,
                            succeeded = true,
                            message = result.message
                        ),
                        extractedText = result.extractedText
                    )
                } else {
                    val err = outcome.exceptionOrNull()
                    if (err is CancellationException && err !is kotlinx.coroutines.TimeoutCancellationException) throw err
                    val msg = if (err is kotlinx.coroutines.TimeoutCancellationException) {
                        "Step timed out after ${step.timeoutMs.coerceIn(1000L, 60000L)} ms"
                    } else {
                        err?.localizedMessage?.ifBlank { null } ?: "Step timed out or failed"
                    }
                    appendLog(
                        AutomationStepLog(
                            stepIndex = index,
                            actionLabel = step.actionType.label,
                            succeeded = false,
                            message = msg
                        ),
                        extractedText = null
                    )
                    if (step.onFailure == AutomationFailurePolicy.STOP) {
                        failRun(runId, "Step ${index + 1} (${step.actionType.label}) failed: $msg")
                        return
                    }
                }

                if (step.delayAfterMs > 0L && index < steps.lastIndex) {
                    delay(step.delayAfterMs.coerceIn(0L, 10000L))
                }
            }

            if (activeRunId == runId) {
                activeRunId = null
                activeAllowedDomains = emptyList()
                activeJob = null
                _state.update {
                    it.copy(
                        status = AutomationRunStatus.COMPLETED,
                        currentStepIndex = it.totalSteps,
                        pendingConfirmationPrompt = null,
                        updatedAt = System.currentTimeMillis()
                    )
                }
                driver.onNotification("Automation completed: ${_state.value.workflowName}")
            }
        } catch (cancel: CancellationException) {
            if (activeRunId == runId) {
                activeRunId = null
                activeAllowedDomains = emptyList()
                activeJob = null
                isPausedFlow.value = false
            }
            if (_state.value.runId == runId && _state.value.status != AutomationRunStatus.FAILED) {
                _state.update {
                    it.copy(
                        status = AutomationRunStatus.CANCELLED,
                        lastError = cancel.localizedMessage?.ifBlank { null } ?: it.lastError,
                        pendingConfirmationPrompt = null,
                        updatedAt = System.currentTimeMillis()
                    )
                }
            }
        } catch (err: Throwable) {
            failRun(runId, err.localizedMessage?.ifBlank { null } ?: "Automation stopped safely.")
        }
    }

    private data class StepExecutionOutput(
        val message: String,
        val extractedText: String? = null
    )

    private suspend fun executeSingleStep(
        runId: String,
        tabId: String,
        isIncognito: Boolean,
        allowedDomains: List<String>,
        step: AutomationStep,
        alreadyConfirmedSensitive: Boolean
    ): StepExecutionOutput {
        return when (step.actionType) {
            AutomationActionType.OPEN_URL -> {
                val url = step.targetUrl.trim()
                if (!AutomationSafetyPolicy.isUrlApproved(url, allowedDomains)) {
                    throw IllegalStateException("Unapproved URL domain.")
                }
                val ok = driver.openUrl(tabId, url)
                if (!ok) throw IllegalStateException("Unable to open URL in tab.")
                waitForPageSettle(tabId)
                StepExecutionOutput("Opened $url")
            }
            AutomationActionType.NAVIGATE_BACK -> {
                val ok = driver.goBack(tabId)
                if (!ok) throw IllegalStateException("Cannot navigate back.")
                waitForPageSettle(tabId)
                StepExecutionOutput("Navigated back")
            }
            AutomationActionType.NAVIGATE_FORWARD -> {
                val ok = driver.goForward(tabId)
                if (!ok) throw IllegalStateException("Cannot navigate forward.")
                waitForPageSettle(tabId)
                StepExecutionOutput("Navigated forward")
            }
            AutomationActionType.RELOAD_PAGE -> {
                val ok = driver.reload(tabId)
                if (!ok) throw IllegalStateException("Unable to reload page.")
                waitForPageSettle(tabId)
                StepExecutionOutput("Reloaded page")
            }
            AutomationActionType.WAIT_FOR_PAGE_LOAD -> {
                waitForPageSettle(tabId)
                StepExecutionOutput("Page finished loading")
            }
            AutomationActionType.WAIT_DURATION -> {
                val ms = step.durationMs.coerceIn(100L, 30000L)
                delay(ms)
                StepExecutionOutput("Waited ${ms}ms")
            }
            AutomationActionType.CLICK_ELEMENT -> {
                val script = if (alreadyConfirmedSensitive) {
                    AutomationSafetyPolicy.buildForceClickScript(step.selector)
                } else {
                    AutomationSafetyPolicy.buildClickScript(step.selector)
                }
                val parsed = evalJsonStatus(tabId, isIncognito, script)
                val status = parsed.optString("status")
                when (status) {
                    "OK" -> StepExecutionOutput("Clicked ${step.selector}")
                    "NEEDS_CONFIRM" -> {
                        val label = parsed.optString("detail", step.selector)
                        val approved = requestUserConfirmation(
                            runId,
                            "This page element looks like a sensitive action (\"$label\"). Confirm before NOVA clicks it."
                        )
                        if (!approved) {
                            throw CancellationException("User declined sensitive click.")
                        }
                        val forced = evalJsonStatus(
                            tabId,
                            isIncognito,
                            AutomationSafetyPolicy.buildForceClickScript(step.selector)
                        )
                        if (forced.optString("status") != "OK") {
                            throw IllegalStateException("Click failed (${forced.optString("status")}).")
                        }
                        StepExecutionOutput("Clicked $label")
                    }
                    "BLOCKED_SENSITIVE_FORM" -> throw IllegalStateException("Blocked: cannot interact with password or payment forms.")
                    "NOT_FOUND" -> throw IllegalStateException("Element not found: ${step.selector}")
                    "NOT_VISIBLE" -> throw IllegalStateException("Element is hidden: ${step.selector}")
                    "DISABLED" -> throw IllegalStateException("Element is disabled: ${step.selector}")
                    else -> throw IllegalStateException(parsed.optString("detail", "Click failed ($status)"))
                }
            }
            AutomationActionType.ENTER_TEXT -> {
                if (AutomationSafetyPolicy.containsSensitiveData(step)) {
                    throw IllegalStateException("Blocked sensitive input data.")
                }
                val parsed = evalJsonStatus(
                    tabId,
                    isIncognito,
                    AutomationSafetyPolicy.buildEnterTextScript(step.selector, step.inputText)
                )
                when (val status = parsed.optString("status")) {
                    "OK" -> StepExecutionOutput("Entered text into ${step.selector}")
                    "BLOCKED_SENSITIVE_FIELD" -> throw IllegalStateException("Blocked: cannot enter text into password or payment fields.")
                    "NOT_FOUND" -> throw IllegalStateException("Input element not found: ${step.selector}")
                    "READ_ONLY" -> throw IllegalStateException("Input element is read-only: ${step.selector}")
                    "NOT_INPUT" -> throw IllegalStateException("Target element is not an editable input.")
                    else -> throw IllegalStateException(parsed.optString("detail", "Enter text failed ($status)"))
                }
            }
            AutomationActionType.SCROLL -> {
                val parsed = evalJsonStatus(
                    tabId,
                    isIncognito,
                    AutomationSafetyPolicy.buildScrollScript(step.selector, step.scrollY)
                )
                when (val status = parsed.optString("status")) {
                    "OK" -> StepExecutionOutput(
                        if (step.selector.isNotBlank()) "Scrolled to ${step.selector}" else "Scrolled to Y=${step.scrollY}"
                    )
                    "NOT_FOUND" -> throw IllegalStateException("Scroll target not found: ${step.selector}")
                    else -> throw IllegalStateException(parsed.optString("detail", "Scroll failed ($status)"))
                }
            }
            AutomationActionType.READ_TEXT -> {
                val parsed = evalJsonStatus(
                    tabId,
                    isIncognito,
                    AutomationSafetyPolicy.buildReadTextScript(step.selector)
                )
                when (val status = parsed.optString("status")) {
                    "OK" -> {
                        val txt = parsed.optString("text", "")
                        StepExecutionOutput(
                            message = "Read ${txt.length} chars from ${step.selector}",
                            extractedText = txt
                        )
                    }
                    "BLOCKED_SENSITIVE_FIELD" -> throw IllegalStateException("Blocked: cannot read password fields.")
                    "NOT_FOUND" -> throw IllegalStateException("Element not found: ${step.selector}")
                    else -> throw IllegalStateException(parsed.optString("detail", "Read failed ($status)"))
                }
            }
            AutomationActionType.CHECK_ELEMENT_EXISTS -> {
                val parsed = evalJsonStatus(
                    tabId,
                    isIncognito,
                    AutomationSafetyPolicy.buildCheckExistsScript(step.selector)
                )
                when (val status = parsed.optString("status")) {
                    "OK" -> {
                        val visible = parsed.optBoolean("visible", true)
                        val msg = if (visible) "Element exists and is visible" else "Element exists in DOM (hidden)"
                        StepExecutionOutput(message = msg, extractedText = "$msg: ${step.selector}")
                    }
                    "NOT_FOUND" -> throw IllegalStateException("Element does not exist: ${step.selector}")
                    else -> throw IllegalStateException(parsed.optString("detail", "Check failed ($status)"))
                }
            }
        }
    }

    private suspend fun waitForPageSettle(tabId: String) {
        delay(200L)
        while (engineScope.isActive) {
            val snap = driver.getTabSnapshot(tabId)
                ?: throw IllegalStateException("Target tab was closed.")
            if (!snap.isLoading && snap.progress >= 100) {
                return
            }
            if (snap.sslErrorMessage != null || snap.pendingSafeBrowsingUrl != null ||
                snap.pendingHttpUrl != null || snap.isRendererCrashed
            ) {
                throw IllegalStateException("Navigation blocked by browser security or error state.")
            }
            delay(200L)
        }
    }

    private suspend fun evalJsonStatus(
        tabId: String,
        isIncognito: Boolean,
        script: String
    ): JSONObject {
        val raw = driver.evaluateJs(tabId, isIncognito, script)
            ?: throw IllegalStateException("WebView is unavailable.")
        val unescaped = PageIntelligenceExtractor.unescapeEvalResult(raw)
        if (unescaped.isBlank()) {
            throw IllegalStateException("Empty response from page.")
        }
        return runCatching { JSONObject(unescaped) }.getOrElse {
            throw IllegalStateException("Invalid page response.")
        }
    }

    private suspend fun waitWhilePaused(runId: String) {
        if (!isPausedFlow.value) return
        isPausedFlow.first { paused -> !paused || activeRunId != runId }
    }

    private suspend fun requestUserConfirmation(runId: String, prompt: String): Boolean {
        val deferred = CompletableDeferred<Boolean>()
        confirmationDeferred = deferred
        _state.update {
            it.copy(
                status = AutomationRunStatus.AWAITING_CONFIRMATION,
                pendingConfirmationPrompt = prompt,
                updatedAt = System.currentTimeMillis()
            )
        }
        return try {
            val approved = deferred.await()
            if (activeRunId == runId) {
                _state.update {
                    it.copy(
                        status = AutomationRunStatus.RUNNING,
                        pendingConfirmationPrompt = null,
                        updatedAt = System.currentTimeMillis()
                    )
                }
            }
            approved
        } finally {
            if (confirmationDeferred === deferred) {
                confirmationDeferred = null
            }
        }
    }

    private fun appendLog(entry: AutomationStepLog, extractedText: String?) {
        _state.update { current ->
            current.copy(
                extractedResult = extractedText ?: current.extractedResult,
                stepLogs = (current.stepLogs + entry).takeLast(30),
                updatedAt = System.currentTimeMillis()
            )
        }
    }

    private fun failRun(runId: String, errorMessage: String) {
        if (_state.value.runId != runId) return
        activeRunId = null
        activeAllowedDomains = emptyList()
        isPausedFlow.value = false
        confirmationDeferred?.cancel()
        confirmationDeferred = null
        activeJob?.cancel()
        activeJob = null
        _state.update {
            it.copy(
                status = AutomationRunStatus.FAILED,
                pendingConfirmationPrompt = null,
                lastError = errorMessage,
                updatedAt = System.currentTimeMillis()
            )
        }
        driver.onNotification("Automation stopped: $errorMessage")
    }
}
