package com.example.security

data class AntiFingerprintingStatus(
    val globalEnabled: Boolean,
    val activeForCurrentSite: Boolean,
    val isSiteExempted: Boolean,
    val effectiveDomain: String,
    val activeMitigations: List<String>,
    val limitationNote: String
)

object AntiFingerprintingEngine {

    const val FALLBACK_CHROME_MAJOR = "126"

    private val CHROME_MAJOR_REGEX = Regex("""Chrome/(\d+)""")

    const val LIMITATION_NOTE =
        "Conservative WebView protection: reduces device/build User-Agent entropy and form persistence without unsafe JavaScript API spoofing. Android WebView cannot fully block Canvas, WebGL, AudioContext, or network-level fingerprinting."

    fun extractChromeMajorVersion(defaultUserAgent: String): String {
        val match = CHROME_MAJOR_REGEX.find(defaultUserAgent)
        val major = match?.groupValues?.getOrNull(1)?.trim().orEmpty()
        return if (major.isNotEmpty() && major.all { it.isDigit() }) major else FALLBACK_CHROME_MAJOR
    }

    /**
     * Produces Chrome Android's reduced-entropy mobile User-Agent format ("Android 10; K" with
     * major Chrome version only), removing device model, OS build number, and the "; wv" marker.
     */
    fun buildReducedMobileUserAgent(defaultUserAgent: String): String {
        val major = extractChromeMajorVersion(defaultUserAgent)
        return "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/$major.0.0.0 Mobile Safari/537.36"
    }

    /**
     * Produces a clean, standardized Linux x86_64 desktop User-Agent aligned to the WebView's
     * Chrome major version.
     */
    fun buildReducedDesktopUserAgent(defaultUserAgent: String): String {
        val major = extractChromeMajorVersion(defaultUserAgent)
        return "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/$major.0.0.0 Safari/537.36"
    }

    fun buildStatusSummary(
        globalEnabled: Boolean,
        isSiteExempted: Boolean,
        effectiveDomain: String,
        blockThirdPartyCookies: Boolean,
        isIncognito: Boolean
    ): AntiFingerprintingStatus {
        val activeForSite = globalEnabled && !isSiteExempted
        val mitigations = buildList {
            if (activeForSite) {
                add("Reduced User-Agent entropy (omits device model, OS build & wv token)")
                add("Form data persistence disabled in WebSettings")
            } else if (!globalEnabled) {
                add("Standard device WebView User-Agent active (protection off)")
            } else {
                add("Site exception active for $effectiveDomain (standard WebView User-Agent)")
            }
            if (isIncognito || blockThirdPartyCookies) {
                add(
                    if (isIncognito) "Third-party cookies blocked (Private session)"
                    else "Third-party cookies blocked across sites"
                )
            }
            add("Tracking URL parameters stripped on omnibox navigation")
        }
        return AntiFingerprintingStatus(
            globalEnabled = globalEnabled,
            activeForCurrentSite = activeForSite,
            isSiteExempted = isSiteExempted,
            effectiveDomain = effectiveDomain,
            activeMitigations = mitigations,
            limitationNote = LIMITATION_NOTE
        )
    }
}
