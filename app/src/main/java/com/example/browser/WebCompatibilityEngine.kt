package com.example.browser

import com.example.data.db.SiteDesktopPreferenceEntity

import com.example.security.AntiFingerprintingEngine

enum class WebCompatibilityProfile(
    val label: String,
    val shortLabel: String,
    val description: String
) {
    DEFAULT(
        label = "Default (Profile / Global)",
        shortLabel = "Default",
        description = "Follows your active profile and global Mobile or Desktop preference."
    ),
    MOBILE(
        label = "Mobile Standard",
        shortLabel = "Mobile",
        description = "Standard Android WebView mobile user-agent and responsive viewport."
    ),
    DESKTOP(
        label = "Desktop Linux Chrome",
        shortLabel = "Desktop",
        description = "Requests desktop site layout with wide viewport and Linux Chrome user-agent."
    ),
    ANDROID_LEGACY_COMPAT(
        label = "Mobile Compatibility UA",
        shortLabel = "Compat Mobile",
        description = "Compatible Android Chrome mobile user-agent for sites rejecting newer UA tokens."
    ),
    MOBILE_WIDE_VIEWPORT(
        label = "Mobile + Wide Viewport",
        shortLabel = "Wide Mobile",
        description = "Keeps mobile user-agent while enabling wide viewport and overview scaling."
    );

    companion object {
        fun fromStored(raw: String?, fallbackDesktop: Boolean): WebCompatibilityProfile {
            val parsed = raw?.trim()?.takeIf { it.isNotBlank() }?.let { key ->
                runCatching { valueOf(key) }.getOrNull()
            }
            if (parsed != null && parsed != DEFAULT) return parsed
            return if (fallbackDesktop) DESKTOP else MOBILE
        }
    }
}

data class ResolvedSiteCompatibility(
    val domain: String,
    val profile: WebCompatibilityProfile,
    val isDesktopLayout: Boolean,
    val useWideViewPort: Boolean,
    val loadWithOverviewMode: Boolean,
    val forceZoom: Boolean,
    val applyViewportShim: Boolean,
    val hasSavedSiteRule: Boolean,
    val isTabOverrideActive: Boolean,
    val antiFingerprintException: Boolean = false
) {
    fun resolveUserAgent(
        defaultUserAgent: String,
        desktopUserAgent: String,
        legacyAndroidUserAgent: String,
        antiFingerprintingEnabled: Boolean = false
    ): String {
        val effectiveMobileUa = if (antiFingerprintingEnabled && !antiFingerprintException) {
            AntiFingerprintingEngine.buildReducedMobileUserAgent(defaultUserAgent)
        } else {
            defaultUserAgent
        }
        val effectiveDesktopUa = if (antiFingerprintingEnabled && !antiFingerprintException) {
            AntiFingerprintingEngine.buildReducedDesktopUserAgent(defaultUserAgent)
        } else {
            desktopUserAgent
        }
        return when (profile) {
            WebCompatibilityProfile.DESKTOP -> effectiveDesktopUa
            WebCompatibilityProfile.ANDROID_LEGACY_COMPAT -> legacyAndroidUserAgent
            WebCompatibilityProfile.MOBILE,
            WebCompatibilityProfile.MOBILE_WIDE_VIEWPORT -> effectiveMobileUa
            WebCompatibilityProfile.DEFAULT -> if (isDesktopLayout) effectiveDesktopUa else effectiveMobileUa
        }
    }
}

object WebCompatibilityResolver {

    const val LEGACY_ANDROID_USER_AGENT =
        "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"

    /**
     * Targeted, non-global compatibility script applied ONLY on sites where the user explicitly
     * enabled Zoom Override or Viewport Reflow Fix. Never executes globally across unrelated sites.
     */
    fun buildTargetedCompatibilityScript(
        forceZoom: Boolean,
        applyViewportShim: Boolean
    ): String? {
        if (!forceZoom && !applyViewportShim) return null
        return """
            (function(){
              try {
                var head = document.head || document.getElementsByTagName('head')[0];
                if (!head) return;
                var vp = document.querySelector('meta[name="viewport"]');
                if (${applyViewportShim}) {
                  if (!vp) {
                    vp = document.createElement('meta');
                    vp.name = 'viewport';
                    head.appendChild(vp);
                  }
                  vp.content = 'width=device-width, initial-scale=1.0, maximum-scale=5.0, user-scalable=yes';
                } else if (${forceZoom} && vp && vp.content) {
                  var cleaned = vp.content
                    .replace(/user-scalable\s*=\s*(no|0)/gi, 'user-scalable=yes')
                    .replace(/maximum-scale\s*=\s*[0-9.]+/gi, 'maximum-scale=5.0');
                  if (cleaned.indexOf('user-scalable') === -1) cleaned += ', user-scalable=yes';
                  vp.content = cleaned;
                }
                if (${applyViewportShim}) {
                  var styleId = '__nova_compat_shim_style';
                  if (!document.getElementById(styleId)) {
                    var style = document.createElement('style');
                    style.id = styleId;
                    style.textContent = 'html, body { max-width: 100vw !important; overflow-x: auto !important; }';
                    head.appendChild(style);
                  }
                }
              } catch (_) {}
            })();
        """.trimIndent()
    }

    fun resolveForUrl(
        url: String,
        tabDesktopOverride: Boolean?,
        sitePrefsByDomain: Map<String, SiteDesktopPreferenceEntity>,
        defaultDesktopMode: Boolean
    ): ResolvedSiteCompatibility {
        val domain = SmartDesktopResolver.normalizeDomain(url)
        val siteRule = if (domain.isNotBlank()) sitePrefsByDomain[domain] else null

        if (tabDesktopOverride != null) {
            val effectiveProfile = if (tabDesktopOverride) {
                WebCompatibilityProfile.DESKTOP
            } else {
                val savedProfile = siteRule?.let {
                    WebCompatibilityProfile.fromStored(it.compatProfile, it.desktopEnabled)
                }
                if (savedProfile == WebCompatibilityProfile.ANDROID_LEGACY_COMPAT ||
                    savedProfile == WebCompatibilityProfile.MOBILE_WIDE_VIEWPORT
                ) {
                    savedProfile
                } else {
                    WebCompatibilityProfile.MOBILE
                }
            }
            return ResolvedSiteCompatibility(
                domain = domain,
                profile = effectiveProfile,
                isDesktopLayout = tabDesktopOverride,
                useWideViewPort = tabDesktopOverride || effectiveProfile == WebCompatibilityProfile.MOBILE_WIDE_VIEWPORT,
                loadWithOverviewMode = tabDesktopOverride || effectiveProfile == WebCompatibilityProfile.MOBILE_WIDE_VIEWPORT,
                forceZoom = siteRule?.forceZoom ?: false,
                applyViewportShim = siteRule?.applyViewportShim ?: false,
                hasSavedSiteRule = siteRule != null,
                isTabOverrideActive = true,
                antiFingerprintException = siteRule?.antiFingerprintException ?: false
            )
        }

        if (siteRule != null) {
            val resolvedProfile = WebCompatibilityProfile.fromStored(
                raw = siteRule.compatProfile,
                fallbackDesktop = siteRule.desktopEnabled
            )
            val isDesktop = resolvedProfile == WebCompatibilityProfile.DESKTOP
            val wideViewport = isDesktop || resolvedProfile == WebCompatibilityProfile.MOBILE_WIDE_VIEWPORT
            return ResolvedSiteCompatibility(
                domain = domain,
                profile = resolvedProfile,
                isDesktopLayout = isDesktop,
                useWideViewPort = wideViewport,
                loadWithOverviewMode = wideViewport,
                forceZoom = siteRule.forceZoom,
                applyViewportShim = siteRule.applyViewportShim,
                hasSavedSiteRule = true,
                isTabOverrideActive = false,
                antiFingerprintException = siteRule.antiFingerprintException
            )
        }

        val fallbackProfile = if (defaultDesktopMode) {
            WebCompatibilityProfile.DESKTOP
        } else {
            WebCompatibilityProfile.MOBILE
        }
        return ResolvedSiteCompatibility(
            domain = domain,
            profile = fallbackProfile,
            isDesktopLayout = defaultDesktopMode,
            useWideViewPort = defaultDesktopMode,
            loadWithOverviewMode = defaultDesktopMode,
            forceZoom = false,
            applyViewportShim = false,
            hasSavedSiteRule = false,
            isTabOverrideActive = false,
            antiFingerprintException = false
        )
    }
}
