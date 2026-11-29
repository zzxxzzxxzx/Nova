package com.example

import com.example.security.IdnSecurityEngine
import com.example.security.SafeBrowsingChecker
import com.example.security.SecurityCheckStatus
import com.example.security.SecurityRiskLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IdnSecurityEngineTest {

    @Test
    fun `standard ascii domain is trusted and not idn`() {
        val result = IdnSecurityEngine.analyzeHost("google.com")
        assertEquals(SecurityRiskLevel.TRUSTED, result.riskLevel)
        assertFalse(result.isIdn)
        assertEquals("google.com", result.unicodeHost)
        assertTrue(result.reasons.isEmpty())
    }

    @Test
    fun `legitimate thai punycode domain is correctly decoded and not blocked`() {
        // xn--5-7wf9a3c4b3bt8f0cya.com decodes to Thai: เย็ดหีจ้า5.com
        val punycodeHost = "xn--5-7wf9a3c4b3bt8f0cya.com"
        val result = IdnSecurityEngine.analyzeHost(punycodeHost)

        assertTrue(result.isIdn)
        assertEquals("เย็ดหีจ้า5.com", result.unicodeHost)
        // Legitimate internationalized domain must NEVER be classified as SUSPICIOUS or DANGEROUS
        assertNotEquals(SecurityRiskLevel.SUSPICIOUS, result.riskLevel)
        assertNotEquals(SecurityRiskLevel.DANGEROUS, result.riskLevel)
        assertEquals(SecurityRiskLevel.UNUSUAL, result.riskLevel)
        assertTrue(result.detectedScripts.contains("THAI"))
    }

    @Test
    fun `legitimate german umlaut domain is allowed without warning`() {
        val result = IdnSecurityEngine.analyzeHost("münchen.de")
        assertTrue(result.isIdn)
        assertEquals("münchen.de", result.unicodeHost)
        assertNotEquals(SecurityRiskLevel.SUSPICIOUS, result.riskLevel)
        assertEquals(SecurityRiskLevel.UNUSUAL, result.riskLevel)
    }

    @Test
    fun `legitimate cyrillic single-script domain is allowed`() {
        // президент.рф -> xn--d1abbgf6aiiy.xn--p1ai
        val result = IdnSecurityEngine.analyzeHost("xn--d1abbgf6aiiy.xn--p1ai")
        assertTrue(result.isIdn)
        assertEquals("президент.рф", result.unicodeHost)
        assertNotEquals(SecurityRiskLevel.SUSPICIOUS, result.riskLevel)
        assertEquals(SecurityRiskLevel.UNUSUAL, result.riskLevel)
    }

    @Test
    fun `legitimate japanese multi-script domain is allowed`() {
        val result = IdnSecurityEngine.analyzeHost("日本語.jp")
        assertTrue(result.isIdn)
        assertNotEquals(SecurityRiskLevel.SUSPICIOUS, result.riskLevel)
        assertEquals(SecurityRiskLevel.UNUSUAL, result.riskLevel)
    }

    @Test
    fun `mixed latin and cyrillic homograph spoof is flagged as suspicious`() {
        // 'pаypal.com' where 'а' is Cyrillic small letter a (U+0430)
        val mixedCyrillicA = "p\u0430ypal.com"
        val result = IdnSecurityEngine.analyzeHost(mixedCyrillicA)

        assertTrue(result.isIdn)
        assertEquals(SecurityRiskLevel.SUSPICIOUS, result.riskLevel)
        assertTrue(result.reasons.any { it.contains("homograph", ignoreCase = true) || it.contains("mixes", ignoreCase = true) })
    }

    @Test
    fun `mixed latin and cyrillic google spoof is flagged as suspicious`() {
        // 'gооgle.com' where 'о' is Cyrillic small letter o (U+043E)
        val spoofGoogle = "g\u043E\u043Egle.com"
        val result = IdnSecurityEngine.analyzeHost(spoofGoogle)

        assertTrue(result.isIdn)
        assertEquals(SecurityRiskLevel.SUSPICIOUS, result.riskLevel)
        assertEquals("google", result.confusableTarget)
    }

    @Test
    fun `whole script cyrillic homograph targeting protected brand is flagged`() {
        // All Cyrillic: р (U+0440), а (U+0430), у (U+0443), р (U+0440), а (U+0430), ӏ (U+04CF)
        val cyrillicPaypal = "\u0440\u0430\u0443\u0440\u0430\u04CF.com"
        val result = IdnSecurityEngine.analyzeHost(cyrillicPaypal)

        assertTrue(result.isIdn)
        assertEquals(SecurityRiskLevel.SUSPICIOUS, result.riskLevel)
        assertEquals("paypal", result.confusableTarget)
    }

    @Test
    fun `invisible zero width character injection is flagged as suspicious`() {
        // 'goo\u200Bgle.com' containing zero-width space
        val invisibleHost = "goo\u200Bgle.com"
        val result = IdnSecurityEngine.analyzeHost(invisibleHost)

        assertEquals(SecurityRiskLevel.SUSPICIOUS, result.riskLevel)
        assertTrue(result.reasons.any { it.contains("invisible", ignoreCase = true) || it.contains("zero-width", ignoreCase = true) })
    }

    @Test
    fun `malformed punycode does not crash and is handled safely`() {
        val malformedHost = "xn--invalid-characters$$$"
        val result = IdnSecurityEngine.analyzeHost(malformedHost)

        assertEquals(SecurityRiskLevel.SUSPICIOUS, result.riskLevel)
        assertTrue(result.reasons.any { it.contains("malformed", ignoreCase = true) || it.contains("cannot", ignoreCase = true) })
    }

    @Test
    fun `subresource evaluation allows legitimate idn image without page blocking`() {
        val checker = SafeBrowsingChecker()
        val thaiImageUrl = "https://xn--5-7wf9a3c4b3bt8f0cya.com/wp-content/uploads/2026/06/1-8.png"

        val subresourceResult = checker.evaluateSubresource(
            requestUrl = thaiImageUrl,
            pageUrl = "https://example.com/gallery",
            safeBrowsingEnabled = true
        )

        assertTrue(subresourceResult.isSubresource)
        assertTrue(subresourceResult.isIdn)
        assertEquals("เย็ดหีจ้า5.com", subresourceResult.decodedUnicodeHost)
        // Must NOT be MALICIOUS
        assertNotEquals(SecurityCheckStatus.WARNING_MALICIOUS, subresourceResult.status)
        assertEquals(SecurityCheckStatus.VERIFIED_SAFE, subresourceResult.status)
        assertEquals(SecurityRiskLevel.UNUSUAL, subresourceResult.riskLevel)
    }

    @Test
    fun `subresource evaluation blocks suspicious homograph script`() {
        val checker = SafeBrowsingChecker()
        val suspiciousScriptUrl = "https://p\u0430ypal-secure.com/analytics.js"

        val subresourceResult = checker.evaluateSubresource(
            requestUrl = suspiciousScriptUrl,
            pageUrl = "https://example.com",
            safeBrowsingEnabled = true
        )

        assertTrue(subresourceResult.isSubresource)
        assertEquals(SecurityRiskLevel.SUSPICIOUS, subresourceResult.riskLevel)
        assertEquals(SecurityCheckStatus.WARNING_MALICIOUS, subresourceResult.status)
    }
}
