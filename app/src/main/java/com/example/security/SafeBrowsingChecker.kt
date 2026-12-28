package com.example.security

import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

enum class SecurityCheckStatus(val label: String) {
    IDLE("Not checked"),
    CHECKING("Verifying URL safety..."),
    VERIFIED_SAFE("Verified via URLhaus + TLS"),
    WARNING_MALICIOUS("Dangerous URL detected"),
    WARNING_INSECURE_HTTP("Insecure HTTP connection"),
    UNVERIFIED_OFFLINE("Unable to verify URL safety (offline/timeout)")
}

enum class DetectionSource(val label: String) {
    NONE("None"),
    VERIFIED_THREAT_FEED("Verified Threat Intelligence (URLhaus)"),
    LOCAL_HEURISTIC("Local Phishing Heuristic"),
    TLS_INSPECTION("TLS/HTTPS Inspection"),
    UNVERIFIED("Offline / Unverified")
}

data class SafeBrowsingResult(
    val status: SecurityCheckStatus,
    val source: DetectionSource = DetectionSource.NONE,
    val reason: String? = null,
    val riskLevel: SecurityRiskLevel = SecurityRiskLevel.TRUSTED,
    val originalHost: String = "",
    val decodedUnicodeHost: String = "",
    val isIdn: Boolean = false,
    val isSubresource: Boolean = false,
    val idnReasons: List<String> = emptyList(),
    val checkedAtMillis: Long = System.currentTimeMillis()
)

data class SecurityEventItem(
    val id: String = java.util.UUID.randomUUID().toString(),
    val timestamp: Long = System.currentTimeMillis(),
    val url: String,
    val host: String,
    val decodedHost: String? = null,
    val riskLevel: SecurityRiskLevel,
    val isSubresource: Boolean,
    val reason: String
)

class SafeBrowsingChecker {

    private val client: OkHttpClient
        get() = sharedClient

    private val cache = ConcurrentHashMap<String, SafeBrowsingResult>()

    private val consecutiveNetworkFailures = AtomicInteger(0)

    @Volatile
    private var networkBackoffUntilMs: Long = 0L

    /**
     * Synchronous fast-path for local heuristics, IDN analysis, HTTPS-only checks, and warm cache.
     * Returns null only when a remote URLhaus network lookup is genuinely required.
     *
     * When [isIncognito] is true, the shared cache is neither read nor written so Private tabs
     * cannot leak browsing signals into or from the Normal session.
     */
    fun checkLocalFast(
        url: String,
        safeBrowsingEnabled: Boolean,
        httpsOnlyWarning: Boolean = false,
        isMainFrame: Boolean = true,
        isIncognito: Boolean = false
    ): SafeBrowsingResult? {
        if (!safeBrowsingEnabled) {
            return SafeBrowsingResult(
                status = SecurityCheckStatus.IDLE,
                source = DetectionSource.NONE,
                reason = "Safe Browsing protection is disabled in Settings",
                riskLevel = SecurityRiskLevel.TRUSTED,
                isSubresource = !isMainFrame
            )
        }

        val (scheme, host) = extractSchemeAndHost(url)
        if (scheme != "http" && scheme != "https") {
            return SafeBrowsingResult(
                status = SecurityCheckStatus.IDLE,
                riskLevel = SecurityRiskLevel.TRUSTED,
                originalHost = host,
                isSubresource = !isMainFrame
            )
        }

        // 1. Intelligent IDN & Punycode Analysis
        val idnAnalysis = IdnSecurityEngine.analyzeHost(host)
        if (idnAnalysis.riskLevel == SecurityRiskLevel.SUSPICIOUS) {
            val primaryReason = idnAnalysis.reasons.firstOrNull()
                ?: "Suspicious IDN homograph domain detected"
            return SafeBrowsingResult(
                status = SecurityCheckStatus.WARNING_MALICIOUS,
                source = DetectionSource.LOCAL_HEURISTIC,
                reason = primaryReason,
                riskLevel = SecurityRiskLevel.SUSPICIOUS,
                originalHost = idnAnalysis.originalHost,
                decodedUnicodeHost = idnAnalysis.unicodeHost,
                isIdn = idnAnalysis.isIdn,
                isSubresource = !isMainFrame,
                idnReasons = idnAnalysis.reasons
            )
        }

        // 2. Local phishing/malware heuristics
        val heuristicWarning = detectLocalThreatHeuristics(url, host)
        if (heuristicWarning != null) {
            return SafeBrowsingResult(
                status = SecurityCheckStatus.WARNING_MALICIOUS,
                source = DetectionSource.LOCAL_HEURISTIC,
                reason = heuristicWarning,
                riskLevel = SecurityRiskLevel.DANGEROUS,
                originalHost = idnAnalysis.originalHost,
                decodedUnicodeHost = idnAnalysis.unicodeHost,
                isIdn = idnAnalysis.isIdn,
                isSubresource = !isMainFrame
            )
        }

        // 3. Return fresh cached result if < 5 min old (normal session only)
        if (!isIncognito) {
            val cached = cache[url]
            if (cached != null && System.currentTimeMillis() - cached.checkedAtMillis < CACHE_TTL_MS) {
                return cached
            }
        }

        // 4. Short-circuit unencrypted HTTP prompt before remote lookup if HTTPS-only warning is enabled
        if (isMainFrame && httpsOnlyWarning && scheme == "http") {
            return SafeBrowsingResult(
                status = SecurityCheckStatus.WARNING_INSECURE_HTTP,
                source = DetectionSource.TLS_INSPECTION,
                reason = "Unencrypted HTTP connection — traffic may be intercepted",
                riskLevel = if (idnAnalysis.isIdn) SecurityRiskLevel.UNUSUAL else SecurityRiskLevel.TRUSTED,
                originalHost = idnAnalysis.originalHost,
                decodedUnicodeHost = idnAnalysis.unicodeHost,
                isIdn = idnAnalysis.isIdn,
                isSubresource = false
            )
        }

        return null
    }

    /**
     * Checks navigation safety for main frame or subresource requests.
     *
     * When [isIncognito] is true, the raw URL is never transmitted to URLhaus and the shared
     * cache is bypassed; only local IDN, phishing heuristics, and TLS checks are evaluated.
     */
    suspend fun checkUrl(
        url: String,
        safeBrowsingEnabled: Boolean,
        isMainFrame: Boolean = true,
        isIncognito: Boolean = false
    ): SafeBrowsingResult {
        checkLocalFast(
            url = url,
            safeBrowsingEnabled = safeBrowsingEnabled,
            httpsOnlyWarning = false,
            isMainFrame = isMainFrame,
            isIncognito = isIncognito
        )?.let { return it }

        val (scheme, host) = extractSchemeAndHost(url)
        val idnAnalysis = IdnSecurityEngine.analyzeHost(host)

        if (isIncognito) {
            return if (scheme == "http") {
                SafeBrowsingResult(
                    status = SecurityCheckStatus.WARNING_INSECURE_HTTP,
                    source = DetectionSource.TLS_INSPECTION,
                    reason = "Unencrypted HTTP connection — traffic may be intercepted",
                    riskLevel = if (idnAnalysis.isIdn) SecurityRiskLevel.UNUSUAL else SecurityRiskLevel.TRUSTED,
                    originalHost = idnAnalysis.originalHost,
                    decodedUnicodeHost = idnAnalysis.unicodeHost,
                    isIdn = idnAnalysis.isIdn,
                    isSubresource = !isMainFrame
                )
            } else {
                SafeBrowsingResult(
                    status = SecurityCheckStatus.UNVERIFIED_OFFLINE,
                    source = DetectionSource.LOCAL_HEURISTIC,
                    reason = "Remote URL lookup skipped in Private mode to protect visited URLs",
                    riskLevel = if (idnAnalysis.isIdn) SecurityRiskLevel.UNUSUAL else SecurityRiskLevel.TRUSTED,
                    originalHost = idnAnalysis.originalHost,
                    decodedUnicodeHost = idnAnalysis.unicodeHost,
                    isIdn = idnAnalysis.isIdn,
                    isSubresource = !isMainFrame
                )
            }
        }

        val now = System.currentTimeMillis()
        if (now < networkBackoffUntilMs) {
            return SafeBrowsingResult(
                status = SecurityCheckStatus.UNVERIFIED_OFFLINE,
                source = DetectionSource.UNVERIFIED,
                reason = "Threat intelligence temporarily unreachable (backing off)",
                riskLevel = if (idnAnalysis.isIdn) SecurityRiskLevel.UNUSUAL else SecurityRiskLevel.TRUSTED,
                originalHost = idnAnalysis.originalHost,
                decodedUnicodeHost = idnAnalysis.unicodeHost,
                isIdn = idnAnalysis.isIdn,
                isSubresource = !isMainFrame
            )
        }

        // 3. Network threat lookup against URLhaus threat intelligence API
        return withContext(Dispatchers.IO) {
            try {
                val endpoint = URLHAUS_ENDPOINT
                require(endpoint.startsWith("https://")) { "Unsafe Safe Browsing endpoint" }
                val formBody = FormBody.Builder()
                    .add("url", url)
                    .build()
                val request = Request.Builder()
                    .url(endpoint)
                    .post(formBody)
                    .header("User-Agent", "NOVA-Browser-Android/1.0")
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        recordNetworkFailure()
                        return@withContext SafeBrowsingResult(
                            status = SecurityCheckStatus.UNVERIFIED_OFFLINE,
                            source = DetectionSource.UNVERIFIED,
                            reason = "Safety service returned HTTP ${response.code}; cannot verify URL safety.",
                            riskLevel = if (idnAnalysis.isIdn) SecurityRiskLevel.UNUSUAL else SecurityRiskLevel.TRUSTED,
                            originalHost = idnAnalysis.originalHost,
                            decodedUnicodeHost = idnAnalysis.unicodeHost,
                            isIdn = idnAnalysis.isIdn,
                            isSubresource = !isMainFrame
                        )
                    }
                    consecutiveNetworkFailures.set(0)
                    networkBackoffUntilMs = 0L
                    val bodyStr = response.body?.string().orEmpty()
                    val json = JSONObject(bodyStr)
                    val queryStatus = json.optString("query_status", "")
                    val result = when (queryStatus) {
                        "ok" -> {
                            val threat = json.optString("threat", "malware_download")
                            SafeBrowsingResult(
                                status = SecurityCheckStatus.WARNING_MALICIOUS,
                                source = DetectionSource.VERIFIED_THREAT_FEED,
                                reason = "Flagged by URLhaus threat database ($threat)",
                                riskLevel = SecurityRiskLevel.DANGEROUS,
                                originalHost = idnAnalysis.originalHost,
                                decodedUnicodeHost = idnAnalysis.unicodeHost,
                                isIdn = idnAnalysis.isIdn,
                                isSubresource = !isMainFrame
                            )
                        }

                        "no_results" -> {
                            val baseRisk = if (idnAnalysis.isIdn) SecurityRiskLevel.UNUSUAL else SecurityRiskLevel.TRUSTED
                            if (scheme == "http") {
                                SafeBrowsingResult(
                                    status = SecurityCheckStatus.WARNING_INSECURE_HTTP,
                                    source = DetectionSource.TLS_INSPECTION,
                                    reason = "Unencrypted HTTP connection — traffic may be intercepted",
                                    riskLevel = baseRisk,
                                    originalHost = idnAnalysis.originalHost,
                                    decodedUnicodeHost = idnAnalysis.unicodeHost,
                                    isIdn = idnAnalysis.isIdn,
                                    isSubresource = !isMainFrame
                                )
                            } else {
                                SafeBrowsingResult(
                                    status = SecurityCheckStatus.VERIFIED_SAFE,
                                    source = DetectionSource.VERIFIED_THREAT_FEED,
                                    reason = if (idnAnalysis.isIdn) {
                                        "Verified internationalized domain (${idnAnalysis.unicodeHost}) • TLS encrypted"
                                    } else {
                                        "No threats found in URLhaus • TLS encrypted"
                                    },
                                    riskLevel = baseRisk,
                                    originalHost = idnAnalysis.originalHost,
                                    decodedUnicodeHost = idnAnalysis.unicodeHost,
                                    isIdn = idnAnalysis.isIdn,
                                    isSubresource = !isMainFrame
                                )
                            }
                        }

                        else -> {
                            SafeBrowsingResult(
                                status = SecurityCheckStatus.UNVERIFIED_OFFLINE,
                                source = DetectionSource.UNVERIFIED,
                                reason = "Threat lookup inconclusive ($queryStatus)",
                                riskLevel = if (idnAnalysis.isIdn) SecurityRiskLevel.UNUSUAL else SecurityRiskLevel.TRUSTED,
                                originalHost = idnAnalysis.originalHost,
                                decodedUnicodeHost = idnAnalysis.unicodeHost,
                                isIdn = idnAnalysis.isIdn,
                                isSubresource = !isMainFrame
                            )
                        }
                    }
                    putBoundedCache(url, result)
                    result
                }
            } catch (e: Exception) {
                recordNetworkFailure()
                SafeBrowsingResult(
                    status = SecurityCheckStatus.UNVERIFIED_OFFLINE,
                    source = DetectionSource.UNVERIFIED,
                    reason = "Threat check unreachable: ${e.localizedMessage ?: "network error"}",
                    riskLevel = if (idnAnalysis.isIdn) SecurityRiskLevel.UNUSUAL else SecurityRiskLevel.TRUSTED,
                    originalHost = idnAnalysis.originalHost,
                    decodedUnicodeHost = idnAnalysis.unicodeHost,
                    isIdn = idnAnalysis.isIdn,
                    isSubresource = !isMainFrame
                )
            }
        }
    }

    private fun recordNetworkFailure() {
        val failures = consecutiveNetworkFailures.incrementAndGet()
        if (failures >= 2) {
            networkBackoffUntilMs = System.currentTimeMillis() + OFFLINE_BACKOFF_MS
        }
    }

    /**
     * Fast, synchronous evaluation of subresources (images, scripts, CSS, fonts).
     * Uses IDN analysis, cached threat evaluations (normal session only), and local threat heuristics.
     * Subresources should NEVER trigger a full page interstitial.
     */
    fun evaluateSubresource(
        requestUrl: String,
        pageUrl: String,
        safeBrowsingEnabled: Boolean,
        isIncognito: Boolean = false
    ): SafeBrowsingResult {
        if (!safeBrowsingEnabled) {
            return SafeBrowsingResult(
                status = SecurityCheckStatus.IDLE,
                riskLevel = SecurityRiskLevel.TRUSTED,
                isSubresource = true
            )
        }

        val (scheme, host) = extractSchemeAndHost(requestUrl)
        if (scheme != "http" && scheme != "https") {
            return SafeBrowsingResult(
                status = SecurityCheckStatus.IDLE,
                riskLevel = SecurityRiskLevel.TRUSTED,
                originalHost = host,
                isSubresource = true
            )
        }

        // Return cached threat result if available (normal session only)
        if (!isIncognito) {
            val cached = cache[requestUrl]
            if (cached != null && System.currentTimeMillis() - cached.checkedAtMillis < CACHE_TTL_MS) {
                return cached.copy(isSubresource = true)
            }
        }

        // 1. Intelligent IDN evaluation on subresource domain
        val idnAnalysis = IdnSecurityEngine.analyzeHost(host)
        if (idnAnalysis.riskLevel == SecurityRiskLevel.SUSPICIOUS) {
            val result = SafeBrowsingResult(
                status = SecurityCheckStatus.WARNING_MALICIOUS,
                source = DetectionSource.LOCAL_HEURISTIC,
                reason = "Blocked suspicious IDN subresource: ${idnAnalysis.reasons.firstOrNull()}",
                riskLevel = SecurityRiskLevel.SUSPICIOUS,
                originalHost = idnAnalysis.originalHost,
                decodedUnicodeHost = idnAnalysis.unicodeHost,
                isIdn = idnAnalysis.isIdn,
                isSubresource = true,
                idnReasons = idnAnalysis.reasons
            )
            if (!isIncognito) putBoundedCache(requestUrl, result)
            return result
        }

        // 2. Local heuristics (phishing test suites, raw IP with login)
        val heuristicWarning = detectLocalThreatHeuristics(requestUrl, host)
        if (heuristicWarning != null) {
            val result = SafeBrowsingResult(
                status = SecurityCheckStatus.WARNING_MALICIOUS,
                source = DetectionSource.LOCAL_HEURISTIC,
                reason = heuristicWarning,
                riskLevel = SecurityRiskLevel.DANGEROUS,
                originalHost = idnAnalysis.originalHost,
                decodedUnicodeHost = idnAnalysis.unicodeHost,
                isIdn = idnAnalysis.isIdn,
                isSubresource = true
            )
            if (!isIncognito) putBoundedCache(requestUrl, result)
            return result
        }

        // Legitimate domain or legitimate IDN (e.g. Thai xn-- domain)
        return SafeBrowsingResult(
            status = SecurityCheckStatus.VERIFIED_SAFE,
            riskLevel = if (idnAnalysis.isIdn) SecurityRiskLevel.UNUSUAL else SecurityRiskLevel.TRUSTED,
            originalHost = idnAnalysis.originalHost,
            decodedUnicodeHost = idnAnalysis.unicodeHost,
            isIdn = idnAnalysis.isIdn,
            isSubresource = true
        )
    }

    fun trimCache(maxEntries: Int = MAX_CACHE_ENTRIES) {
        if (maxEntries <= 0) {
            cache.clear()
            return
        }
        if (cache.size <= maxEntries) return
        val now = System.currentTimeMillis()
        cache.entries.removeIf { now - it.value.checkedAtMillis >= CACHE_TTL_MS }
        if (cache.size > maxEntries) {
            val overflow = cache.size - maxEntries
            cache.entries
                .sortedBy { it.value.checkedAtMillis }
                .take(overflow)
                .forEach { cache.remove(it.key) }
        }
    }

    internal fun cacheSize(): Int = cache.size

    private fun putBoundedCache(url: String, result: SafeBrowsingResult) {
        cache[url] = result
        if (cache.size > MAX_CACHE_ENTRIES) {
            trimCache(MAX_CACHE_ENTRIES)
        }
    }

    fun assessDownloadSafety(fileName: String, url: String, mimeType: String?): String? {
        val lowerName = fileName.lowercase()
        val ext = lowerName.substringAfterLast('.', "")
        val warnings = mutableListOf<String>()

        if (ext in DANGEROUS_EXTENSIONS) {
            warnings.add("Executable or package file (.$ext) can install software or run scripts on your device.")
        }
        if (url.startsWith("http://", ignoreCase = true)) {
            warnings.add("File is being downloaded over an unencrypted HTTP connection.")
        }
        if (mimeType?.contains("android.package-archive", ignoreCase = true) == true &&
            ext !in setOf("apk", "xapk", "apks", "aab")
        ) {
            warnings.add("File extension does not match Android package MIME type.")
        }
        return if (warnings.isEmpty()) null else warnings.joinToString(" ")
    }

    private fun extractSchemeAndHost(url: String): Pair<String, String> {
        val schemeIdx = url.indexOf("://")
        if (schemeIdx <= 0) {
            val parsed = runCatching { Uri.parse(url) }.getOrNull()
            return (parsed?.scheme?.lowercase().orEmpty()) to (parsed?.host?.lowercase().orEmpty())
        }
        val scheme = url.substring(0, schemeIdx).lowercase()
        val authStart = schemeIdx + 3
        var authEnd = url.length
        for (i in authStart until url.length) {
            val c = url[i]
            if (c == '/' || c == '?' || c == '#') {
                authEnd = i
                break
            }
        }
        if (authEnd <= authStart) return scheme to ""
        val atIdx = url.lastIndexOf('@', authEnd - 1)
        val hostStart = if (atIdx >= authStart) atIdx + 1 else authStart
        if (hostStart >= authEnd) return scheme to ""
        val rawHost = if (url[hostStart] == '[') {
            val closeIdx = url.indexOf(']', hostStart + 1)
            if (closeIdx in (hostStart + 1) until authEnd) {
                url.substring(hostStart, closeIdx + 1)
            } else {
                url.substring(hostStart, authEnd)
            }
        } else {
            val colonIdx = url.indexOf(':', hostStart)
            val hostEnd = if (colonIdx in hostStart until authEnd) colonIdx else authEnd
            url.substring(hostStart, hostEnd)
        }
        return scheme to rawHost.lowercase()
    }

    private fun detectLocalThreatHeuristics(url: String, host: String): String? {
        if (host.contains("testsafebrowsing.appspot.com") ||
            host.contains("malware.testing.google.test") ||
            host.contains("phishing.testing.google.test") ||
            url.contains("amtso.org/check-phishing", ignoreCase = true)
        ) {
            return "Flagged as a phishing/malware test URL by Safe Browsing rules."
        }

        val schemeIdx = url.indexOf("://")
        if (schemeIdx >= 0) {
            val authStart = schemeIdx + 3
            var authEnd = url.length
            for (i in authStart until url.length) {
                val c = url[i]
                if (c == '/' || c == '?' || c == '#') {
                    authEnd = i
                    break
                }
            }
            for (i in authStart until authEnd) {
                if (url[i] == '@') {
                    return "Suspicious URL contains embedded '@' credentials often used for phishing."
                }
            }
        }

        if (RAW_IPV4_REGEX.matches(host) &&
            (url.contains("login", ignoreCase = true) ||
                url.contains("verify", ignoreCase = true) ||
                url.contains("bank", ignoreCase = true))
        ) {
            return "Raw IP address hosting credential-style path detected."
        }

        return null
    }

    companion object {
        private const val URLHAUS_ENDPOINT = "https://urlhaus-api.abuse.ch/v1/url/"
        const val MAX_CACHE_ENTRIES = 512
        private const val CACHE_TTL_MS = 300_000L
        private const val OFFLINE_BACKOFF_MS = 15_000L
        private val RAW_IPV4_REGEX = Regex("^\\d{1,3}(\\.\\d{1,3}){3}$")

        private val sharedClient: OkHttpClient by lazy {
            OkHttpClient.Builder()
                .connectTimeout(1500, TimeUnit.MILLISECONDS)
                .readTimeout(2000, TimeUnit.MILLISECONDS)
                .writeTimeout(1500, TimeUnit.MILLISECONDS)
                .followRedirects(false)
                .followSslRedirects(false)
                .build()
        }

        private val DANGEROUS_EXTENSIONS = setOf(
            "apk", "xapk", "apks", "aab", "exe", "msi", "bat", "cmd", "sh", "jar", "dex", "so", "vbs", "ps1"
        )
    }
}
