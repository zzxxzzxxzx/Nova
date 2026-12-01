package com.example

import com.example.browser.WebCompatibilityProfile
import com.example.browser.WebCompatibilityResolver
import com.example.data.db.SiteDesktopPreferenceEntity
import com.example.security.AntiFingerprintingEngine
import com.example.security.CookiePrivacyManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase3PrivacySecurityTest {

    @Test
    fun `cookie name parser deduplicates names without exposing values`() {
        val raw = "session_id=secret123; theme=dark; session_id=dup; _ga=GA1.2; bareflag"
        val names = CookiePrivacyManager.parseCookieNames(raw)
        assertEquals(listOf("session_id", "theme", "_ga", "bareflag"), names)
        assertFalse(names.any { it.contains("secret123") })
    }

    @Test
    fun `candidate origins scope strictly to host and www sibling`() {
        assertFalse(CookiePrivacyManager.isSupportedHttpUrl("about:blank"))
        assertFalse(CookiePrivacyManager.isSupportedHttpUrl("nova://home"))
        assertTrue(CookiePrivacyManager.isSupportedHttpUrl("https://www.example.com/path?a=1"))

        val origins = CookiePrivacyManager.buildCandidateOrigins("https://www.example.com/login")
        assertTrue(origins.contains("https://www.example.com/login"))
        assertTrue(origins.contains("https://www.example.com/"))
        assertTrue(origins.contains("http://www.example.com/"))
        assertTrue(origins.contains("https://example.com/"))
        assertTrue(origins.contains("http://example.com/"))
        assertFalse(origins.any { it.contains("other.example.com") })
    }

    @Test
    fun `expiration headers include expired date and secure variants when https`() {
        val httpsHeaders = CookiePrivacyManager.buildExpirationCookieHeaders(
            cookieName = "pref",
            host = "www.example.org",
            isSecureOrigin = true
        )
        assertTrue(httpsHeaders.any { it.startsWith("pref=; Max-Age=0; Expires=Thu, 01 Jan 1970 00:00:00 GMT") })
        assertTrue(httpsHeaders.any { it.contains("Domain=.example.org; Secure") })

        val httpHeaders = CookiePrivacyManager.buildExpirationCookieHeaders(
            cookieName = "pref",
            host = "example.org",
            isSecureOrigin = false
        )
        assertFalse(httpHeaders.any { it.contains("; Secure") })
    }

    @Test
    fun `anti-fingerprinting reduces user agent entropy without faking chrome major`() {
        val rawWebViewUa =
            "Mozilla/5.0 (Linux; Android 15; Pixel 9 Pro Build/AP3A.241005.015; wv) AppleWebKit/537.36 (KHTML, like Gecko) Version/4.0 Chrome/131.0.6778.135 Mobile Safari/537.36"

        val mobileReduced = AntiFingerprintingEngine.buildReducedMobileUserAgent(rawWebViewUa)
        assertEquals(
            "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36",
            mobileReduced
        )
        assertFalse(mobileReduced.contains("Pixel 9 Pro"))
        assertFalse(mobileReduced.contains("; wv"))

        val desktopReduced = AntiFingerprintingEngine.buildReducedDesktopUserAgent(rawWebViewUa)
        assertEquals(
            "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36",
            desktopReduced
        )
    }

    @Test
    fun `anti-fingerprinting status discloses WebView limitations honestly`() {
        val status = AntiFingerprintingEngine.buildStatusSummary(
            globalEnabled = true,
            isSiteExempted = false,
            effectiveDomain = "example.com",
            blockThirdPartyCookies = true,
            isIncognito = false
        )
        assertTrue(status.activeForCurrentSite)
        assertTrue(status.limitationNote.contains("cannot fully block", ignoreCase = true))
        assertTrue(status.activeMitigations.any { it.contains("User-Agent", ignoreCase = true) })
    }

    @Test
    fun `site anti-fingerprinting exception restores standard device user agent`() {
        val rawDeviceUa =
            "Mozilla/5.0 (Linux; Android 15; Pixel 9 Build/XYZ; wv) AppleWebKit/537.36 Chrome/130.0.6723.58 Mobile Safari/537.36"
        val sitePrefs = mapOf(
            "legacybank.com" to SiteDesktopPreferenceEntity(
                domain = "legacybank.com",
                desktopEnabled = false,
                compatProfile = WebCompatibilityProfile.MOBILE.name,
                antiFingerprintException = true
            )
        )

        val exempted = WebCompatibilityResolver.resolveForUrl(
            url = "https://www.legacybank.com/portal",
            tabDesktopOverride = null,
            sitePrefsByDomain = sitePrefs,
            defaultDesktopMode = false
        )
        assertTrue(exempted.antiFingerprintException)
        assertEquals(
            rawDeviceUa,
            exempted.resolveUserAgent(
                defaultUserAgent = rawDeviceUa,
                desktopUserAgent = "DESKTOP_UA",
                legacyAndroidUserAgent = "LEGACY_UA",
                antiFingerprintingEnabled = true
            )
        )

        val protectedSite = WebCompatibilityResolver.resolveForUrl(
            url = "https://news.example.com",
            tabDesktopOverride = null,
            sitePrefsByDomain = sitePrefs,
            defaultDesktopMode = false
        )
        assertFalse(protectedSite.antiFingerprintException)
        assertTrue(
            protectedSite.resolveUserAgent(
                defaultUserAgent = rawDeviceUa,
                desktopUserAgent = "DESKTOP_UA",
                legacyAndroidUserAgent = "LEGACY_UA",
                antiFingerprintingEnabled = true
            ).contains("Android 10; K")
        )
    }
}
