package com.example.browser

import com.example.security.SafeBrowsingChecker
import com.example.security.SecurityRiskLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit
import java.util.regex.Pattern

data class SmartLinkPreviewState(
    val url: String,
    val imageUrl: String? = null,
    val isLoading: Boolean = true,
    val title: String = "",
    val description: String = "",
    val finalUrl: String = url,
    val wasRedirected: Boolean = false,
    val contentType: String = "",
    val safetyWarning: String? = null,
    val riskLevel: SecurityRiskLevel = SecurityRiskLevel.TRUSTED,
    val isUnsupportedContent: Boolean = false,
    val isBlockedScheme: Boolean = false,
    val errorMessage: String? = null
)

data class ParsedHtmlPreviewMetadata(
    val title: String,
    val description: String
)

object LinkPreviewFetcher {

    private const val MAX_PREVIEW_BYTES = 96 * 1024
    private const val MAX_REDIRECT_HOPS = 5
    private const val MAX_CACHE_ENTRIES = 24
    private const val PREVIEW_USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

    private val lock = Any()
    private val previewCache = object : LinkedHashMap<String, SmartLinkPreviewState>(MAX_CACHE_ENTRIES, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, SmartLinkPreviewState>?): Boolean {
            return size > MAX_CACHE_ENTRIES
        }
    }

    // Stateless, cookie-free client so private browser cookies/sessions are never sent on link hover/long-press.
    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .cookieJar(CookieJar.NO_COOKIES)
            .followRedirects(false)
            .followSslRedirects(false)
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(6, TimeUnit.SECONDS)
            .callTimeout(8, TimeUnit.SECONDS)
            .build()
    }

    private val TITLE_PATTERN = Pattern.compile("<title[^>]*>(.*?)</title>", Pattern.CASE_INSENSITIVE or Pattern.DOTALL)
    private val META_TAG_PATTERN = Pattern.compile("<meta\\b([^>]*)/?>", Pattern.CASE_INSENSITIVE or Pattern.DOTALL)
    private val ATTR_PATTERN = Pattern.compile("([a-zA-Z0-9_:-]+)\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)'|([^\\s\"'>]+))")
    private val TAG_STRIP_PATTERN = Pattern.compile("<[^>]+>")

    fun clearCache() {
        synchronized(lock) {
            previewCache.clear()
        }
    }

    fun isPreviewableHttpUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) return false
        val parsed = trimmed.toHttpUrlOrNull() ?: return false
        val scheme = parsed.scheme.lowercase()
        return (scheme == "http" || scheme == "https") && parsed.host.isNotBlank()
    }

    suspend fun fetchPreview(
        rawUrl: String,
        imageUrl: String? = null,
        isIncognito: Boolean = false,
        safeBrowsingEnabled: Boolean = true,
        safeBrowsingChecker: SafeBrowsingChecker = SafeBrowsingChecker()
    ): SmartLinkPreviewState = withContext(Dispatchers.IO) {
        val cleanUrl = rawUrl.trim()
        val cleanImageUrl = imageUrl?.trim()?.takeIf { isPreviewableHttpUrl(it) }

        if (!isPreviewableHttpUrl(cleanUrl)) {
            return@withContext SmartLinkPreviewState(
                url = cleanUrl,
                imageUrl = cleanImageUrl,
                isLoading = false,
                isBlockedScheme = true,
                errorMessage = "Only HTTP and HTTPS web links can be previewed or opened safely."
            )
        }

        val initialSafety = safeBrowsingChecker.checkUrl(
            url = cleanUrl,
            safeBrowsingEnabled = safeBrowsingEnabled,
            isMainFrame = true
        )
        if (initialSafety.riskLevel == SecurityRiskLevel.DANGEROUS) {
            return@withContext SmartLinkPreviewState(
                url = cleanUrl,
                imageUrl = cleanImageUrl,
                isLoading = false,
                safetyWarning = initialSafety.reason ?: "Flagged as a potentially dangerous destination.",
                riskLevel = initialSafety.riskLevel,
                errorMessage = "Preview withheld because this URL was flagged by Safe Browsing."
            )
        }

        if (!isIncognito) {
            synchronized(lock) {
                previewCache[cleanUrl]?.let { cached ->
                    return@withContext cached.copy(imageUrl = cleanImageUrl ?: cached.imageUrl)
                }
            }
        }

        val fetched = executeFetchWithSafeRedirects(
            startUrl = cleanUrl,
            imageUrl = cleanImageUrl,
            initialWarning = if (initialSafety.riskLevel == SecurityRiskLevel.SUSPICIOUS) initialSafety.reason else null,
            initialRisk = initialSafety.riskLevel,
            safeBrowsingEnabled = safeBrowsingEnabled,
            safeBrowsingChecker = safeBrowsingChecker
        )

        if (!isIncognito && fetched.errorMessage == null && !fetched.isBlockedScheme) {
            synchronized(lock) {
                previewCache[cleanUrl] = fetched
            }
        }
        fetched
    }

    private fun executeFetchWithSafeRedirects(
        startUrl: String,
        imageUrl: String?,
        initialWarning: String?,
        initialRisk: SecurityRiskLevel,
        safeBrowsingEnabled: Boolean,
        safeBrowsingChecker: SafeBrowsingChecker
    ): SmartLinkPreviewState {
        var currentUrl = startUrl
        var warning = initialWarning
        var risk = initialRisk
        var hops = 0

        try {
            while (true) {
                val parsed = currentUrl.toHttpUrlOrNull()
                    ?: return SmartLinkPreviewState(
                        url = startUrl,
                        imageUrl = imageUrl,
                        isLoading = false,
                        finalUrl = currentUrl,
                        wasRedirected = currentUrl != startUrl,
                        safetyWarning = warning,
                        riskLevel = risk,
                        errorMessage = "Invalid destination URL."
                    )

                val request = Request.Builder()
                    .url(parsed)
                    .get()
                    .header("User-Agent", PREVIEW_USER_AGENT)
                    .header("Accept", "text/html,application/xhtml+xml;q=0.9,*/*;q=0.5")
                    .header("Range", "bytes=0-${MAX_PREVIEW_BYTES - 1}")
                    .header("DNT", "1")
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    val code = response.code
                    if (code in 300..399) {
                        val location = response.header("Location")?.trim().orEmpty()
                        if (location.isBlank() || hops >= MAX_REDIRECT_HOPS) {
                            return SmartLinkPreviewState(
                                url = startUrl,
                                imageUrl = imageUrl,
                                isLoading = false,
                                finalUrl = currentUrl,
                                wasRedirected = currentUrl != startUrl,
                                safetyWarning = warning,
                                riskLevel = risk,
                                errorMessage = if (hops >= MAX_REDIRECT_HOPS) {
                                    "Link stopped after too many redirects."
                                } else {
                                    "Server returned an empty redirect target."
                                }
                            )
                        }
                        val resolvedTarget: HttpUrl? = parsed.resolve(location)
                        val nextUrl = resolvedTarget?.toString().orEmpty()
                        if (!isPreviewableHttpUrl(nextUrl)) {
                            return SmartLinkPreviewState(
                                url = startUrl,
                                imageUrl = imageUrl,
                                isLoading = false,
                                finalUrl = nextUrl.ifBlank { currentUrl },
                                wasRedirected = true,
                                isBlockedScheme = true,
                                safetyWarning = "Redirect targeted a non-web URL scheme.",
                                riskLevel = SecurityRiskLevel.SUSPICIOUS,
                                errorMessage = "Blocked redirect to an unsupported URL scheme."
                            )
                        }
                        val hopSafety = safeBrowsingChecker.checkLocalFast(
                            url = nextUrl,
                            safeBrowsingEnabled = safeBrowsingEnabled,
                            httpsOnlyWarning = false,
                            isMainFrame = true
                        )
                        if (hopSafety?.riskLevel == SecurityRiskLevel.DANGEROUS) {
                            return SmartLinkPreviewState(
                                url = startUrl,
                                imageUrl = imageUrl,
                                isLoading = false,
                                finalUrl = nextUrl,
                                wasRedirected = true,
                                safetyWarning = hopSafety.reason ?: "Redirect destination was flagged as dangerous.",
                                riskLevel = SecurityRiskLevel.DANGEROUS,
                                errorMessage = "Redirect blocked by Safe Browsing."
                            )
                        }
                        if (hopSafety?.riskLevel == SecurityRiskLevel.SUSPICIOUS && warning == null) {
                            warning = hopSafety.reason
                            risk = SecurityRiskLevel.SUSPICIOUS
                        }
                        currentUrl = nextUrl
                        hops++
                        return@use
                    }

                    val isRedirected = currentUrl.trimEnd('/') != startUrl.trimEnd('/')
                    if (!response.isSuccessful && code != 206) {
                        return SmartLinkPreviewState(
                            url = startUrl,
                            imageUrl = imageUrl,
                            isLoading = false,
                            finalUrl = currentUrl,
                            wasRedirected = isRedirected,
                            safetyWarning = warning,
                            riskLevel = risk,
                            errorMessage = "Server responded with HTTP $code."
                        )
                    }

                    val contentDisposition = response.header("Content-Disposition").orEmpty()
                    val rawContentType = response.header("Content-Type").orEmpty()
                    val mime = rawContentType.substringBefore(';').trim().lowercase()

                    if (contentDisposition.contains("attachment", ignoreCase = true) || !isHtmlOrTextMime(mime)) {
                        val friendlyType = describeUnsupportedMime(mime, contentDisposition)
                        return SmartLinkPreviewState(
                            url = startUrl,
                            imageUrl = imageUrl,
                            isLoading = false,
                            title = friendlyType,
                            finalUrl = currentUrl,
                            wasRedirected = isRedirected,
                            contentType = mime.ifBlank { "binary" },
                            safetyWarning = warning,
                            riskLevel = risk,
                            isUnsupportedContent = true
                        )
                    }

                    val body = response.body
                    val html = if (body != null) {
                        readLimitedUtf8(body.byteStream(), MAX_PREVIEW_BYTES)
                    } else ""

                    val meta = parseHtmlMetadata(html)
                    val fallbackTitle = BrowserUrlUtils.extractDisplayHost(currentUrl).ifBlank { currentUrl }
                    return SmartLinkPreviewState(
                        url = startUrl,
                        imageUrl = imageUrl,
                        isLoading = false,
                        title = meta.title.ifBlank { fallbackTitle },
                        description = meta.description,
                        finalUrl = currentUrl,
                        wasRedirected = isRedirected,
                        contentType = mime.ifBlank { "text/html" },
                        safetyWarning = warning,
                        riskLevel = risk
                    )
                }
            }
        } catch (t: Throwable) {
            return SmartLinkPreviewState(
                url = startUrl,
                imageUrl = imageUrl,
                isLoading = false,
                finalUrl = currentUrl,
                wasRedirected = currentUrl.trimEnd('/') != startUrl.trimEnd('/'),
                safetyWarning = warning,
                riskLevel = risk,
                errorMessage = t.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Could not reach destination to load preview."
            )
        }
    }

    internal fun isHtmlOrTextMime(mime: String): Boolean {
        if (mime.isBlank()) return true
        return mime == "text/html" ||
            mime == "application/xhtml+xml" ||
            mime == "text/plain"
    }

    private fun describeUnsupportedMime(mime: String, disposition: String): String {
        return when {
            mime == "application/pdf" -> "PDF Document"
            mime.startsWith("image/") -> "Image File (${mime.removePrefix("image/").uppercase()})"
            mime.startsWith("video/") -> "Video File"
            mime.startsWith("audio/") -> "Audio File"
            mime.contains("zip") || mime.contains("archive") -> "Compressed Archive"
            disposition.contains("attachment", ignoreCase = true) -> "Downloadable File"
            mime.isNotBlank() -> "File ($mime)"
            else -> "Non-HTML Content"
        }
    }

    private fun readLimitedUtf8(input: java.io.InputStream, maxBytes: Int): String {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(4096)
        var total = 0
        while (total < maxBytes) {
            val toRead = minOf(buf.size, maxBytes - total)
            val read = input.read(buf, 0, toRead)
            if (read <= 0) break
            out.write(buf, 0, read)
            total += read
        }
        return String(out.toByteArray(), StandardCharsets.UTF_8)
    }

    fun parseHtmlMetadata(html: String): ParsedHtmlPreviewMetadata {
        if (html.isBlank()) return ParsedHtmlPreviewMetadata("", "")
        val headChunk = html.take(65_536)

        var titleTag = ""
        val titleMatcher = TITLE_PATTERN.matcher(headChunk)
        if (titleMatcher.find()) {
            titleTag = cleanMetaText(titleMatcher.group(1).orEmpty(), maxLen = 140)
        }

        var ogTitle = ""
        var ogDesc = ""
        var metaDesc = ""

        val metaMatcher = META_TAG_PATTERN.matcher(headChunk)
        while (metaMatcher.find()) {
            val attrsRaw = metaMatcher.group(1).orEmpty()
            val attrs = parseAttributes(attrsRaw)
            val nameOrProp = (attrs["property"] ?: attrs["name"] ?: "").lowercase()
            val content = attrs["content"].orEmpty()
            if (content.isBlank()) continue
            when (nameOrProp) {
                "og:title", "twitter:title" -> {
                    if (ogTitle.isBlank()) ogTitle = cleanMetaText(content, maxLen = 140)
                }
                "description" -> {
                    if (metaDesc.isBlank()) metaDesc = cleanMetaText(content, maxLen = 220)
                }
                "og:description", "twitter:description" -> {
                    if (ogDesc.isBlank()) ogDesc = cleanMetaText(content, maxLen = 220)
                }
            }
        }

        val resolvedTitle = titleTag.ifBlank { ogTitle }
        val resolvedDesc = metaDesc.ifBlank { ogDesc }
        return ParsedHtmlPreviewMetadata(
            title = resolvedTitle,
            description = resolvedDesc
        )
    }

    private fun parseAttributes(attrsRaw: String): Map<String, String> {
        val map = HashMap<String, String>()
        val m = ATTR_PATTERN.matcher(attrsRaw)
        while (m.find()) {
            val key = m.group(1)?.lowercase() ?: continue
            val value = m.group(2) ?: m.group(3) ?: m.group(4) ?: ""
            map[key] = value
        }
        return map
    }

    private fun cleanMetaText(raw: String, maxLen: Int): String {
        val stripped = TAG_STRIP_PATTERN.matcher(raw).replaceAll(" ")
        val decoded = decodeBasicEntities(stripped)
        return decoded.replace(Regex("\\s+"), " ").trim().take(maxLen)
    }

    private fun decodeBasicEntities(text: String): String {
        if (!text.contains('&')) return text
        return text
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&#x27;", "'")
            .replace("&apos;", "'")
            .replace("&nbsp;", " ")
    }
}
