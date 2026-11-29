package com.example.diagnostics

import android.Manifest
import android.app.ActivityManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.StatFs
import android.webkit.CookieManager
import androidx.core.content.ContextCompat
import com.example.BuildConfig
import com.example.browser.TabSession
import com.example.data.db.NovaDatabase
import com.example.data.settings.BrowserSettings
import com.example.data.settings.DisplayRefreshMode
import com.example.performance.DisplayPerformanceManager
import com.example.security.AdBlockerEngine
import com.example.security.AppLockManager
import com.example.security.DeviceAuthCapability
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

enum class CheckHealthStatus(val label: String) {
    HEALTHY("Healthy"),
    WARNING("Warning"),
    ERROR("Error"),
    NOT_AVAILABLE("Not Available")
}

enum class DiagnosticDomain(val title: String, val subtitle: String) {
    APPLICATION_HEALTH("Application Health", "Runtime state, crash history, and main-thread responsiveness"),
    MEMORY_STORAGE("Memory & Storage", "JVM heap, system RAM, WebView cache, and disk availability"),
    WEBVIEW_RENDERING("WebView & Rendering", "Chromium package, hardware acceleration, and WebKit features"),
    DISPLAY_GRAPHICS("Display & Graphics", "Refresh rate modes, power save state, and measured FrameMetrics"),
    NETWORK_CONNECTIVITY("Network & Connectivity", "Transport status, DNS lookup, and HTTPS connectivity probe"),
    PRIVACY_SECURITY("Privacy & Security", "AdBlock/tracker rules, Private Tab Lock, cookies, and permissions"),
    BROWSER_FUNCTIONALITY("Browser Functionality", "Tabs, storage repositories, download folder, and speech readiness")
}

data class DiagnosticCheckItem(
    val id: String,
    val domain: DiagnosticDomain,
    val title: String,
    val status: CheckHealthStatus,
    val summary: String,
    val details: String,
    val remediation: String? = null
)

data class FullDiagnosticReport(
    val generatedAtMillis: Long = System.currentTimeMillis(),
    val overallStatus: CheckHealthStatus = CheckHealthStatus.HEALTHY,
    val snapshot: SystemHealthSnapshot = SystemHealthSnapshot(),
    val checks: List<DiagnosticCheckItem> = emptyList(),
    val eventCount: Int = 0
)

object DiagnosticsRunner {

    suspend fun runFullDiagnostics(
        context: Context,
        settings: BrowserSettings,
        tabs: List<TabSession>,
        activeWebViewCount: Int,
        webCacheBytes: Long,
        downloadStorageBytes: Long,
        adBlockerEngine: AdBlockerEngine,
        database: NovaDatabase
    ): FullDiagnosticReport = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val snapshot = NovaDiagnostics.collectSystemSnapshot(appCtx)
        val displayTelemetry = DisplayPerformanceManager.inspectDisplay(appCtx)
        val entries = NovaDiagnostics.entries.value
        val checks = mutableListOf<DiagnosticCheckItem>()

        // 1. Application Health
        val hasFatalHistory = !snapshot.lastFatalCrashSummary.isNullOrBlank()
        val recentErrors = entries.count { it.severity == DiagnosticSeverity.ERROR || it.severity == DiagnosticSeverity.FATAL }
        val mainLooperPingMs = measureMainThreadPingMs()

        checks += DiagnosticCheckItem(
            id = "app_runtime",
            domain = DiagnosticDomain.APPLICATION_HEALTH,
            title = "App Build & Crash Monitor",
            status = when {
                hasFatalHistory -> CheckHealthStatus.WARNING
                recentErrors > 5 -> CheckHealthStatus.WARNING
                else -> CheckHealthStatus.HEALTHY
            },
            summary = if (hasFatalHistory) {
                "Previous fatal exception recorded on disk"
            } else {
                "No fatal crash markers; $recentErrors error event(s) in current buffer"
            },
            details = buildString {
                appendLine("App ID: ${BuildConfig.APPLICATION_ID}")
                appendLine("Version: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                appendLine("Android API: ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
                appendLine("Startup latency: ${if (snapshot.startupDurationMs > 0L) "${snapshot.startupDurationMs} ms" else "Measured during launch"}")
            }.trim(),
            remediation = if (hasFatalHistory) "Review the fatal stack summary below and clear logs once resolved." else null
        )

        checks += DiagnosticCheckItem(
            id = "main_thread_ping",
            domain = DiagnosticDomain.APPLICATION_HEALTH,
            title = "Main Thread Responsiveness",
            status = when {
                mainLooperPingMs < 0L -> CheckHealthStatus.NOT_AVAILABLE
                mainLooperPingMs > 120L -> CheckHealthStatus.WARNING
                else -> CheckHealthStatus.HEALTHY
            },
            summary = if (mainLooperPingMs >= 0L) "Looper round-trip: $mainLooperPingMs ms" else "Probe timed out",
            details = "Measured via Handler(Looper.getMainLooper()) message dispatch latency.",
            remediation = if (mainLooperPingMs > 120L) "Suspend inactive background tabs to reduce UI thread contention." else null
        )

        // 2. Memory & Storage
        val runtime = Runtime.getRuntime()
        val usedHeapMb = (runtime.totalMemory() - runtime.freeMemory()) / (1024L * 1024L)
        val maxHeapMb = (runtime.maxMemory() / (1024L * 1024L)).coerceAtLeast(1L)
        val heapPct = ((usedHeapMb.toFloat() / maxHeapMb.toFloat()) * 100f).roundToInt()

        checks += DiagnosticCheckItem(
            id = "memory_heap",
            domain = DiagnosticDomain.MEMORY_STORAGE,
            title = "JVM Heap & System RAM",
            status = when {
                snapshot.lowMemory || heapPct >= 88 -> CheckHealthStatus.WARNING
                else -> CheckHealthStatus.HEALTHY
            },
            summary = "Heap $usedHeapMb / $maxHeapMb MB ($heapPct%) • System free ${snapshot.availableMemoryMb} MB",
            details = buildString {
                appendLine("Total System RAM: ${snapshot.totalMemoryMb} MB")
                appendLine("Available RAM: ${snapshot.availableMemoryMb} MB")
                appendLine("Low Memory Flag: ${snapshot.lowMemory}")
            }.trim(),
            remediation = if (snapshot.lowMemory || heapPct >= 88) "Tap 'Free Memory' in Tab Overview to suspend inactive WebViews." else null
        )

        val statFs = runCatching { StatFs(appCtx.filesDir.absolutePath) }.getOrNull()
        val freeDiskMb = if (statFs != null) statFs.availableBytes / (1024L * 1024L) else -1L
        checks += DiagnosticCheckItem(
            id = "storage_cache",
            domain = DiagnosticDomain.MEMORY_STORAGE,
            title = "Internal Storage & Browser Caches",
            status = when {
                freeDiskMb in 0..250 -> CheckHealthStatus.WARNING
                else -> CheckHealthStatus.HEALTHY
            },
            summary = "WebView cache ${formatMb(webCacheBytes)} • Downloads ${formatMb(downloadStorageBytes)}",
            details = buildString {
                appendLine("Internal storage free: ${if (freeDiskMb >= 0) "$freeDiskMb MB" else "Unavailable"}")
                appendLine("Custom wallpaper stored: ${if (settings.wallpaperCustomPath.isNotBlank() && File(settings.wallpaperCustomPath).exists()) "Yes" else "No"}")
            }.trim(),
            remediation = if (freeDiskMb in 0..250) "Clear WebView cache in Settings -> Downloads & Storage." else null
        )

        // 3. WebView & Rendering
        val webViewOk = snapshot.webViewPackageName != "Unavailable"
        val crashedTabs = tabs.count { it.isRendererCrashed }
        val suspendedTabs = tabs.count { it.isSuspended }
        checks += DiagnosticCheckItem(
            id = "webview_engine",
            domain = DiagnosticDomain.WEBVIEW_RENDERING,
            title = "Android WebView Engine",
            status = when {
                !webViewOk -> CheckHealthStatus.ERROR
                crashedTabs > 0 -> CheckHealthStatus.WARNING
                else -> CheckHealthStatus.HEALTHY
            },
            summary = "${snapshot.webViewPackageName} (${snapshot.webViewVersionName})",
            details = buildString {
                appendLine("Manifest HW Accelerated: ${snapshot.manifestHardwareAccelerated}")
                appendLine("Active WebView pool: $activeWebViewCount • Suspended tabs: $suspendedTabs • Crashed: $crashedTabs")
                appendLine("SafeBrowsing API: ${snapshot.safeBrowsingSupported} | MultiProfile: ${snapshot.multiProfileSupported}")
                appendLine("RendererClient: ${snapshot.rendererClientSupported} | AlgoDarkening: ${snapshot.algorithmicDarkeningSupported}")
            }.trim(),
            remediation = if (!webViewOk) "Install or update Android System WebView from Google Play." else null
        )

        // 4. Display & Graphics
        val jankPct = if (displayTelemetry.measuredFrameCount > 0L) {
            ((displayTelemetry.slowFrameCount.toFloat() / displayTelemetry.measuredFrameCount.toFloat()) * 100f).roundToInt()
        } else 0
        val isMismatched = !displayTelemetry.isApplied &&
            settings.displayRefreshMode != DisplayRefreshMode.SYSTEM_DEFAULT
        checks += DiagnosticCheckItem(
            id = "display_refresh",
            domain = DiagnosticDomain.DISPLAY_GRAPHICS,
            title = "Display Refresh & Frame Timing",
            status = when {
                !displayTelemetry.frameMetricsSupported -> CheckHealthStatus.NOT_AVAILABLE
                isMismatched -> CheckHealthStatus.WARNING
                displayTelemetry.measuredFrameCount >= 20L && jankPct > 18 -> CheckHealthStatus.WARNING
                else -> CheckHealthStatus.HEALTHY
            },
            summary = buildString {
                append("${displayTelemetry.activeModeLabel} active")
                if (settings.displayRefreshMode != DisplayRefreshMode.SYSTEM_DEFAULT) {
                    append(" (Requested: ${settings.displayRefreshMode.label})")
                }
                append(" • Max ${displayTelemetry.maxSupportedRefreshRateHz.roundToInt()} Hz")
            },
            details = buildString {
                appendLine("Selected Mode: ${settings.displayRefreshMode.label}")
                appendLine("Active Display Rate: ${displayTelemetry.activeModeLabel}")
                if (displayTelemetry.appliedTargetHz > 0) {
                    appendLine("Window target rate: ${displayTelemetry.appliedTargetHz} Hz")
                }
                appendLine("Sync Status: ${if (displayTelemetry.isApplied) "Applied & Verified" else "Awaiting or restricted by system display policy"}")
                appendLine("Resolution: ${displayTelemetry.widthPx}x${displayTelemetry.heightPx} @ ${displayTelemetry.densityDpi} dpi")
                appendLine("Supported rates: ${displayTelemetry.supportedRefreshRatesHz.joinToString { "$it Hz" }}")
                appendLine("OS Power Saver: ${if (displayTelemetry.isPowerSaveMode) "Active" else "Off"} | Thermal throttle: ${if (displayTelemetry.isThermallyThrottled) "Active" else "Normal"}")
                displayTelemetry.limitationReason?.let { appendLine("Limit note: $it") }
                appendLine("Frames measured: ${displayTelemetry.measuredFrameCount} (Slow: ${displayTelemetry.slowFrameCount} / $jankPct%)")
                if (displayTelemetry.measuredFrameCount > 0L) {
                    appendLine("Avg frame: ${displayTelemetry.avgFrameTimeMs} ms • Jitter: ${displayTelemetry.avgJitterMs} ms • Max: ${displayTelemetry.maxFrameTimeMs} ms")
                }
            }.trim(),
            remediation = displayTelemetry.limitationReason
                ?: if (displayTelemetry.isPowerSaveMode) "OS Battery Saver is active and may cap display refresh rate." else null
        )

        // 5. Network & Connectivity
        val netProbe = probeNetwork(appCtx)
        checks += DiagnosticCheckItem(
            id = "network_connectivity",
            domain = DiagnosticDomain.NETWORK_CONNECTIVITY,
            title = "Network Transport, DNS & HTTPS Probe",
            status = netProbe.status,
            summary = netProbe.summary,
            details = netProbe.details,
            remediation = if (netProbe.status == CheckHealthStatus.ERROR) "Check Wi-Fi or cellular data connection." else null
        )

        // 6. Privacy & Security
        val authCap = AppLockManager.checkDeviceAuthCapability(appCtx)
        val cookieEnabled = runCatching { CookieManager.getInstance().acceptCookie() }.getOrDefault(false)
        val hasCamera = ContextCompat.checkSelfPermission(appCtx, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        val hasNotif = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(appCtx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else true

        checks += DiagnosticCheckItem(
            id = "privacy_shields",
            domain = DiagnosticDomain.PRIVACY_SECURITY,
            title = "Shields, Filter Rules & Cookie Policy",
            status = if (settings.safeBrowsingEnabled && settings.adBlockerEnabled) CheckHealthStatus.HEALTHY else CheckHealthStatus.WARNING,
            summary = "${adBlockerEngine.builtInRuleCount()} built-in rules + ${adBlockerEngine.customRuleCount()} custom rules • Cookies: ${if (cookieEnabled) "First-party" else "Off"}",
            details = buildString {
                appendLine("Safe Browsing: ${settings.safeBrowsingEnabled} | AdBlock: ${settings.adBlockerEnabled} | Trackers: ${settings.trackerProtectionEnabled}")
                appendLine("Block 3P Cookies: ${settings.blockThirdPartyCookies} | HTTPS Warning: ${settings.httpsOnlyWarning}")
                appendLine("Incognito Screenshot Block: ${settings.incognitoBlockScreenshots}")
            }.trim()
        )

        checks += DiagnosticCheckItem(
            id = "privacy_lock_perms",
            domain = DiagnosticDomain.PRIVACY_SECURITY,
            title = "Private Tab Lock & Least-Privilege Permissions",
            status = if (settings.privateTabLockEnabled && (authCap == DeviceAuthCapability.NOT_ENROLLED || authCap == DeviceAuthCapability.UNAVAILABLE)) {
                CheckHealthStatus.WARNING
            } else {
                CheckHealthStatus.HEALTHY
            },
            summary = "Private Lock: ${if (settings.privateTabLockEnabled) "Enabled" else "Off"} (${authCap.label})",
            details = buildString {
                appendLine("Device Auth: ${authCap.label}")
                appendLine("Lock Private on Background: ${settings.privateLockOnBackground}")
                appendLine("Granted optional permissions: Camera=${if (hasCamera) "Granted" else "Not granted"}, Notifications=${if (hasNotif) "Granted" else "Not granted"}")
                appendLine("Broad media storage permissions: None requested (uses Android Photo Picker)")
            }.trim(),
            remediation = if (settings.privateTabLockEnabled && authCap == DeviceAuthCapability.NOT_ENROLLED) {
                "Configure a device PIN/pattern/biometric in Android Settings to enforce Private Tab Lock."
            } else null
        )

        // 7. Browser Functionality (Read-only counts; strictly zero private/URL data)
        val dbResult = runCatching {
            val fav = database.favoriteDao().count()
            "Room Database Operational (Favorites count: $fav)"
        }
        val dbOk = dbResult.isSuccess
        val counts = dbResult.getOrElse { err ->
            "Database check failed: ${err.localizedMessage ?: err::class.java.simpleName}"
        }

        val normalTabsCount = tabs.count { !it.isIncognito }
        val privateTabsCount = tabs.count { it.isIncognito }

        checks += DiagnosticCheckItem(
            id = "browser_db_tabs",
            domain = DiagnosticDomain.BROWSER_FUNCTIONALITY,
            title = "Tab State, Storage & Room Repositories",
            status = if (dbOk) CheckHealthStatus.HEALTHY else CheckHealthStatus.ERROR,
            summary = "Open tabs: $normalTabsCount normal, $privateTabsCount private (titles & URLs omitted)",
            details = buildString {
                appendLine("Room Repository Counts: $counts")
                appendLine("Search Engine: ${settings.searchEngine.label} | Smooth Animations: ${settings.smoothAnimations}")
            }.trim(),
            remediation = if (!dbOk) "Restart NOVA Browser or clear app cache if local storage errors persist." else null
        )

        val overall = when {
            checks.any { it.status == CheckHealthStatus.ERROR } -> CheckHealthStatus.ERROR
            checks.any { it.status == CheckHealthStatus.WARNING } -> CheckHealthStatus.WARNING
            else -> CheckHealthStatus.HEALTHY
        }

        FullDiagnosticReport(
            generatedAtMillis = System.currentTimeMillis(),
            overallStatus = overall,
            snapshot = snapshot,
            checks = checks,
            eventCount = entries.size
        )
    }

    fun buildSanitizedExportText(
        report: FullDiagnosticReport,
        entries: List<DiagnosticEntry>
    ): String {
        val df = SimpleDateFormat("yyyy-MM-dd HH:mm:ss z", Locale.US)
        val tf = SimpleDateFormat("HH:mm:ss", Locale.US)
        return buildString {
            appendLine("=== NOVA Browser Sanitized Diagnostic Report ===")
            appendLine("Generated: ${df.format(Date(report.generatedAtMillis))}")
            appendLine("Overall Health: ${report.overallStatus.label}")
            appendLine("Notice: No browsing history, private tab URLs, credentials, or query strings are included.")
            appendLine()
            report.checks.groupBy { it.domain }.forEach { (domain, items) ->
                appendLine("## ${domain.title}")
                items.forEach { item ->
                    appendLine("- [${item.status.label}] ${item.title}: ${NovaDiagnostics.sanitizeDetail(item.summary)}")
                    if (item.details.isNotBlank()) {
                        item.details.lines().forEach { line ->
                            appendLine("    ${NovaDiagnostics.sanitizeDetail(line)}")
                        }
                    }
                    item.remediation?.let { appendLine("    Action: $it") }
                }
                appendLine()
            }
            if (!report.snapshot.lastFatalCrashSummary.isNullOrBlank()) {
                appendLine("## Last Captured Fatal Summary")
                appendLine(NovaDiagnostics.sanitizeDetail(report.snapshot.lastFatalCrashSummary))
                appendLine()
            }
            appendLine("## Recent Sanitized Events (${entries.size})")
            entries.take(40).forEach { e ->
                appendLine("[${tf.format(Date(e.timestamp))}] [${e.severity.label}] [${e.category.label}] ${e.title}: ${e.detail}")
            }
        }
    }

    private fun measureMainThreadPingMs(): Long {
        if (Looper.myLooper() == Looper.getMainLooper()) return 1L
        val startNs = System.nanoTime()
        val latch = CountDownLatch(1)
        Handler(Looper.getMainLooper()).post { latch.countDown() }
        return if (latch.await(1200, TimeUnit.MILLISECONDS)) {
            ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
        } else {
            -1L
        }
    }

    private data class NetProbeResult(
        val status: CheckHealthStatus,
        val summary: String,
        val details: String
    )

    private fun probeNetwork(context: Context): NetProbeResult {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return NetProbeResult(CheckHealthStatus.NOT_AVAILABLE, "Connectivity service unavailable", "")
        val network = cm.activeNetwork
            ?: return NetProbeResult(CheckHealthStatus.ERROR, "Offline (No active network)", "ConnectivityManager reported null activeNetwork.")
        val caps = cm.getNetworkCapabilities(network)
            ?: return NetProbeResult(CheckHealthStatus.WARNING, "Network capabilities unknown", "")

        val transport = when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            else -> "Other"
        }
        val validated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        val unmetered = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)

        val dnsStart = System.nanoTime()
        val dnsOk = runCatching {
            InetAddress.getByName("connectivitycheck.gstatic.com")
            true
        }.getOrDefault(false)
        val dnsMs = ((System.nanoTime() - dnsStart) / 1_000_000L).coerceAtLeast(1L)

        val httpStart = System.nanoTime()
        val httpCode = runCatching {
            val probeUrl = "https://connectivitycheck.gstatic.com/generate_204"
            require(probeUrl.startsWith("https://"))
            val conn = (URL(probeUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "HEAD"
                connectTimeout = 3500
                readTimeout = 3500
                instanceFollowRedirects = false
            }
            try {
                conn.responseCode
            } finally {
                conn.disconnect()
            }
        }.getOrDefault(-1)
        val httpMs = ((System.nanoTime() - httpStart) / 1_000_000L).coerceAtLeast(1L)

        val status = when {
            !dnsOk -> CheckHealthStatus.ERROR
            httpCode in 200..399 -> CheckHealthStatus.HEALTHY
            validated -> CheckHealthStatus.WARNING
            else -> CheckHealthStatus.ERROR
        }

        val summary = when (status) {
            CheckHealthStatus.HEALTHY -> "$transport connected • DNS ${dnsMs}ms • HTTPS probe ${httpMs}ms ($httpCode)"
            CheckHealthStatus.WARNING -> "$transport active (HTTPS probe returned $httpCode)"
            else -> "$transport active, but DNS / HTTPS probe unreachable"
        }

        val details = buildString {
            appendLine("Transport: $transport (${if (unmetered) "Unmetered" else "Metered"})")
            appendLine("OS Validated: $validated")
            appendLine("DNS Resolve (connectivitycheck.gstatic.com): ${if (dnsOk) "OK (${dnsMs}ms)" else "Failed"}")
            appendLine("HTTPS Reachability (/generate_204): ${if (httpCode > 0) "HTTP $httpCode (${httpMs}ms)" else "Timeout / Error"}")
        }.trim()

        return NetProbeResult(status, summary, details)
    }

    private fun formatMb(bytes: Long): String {
        val mb = bytes / (1024.0 * 1024.0)
        return String.format(Locale.US, "%.1f MB", mb)
    }
}
