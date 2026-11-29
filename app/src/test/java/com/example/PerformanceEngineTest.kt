package com.example

import com.example.data.settings.DisplayRefreshMode
import com.example.performance.DisplayTelemetry
import com.example.security.AdBlockerEngine
import com.example.security.BlockCategory
import com.example.security.DetectionSource
import com.example.security.SafeBrowsingChecker
import com.example.security.SecurityCheckStatus
import com.example.security.SecurityRiskLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PerformanceEngineTest {

    @Test
    fun `adBlocker zero-Uri host parser handles ports userinfo www and subdomains`() {
        val engine = AdBlockerEngine()

        assertTrue(engine.isThirdPartyDomain("news.bbc.co.uk", "ads.example.com"))
        assertFalse(engine.isThirdPartyDomain("www.bbc.co.uk", "static.bbc.co.uk"))

        val decision = engine.evaluateRequest(
            requestUrl = "https://user:pass@WWW.DoubleClick.Net:8443/pagead/js/adsbygoogle.js?v=1#frag",
            pageUrl = "https://www.example.com:443/article",
            adBlockerEnabled = true,
            trackerProtectionEnabled = true
        )
        assertTrue(decision.shouldBlock)
        assertEquals(BlockCategory.AD, decision.category)
        assertTrue(decision.isThirdParty)
    }

    @Test
    fun `adBlocker case-insensitive path matching blocks third-party ad paths without lowercase allocation`() {
        val engine = AdBlockerEngine()

        val decision = engine.evaluateRequest(
            requestUrl = "https://cdn.partner-network.example/Assets/AdBanner/Promo.js",
            pageUrl = "https://publisher.example.org/home",
            adBlockerEnabled = true,
            trackerProtectionEnabled = true
        )
        assertTrue(decision.shouldBlock)
        assertEquals(BlockCategory.AD, decision.category)
    }

    @Test
    fun `adBlocker caps domainReports and trims oldest entries`() {
        val engine = AdBlockerEngine()

        for (i in 1..40) {
            engine.evaluateRequest(
                requestUrl = "https://doubleclick.net/ad.js",
                pageUrl = "https://site$i.example.com/page",
                adBlockerEnabled = true,
                trackerProtectionEnabled = true
            )
        }

        assertTrue(
            "Expected domainReports size <= 30, got ${engine.domainReports.value.size}",
            engine.domainReports.value.size <= 30
        )

        engine.trimDomainReports(maxDomains = 5)
        assertEquals(5, engine.domainReports.value.size)
    }

    @Test
    fun `safeBrowsing checkLocalFast short-circuits disabled, non-http, http-only, and local heuristics`() {
        val checker = SafeBrowsingChecker()

        val disabled = checker.checkLocalFast(
            url = "https://example.com",
            safeBrowsingEnabled = false,
            httpsOnlyWarning = true,
            isMainFrame = true
        )
        assertNotNull(disabled)
        assertEquals(SecurityCheckStatus.IDLE, disabled?.status)

        val nonHttp = checker.checkLocalFast(
            url = "about:blank",
            safeBrowsingEnabled = true,
            httpsOnlyWarning = true,
            isMainFrame = true
        )
        assertNotNull(nonHttp)
        assertEquals(SecurityCheckStatus.IDLE, nonHttp?.status)

        val insecureHttp = checker.checkLocalFast(
            url = "http://example.com/news",
            safeBrowsingEnabled = true,
            httpsOnlyWarning = true,
            isMainFrame = true
        )
        assertNotNull(insecureHttp)
        assertEquals(SecurityCheckStatus.WARNING_INSECURE_HTTP, insecureHttp?.status)
        assertEquals(DetectionSource.TLS_INSPECTION, insecureHttp?.source)

        val phishingAt = checker.checkLocalFast(
            url = "https://google.com@evil.example.org/login",
            safeBrowsingEnabled = true,
            httpsOnlyWarning = false,
            isMainFrame = true
        )
        assertNotNull(phishingAt)
        assertEquals(SecurityCheckStatus.WARNING_MALICIOUS, phishingAt?.status)
        assertEquals(SecurityRiskLevel.DANGEROUS, phishingAt?.riskLevel)

        val rawIpLogin = checker.checkLocalFast(
            url = "https://192.168.1.44/bank/login",
            safeBrowsingEnabled = true,
            httpsOnlyWarning = false,
            isMainFrame = true
        )
        assertNotNull(rawIpLogin)
        assertEquals(SecurityCheckStatus.WARNING_MALICIOUS, rawIpLogin?.status)

        // Normal clean HTTPS page without warm cache should return null so caller performs async URLhaus check
        val needsRemote = checker.checkLocalFast(
            url = "https://developer.android.com/kotlin",
            safeBrowsingEnabled = true,
            httpsOnlyWarning = true,
            isMainFrame = true
        )
        assertNull(needsRemote)
    }

    @Test
    fun `safeBrowsing trimCache enforces entry budget`() {
        val checker = SafeBrowsingChecker()
        for (i in 1..10) {
            checker.evaluateSubresource(
                requestUrl = "https://198.51.100.$i/login.js",
                pageUrl = "https://publisher.example.com",
                safeBrowsingEnabled = true
            )
        }
        assertEquals(10, checker.cacheSize())

        checker.trimCache(maxEntries = 3)
        assertEquals(3, checker.cacheSize())

        checker.trimCache(maxEntries = 0)
        assertEquals(0, checker.cacheSize())
    }

    @Test
    fun `displayTelemetry computes available refresh modes accurately`() {
        val sixtyHz = DisplayTelemetry(
            maxSupportedRefreshRateHz = 60f,
            supportedRefreshRatesHz = listOf(60),
            frameMetricsSupported = true
        )
        assertFalse(sixtyHz.supportsHighRefreshRate)
        assertEquals(
            listOf(DisplayRefreshMode.SYSTEM_DEFAULT, DisplayRefreshMode.STANDARD_60),
            sixtyHz.availableRefreshModes
        )

        val adaptive120Hz = DisplayTelemetry(
            maxSupportedRefreshRateHz = 120f,
            supportedRefreshRatesHz = listOf(60, 90, 120),
            frameMetricsSupported = true
        )
        assertTrue(adaptive120Hz.supportsHighRefreshRate)
        assertTrue(adaptive120Hz.has90Hz)
        assertTrue(adaptive120Hz.has120Hz)
        assertEquals(
            listOf(
                DisplayRefreshMode.SYSTEM_DEFAULT,
                DisplayRefreshMode.STANDARD_60,
                DisplayRefreshMode.HIGH_90,
                DisplayRefreshMode.ULTRA_120,
                DisplayRefreshMode.MAXIMUM
            ),
            adaptive120Hz.availableRefreshModes
        )
    }
}
