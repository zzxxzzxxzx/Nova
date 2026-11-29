package com.example.performance

import android.app.Activity
import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.view.Display
import android.view.FrameMetrics
import android.view.Window
import android.view.WindowManager
import androidx.annotation.RequiresApi
import com.example.data.settings.DisplayRefreshMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.abs
import kotlin.math.roundToInt

data class DisplayTelemetry(
    val widthPx: Int = 0,
    val heightPx: Int = 0,
    val densityDpi: Int = 0,
    val currentRefreshRateHz: Float = 60f,
    val maxSupportedRefreshRateHz: Float = 60f,
    val supportedRefreshRatesHz: List<Int> = listOf(60),
    val activeModeLabel: String = "60 Hz",
    val isPowerSaveMode: Boolean = false,
    val isThermallyThrottled: Boolean = false,
    val requestedModeLabel: String = DisplayRefreshMode.SYSTEM_DEFAULT.label,
    val selectedMode: DisplayRefreshMode = DisplayRefreshMode.SYSTEM_DEFAULT,
    val appliedTargetHz: Int = 0,
    val isApplied: Boolean = true,
    val limitationReason: String? = null,
    val measuredFrameCount: Long = 0L,
    val slowFrameCount: Long = 0L,
    val avgFrameTimeMs: Float = 0f,
    val avgJitterMs: Float = 0f,
    val maxFrameTimeMs: Float = 0f,
    val frameMetricsSupported: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.N
) {
    val supportsHighRefreshRate: Boolean
        get() = maxSupportedRefreshRateHz >= 75f

    val has90Hz: Boolean
        get() = supportedRefreshRatesHz.any { it in 85..100 }

    val has120Hz: Boolean
        get() = supportedRefreshRatesHz.any { it >= 115 }

    val availableRefreshModes: List<DisplayRefreshMode>
        get() = buildList {
            add(DisplayRefreshMode.SYSTEM_DEFAULT)
            add(DisplayRefreshMode.STANDARD_60)
            if (has90Hz) add(DisplayRefreshMode.HIGH_90)
            if (has120Hz) add(DisplayRefreshMode.ULTRA_120)
            if (supportsHighRefreshRate) add(DisplayRefreshMode.MAXIMUM)
        }
}

object DisplayPerformanceManager {

    private val _telemetry = MutableStateFlow(DisplayTelemetry())
    val telemetry: StateFlow<DisplayTelemetry> = _telemetry.asStateFlow()

    @Volatile
    private var frameListener: Window.OnFrameMetricsAvailableListener? = null
    @Volatile
    private var displayListener: DisplayManager.DisplayListener? = null
    @Volatile
    private var lastFrameMs: Float = 0f

    private val mainHandler = Handler(Looper.getMainLooper())
    private val pendingRunnables = mutableListOf<Runnable>()

    private val frameThreadLock = Any()
    private var frameHandlerThread: android.os.HandlerThread? = null
    private var frameMetricsHandler: Handler? = null

    private val frameStatsLock = Any()
    private var fmCount: Long = 0L
    private var fmSlowCount: Long = 0L
    private var fmAvgMs: Float = 0f
    private var fmAvgJitterMs: Float = 0f
    private var fmMaxMs: Float = 0f
    private var lastTelemetryPublishElapsedMs: Long = 0L

    @Volatile
    private var lastAppliedActivityIdentity: Int = 0
    @Volatile
    private var lastAppliedMode: DisplayRefreshMode? = null
    @Volatile
    private var lastAppliedElapsedMs: Long = 0L

    private fun getOrCreateFrameMetricsHandler(): Handler {
        synchronized(frameThreadLock) {
            val existing = frameMetricsHandler
            if (existing != null && frameHandlerThread?.isAlive == true) {
                return existing
            }
            val thread = android.os.HandlerThread(
                "NovaFrameMetrics",
                android.os.Process.THREAD_PRIORITY_BACKGROUND
            ).apply { start() }
            val handler = Handler(thread.looper)
            frameHandlerThread = thread
            frameMetricsHandler = handler
            return handler
        }
    }

    fun resolveDisplay(context: Context): Display? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && context is Activity) {
            runCatching { context.display }.getOrNull()?.let { return it }
        }
        val dm = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
        return dm?.getDisplay(Display.DEFAULT_DISPLAY)
            ?: @Suppress("DEPRECATION") (context as? Activity)?.windowManager?.defaultDisplay
    }

    private fun monotonicMillis(): Long = System.nanoTime() / 1_000_000L

    fun inspectDisplay(context: Context): DisplayTelemetry {
        val display = resolveDisplay(context)
        val metrics = context.resources.displayMetrics
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val powerSave = runCatching { pm?.isPowerSaveMode ?: false }.getOrDefault(false)
        val thermalThrottled = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                (pm?.currentThermalStatus ?: PowerManager.THERMAL_STATUS_NONE) >= PowerManager.THERMAL_STATUS_SEVERE
            }.getOrDefault(false)
        } else false

        if (display == null) {
            val fallback = _telemetry.value.copy(
                widthPx = metrics.widthPixels,
                heightPx = metrics.heightPixels,
                densityDpi = metrics.densityDpi,
                isPowerSaveMode = powerSave,
                isThermallyThrottled = thermalThrottled
            )
            _telemetry.value = fallback
            return fallback
        }

        val currentMode = runCatching { display.mode }.getOrNull()
        val supportedModes = runCatching { display.supportedModes }.getOrNull() ?: emptyArray()
        val matchingResModes = if (currentMode != null && supportedModes.isNotEmpty()) {
            supportedModes.filter {
                it.physicalWidth == currentMode.physicalWidth &&
                    it.physicalHeight == currentMode.physicalHeight
            }.ifEmpty { supportedModes.toList() }
        } else {
            supportedModes.toList()
        }

        val rates = matchingResModes
            .map { it.refreshRate.roundToInt() }
            .distinct()
            .sorted()
            .ifEmpty { listOf(runCatching { display.refreshRate.roundToInt() }.getOrDefault(60).coerceAtLeast(60)) }

        val rawDisplayHz = runCatching { display.refreshRate }.getOrDefault(0f)
        val currentHz = when {
            rawDisplayHz > 0f -> rawDisplayHz
            (currentMode?.refreshRate ?: 0f) > 0f -> currentMode!!.refreshRate
            else -> 60f
        }
        val maxHz = matchingResModes.maxOfOrNull { it.refreshRate } ?: currentHz
        val currentRoundedHz = currentHz.roundToInt()

        val prev = _telemetry.value
        val isConsistent = when (prev.selectedMode) {
            DisplayRefreshMode.SYSTEM_DEFAULT -> true
            DisplayRefreshMode.STANDARD_60 -> abs(currentHz - 60f) <= 3f
            DisplayRefreshMode.HIGH_90 -> abs(currentHz - 90f) <= 3f
            DisplayRefreshMode.ULTRA_120 -> abs(currentHz - 120f) <= 3f
            DisplayRefreshMode.MAXIMUM -> abs(currentHz - maxHz) <= 3f
        }

        val updated = prev.copy(
            widthPx = currentMode?.physicalWidth?.takeIf { it > 0 } ?: metrics.widthPixels,
            heightPx = currentMode?.physicalHeight?.takeIf { it > 0 } ?: metrics.heightPixels,
            densityDpi = metrics.densityDpi,
            currentRefreshRateHz = currentHz,
            maxSupportedRefreshRateHz = maxHz,
            supportedRefreshRatesHz = rates,
            activeModeLabel = "$currentRoundedHz Hz",
            isPowerSaveMode = powerSave,
            isThermallyThrottled = thermalThrottled,
            isApplied = isConsistent
        )
        _telemetry.value = updated
        return updated
    }

    fun applyRefreshMode(
        activity: Activity,
        requestedMode: DisplayRefreshMode,
        isActivelyInteracting: Boolean = true
    ) {
        val activityId = System.identityHashCode(activity)
        val nowElapsed = monotonicMillis()
        if (lastAppliedActivityIdentity == activityId &&
            lastAppliedMode == requestedMode &&
            nowElapsed - lastAppliedElapsedMs < 1500L
        ) {
            return
        }
        lastAppliedActivityIdentity = activityId
        lastAppliedMode = requestedMode
        lastAppliedElapsedMs = nowElapsed

        val snapshot = inspectDisplay(activity)
        val window = activity.window ?: return
        val display = resolveDisplay(activity)
        val currentMode = display?.mode
        val matchingResModes = if (display != null && currentMode != null) {
            display.supportedModes.filter {
                it.physicalWidth == currentMode.physicalWidth &&
                    it.physicalHeight == currentMode.physicalHeight
            }.ifEmpty { display.supportedModes.toList() }
        } else {
            emptyList()
        }

        val wantsHighRefresh = requestedMode == DisplayRefreshMode.HIGH_90 ||
            requestedMode == DisplayRefreshMode.ULTRA_120 ||
            requestedMode == DisplayRefreshMode.MAXIMUM

        val limitation: String? = when {
            wantsHighRefresh && !snapshot.supportsHighRefreshRate ->
                "Display hardware supports max ${snapshot.maxSupportedRefreshRateHz.roundToInt()} Hz"
            wantsHighRefresh && snapshot.isPowerSaveMode ->
                "OS Battery Saver is active — system may cap display to 60 Hz"
            wantsHighRefresh && snapshot.isThermallyThrottled ->
                "Device thermal protection active — capping refresh rate"
            requestedMode == DisplayRefreshMode.HIGH_90 && !snapshot.has90Hz ->
                "90 Hz mode unavailable on this panel (using closest supported rate)"
            requestedMode == DisplayRefreshMode.ULTRA_120 && !snapshot.has120Hz ->
                "120 Hz mode unavailable on this panel (using highest supported rate)"
            else -> null
        }

        val effectiveMode = when {
            wantsHighRefresh && (snapshot.isPowerSaveMode || snapshot.isThermallyThrottled) ->
                DisplayRefreshMode.STANDARD_60
            else -> requestedMode
        }

        val chosenMode: Display.Mode? = when (effectiveMode) {
            DisplayRefreshMode.SYSTEM_DEFAULT -> null
            DisplayRefreshMode.STANDARD_60 -> {
                matchingResModes
                    .filter { it.refreshRate in 58f..63f }
                    .minByOrNull { abs(it.refreshRate - 60f) }
                    ?: matchingResModes.filter { it.refreshRate >= 58f }.minByOrNull { it.refreshRate }
            }
            DisplayRefreshMode.HIGH_90 -> {
                matchingResModes
                    .filter { it.refreshRate in 85f..95f }
                    .minByOrNull { abs(it.refreshRate - 90f) }
                    ?: matchingResModes.filter { it.refreshRate <= 95f }.maxByOrNull { it.refreshRate }
                    ?: matchingResModes.maxByOrNull { it.refreshRate }
            }
            DisplayRefreshMode.ULTRA_120 -> {
                matchingResModes
                    .filter { it.refreshRate in 115f..125f }
                    .minByOrNull { abs(it.refreshRate - 120f) }
                    ?: matchingResModes.maxByOrNull { it.refreshRate }
            }
            DisplayRefreshMode.MAXIMUM -> {
                matchingResModes.maxByOrNull { it.refreshRate }
            }
        }

        val targetModeId = chosenMode?.modeId ?: 0
        val targetRate = when (effectiveMode) {
            DisplayRefreshMode.SYSTEM_DEFAULT -> 0f
            else -> chosenMode?.refreshRate ?: when (effectiveMode) {
                DisplayRefreshMode.STANDARD_60 -> 60f
                DisplayRefreshMode.HIGH_90 -> 90f
                DisplayRefreshMode.ULTRA_120 -> 120f
                DisplayRefreshMode.MAXIMUM -> snapshot.maxSupportedRefreshRateHz
                else -> 0f
            }
        }

        val currentParams = window.attributes
        val modeChanged = currentParams.preferredDisplayModeId != targetModeId
        val rateChanged = abs(currentParams.preferredRefreshRate - targetRate) > 0.25f

        val hasChanges = modeChanged || rateChanged
        if (hasChanges) {
            val newParams = WindowManager.LayoutParams().apply {
                copyFrom(currentParams)
                preferredDisplayModeId = targetModeId
                preferredRefreshRate = targetRate
            }
            window.attributes = newParams
        }

        val currentHz = if (display?.refreshRate ?: 0f > 0f) display?.refreshRate ?: snapshot.currentRefreshRateHz else snapshot.currentRefreshRateHz
        val initialConsistent = when (requestedMode) {
            DisplayRefreshMode.SYSTEM_DEFAULT -> true
            DisplayRefreshMode.STANDARD_60 -> abs(currentHz - 60f) <= 3f
            DisplayRefreshMode.HIGH_90 -> abs(currentHz - 90f) <= 3f
            DisplayRefreshMode.ULTRA_120 -> abs(currentHz - 120f) <= 3f
            DisplayRefreshMode.MAXIMUM -> abs(currentHz - snapshot.maxSupportedRefreshRateHz) <= 3f
        }

        _telemetry.update { cur ->
            cur.copy(
                selectedMode = requestedMode,
                requestedModeLabel = requestedMode.label,
                appliedTargetHz = targetRate.roundToInt(),
                limitationReason = limitation,
                isApplied = initialConsistent
            )
        }

        if (hasChanges || !initialConsistent) {
            scheduleVerification(activity, requestedMode, targetRate)
        }
    }

    private fun scheduleVerification(
        activity: Activity,
        requestedMode: DisplayRefreshMode,
        targetRate: Float
    ) {
        pendingRunnables.forEach { mainHandler.removeCallbacks(it) }
        pendingRunnables.clear()

        val delays = longArrayOf(180L, 650L)
        for (delay in delays) {
            val runnable = Runnable {
                if (!activity.isFinishing && !activity.isDestroyed) {
                    verifyAndRecordActiveRate(activity, requestedMode, targetRate)
                }
            }
            pendingRunnables.add(runnable)
            mainHandler.postDelayed(runnable, delay)
        }
    }

    fun verifyAndRecordActiveRate(
        activity: Activity,
        requestedMode: DisplayRefreshMode,
        targetRate: Float
    ) {
        val display = resolveDisplay(activity) ?: return
        val rawHz = runCatching { display.refreshRate }.getOrDefault(0f)
        val currentHz = if (rawHz > 0f) rawHz else runCatching { display.mode?.refreshRate }.getOrNull()?.takeIf { it > 0f } ?: 60f
        val currentRoundedHz = currentHz.roundToInt()
        val targetRoundedHz = targetRate.roundToInt()

        val isConsistent = when (requestedMode) {
            DisplayRefreshMode.SYSTEM_DEFAULT -> true
            DisplayRefreshMode.STANDARD_60 -> abs(currentHz - 60f) <= 3f
            DisplayRefreshMode.HIGH_90 -> abs(currentHz - 90f) <= 3f
            DisplayRefreshMode.ULTRA_120 -> abs(currentHz - 120f) <= 3f
            DisplayRefreshMode.MAXIMUM -> {
                val maxRate = _telemetry.value.maxSupportedRefreshRateHz
                abs(currentHz - maxRate) <= 3f
            }
        }

        val updatedLimitation: String? = when {
            !isConsistent && _telemetry.value.isPowerSaveMode ->
                "OS Battery Saver is active — system is overriding display to ${currentRoundedHz} Hz"
            !isConsistent && _telemetry.value.isThermallyThrottled ->
                "Device thermal throttling active — system is capping display to ${currentRoundedHz} Hz"
            !isConsistent && requestedMode == DisplayRefreshMode.STANDARD_60 && currentRoundedHz > 60 ->
                "Requested 60 Hz submitted to WindowManager, but system display policy / touch boost is holding ${currentRoundedHz} Hz"
            !isConsistent && targetRoundedHz > 0 && currentRoundedHz != targetRoundedHz ->
                "Requested ${targetRoundedHz} Hz submitted to WindowManager, but system is currently operating at ${currentRoundedHz} Hz"
            else -> _telemetry.value.limitationReason
        }

        _telemetry.update { cur ->
            cur.copy(
                currentRefreshRateHz = currentHz,
                activeModeLabel = "${currentRoundedHz} Hz",
                limitationReason = updatedLimitation,
                isApplied = isConsistent
            )
        }
    }

    fun registerDisplayListener(
        activity: Activity,
        currentModeProvider: () -> DisplayRefreshMode
    ) {
        if (displayListener != null) return
        val dm = activity.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager ?: return
        val targetDisplayId = resolveDisplay(activity)?.displayId ?: Display.DEFAULT_DISPLAY
        val listener = object : DisplayManager.DisplayListener {
            override fun onDisplayAdded(displayId: Int) = Unit
            override fun onDisplayRemoved(displayId: Int) = Unit
            override fun onDisplayChanged(displayId: Int) {
                if (displayId == targetDisplayId || displayId == Display.DEFAULT_DISPLAY) {
                    lastAppliedMode = null
                    val currentMode = currentModeProvider()
                    inspectDisplay(activity)
                    val targetHz = when (currentMode) {
                        DisplayRefreshMode.SYSTEM_DEFAULT -> 0f
                        DisplayRefreshMode.STANDARD_60 -> 60f
                        DisplayRefreshMode.HIGH_90 -> 90f
                        DisplayRefreshMode.ULTRA_120 -> 120f
                        DisplayRefreshMode.MAXIMUM -> _telemetry.value.maxSupportedRefreshRateHz
                    }
                    verifyAndRecordActiveRate(activity, currentMode, targetHz)
                }
            }
        }
        displayListener = listener
        runCatching { dm.registerDisplayListener(listener, mainHandler) }
    }

    fun unregisterDisplayListener(context: Context) {
        lastAppliedMode = null
        pendingRunnables.forEach { mainHandler.removeCallbacks(it) }
        pendingRunnables.clear()
        val listener = displayListener ?: return
        displayListener = null
        val dm = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager ?: return
        runCatching { dm.unregisterDisplayListener(listener) }
    }

    fun startFrameMetricsMonitoring(window: Window) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return
        if (frameListener != null) return

        synchronized(frameStatsLock) {
            val current = _telemetry.value
            fmCount = current.measuredFrameCount
            fmSlowCount = current.slowFrameCount
            fmAvgMs = current.avgFrameTimeMs
            fmAvgJitterMs = current.avgJitterMs
            fmMaxMs = current.maxFrameTimeMs
            lastTelemetryPublishElapsedMs = android.os.SystemClock.elapsedRealtime()
        }

        val listener = createFrameListener()
        frameListener = listener
        runCatching {
            window.addOnFrameMetricsAvailableListener(listener, getOrCreateFrameMetricsHandler())
        }
    }

    fun stopFrameMetricsMonitoring(window: Window) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return
        val listener = frameListener ?: return
        frameListener = null
        runCatching {
            window.removeOnFrameMetricsAvailableListener(listener)
        }
        publishFrameTelemetrySnapshot()
    }

    private fun publishFrameTelemetrySnapshot() {
        val count: Long
        val slow: Long
        val avg: Float
        val jitter: Float
        val maxMs: Float
        synchronized(frameStatsLock) {
            count = fmCount
            slow = fmSlowCount
            avg = fmAvgMs
            jitter = fmAvgJitterMs
            maxMs = fmMaxMs
        }
        _telemetry.update { cur ->
            if (cur.measuredFrameCount == count && cur.slowFrameCount == slow) cur
            else cur.copy(
                measuredFrameCount = count,
                slowFrameCount = slow,
                avgFrameTimeMs = (avg * 10f).roundToInt() / 10f,
                avgJitterMs = (jitter * 10f).roundToInt() / 10f,
                maxFrameTimeMs = (maxMs * 10f).roundToInt() / 10f
            )
        }
    }

    @RequiresApi(Build.VERSION_CODES.N)
    private fun createFrameListener(): Window.OnFrameMetricsAvailableListener {
        return Window.OnFrameMetricsAvailableListener { _, frameMetrics, dropCount ->
            val totalNs = frameMetrics.getMetric(FrameMetrics.TOTAL_DURATION)
            if (totalNs <= 0L) return@OnFrameMetricsAvailableListener
            val frameMs = totalNs / 1_000_000f
            val prevMs = lastFrameMs
            lastFrameMs = frameMs
            val jitterSample = if (prevMs > 0f) abs(frameMs - prevMs) else 0f

            val hz = _telemetry.value.currentRefreshRateHz.coerceAtLeast(60f)
            val budgetMs = (1000f / hz) + 1.5f
            val isSlow = frameMs > budgetMs || dropCount > 0

            val shouldPublish: Boolean
            val count: Long
            val slow: Long
            val avg: Float
            val jitter: Float
            val maxMs: Float
            val nowElapsed = android.os.SystemClock.elapsedRealtime()

            synchronized(frameStatsLock) {
                val prevCount = fmCount
                fmCount = prevCount + 1L
                if (isSlow) fmSlowCount += 1L
                val alpha = 0.08f
                fmAvgMs = if (prevCount == 0L) frameMs else (fmAvgMs * (1f - alpha) + frameMs * alpha)
                fmAvgJitterMs = if (prevCount <= 1L) jitterSample else (fmAvgJitterMs * (1f - alpha) + jitterSample * alpha)
                fmMaxMs = maxOf(fmMaxMs, frameMs).coerceAtMost(250f)

                shouldPublish = nowElapsed - lastTelemetryPublishElapsedMs >= FRAME_TELEMETRY_PUBLISH_INTERVAL_MS
                if (shouldPublish) {
                    lastTelemetryPublishElapsedMs = nowElapsed
                }
                count = fmCount
                slow = fmSlowCount
                avg = fmAvgMs
                jitter = fmAvgJitterMs
                maxMs = fmMaxMs
            }

            if (shouldPublish) {
                _telemetry.update { cur ->
                    cur.copy(
                        measuredFrameCount = count,
                        slowFrameCount = slow,
                        avgFrameTimeMs = (avg * 10f).roundToInt() / 10f,
                        avgJitterMs = (jitter * 10f).roundToInt() / 10f,
                        maxFrameTimeMs = (maxMs * 10f).roundToInt() / 10f
                    )
                }
            }
        }
    }

    private const val FRAME_TELEMETRY_PUBLISH_INTERVAL_MS = 500L
}
