package com.example.browser

import android.content.Context
import com.example.performance.AdaptiveMemoryManager
import com.example.performance.MemoryPressureLevel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class ScheduledRefreshPauseReason(val label: String) {
    NONE("Active"),
    TAB_INACTIVE("Paused on background tab"),
    APP_BACKGROUND("Paused while app in background"),
    MEMORY_PRESSURE("Paused due to memory pressure"),
    USER_INPUT_OR_FORM("Paused while editing or typing"),
    PAGE_LOADING("Waiting for page load"),
    UNSUPPORTED_PAGE("Open an HTTP/HTTPS page to auto-refresh")
}

data class ScheduledRefreshConfig(
    val enabled: Boolean = false,
    val intervalSeconds: Int = DEFAULT_INTERVAL_SECONDS
) {
    companion object {
        const val MIN_INTERVAL_SECONDS = 15
        const val MAX_INTERVAL_SECONDS = 3600
        const val DEFAULT_INTERVAL_SECONDS = 60

        val PRESET_INTERVALS_SECONDS = listOf(15, 30, 60, 300, 900, 1800, 3600)

        fun clampInterval(seconds: Int): Int =
            seconds.coerceIn(MIN_INTERVAL_SECONDS, MAX_INTERVAL_SECONDS)

        fun formatIntervalLabel(seconds: Int): String {
            val s = clampInterval(seconds)
            return when {
                s < 60 -> "${s}s"
                s % 3600 == 0 -> "${s / 3600}h"
                s % 60 == 0 -> "${s / 60}m"
                else -> "${s / 60}m ${s % 60}s"
            }
        }
    }
}

data class ScheduledRefreshTabState(
    val tabId: String,
    val enabled: Boolean = false,
    val intervalSeconds: Int = ScheduledRefreshConfig.DEFAULT_INTERVAL_SECONDS,
    val remainingSeconds: Int = ScheduledRefreshConfig.DEFAULT_INTERVAL_SECONDS,
    val nextRefreshAtMillis: Long = 0L,
    val pauseReason: ScheduledRefreshPauseReason = ScheduledRefreshPauseReason.NONE,
    val lastRefreshedAtMillis: Long = 0L,
    val refreshCount: Int = 0
)

data class RefreshEnvironmentSnapshot(
    val activeTabId: String,
    val isBrowserScreenVisible: Boolean,
    val isAppInBackground: Boolean,
    val isUserTypingInChrome: Boolean,
    val memoryPressure: MemoryPressureLevel
)

object ScheduledRefreshPolicy {

    fun isTabRefreshable(tab: TabSession?): Boolean {
        if (tab == null) return false
        if (tab.isHomePage || tab.isSuspended || tab.isRendererCrashed) return false
        if (tab.sslErrorMessage != null || tab.pendingSafeBrowsingUrl != null || tab.pendingHttpUrl != null) return false
        return BrowserUrlUtils.isAllowedWebUrl(tab.url)
    }

    fun evaluatePauseReason(
        tabId: String,
        tab: TabSession?,
        env: RefreshEnvironmentSnapshot,
        isFormDirtyOrFocused: Boolean = false
    ): ScheduledRefreshPauseReason {
        if (env.isAppInBackground) return ScheduledRefreshPauseReason.APP_BACKGROUND
        if (env.memoryPressure != MemoryPressureLevel.NORMAL) return ScheduledRefreshPauseReason.MEMORY_PRESSURE
        if (!env.isBrowserScreenVisible || env.activeTabId != tabId) return ScheduledRefreshPauseReason.TAB_INACTIVE
        if (tab == null || !isTabRefreshable(tab)) return ScheduledRefreshPauseReason.UNSUPPORTED_PAGE
        if (tab.isLoading) return ScheduledRefreshPauseReason.PAGE_LOADING
        if (env.isUserTypingInChrome || isFormDirtyOrFocused) return ScheduledRefreshPauseReason.USER_INPUT_OR_FORM
        return ScheduledRefreshPauseReason.NONE
    }
}

class ScheduledRefreshController(
    private val appContext: Context,
    private val scope: CoroutineScope,
    private val tabLookup: (String) -> TabSession?,
    private val environmentSnapshotProvider: () -> RefreshEnvironmentSnapshot,
    private val checkWebFormBusy: (tabId: String, callback: (Boolean) -> Unit) -> Unit,
    private val triggerReload: (tabId: String) -> Unit
) {
    private val _states = MutableStateFlow<Map<String, ScheduledRefreshTabState>>(emptyMap())
    val states: StateFlow<Map<String, ScheduledRefreshTabState>> = _states.asStateFlow()

    private val jobsByTab = mutableMapOf<String, Job>()
    private val formBusyFlagByTab = mutableMapOf<String, Boolean>()
    private val refreshInFlightByTab = mutableSetOf<String>()

    fun configureTab(tabId: String, enabled: Boolean, intervalSeconds: Int) {
        val clamped = ScheduledRefreshConfig.clampInterval(intervalSeconds)
        if (!enabled) {
            cancelTab(tabId)
            return
        }
        val env = environmentSnapshotProvider()
        val tab = tabLookup(tabId)
        val pause = ScheduledRefreshPolicy.evaluatePauseReason(tabId, tab, env)
        val nextAt = if (pause == ScheduledRefreshPauseReason.NONE) {
            System.currentTimeMillis() + clamped * 1000L
        } else 0L

        val prev = _states.value[tabId]
        val newState = ScheduledRefreshTabState(
            tabId = tabId,
            enabled = true,
            intervalSeconds = clamped,
            remainingSeconds = clamped,
            nextRefreshAtMillis = nextAt,
            pauseReason = pause,
            lastRefreshedAtMillis = prev?.lastRefreshedAtMillis ?: 0L,
            refreshCount = prev?.refreshCount ?: 0
        )
        _states.update { it + (tabId to newState) }
        formBusyFlagByTab[tabId] = false
        restartTicker(tabId)
    }

    fun cancelTab(tabId: String) {
        jobsByTab.remove(tabId)?.cancel()
        formBusyFlagByTab.remove(tabId)
        refreshInFlightByTab.remove(tabId)
        _states.update { current ->
            if (current.containsKey(tabId)) current - tabId else current
        }
    }

    fun cancelAll() {
        jobsByTab.values.forEach { it.cancel() }
        jobsByTab.clear()
        formBusyFlagByTab.clear()
        refreshInFlightByTab.clear()
        _states.value = emptyMap()
    }

    fun onPageLoadFinished(tabId: String) {
        refreshInFlightByTab.remove(tabId)
        formBusyFlagByTab[tabId] = false
        reEvaluateNow(tabId, resetCountdownIfJustFinished = true)
    }

    fun reEvaluateAll() {
        _states.value.keys.toList().forEach { tabId ->
            reEvaluateNow(tabId, resetCountdownIfJustFinished = false)
        }
    }

    private fun reEvaluateNow(tabId: String, resetCountdownIfJustFinished: Boolean) {
        val current = _states.value[tabId] ?: return
        if (!current.enabled) return
        val tab = tabLookup(tabId)
        if (tab == null) {
            cancelTab(tabId)
            return
        }
        val env = environmentSnapshotProvider()
        val pause = ScheduledRefreshPolicy.evaluatePauseReason(
            tabId = tabId,
            tab = tab,
            env = env,
            isFormDirtyOrFocused = formBusyFlagByTab[tabId] == true
        )
        val remaining = if (resetCountdownIfJustFinished) current.intervalSeconds else current.remainingSeconds
        val nextAt = if (pause == ScheduledRefreshPauseReason.NONE) {
            System.currentTimeMillis() + remaining * 1000L
        } else 0L
        _states.update { map ->
            val latest = map[tabId] ?: return@update map
            map + (tabId to latest.copy(
                remainingSeconds = remaining,
                nextRefreshAtMillis = nextAt,
                pauseReason = pause
            ))
        }
    }

    private fun restartTicker(tabId: String) {
        jobsByTab.remove(tabId)?.cancel()
        jobsByTab[tabId] = scope.launch {
            var formProbeCounter = 0
            while (isActive) {
                delay(1000L)
                val state = _states.value[tabId] ?: break
                if (!state.enabled) break
                val tab = tabLookup(tabId)
                if (tab == null) {
                    cancelTab(tabId)
                    break
                }

                val env = environmentSnapshotProvider()
                // Probe webpage form/input state periodically while active or right before reload
                if (env.activeTabId == tabId && env.isBrowserScreenVisible && !env.isAppInBackground && !tab.isLoading) {
                    if (state.remainingSeconds <= 2 || formProbeCounter % 3 == 0) {
                        checkWebFormBusy(tabId) { busy ->
                            formBusyFlagByTab[tabId] = busy
                        }
                    }
                }
                formProbeCounter++

                val pause = ScheduledRefreshPolicy.evaluatePauseReason(
                    tabId = tabId,
                    tab = tab,
                    env = env,
                    isFormDirtyOrFocused = formBusyFlagByTab[tabId] == true
                )

                if (pause != ScheduledRefreshPauseReason.NONE) {
                    if (pause != ScheduledRefreshPauseReason.PAGE_LOADING) {
                        refreshInFlightByTab.remove(tabId)
                    }
                    _states.update { map ->
                        val latest = map[tabId] ?: return@update map
                        map + (tabId to latest.copy(
                            pauseReason = pause,
                            nextRefreshAtMillis = 0L
                        ))
                    }
                    continue
                }

                val nextRemaining = (state.remainingSeconds - 1).coerceAtLeast(0)
                if (nextRemaining > 0) {
                    _states.update { map ->
                        val latest = map[tabId] ?: return@update map
                        map + (tabId to latest.copy(
                            remainingSeconds = nextRemaining,
                            nextRefreshAtMillis = System.currentTimeMillis() + nextRemaining * 1000L,
                            pauseReason = ScheduledRefreshPauseReason.NONE
                        ))
                    }
                } else {
                    // Prevent overlapping reloads
                    if (refreshInFlightByTab.contains(tabId) || tab.isLoading) {
                        continue
                    }
                    // Final synchronous-ish guard with latest pressure inspection
                    val freshPressure = AdaptiveMemoryManager.inspectMemoryPressure(appContext)
                    if (freshPressure != MemoryPressureLevel.NORMAL) {
                        _states.update { map ->
                            val latest = map[tabId] ?: return@update map
                            map + (tabId to latest.copy(
                                pauseReason = ScheduledRefreshPauseReason.MEMORY_PRESSURE,
                                nextRefreshAtMillis = 0L
                            ))
                        }
                        continue
                    }
                    refreshInFlightByTab.add(tabId)
                    val now = System.currentTimeMillis()
                    _states.update { map ->
                        val latest = map[tabId] ?: return@update map
                        map + (tabId to latest.copy(
                            remainingSeconds = latest.intervalSeconds,
                            nextRefreshAtMillis = now + latest.intervalSeconds * 1000L,
                            pauseReason = ScheduledRefreshPauseReason.PAGE_LOADING,
                            lastRefreshedAtMillis = now,
                            refreshCount = latest.refreshCount + 1
                        ))
                    }
                    triggerReload(tabId)
                }
            }
        }
    }

    companion object {
        const val JS_CHECK_FORM_BUSY: String = """
            (function() {
                try {
                    var ae = document.activeElement;
                    if (ae) {
                        var tag = (ae.tagName || '').toUpperCase();
                        if (ae.isContentEditable || tag === 'TEXTAREA' || tag === 'SELECT') return 'busy';
                        if (tag === 'INPUT') {
                            var t = (ae.type || 'text').toLowerCase();
                            if (t !== 'button' && t !== 'submit' && t !== 'reset' && t !== 'hidden') return 'busy';
                        }
                    }
                    var inputs = document.querySelectorAll('input, textarea, select');
                    for (var i = 0; i < Math.min(inputs.length, 60); i++) {
                        var el = inputs[i];
                        var tp = (el.type || '').toLowerCase();
                        if (tp === 'hidden' || tp === 'submit' || tp === 'button' || tp === 'reset') continue;
                        if (el.tagName === 'SELECT') {
                            if (el.selectedIndex > 0 && el.options && el.options[el.selectedIndex] && !el.options[el.selectedIndex].defaultSelected) return 'busy';
                        } else if (tp === 'checkbox' || tp === 'radio') {
                            if (el.checked !== el.defaultChecked) return 'busy';
                        } else if ((el.value || '') !== (el.defaultValue || '')) {
                            return 'busy';
                        }
                    }
                    return 'idle';
                } catch(_) {
                    return 'idle';
                }
            })();
        """
    }
}
