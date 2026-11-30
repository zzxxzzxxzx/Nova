package com.example.diagnostics

import android.app.ActivityManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.example.BuildConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.security.MessageDigest
import java.util.UUID

enum class DiagnosticCategory(val label: String) {
    FATAL_EXCEPTION("Fatal Exception"),
    WEBVIEW_INIT("WebView Init"),
    RENDERER_CRASH("Renderer Crash"),
    CHROMIUM_ERROR("Chromium Error"),
    NETWORK_ERROR("Network Error"),
    NAVIGATION_ERROR("Navigation Error"),
    GPU_RENDERING("GPU Rendering"),
    MEMORY_WARNING("Memory"),
    PRIVATE_LOCK("Private Lock"),
    DATABASE("Database"),
    SESSION("Tab Session")
}

enum class DiagnosticSeverity(val label: String) {
    INFO("INFO"),
    WARNING("WARN"),
    ERROR("ERROR"),
    FATAL("FATAL")
}

data class DiagnosticEntry(
    val id: String = UUID.randomUUID().toString(),
    val timestamp: Long = System.currentTimeMillis(),
    val category: DiagnosticCategory,
    val severity: DiagnosticSeverity,
    val title: String,
    val detail: String,
    val threadName: String = Thread.currentThread().name
)

data class SystemHealthSnapshot(
    val webViewPackageName: String = "Unknown",
    val webViewVersionName: String = "Unknown",
    val manifestHardwareAccelerated: Boolean = true,
    val multiProfileSupported: Boolean = false,
    val safeBrowsingSupported: Boolean = false,
    val rendererClientSupported: Boolean = false,
    val algorithmicDarkeningSupported: Boolean = false,
    val availableMemoryMb: Long = 0L,
    val totalMemoryMb: Long = 0L,
    val lowMemory: Boolean = false,
    val startupDurationMs: Long = 0L,
    val signingSha256: String = "Unavailable",
    val lastFatalCrashSummary: String? = null,
    val lastFatalCrashTimestamp: Long = 0L
)

object NovaDiagnostics {

    private const val TAG = "NovaDiagnostics"
    private const val PREFS_NAME = "nova_diagnostics_prefs"
    private const val KEY_LAST_CRASH_SUMMARY = "last_fatal_crash_summary"
    private const val KEY_LAST_CRASH_TIME = "last_fatal_crash_time"
    private const val KEY_LAST_CRASH_VERSION = "last_fatal_crash_version_code"
    private const val MAX_ENTRIES = 150

    private val _entries = MutableStateFlow<List<DiagnosticEntry>>(emptyList())
    val entries: StateFlow<List<DiagnosticEntry>> = _entries.asStateFlow()

    @Volatile
    private var appLaunchStartElapsedMs: Long = 0L

    @Volatile
    var startupDurationMs: Long = 0L
        private set

    @Volatile
    private var crashHandlerInstalled = false

    fun markAppLaunchStart() {
        if (appLaunchStartElapsedMs == 0L) {
            appLaunchStartElapsedMs = android.os.SystemClock.elapsedRealtime()
        }
    }

    fun markFirstFrameReady() {
        val start = appLaunchStartElapsedMs
        if (start > 0L && startupDurationMs == 0L) {
            startupDurationMs = (android.os.SystemClock.elapsedRealtime() - start).coerceAtLeast(1L)
        }
    }

    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun installCrashHandler(context: Context) {
        if (crashHandlerInstalled) return
        synchronized(this) {
            if (crashHandlerInstalled) return
            val appCtx = context.applicationContext
            val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
                runCatching {
                    val stack = Log.getStackTraceString(throwable)
                        .lineSequence()
                        .take(18)
                        .joinToString("\n")
                    val summary = sanitizeDetail(
                        "Thread=${thread.name}: ${throwable.javaClass.simpleName}: ${throwable.message}\n$stack"
                    )
                    appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                        .edit()
                        .putString(KEY_LAST_CRASH_SUMMARY, summary)
                        .putLong(KEY_LAST_CRASH_TIME, System.currentTimeMillis())
                        .putInt(KEY_LAST_CRASH_VERSION, BuildConfig.VERSION_CODE)
                        .commit()
                    Log.e(TAG, "FATAL EXCEPTION captured by NovaDiagnostics: $summary", throwable)
                }
                previousHandler?.uncaughtException(thread, throwable)
            }
            crashHandlerInstalled = true
            ioScope.launch {
                runCatching {
                    val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    val prevSummary = prefs.getString(KEY_LAST_CRASH_SUMMARY, null)
                    val prevTime = prefs.getLong(KEY_LAST_CRASH_TIME, 0L)
                    val prevVersion = prefs.getInt(KEY_LAST_CRASH_VERSION, 0)
                    if (!prevSummary.isNullOrBlank()) {
                        if (prevVersion != BuildConfig.VERSION_CODE) {
                            prefs.edit()
                                .remove(KEY_LAST_CRASH_SUMMARY)
                                .remove(KEY_LAST_CRASH_TIME)
                                .remove(KEY_LAST_CRASH_VERSION)
                                .apply()
                            Log.i(
                                TAG,
                                "Cleared stale crash summary from build $prevVersion after update to ${BuildConfig.VERSION_CODE}"
                            )
                        } else {
                            log(
                                category = DiagnosticCategory.FATAL_EXCEPTION,
                                severity = DiagnosticSeverity.WARNING,
                                title = "Recovered from previous session exception",
                                detail = prevSummary
                            )
                        }
                    }
                    if (prevTime > 0L && prevVersion == BuildConfig.VERSION_CODE) {
                        Log.w(TAG, "Previous crash timestamp loaded: $prevTime")
                    }
                }
            }
        }
    }

    fun log(
        category: DiagnosticCategory,
        severity: DiagnosticSeverity,
        title: String,
        detail: String,
        throwable: Throwable? = null
    ) {
        val safeTitle = sanitizeDetail(title).take(140)
        val rawDetail = buildString {
            append(detail.trim())
            if (throwable != null) {
                val msg = throwable.localizedMessage ?: throwable.javaClass.simpleName
                if (!detail.contains(msg)) {
                    append(" | Cause: ").append(throwable.javaClass.simpleName).append(": ").append(msg)
                }
            }
        }
        val safeDetail = sanitizeDetail(rawDetail).take(900)
        val entry = DiagnosticEntry(
            category = category,
            severity = severity,
            title = safeTitle,
            detail = safeDetail
        )
        if (severity != DiagnosticSeverity.INFO || BuildConfig.DEBUG) {
            _entries.update { current ->
                (listOf(entry) + current).take(MAX_ENTRIES)
            }
        }
        runCatching {
            when (severity) {
                DiagnosticSeverity.INFO -> if (BuildConfig.DEBUG) {
                    Log.i("$TAG/${category.name}", "$safeTitle — $safeDetail")
                }
                DiagnosticSeverity.WARNING -> Log.w("$TAG/${category.name}", "$safeTitle — $safeDetail", throwable)
                DiagnosticSeverity.ERROR, DiagnosticSeverity.FATAL ->
                    Log.e("$TAG/${category.name}", "$safeTitle — $safeDetail", throwable)
            }
        }
    }

    fun logSessionDebug(title: String, detail: String) {
        if (!BuildConfig.DEBUG) return
        log(
            category = DiagnosticCategory.SESSION,
            severity = DiagnosticSeverity.INFO,
            title = title,
            detail = detail
        )
    }

    /**
     * Strips URL query strings, fragments, and embedded credentials so diagnostics never expose
     * sensitive browsing history, tokens, or search parameters.
     */
    fun sanitizeDetail(input: String): String {
        if (input.isBlank()) return ""
        val withoutCredentials = input.replace(Regex("""(https?://)([^/\s:@]+:[^/\s@]+@)"""), "$1[redacted]@")
        return withoutCredentials.replace(Regex("""(https?://[^\s?#]+)\?[^\s#]*"""), "$1?[redacted]")
    }

    fun sanitizeUrlHost(url: String?): String {
        if (url.isNullOrBlank()) return "unknown"
        return runCatching {
            val uri = android.net.Uri.parse(url)
            val scheme = uri.scheme?.lowercase().orEmpty()
            val host = uri.host.orEmpty()
            if (host.isNotBlank()) "$scheme://$host" else scheme.ifBlank { "unknown" }
        }.getOrDefault("invalid-url")
    }

    fun collectSystemSnapshot(context: Context): SystemHealthSnapshot {
        val webPkg = runCatching { WebViewCompat.getCurrentWebViewPackage(context) }.getOrNull()
        val hwFlag = (context.applicationInfo.flags and ApplicationInfo.FLAG_HARDWARE_ACCELERATED) != 0

        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        val hasMem = runCatching { am?.getMemoryInfo(memInfo); am != null }.getOrDefault(false)

        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val storedVersion = prefs.getInt(KEY_LAST_CRASH_VERSION, 0)
        val isCurrentVersionCrash = storedVersion == BuildConfig.VERSION_CODE
        val crashSummary = if (isCurrentVersionCrash) prefs.getString(KEY_LAST_CRASH_SUMMARY, null) else null
        val crashTime = if (isCurrentVersionCrash) prefs.getLong(KEY_LAST_CRASH_TIME, 0L) else 0L

        return SystemHealthSnapshot(
            webViewPackageName = webPkg?.packageName ?: "Unavailable",
            webViewVersionName = webPkg?.versionName ?: "Unavailable",
            manifestHardwareAccelerated = hwFlag,
            multiProfileSupported = runCatching { WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE) }.getOrDefault(false),
            safeBrowsingSupported = runCatching { WebViewFeature.isFeatureSupported(WebViewFeature.SAFE_BROWSING_ENABLE) }.getOrDefault(false),
            rendererClientSupported = runCatching { WebViewFeature.isFeatureSupported(WebViewFeature.WEB_VIEW_RENDERER_CLIENT_BASIC_USAGE) }.getOrDefault(false),
            algorithmicDarkeningSupported = runCatching { WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING) }.getOrDefault(false),
            availableMemoryMb = if (hasMem) memInfo.availMem / (1024L * 1024L) else 0L,
            totalMemoryMb = if (hasMem) memInfo.totalMem / (1024L * 1024L) else 0L,
            lowMemory = if (hasMem) memInfo.lowMemory else false,
            startupDurationMs = startupDurationMs,
            signingSha256 = readSigningSha256(context),
            lastFatalCrashSummary = crashSummary,
            lastFatalCrashTimestamp = crashTime
        )
    }

    fun clearLogs(context: Context) {
        _entries.value = emptyList()
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_LAST_CRASH_SUMMARY)
            .remove(KEY_LAST_CRASH_TIME)
            .remove(KEY_LAST_CRASH_VERSION)
            .apply()
    }

    @Suppress("DEPRECATION")
    fun readSigningSha256(context: Context): String {
        return runCatching {
            val pm = context.packageManager
            val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
                val signingInfo = info.signingInfo ?: return "Unavailable"
                if (signingInfo.hasMultipleSigners()) signingInfo.apkContentsSigners else signingInfo.signingCertificateHistory
            } else {
                val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
                info.signatures
            }
            val certBytes = signatures?.firstOrNull()?.toByteArray() ?: return "Unavailable"
            val digest = MessageDigest.getInstance("SHA-256").digest(certBytes)
            digest.joinToString(":") { "%02X".format(it) }
        }.getOrDefault("Unavailable")
    }
}
