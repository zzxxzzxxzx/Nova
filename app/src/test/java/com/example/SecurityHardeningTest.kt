package com.example

import com.example.security.AppLockManager
import com.example.security.DetectionSource
import com.example.security.SafeBrowsingChecker
import com.example.security.SecurityCheckStatus
import com.example.security.SecurityRiskLevel
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.MessageDigest

class SecurityHardeningTest {

    @Test
    fun `safe browsing skips remote lookup and shared cache in incognito mode`() = runTest {
        val checker = SafeBrowsingChecker()
        val result = checker.checkUrl(
            url = "https://example.com/private?secret=token123",
            safeBrowsingEnabled = true,
            isMainFrame = true,
            isIncognito = true
        )
        assertEquals(SecurityCheckStatus.UNVERIFIED_OFFLINE, result.status)
        assertEquals(DetectionSource.LOCAL_HEURISTIC, result.source)
        assertTrue(result.reason.orEmpty().contains("Private", ignoreCase = true))
        assertEquals(0, checker.cacheSize())
    }

    @Test
    fun `safe browsing still enforces local heuristics in incognito mode`() = runTest {
        val checker = SafeBrowsingChecker()
        val result = checker.checkUrl(
            url = "https://testsafebrowsing.appspot.com/s/phishing.html",
            safeBrowsingEnabled = true,
            isMainFrame = true,
            isIncognito = true
        )
        assertEquals(SecurityCheckStatus.WARNING_MALICIOUS, result.status)
        assertEquals(SecurityRiskLevel.DANGEROUS, result.riskLevel)
        assertEquals(0, checker.cacheSize())
    }

    @Test
    fun `safe browsing incognito subresource does not write to shared cache`() {
        val checker = SafeBrowsingChecker()
        val sub = checker.evaluateSubresource(
            requestUrl = "https://testsafebrowsing.appspot.com/s/malware.js",
            pageUrl = "https://example.org",
            safeBrowsingEnabled = true,
            isIncognito = true
        )
        assertEquals(SecurityRiskLevel.DANGEROUS, sub.riskLevel)
        assertEquals(0, checker.cacheSize())
    }

    @Test
    fun `pin attempt limiter enforces exponential lockout and resets on success`() {
        var now = 1_000L
        val limiter = AppLockManager.PinAttemptLimiter(
            maxFreeAttempts = 3,
            baseLockoutMs = 10_000L,
            maxLockoutMs = 30_000L,
            clockMs = { now }
        )

        assertEquals(0L, limiter.recordFailure())
        assertEquals(0L, limiter.recordFailure())
        assertEquals(10_000L, limiter.recordFailure())
        assertTrue(limiter.isLockedOut())
        assertEquals(10_000L, limiter.remainingLockoutMs())

        now += 10_000L
        assertFalse(limiter.isLockedOut())

        assertEquals(20_000L, limiter.recordFailure())
        now += 20_000L
        assertEquals(30_000L, limiter.recordFailure()) // capped at maxLockoutMs
        assertEquals(30_000L, limiter.recordFailure())

        limiter.recordSuccess()
        assertFalse(limiter.isLockedOut())
        assertEquals(0, limiter.currentFailedAttempts())
    }

    @Test
    fun `needsRehash identifies legacy static salt hashes and verifyPinAsync works`() = runTest {
        val pin = "4826"
        val pbkdf2Hash = AppLockManager.hashPin(pin)
        assertFalse(AppLockManager.needsRehash(pbkdf2Hash))
        assertTrue(AppLockManager.verifyPinAsync(pin, pbkdf2Hash))
        assertFalse(AppLockManager.verifyPinAsync("0000", pbkdf2Hash))

        val legacyHash = MessageDigest.getInstance("SHA-256")
            .digest(("nova_browser_lock_v1_" + pin).toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        assertTrue(AppLockManager.needsRehash(legacyHash))
        assertTrue(AppLockManager.verifyPinAsync(pin, legacyHash))
    }
}
