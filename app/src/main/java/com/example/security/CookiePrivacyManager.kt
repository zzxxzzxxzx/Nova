package com.example.security

import android.net.Uri
import android.webkit.CookieManager
import android.webkit.WebStorage
import java.net.URI

data class SiteCookieInspection(
    val url: String = "",
    val host: String = "",
    val profileId: String = "default",
    val profileLabel: String = "Personal",
    val isIncognito: Boolean = false,
    val isProfileIsolated: Boolean = true,
    val cookieNames: List<String> = emptyList(),
    val cookieCount: Int = 0,
    val hasAnyProfileCookies: Boolean = false,
    val isSupportedSiteUrl: Boolean = false,
    val limitationNote: String = DEFAULT_LIMITATION_NOTE
) {
    companion object {
        const val DEFAULT_LIMITATION_NOTE =
            "Android WebView CookieManager lists non-HttpOnly cookies accessible to this page. HttpOnly or path-restricted cookies cannot be inspected or deleted individually without clearing cookies for the active profile."
    }
}

data class SiteCookieClearResult(
    val host: String,
    val attemptedCount: Int,
    val remainingVisibleCount: Int,
    val hadVisibleCookies: Boolean
)

object CookiePrivacyManager {

    private const val EXPIRED_DATE_HEADER = "Thu, 01 Jan 1970 00:00:00 GMT"

    fun parseCookieNames(rawCookieHeader: String?): List<String> {
        val raw = rawCookieHeader?.trim().orEmpty()
        if (raw.isEmpty()) return emptyList()
        val seen = LinkedHashSet<String>()
        raw.split(';').forEach { segment ->
            val trimmed = segment.trim()
            if (trimmed.isNotEmpty()) {
                val eqIndex = trimmed.indexOf('=')
                val name = (if (eqIndex > 0) trimmed.substring(0, eqIndex) else trimmed).trim()
                if (name.isNotEmpty()) {
                    seen.add(name)
                }
            }
        }
        return seen.toList()
    }

    fun extractSchemeAndHost(url: String): Pair<String, String> {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) return "" to ""
        val parsed = runCatching { Uri.parse(trimmed) }.getOrNull()
        val scheme = parsed?.scheme?.lowercase()
            ?: runCatching { URI(trimmed).scheme?.lowercase() }.getOrNull().orEmpty()
        val host = parsed?.host?.lowercase()
            ?: runCatching { URI(trimmed).host?.lowercase() }.getOrNull().orEmpty()
        return scheme to host.trimEnd('.')
    }

    fun isSupportedHttpUrl(url: String): Boolean {
        val (scheme, host) = extractSchemeAndHost(url)
        return (scheme == "http" || scheme == "https") && host.isNotBlank()
    }

    /**
     * Builds the exact origin URLs checked when reading/expiring cookies for a site.
     * Deliberately avoids broad parent-domain matching so unrelated subdomain sessions are not broken.
     */
    fun buildCandidateOrigins(url: String): List<String> {
        val (scheme, host) = extractSchemeAndHost(url)
        if ((scheme != "http" && scheme != "https") || host.isBlank()) return emptyList()
        val candidates = LinkedHashSet<String>()
        candidates.add(url.trim())
        candidates.add("https://$host/")
        candidates.add("http://$host/")
        if (host.startsWith("www.") && host.length > 4) {
            val bare = host.removePrefix("www.")
            candidates.add("https://$bare/")
            candidates.add("http://$bare/")
        }
        return candidates.toList()
    }

    fun buildExpirationCookieHeaders(
        cookieName: String,
        host: String,
        isSecureOrigin: Boolean
    ): List<String> {
        val cleanName = cookieName.trim()
        val cleanHost = host.trim().lowercase().trimEnd('.')
        if (cleanName.isEmpty() || cleanHost.isEmpty()) return emptyList()

        val headers = LinkedHashSet<String>()
        val bareHost = cleanHost.removePrefix("www.")
        val baseSuffix = "Max-Age=0; Expires=$EXPIRED_DATE_HEADER; Path=/"

        headers.add("$cleanName=; $baseSuffix")
        headers.add("$cleanName=; $baseSuffix; Domain=$cleanHost")
        headers.add("$cleanName=; $baseSuffix; Domain=.$cleanHost")
        if (bareHost.isNotEmpty() && bareHost != cleanHost) {
            headers.add("$cleanName=; $baseSuffix; Domain=$bareHost")
            headers.add("$cleanName=; $baseSuffix; Domain=.$bareHost")
        }
        if (isSecureOrigin) {
            headers.add("$cleanName=; $baseSuffix; Secure")
            headers.add("$cleanName=; $baseSuffix; Domain=$cleanHost; Secure")
            headers.add("$cleanName=; $baseSuffix; Domain=.$cleanHost; Secure")
            if (bareHost.isNotEmpty() && bareHost != cleanHost) {
                headers.add("$cleanName=; $baseSuffix; Domain=.$bareHost; Secure")
            }
        }
        return headers.toList()
    }

    fun inspectSiteCookies(
        cookieManager: CookieManager?,
        url: String,
        profileId: String,
        profileLabel: String,
        isIncognito: Boolean,
        isMultiProfileSupported: Boolean
    ): SiteCookieInspection {
        val (scheme, host) = extractSchemeAndHost(url)
        val supported = (scheme == "http" || scheme == "https") && host.isNotBlank()
        val isIsolated = isMultiProfileSupported || (!isIncognito && profileId == "default")
        val hasProfileCookies = runCatching { cookieManager?.hasCookies() == true }.getOrDefault(false)

        if (!supported || cookieManager == null) {
            val note = when {
                !isIsolated -> "Multi-profile cookie isolation is unavailable on this Android WebView version; cookies share the default WebView store."
                cookieManager == null && isIncognito -> "Private session has no active cookie store yet. Cookies are discarded when Private tabs close."
                cookieManager == null -> "No cookies stored for this profile yet."
                else -> SiteCookieInspection.DEFAULT_LIMITATION_NOTE
            }
            return SiteCookieInspection(
                url = url,
                host = host,
                profileId = profileId,
                profileLabel = profileLabel,
                isIncognito = isIncognito,
                isProfileIsolated = isIsolated,
                cookieNames = emptyList(),
                cookieCount = 0,
                hasAnyProfileCookies = hasProfileCookies,
                isSupportedSiteUrl = supported,
                limitationNote = note
            )
        }

        val allNames = LinkedHashSet<String>()
        buildCandidateOrigins(url).forEach { origin ->
            val raw = runCatching { cookieManager.getCookie(origin) }.getOrNull()
            allNames.addAll(parseCookieNames(raw))
        }

        val limitation = if (!isIsolated) {
            "This WebView version shares cookies across profiles. ${SiteCookieInspection.DEFAULT_LIMITATION_NOTE}"
        } else {
            SiteCookieInspection.DEFAULT_LIMITATION_NOTE
        }

        return SiteCookieInspection(
            url = url,
            host = host,
            profileId = profileId,
            profileLabel = profileLabel,
            isIncognito = isIncognito,
            isProfileIsolated = isIsolated,
            cookieNames = allNames.toList(),
            cookieCount = allNames.size,
            hasAnyProfileCookies = hasProfileCookies,
            isSupportedSiteUrl = true,
            limitationNote = limitation
        )
    }

    fun clearSiteCookies(
        cookieManager: CookieManager?,
        url: String,
        onComplete: (SiteCookieClearResult) -> Unit = {}
    ) {
        val (_, host) = extractSchemeAndHost(url)
        if (cookieManager == null || host.isBlank()) {
            onComplete(SiteCookieClearResult(host = host, attemptedCount = 0, remainingVisibleCount = 0, hadVisibleCookies = false))
            return
        }

        val origins = buildCandidateOrigins(url)
        val foundNames = LinkedHashSet<String>()
        origins.forEach { origin ->
            val raw = runCatching { cookieManager.getCookie(origin) }.getOrNull()
            foundNames.addAll(parseCookieNames(raw))
        }

        if (foundNames.isEmpty()) {
            onComplete(SiteCookieClearResult(host = host, attemptedCount = 0, remainingVisibleCount = 0, hadVisibleCookies = false))
            return
        }

        val expireTargets = listOf(url.trim(), "https://$host/", "http://$host/").distinct()
        foundNames.forEach { cookieName ->
            expireTargets.forEach { targetUrl ->
                val isSecure = targetUrl.startsWith("https://", ignoreCase = true)
                buildExpirationCookieHeaders(cookieName, host, isSecure).forEach { header ->
                    runCatching { cookieManager.setCookie(targetUrl, header) }
                }
            }
        }
        runCatching { cookieManager.flush() }

        val remaining = LinkedHashSet<String>()
        origins.forEach { origin ->
            val raw = runCatching { cookieManager.getCookie(origin) }.getOrNull()
            remaining.addAll(parseCookieNames(raw))
        }

        onComplete(
            SiteCookieClearResult(
                host = host,
                attemptedCount = foundNames.size,
                remainingVisibleCount = remaining.size,
                hadVisibleCookies = true
            )
        )
    }

    fun clearProfileCookies(
        cookieManager: CookieManager?,
        webStorage: WebStorage?,
        sessionOnly: Boolean,
        includeSiteStorage: Boolean,
        onComplete: (Boolean) -> Unit = {}
    ) {
        if (cookieManager == null) {
            if (includeSiteStorage) {
                runCatching { webStorage?.deleteAllData() }
            }
            onComplete(false)
            return
        }

        val callback = android.webkit.ValueCallback<Boolean> { removed ->
            runCatching { cookieManager.flush() }
            if (includeSiteStorage) {
                runCatching { webStorage?.deleteAllData() }
            }
            onComplete(removed)
        }

        runCatching {
            if (sessionOnly) {
                cookieManager.removeSessionCookies(callback)
            } else {
                cookieManager.removeAllCookies(callback)
            }
        }.onFailure {
            runCatching { cookieManager.flush() }
            if (includeSiteStorage) {
                runCatching { webStorage?.deleteAllData() }
            }
            onComplete(false)
        }
    }
}
