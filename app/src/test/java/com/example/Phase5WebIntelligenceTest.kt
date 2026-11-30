package com.example

import com.example.browser.LinkPreviewFetcher
import com.example.browser.QrCodeGenerator
import com.example.browser.QuickTranslationEngine
import com.example.browser.WebCompatibilityProfile
import com.example.browser.WebCompatibilityResolver
import com.example.data.db.SiteDesktopPreferenceEntity
import com.google.zxing.BinaryBitmap
import com.google.zxing.LuminanceSource
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase5WebIntelligenceTest {

    // --- 1. Website Compatibility Mode ---

    @Test
    fun `web compatibility resolver isolates per-site rules and honors tab overrides`() {
        val siteRules = mapOf(
            "docs.example.com" to SiteDesktopPreferenceEntity(
                domain = "docs.example.com",
                desktopEnabled = true,
                compatProfile = WebCompatibilityProfile.DESKTOP.name,
                forceZoom = true,
                applyViewportShim = false
            ),
            "legacy.example.org" to SiteDesktopPreferenceEntity(
                domain = "legacy.example.org",
                desktopEnabled = false,
                compatProfile = WebCompatibilityProfile.ANDROID_LEGACY_COMPAT.name,
                forceZoom = false,
                applyViewportShim = true
            )
        )

        val desktopSite = WebCompatibilityResolver.resolveForUrl(
            url = "https://www.docs.example.com/guide",
            tabDesktopOverride = null,
            sitePrefsByDomain = siteRules,
            defaultDesktopMode = false
        )
        assertEquals(WebCompatibilityProfile.DESKTOP, desktopSite.profile)
        assertTrue(desktopSite.isDesktopLayout)
        assertTrue(desktopSite.useWideViewPort)
        assertTrue(desktopSite.forceZoom)
        assertFalse(desktopSite.applyViewportShim)
        assertEquals(
            "DESKTOP_UA",
            desktopSite.resolveUserAgent("DEFAULT_UA", "DESKTOP_UA", "LEGACY_UA")
        )

        val legacySite = WebCompatibilityResolver.resolveForUrl(
            url = "https://legacy.example.org/login",
            tabDesktopOverride = null,
            sitePrefsByDomain = siteRules,
            defaultDesktopMode = false
        )
        assertEquals(WebCompatibilityProfile.ANDROID_LEGACY_COMPAT, legacySite.profile)
        assertFalse(legacySite.isDesktopLayout)
        assertTrue(legacySite.applyViewportShim)
        assertEquals(
            "LEGACY_UA",
            legacySite.resolveUserAgent("DEFAULT_UA", "DESKTOP_UA", "LEGACY_UA")
        )

        // Unrelated domain remains untouched at default mobile mode
        val unrelated = WebCompatibilityResolver.resolveForUrl(
            url = "https://news.ycombinator.com",
            tabDesktopOverride = null,
            sitePrefsByDomain = siteRules,
            defaultDesktopMode = false
        )
        assertEquals(WebCompatibilityProfile.MOBILE, unrelated.profile)
        assertFalse(unrelated.isDesktopLayout)
        assertFalse(unrelated.forceZoom)
        assertFalse(unrelated.applyViewportShim)

        // Per-tab override wins over site preference for desktop/mobile
        val tabMobileOverride = WebCompatibilityResolver.resolveForUrl(
            url = "https://docs.example.com/guide",
            tabDesktopOverride = false,
            sitePrefsByDomain = siteRules,
            defaultDesktopMode = false
        )
        assertFalse(tabMobileOverride.isDesktopLayout)
        assertTrue(tabMobileOverride.isTabOverrideActive)
    }

    @Test
    fun `targeted compatibility script only generates when zoom or viewport fix is explicitly enabled`() {
        assertNull(
            WebCompatibilityResolver.buildTargetedCompatibilityScript(
                forceZoom = false,
                applyViewportShim = false
            )
        )
        val zoomScript = WebCompatibilityResolver.buildTargetedCompatibilityScript(
            forceZoom = true,
            applyViewportShim = false
        )
        assertNotNull(zoomScript)
        assertTrue(zoomScript!!.contains("user-scalable=yes"))

        val viewportScript = WebCompatibilityResolver.buildTargetedCompatibilityScript(
            forceZoom = false,
            applyViewportShim = true
        )
        assertNotNull(viewportScript)
        assertTrue(viewportScript!!.contains("__nova_compat_shim_style"))
    }

    // --- 2. Smart Link Preview ---

    @Test
    fun `link preview validator blocks unsafe non-http schemes and binary mime types`() {
        assertTrue(LinkPreviewFetcher.isPreviewableHttpUrl("https://kotlinlang.org/docs"))
        assertTrue(LinkPreviewFetcher.isPreviewableHttpUrl("http://example.com"))
        assertFalse(LinkPreviewFetcher.isPreviewableHttpUrl("javascript:alert(1)"))
        assertFalse(LinkPreviewFetcher.isPreviewableHttpUrl("file:///data/local/tmp/secret.txt"))
        assertFalse(LinkPreviewFetcher.isPreviewableHttpUrl("intent://scan/#Intent;end"))
        assertFalse(LinkPreviewFetcher.isPreviewableHttpUrl("data:text/html,<h1>Hi</h1>"))
        assertFalse(LinkPreviewFetcher.isPreviewableHttpUrl(""))

        assertTrue(LinkPreviewFetcher.isHtmlOrTextMime("text/html"))
        assertTrue(LinkPreviewFetcher.isHtmlOrTextMime("application/xhtml+xml"))
        assertFalse(LinkPreviewFetcher.isHtmlOrTextMime("application/pdf"))
        assertFalse(LinkPreviewFetcher.isHtmlOrTextMime("application/octet-stream"))
        assertFalse(LinkPreviewFetcher.isHtmlOrTextMime("image/png"))
    }

    @Test
    fun `link preview parses html title and meta description safely`() {
        val html = """
            <html>
              <head>
                <title>Kotlin &amp; Compose &#39;Guide&#39;</title>
                <meta name="description" content="Learn &quot;modern&quot; Android UI development." />
              </head>
              <body>Hello</body>
            </html>
        """.trimIndent()
        val parsed = LinkPreviewFetcher.parseHtmlMetadata(html)
        assertEquals("Kotlin & Compose 'Guide'", parsed.title)
        assertEquals("Learn \"modern\" Android UI development.", parsed.description)

        val ogOnlyHtml = """
            <html><head>
              <meta property="og:title" content="NOVA Open Source" />
              <meta property="og:description" content="Fast minimal mobile browser" />
            </head></html>
        """.trimIndent()
        val ogParsed = LinkPreviewFetcher.parseHtmlMetadata(ogOnlyHtml)
        assertEquals("NOVA Open Source", ogParsed.title)
        assertEquals("Fast minimal mobile browser", ogParsed.description)
    }

    // --- 3. Quick Translation Popup ---

    @Test
    fun `quick translation blocks sensitive fields and parses multi-segment responses`() {
        assertTrue(QuickTranslationEngine.isSensitiveFieldMetadata("password", null, null))
        assertTrue(QuickTranslationEngine.isSensitiveFieldMetadata("text", "cc-number", "field1"))
        assertTrue(QuickTranslationEngine.isSensitiveFieldMetadata("text", "one-time-code", "code"))
        assertTrue(QuickTranslationEngine.isSensitiveFieldMetadata("text", "off", "card_cvv"))
        assertFalse(QuickTranslationEngine.isSensitiveFieldMetadata("search", "off", "article_body"))

        val sensitivePayload = QuickTranslationEngine.parseSelectionPayload(
            """{"sensitive":true,"text":"","lang":"en"}"""
        )
        assertTrue(sensitivePayload.isSensitiveField)
        assertEquals("", sensitivePayload.text)

        val longText = "a".repeat(QuickTranslationEngine.MAX_INPUT_CHARS + 200)
        val (clamped, wasTruncated) = QuickTranslationEngine.prepareInputText(longText)
        assertEquals(QuickTranslationEngine.MAX_INPUT_CHARS, clamped.length)
        assertTrue(wasTruncated)

        val sampleApiJson = """
            [[["Hello ", "Hola ", null, null, 1], ["world", "mundo", null, null, 1]], null, "es"]
        """.trimIndent()
        val parsed = QuickTranslationEngine.parseTranslateApiResponse(sampleApiJson)
        assertEquals("Hello world", parsed.translatedText)
        assertEquals("es", parsed.detectedSourceLangCode)
    }

    // --- 4. QR Link Sharing ---

    @Test
    fun `qr code generator validates urls and produces scannable qr matrix round-trip`() {
        assertTrue(QrCodeGenerator.validateShareableUrl("https://developer.android.com/compose").isSuccess)
        assertTrue(QrCodeGenerator.validateShareableUrl("about:blank").isFailure)
        assertTrue(QrCodeGenerator.validateShareableUrl("javascript:void(0)").isFailure)
        assertTrue(QrCodeGenerator.validateShareableUrl("file:///sdcard/test.html").isFailure)
        assertTrue(QrCodeGenerator.validateShareableUrl("https://example.com/" + "x".repeat(2100)).isFailure)

        val targetUrl = "https://github.com/zzxxzzxxzx/Nova"
        val matrixResult = QrCodeGenerator.generateQrMatrix(targetUrl, sizePx = 320, quietZoneModules = 2)
        assertTrue(matrixResult.isSuccess)
        val matrix = matrixResult.getOrThrow()
        assertEquals(320, matrix.width)
        assertEquals(320, matrix.height)

        // Decode generated matrix back using ZXing QRCodeReader to guarantee scannability
        val argbPixels = IntArray(matrix.width * matrix.height) { idx ->
            if (matrix.pixels[idx]) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
        }
        val source: LuminanceSource = RGBLuminanceSource(matrix.width, matrix.height, argbPixels)
        val binaryBitmap = BinaryBitmap(HybridBinarizer(source))
        val decoded = QRCodeReader().decode(binaryBitmap)
        assertEquals(targetUrl, decoded.text)
    }
}
