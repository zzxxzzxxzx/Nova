package com.example.browser

import android.graphics.Bitmap
import android.net.Uri
import android.util.Patterns
import com.example.data.settings.SearchEngine
import com.example.security.DetectionSource
import com.example.security.SecurityCheckStatus
import com.example.security.SecurityRiskLevel
import java.net.URLEncoder
import java.util.UUID

data class TabSession(
    val id: String = UUID.randomUUID().toString(),
    val isIncognito: Boolean = false,
    val isHomePage: Boolean = true,
    val url: String = "",
    val title: String = if (isIncognito) "Private Tab" else "New Tab",
    val progress: Int = 0,
    val isLoading: Boolean = false,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val isDesktopMode: Boolean = false,
    val isSecureHttps: Boolean = false,
    val favicon: Bitmap? = null,
    val thumbnail: Bitmap? = null,
    val adsBlocked: Int = 0,
    val trackersBlocked: Int = 0,
    val securityCheckStatus: SecurityCheckStatus = SecurityCheckStatus.IDLE,
    val detectionSource: DetectionSource = DetectionSource.NONE,
    val securityReason: String? = null,
    val securityRiskLevel: SecurityRiskLevel = SecurityRiskLevel.TRUSTED,
    val isIdn: Boolean = false,
    val decodedUnicodeHost: String? = null,
    val tlsIssuedBy: String? = null,
    val tlsIssuedTo: String? = null,
    val tlsValidUntil: String? = null,
    val sslErrorMessage: String? = null,
    val networkError: String? = null,
    val pendingSafeBrowsingUrl: String? = null,
    val pendingSafeBrowsingReason: String? = null,
    val pendingRiskLevel: SecurityRiskLevel = SecurityRiskLevel.TRUSTED,
    val pendingDecodedHost: String? = null,
    val pendingOriginalHost: String? = null,
    val pendingHttpUrl: String? = null,
    val originalUrlBeforeTranslate: String? = null,
    val isTranslated: Boolean = false,
    val isMediaPlaying: Boolean = false,
    val hasActiveMediaSession: Boolean = false,
    val hasVideoElement: Boolean = false,
    val playbackRate: Float = 1.0f,
    val findQuery: String = "",
    val findActiveIndex: Int = 0,
    val findTotalMatches: Int = 0,
    // Expansion: Productivity, Memory, Intelligence & Resilience
    val isReaderMode: Boolean = false,
    val readerTitle: String = "",
    val readerContent: String = "",
    val isSuspended: Boolean = false,
    val topicGroup: String? = null,
    val isRendererCrashed: Boolean = false,
    val rendererUnresponsive: Boolean = false,
    val extractedSnippet: String = "",
    val estimatedDomNodes: Int = 0,
    val estimatedHeapMb: Double = 0.0,
    val lastActiveAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

object TopicClassifier {
    fun inferTopic(title: String, url: String): String {
        val combined = "${title.lowercase()} ${url.lowercase()}"
        return when {
            combined.contains("github") || combined.contains("stackoverflow") ||
                combined.contains("developer.") || combined.contains("kotlin") ||
                combined.contains("docs.") || combined.contains("api") -> "Developer & Docs"

            combined.contains("youtube") || combined.contains("vimeo") ||
                combined.contains("spotify") || combined.contains("twitch") ||
                combined.contains("netflix") || combined.contains("music") -> "Media & Video"

            combined.contains("wikipedia") || combined.contains("arxiv") ||
                combined.contains("scholar") || combined.contains("edu") ||
                combined.contains("research") -> "Research & Study"

            combined.contains("amazon") || combined.contains("ebay") ||
                combined.contains("shop") || combined.contains("store") ||
                combined.contains("cart") -> "Shopping"

            combined.contains("news") || combined.contains("bbc") ||
                combined.contains("reuters") || combined.contains("medium") ||
                combined.contains("nytimes") || combined.contains("blog") -> "News & Reading"

            combined.contains("reddit") || combined.contains("x.com") ||
                combined.contains("twitter") || combined.contains("linkedin") -> "Social & Forums"

            else -> "General Browsing"
        }
    }
}

object BrowserUrlUtils {

    private val ALLOWED_WEB_SCHEMES = setOf("http", "https", "about", "data")

    fun resolveInputToUrl(rawInput: String, searchEngine: SearchEngine): String {
        val trimmed = rawInput.replace("\n", " ").replace("\r", " ").trim()
        if (trimmed.isEmpty()) return ""

        val lower = trimmed.lowercase()
        if (lower.startsWith("http://") ||
            lower.startsWith("https://") ||
            lower.startsWith("about:")
        ) {
            return trimmed
        }

        // Reject unsafe direct schemes (e.g. javascript:, file:, content:) from omnibox and treat as search
        val schemePrefix = lower.substringBefore(':', "")
        val hasScheme = trimmed.contains(':') &&
            !trimmed.contains(' ') &&
            schemePrefix.isNotEmpty() &&
            schemePrefix.all { it.isLetterOrDigit() || it == '+' || it == '-' || it == '.' }

        if (!hasScheme && !trimmed.contains(' ') && (trimmed.startsWith("localhost", ignoreCase = true) ||
                Patterns.WEB_URL.matcher(trimmed).matches() ||
                looksLikeHost(trimmed))
        ) {
            return "https://$trimmed"
        }

        val encoded = URLEncoder.encode(trimmed, "UTF-8")
        return searchEngine.searchUrlTemplate.replace("%s", encoded)
    }

    fun isAllowedWebUrl(url: String): Boolean {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) return false
        val uri = runCatching { Uri.parse(trimmed) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase() ?: return false
        if (scheme !in ALLOWED_WEB_SCHEMES) return false
        if ((scheme == "http" || scheme == "https") && uri.host.isNullOrBlank()) return false
        return true
    }

    private fun looksLikeHost(text: String): Boolean {
        if (!text.contains('.')) return false
        val hostPart = text.substringBefore('/')
        val tld = hostPart.substringAfterLast('.', "")
        return tld.length in 2..12 && tld.all { it.isLetter() }
    }

    fun extractDisplayHost(url: String): String {
        if (url.isBlank()) return ""
        return runCatching {
            val host = Uri.parse(url).host.orEmpty()
            host.removePrefix("www.").ifBlank { url }
        }.getOrDefault(url)
    }

    fun buildGoogleTranslateUrl(pageUrl: String, targetLangCode: String): String {
        val encodedUrl = URLEncoder.encode(pageUrl, "UTF-8")
        return "https://translate.google.com/translate?sl=auto&tl=$targetLangCode&u=$encodedUrl"
    }
}
