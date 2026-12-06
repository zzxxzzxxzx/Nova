package com.example.browser

import android.graphics.Bitmap
import android.net.Uri
import android.util.Patterns
import com.example.data.settings.SearchEngine
import com.example.data.settings.SearchShortcut
import com.example.data.settings.SearchShortcutRegistry
import com.example.security.DetectionSource
import com.example.security.SecurityCheckStatus
import com.example.security.SecurityRiskLevel
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import java.net.URI
import java.net.URLEncoder
import java.util.UUID

@JsonClass(generateAdapter = true)
data class TabTimelineEntry(
    val id: String = UUID.randomUUID().toString(),
    val url: String,
    val title: String,
    val visitedAt: Long = System.currentTimeMillis()
)

data class MatchedSearchShortcut(
    val shortcut: SearchShortcut,
    val query: String,
    val resolvedUrl: String
)

data class TabSession(
    val id: String = UUID.randomUUID().toString(),
    val profileId: String = "default",
    val isIncognito: Boolean = false,
    val isHomePage: Boolean = true,
    val url: String = "",
    val title: String = if (isIncognito) "Private Tab" else "New Tab",
    val progress: Int = 0,
    val isLoading: Boolean = false,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val isDesktopMode: Boolean = false,
    val desktopOverride: Boolean? = null,
    val isSecureHttps: Boolean = false,
    val favicon: Bitmap? = null,
    val thumbnail: Bitmap? = null,
    val siteThemeColorArgb: Int? = null,
    val hasAuthoritativeThemeColor: Boolean = false,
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
    val tlsValidFrom: String? = null,
    val tlsOrganization: String? = null,
    val tlsIssuerOrg: String? = null,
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
    val timeline: List<TabTimelineEntry> = emptyList(),
    val timelineIndex: Int = -1,
    val lastActiveAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

object TabTimelineHelper {
    private const val MAX_TIMELINE_ENTRIES = 40

    private val moshi: Moshi by lazy { Moshi.Builder().build() }
    private val listAdapter by lazy {
        val type = Types.newParameterizedType(List::class.java, TabTimelineEntry::class.java)
        moshi.adapter<List<TabTimelineEntry>>(type)
    }

    fun encodeTimeline(entries: List<TabTimelineEntry>): String {
        if (entries.isEmpty()) return "[]"
        return runCatching { listAdapter.toJson(entries.takeLast(MAX_TIMELINE_ENTRIES)) }.getOrDefault("[]")
    }

    fun decodeTimeline(rawJson: String?): List<TabTimelineEntry> {
        val trimmed = rawJson?.trim().orEmpty()
        if (trimmed.isBlank() || trimmed == "[]") return emptyList()
        return runCatching { listAdapter.fromJson(trimmed).orEmpty() }
            .getOrDefault(emptyList())
            .filter { it.url.isNotBlank() }
            .takeLast(MAX_TIMELINE_ENTRIES)
    }

    fun recordNavigation(
        current: List<TabTimelineEntry>,
        currentIndex: Int,
        url: String,
        title: String,
        nowMillis: Long = System.currentTimeMillis()
    ): Pair<List<TabTimelineEntry>, Int> {
        val cleanUrl = url.trim()
        if (cleanUrl.isBlank() || cleanUrl.startsWith("about:") || cleanUrl.startsWith("data:")) {
            return current to currentIndex
        }

        val resolvedTitle = title.trim().ifBlank { BrowserUrlUtils.extractDisplayHost(cleanUrl) }
        val normNew = normalizeTimelineUrl(cleanUrl)

        val validIdx = if (currentIndex in current.indices) currentIndex else current.lastIndex

        if (validIdx in current.indices && normalizeTimelineUrl(current[validIdx].url) == normNew) {
            val existing = current[validIdx]
            val betterTitle = if (resolvedTitle.isNotBlank() && resolvedTitle != cleanUrl && existing.title != resolvedTitle) {
                resolvedTitle
            } else {
                existing.title
            }
            if (betterTitle == existing.title && existing.url == cleanUrl) {
                return current to validIdx
            }
            val updated = current.toMutableList()
            updated[validIdx] = existing.copy(url = cleanUrl, title = betterTitle)
            return updated to validIdx
        }

        // Preserve forward timeline when moving backward/forward via WebView Back/Forward buttons
        if (validIdx - 1 >= 0 && normalizeTimelineUrl(current[validIdx - 1].url) == normNew) {
            return current to (validIdx - 1)
        }
        if (validIdx + 1 <= current.lastIndex && normalizeTimelineUrl(current[validIdx + 1].url) == normNew) {
            return current to (validIdx + 1)
        }

        val baseList = if (validIdx in 0 until current.lastIndex) {
            current.subList(0, validIdx + 1).toMutableList()
        } else {
            current.toMutableList()
        }

        baseList.add(
            TabTimelineEntry(
                url = cleanUrl,
                title = resolvedTitle,
                visitedAt = nowMillis
            )
        )

        val trimmed = if (baseList.size > MAX_TIMELINE_ENTRIES) {
            baseList.takeLast(MAX_TIMELINE_ENTRIES)
        } else {
            baseList
        }
        return trimmed to trimmed.lastIndex
    }

    fun updateTitleForUrl(
        current: List<TabTimelineEntry>,
        url: String,
        title: String
    ): List<TabTimelineEntry> {
        val cleanTitle = title.trim()
        if (cleanTitle.isBlank() || current.isEmpty() || url.isBlank()) return current
        val normTarget = normalizeTimelineUrl(url)
        val idx = current.indexOfLast { normalizeTimelineUrl(it.url) == normTarget }
        if (idx < 0 || current[idx].title == cleanTitle) return current
        return current.toMutableList().apply {
            this[idx] = this[idx].copy(title = cleanTitle)
        }
    }

    private fun normalizeTimelineUrl(url: String): String =
        url.trim().trimEnd('/')
}

object SmartDesktopResolver {
    fun normalizeDomain(urlOrHost: String): String {
        val raw = urlOrHost.trim()
        if (raw.isBlank() || raw.startsWith("about:") || raw.startsWith("data:") || raw.startsWith("nova:")) {
            return ""
        }
        val withScheme = if (raw.contains("://")) raw else "https://$raw"
        val host = runCatching { URI(withScheme).host.orEmpty() }
            .getOrElse { "" }
            .ifBlank {
                raw.substringAfter("://")
                    .substringBefore('/')
                    .substringBefore('?')
                    .substringBefore('#')
                    .substringAfterLast('@')
                    .substringBefore(':')
            }
        return host.lowercase().removePrefix("www.")
    }

    fun resolveDesktopMode(
        url: String,
        tabOverride: Boolean?,
        sitePrefs: Map<String, Boolean>,
        defaultDesktopMode: Boolean
    ): Boolean {
        if (tabOverride != null) return tabOverride
        val domain = normalizeDomain(url)
        if (domain.isNotBlank()) {
            sitePrefs[domain]?.let { return it }
        }
        return defaultDesktopMode
    }
}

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

    fun detectShortcutPrefix(
        rawInput: String,
        shortcuts: List<SearchShortcut>
    ): Pair<SearchShortcut, String>? {
        val trimmed = rawInput.replace("\n", " ").replace("\r", " ").trimStart()
        val colonIdx = trimmed.indexOf(':')
        if (colonIdx <= 0) return null
        val prefix = trimmed.substring(0, colonIdx).trim().lowercase()
        if (prefix in setOf("http", "https", "about", "data", "nova", "file", "content", "javascript")) {
            return null
        }
        val matched = shortcuts.firstOrNull {
            it.isEnabled && SearchShortcutRegistry.normalizeKeyword(it.keyword) == prefix
        } ?: return null
        val query = trimmed.substring(colonIdx + 1).trim()
        return matched to query
    }

    fun matchSearchShortcut(
        rawInput: String,
        shortcuts: List<SearchShortcut>
    ): MatchedSearchShortcut? {
        val (shortcut, query) = detectShortcutPrefix(rawInput, shortcuts) ?: return null
        if (query.isBlank()) return null
        val encoded = URLEncoder.encode(query, "UTF-8")
        val resolvedUrl = shortcut.urlTemplate.replace("%s", encoded)
        return MatchedSearchShortcut(
            shortcut = shortcut,
            query = query,
            resolvedUrl = resolvedUrl
        )
    }

    fun resolveInputToUrl(
        rawInput: String,
        searchEngine: SearchEngine,
        shortcuts: List<SearchShortcut> = SearchShortcutRegistry.DEFAULT_SHORTCUTS
    ): String {
        val trimmed = rawInput.replace("\n", " ").replace("\r", " ").trim()
        if (trimmed.isEmpty()) return ""

        matchSearchShortcut(trimmed, shortcuts)?.let { matched ->
            return matched.resolvedUrl
        }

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
        val androidUri = runCatching { Uri.parse(trimmed) }.getOrNull()
        val (scheme, host) = if (androidUri != null) {
            androidUri.scheme?.lowercase() to androidUri.host
        } else {
            val jvmUri = runCatching { URI(trimmed) }.getOrNull() ?: return false
            jvmUri.scheme?.lowercase() to jvmUri.host
        }
        if (scheme == null || scheme !in ALLOWED_WEB_SCHEMES) return false
        if ((scheme == "http" || scheme == "https") && host.isNullOrBlank()) return false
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
            val host = URI(url).host.orEmpty()
            host.removePrefix("www.").ifBlank {
                Uri.parse(url).host.orEmpty().removePrefix("www.").ifBlank { url }
            }
        }.getOrDefault(url)
    }

    fun buildGoogleTranslateUrl(pageUrl: String, targetLangCode: String): String {
        val encodedUrl = URLEncoder.encode(pageUrl, "UTF-8")
        return "https://translate.google.com/translate?sl=auto&tl=$targetLangCode&u=$encodedUrl"
    }
}
