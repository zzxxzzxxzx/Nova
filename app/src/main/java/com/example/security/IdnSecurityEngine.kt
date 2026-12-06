package com.example.security

import java.net.IDN
import java.text.Normalizer
import java.util.Locale

/**
 * Four-tier classification for web navigation and subresource safety:
 * - TRUSTED: Standard ASCII or verified legitimate IDN domain.
 * - UNUSUAL: Legitimate Internationalized Domain Name (e.g. Thai, Arabic, Cyrillic, German umlauts)
 *            Safe to load; displays dual Punycode/Unicode transparency indicator.
 * - SUSPICIOUS: Deceptive homograph attack, mixed incompatible scripts, confusable brand spoofing,
 *               or invisible/bidi override characters. Triggers warning interstitial for main frame,
 *               or blocks subresource silently.
 * - DANGEROUS: Confirmed threat from URLhaus threat feed, Android Safe Browsing, or phishing test suites.
 */
enum class SecurityRiskLevel(val label: String) {
    TRUSTED("Verified Safe"),
    UNUSUAL("Internationalized Domain"),
    SUSPICIOUS("Suspicious Homograph / Deceptive"),
    DANGEROUS("Dangerous / Confirmed Threat")
}

data class IdnAnalysisResult(
    val originalHost: String,
    val unicodeHost: String,
    val isIdn: Boolean,
    val riskLevel: SecurityRiskLevel,
    val detectedScripts: Set<String>,
    val reasons: List<String>,
    val confusableTarget: String? = null
)

object IdnSecurityEngine {

    // High-value protected brands commonly targeted by IDN homograph spoofing
    private val PROTECTED_TARGET_BRANDS = setOf(
        "google", "apple", "paypal", "microsoft", "amazon", "facebook", "meta",
        "netflix", "chase", "wellsfargo", "bankofamerica", "binance", "coinbase",
        "twitter", "x", "instagram", "github", "gitlab", "wikipedia", "yahoo",
        "youtube", "adobe", "ebay", "linkedin", "walmart", "openai", "gemini",
        "android", "steam", "discord", "telegram", "whatsapp", "dropbox",
        "spotify", "reddit", "tiktok", "roblox", "target", "usps", "fedex", "ups",
        "irs", "gov", "cloudflare", "kraken", "icloud", "outlook", "gmail"
    )

    // Confusable homoglyph mapping: lookalike Cyrillic, Greek, Armenian, and Cherokee to Latin
    private val SKELETON_MAP: Map<Int, String> = buildMap {
        // Cyrillic lookalikes
        put(0x0430, "a"); put(0x0410, "a") // а, А
        put(0x0441, "c"); put(0x0421, "c") // с, С
        put(0x0435, "e"); put(0x0415, "e") // е, Е
        put(0x043E, "o"); put(0x041E, "o") // о, О
        put(0x0440, "p"); put(0x0420, "p") // р, Р
        put(0x0445, "x"); put(0x0425, "x") // х, Х
        put(0x0443, "y"); put(0x0423, "y") // у, У
        put(0x0456, "i"); put(0x0406, "i") // і, І
        put(0x0458, "j"); put(0x0408, "j") // ј, Ј
        put(0x0455, "s"); put(0x0405, "s") // ѕ, Ѕ
        put(0x0501, "d"); put(0x0500, "d") // ԁ, Ԁ
        put(0x051B, "q"); put(0x051A, "q") // ԛ, Ԛ
        put(0x051D, "w"); put(0x051C, "w") // ԝ, Ԝ
        put(0x043F, "n") // п
        put(0x0433, "r") // г
        put(0x0432, "b") // в
        put(0x043C, "m") // м
        put(0x0442, "t") // т
        put(0x043D, "h") // н
        put(0x044C, "b") // ь
        put(0x0437, "3") // з
        put(0x0431, "6") // б
        put(0x0448, "w") // ш
        put(0x04CF, "l"); put(0x04C0, "l") // ӏ, Ӏ (palochka)

        // Latin extended / symbol lookalikes
        put(0x0131, "i") // ı (dotless i)
        put(0x2113, "l") // ℓ (script small l)

        // Greek lookalikes
        put(0x03B1, "a"); put(0x0391, "a") // α, Α
        put(0x03B2, "b"); put(0x0392, "b") // β, Β
        put(0x03B5, "e"); put(0x0395, "e") // ε, Ε
        put(0x03B9, "i"); put(0x0399, "i") // ι, Ι
        put(0x03BA, "k"); put(0x039A, "k") // κ, Κ
        put(0x03BD, "v"); put(0x039D, "v") // ν, Ν
        put(0x03BF, "o"); put(0x039F, "o") // ο, Ο
        put(0x03C1, "p"); put(0x03A1, "p") // ρ, Ρ
        put(0x03C4, "t"); put(0x03A4, "t") // τ, Τ
        put(0x03C5, "u"); put(0x03A5, "u") // υ, Υ
        put(0x03C7, "x"); put(0x03A7, "x") // χ, Χ

        // Armenian lookalikes
        put(0x0585, "o") // օ
        put(0x0566, "q") // զ
        put(0x0570, "h") // հ
        put(0x0578, "n") // ո
        put(0x057D, "u") // ս

        // Cherokee lookalikes
        put(0x13AA, "a") // Ꭺ
        put(0x13B3, "w") // Ꮃ
        put(0x13A9, "y") // Ꭹ
    }

    /**
     * Inspects a domain host string (which may be ASCII, Punycode 'xn--', or raw Unicode).
     * Distinguishes legitimate internationalized domains (e.g. Thai, Arabic, Devanagari, Japanese)
     * from deceptive IDN homograph attacks.
     */
    fun analyzeHost(rawHost: String): IdnAnalysisResult {
        val host = rawHost.trim().lowercase(Locale.ROOT).trimEnd('.')
        if (host.isBlank()) {
            return IdnAnalysisResult(
                originalHost = rawHost,
                unicodeHost = "",
                isIdn = false,
                riskLevel = SecurityRiskLevel.TRUSTED,
                detectedScripts = emptySet(),
                reasons = emptyList()
            )
        }

        // 1. Safe IDNA Decoding
        val isPunycodeEncoded = host.startsWith("xn--") || host.contains(".xn--")
        val decodedUnicode = try {
            IDN.toUnicode(host, IDN.ALLOW_UNASSIGNED)
        } catch (e: Exception) {
            return IdnAnalysisResult(
                originalHost = host,
                unicodeHost = host,
                isIdn = isPunycodeEncoded,
                riskLevel = SecurityRiskLevel.SUSPICIOUS,
                detectedScripts = emptySet(),
                reasons = listOf("Malformed Punycode domain encoding.")
            )
        }
        if (isPunycodeEncoded && decodedUnicode.split('.').any { it.startsWith("xn--") }) {
            return IdnAnalysisResult(
                originalHost = host,
                unicodeHost = decodedUnicode,
                isIdn = true,
                riskLevel = SecurityRiskLevel.SUSPICIOUS,
                detectedScripts = emptySet(),
                reasons = listOf("Malformed Punycode domain encoding.")
            )
        }

        // 2. Unicode Normalization (NFC & NFKC check)
        val normalizedNfc = Normalizer.normalize(decodedUnicode, Normalizer.Form.NFC)
        val normalizedNfkc = Normalizer.normalize(decodedUnicode, Normalizer.Form.NFKC)

        val isIdn = isPunycodeEncoded || hasNonAscii(normalizedNfc)

        // If purely ASCII without any punycode prefix, return TRUSTED immediately
        if (!isIdn && !isPunycodeEncoded) {
            return IdnAnalysisResult(
                originalHost = host,
                unicodeHost = host,
                isIdn = false,
                riskLevel = SecurityRiskLevel.TRUSTED,
                detectedScripts = setOf("LATIN"),
                reasons = emptyList()
            )
        }

        val reasons = mutableListOf<String>()
        val detectedScripts = mutableSetOf<String>()
        var isSuspicious = false
        var confusableMatchedBrand: String? = null

        // 3. Invisible / Bidi / Formatting character checks
        if (hasInvisibleOrBidiChars(decodedUnicode) || hasInvisibleOrBidiChars(normalizedNfc)) {
            isSuspicious = true
            reasons.add("Domain contains invisible, bidirectional override, or zero-width characters.")
        }

        // 4. NFKC Expansion anomaly check (e.g. fullwidth characters or ligature expansion)
        if (normalizedNfc != normalizedNfkc) {
            // Check if NFKC changed code point count significantly (e.g. ligatures or fullwidth)
            if (hasFullwidthOrCompatibilityChars(normalizedNfc)) {
                isSuspicious = true
                reasons.add("Domain contains fullwidth or compatibility character transforms.")
            }
        }

        // 5. Per-label script analysis
        val labels = normalizedNfc.split('.')
        for ((index, label) in labels.withIndex()) {
            if (label.isBlank()) continue
            // TLD is often purely ASCII (e.g. .com, .de, or an IDN TLD like .рф, .ไทย)
            val isTld = (index == labels.lastIndex)

            val labelScripts = extractScripts(label)
            detectedScripts.addAll(labelScripts.map { it.name })

            // Script mixing detection
            val nonCommonScripts = labelScripts.filter {
                it != Character.UnicodeScript.COMMON && it != Character.UnicodeScript.INHERITED
            }.toSet()

            if (nonCommonScripts.size > 1) {
                // Check if it is an allowed multi-script language (e.g. Japanese Kanji + Kana, Korean Hangul + Han)
                val isPermittedMultiScript = isPermittedScriptCombination(nonCommonScripts)
                if (!isPermittedMultiScript) {
                    isSuspicious = true
                    val scriptNames = nonCommonScripts.joinToString(", ") { it.name }
                    reasons.add("Label '$label' mixes incompatible scripts ($scriptNames), typical of homograph spoofing.")
                }
            }

            // 6. Confusable Skeleton Brand Check (Targeting high-value brands)
            val skeleton = toSkeleton(label)
            if (skeleton in PROTECTED_TARGET_BRANDS) {
                // If the skeleton matches a protected brand, but the label is NOT identical ASCII to that brand,
                // or if it appears on a non-official TLD/structure, flag as confusable homograph spoofing
                val isPlainAsciiBrand = label.equals(skeleton, ignoreCase = true)
                if (!isPlainAsciiBrand || labelScripts.any { it != Character.UnicodeScript.LATIN && it != Character.UnicodeScript.COMMON }) {
                    isSuspicious = true
                    confusableMatchedBrand = skeleton
                    reasons.add("Homograph spoofing detected: Domain label mimics protected brand '$skeleton' using lookalike characters.")
                }
            }
        }

        // 7. Verify round-trip IDNA ASCII conversion to prevent spoofing bypasses
        try {
            val roundTripAscii = IDN.toASCII(normalizedNfc, IDN.USE_STD3_ASCII_RULES)
            val roundTripUnicode = IDN.toUnicode(roundTripAscii, IDN.USE_STD3_ASCII_RULES)
            if (!roundTripUnicode.equals(normalizedNfc, ignoreCase = true)) {
                isSuspicious = true
                reasons.add("IDNA round-trip canonical validation failed.")
            }
        } catch (e: Exception) {
            isSuspicious = true
            reasons.add("Domain cannot be canonically encoded to ASCII (${e.localizedMessage ?: "invalid"}).")
        }

        val riskLevel = when {
            isSuspicious -> SecurityRiskLevel.SUSPICIOUS
            isIdn -> SecurityRiskLevel.UNUSUAL // Legitimate internationalized domain (e.g. Thai, German, Arabic)
            else -> SecurityRiskLevel.TRUSTED
        }

        return IdnAnalysisResult(
            originalHost = host,
            unicodeHost = normalizedNfc,
            isIdn = isIdn,
            riskLevel = riskLevel,
            detectedScripts = detectedScripts,
            reasons = reasons,
            confusableTarget = confusableMatchedBrand
        )
    }

    /**
     * Generates a confusable skeleton of a label by translating Cyrillic/Greek/Armenian lookalikes
     * to Latin characters.
     */
    fun toSkeleton(text: String): String {
        val sb = StringBuilder()
        var offset = 0
        while (offset < text.length) {
            val cp = text.codePointAt(offset)
            val mapped = SKELETON_MAP[cp]
            if (mapped != null) {
                sb.append(mapped)
            } else {
                sb.appendCodePoint(cp)
            }
            offset += Character.charCount(cp)
        }
        return sb.toString().lowercase(Locale.ROOT)
    }

    private fun extractScripts(text: String): Set<Character.UnicodeScript> {
        val scripts = mutableSetOf<Character.UnicodeScript>()
        var offset = 0
        while (offset < text.length) {
            val cp = text.codePointAt(offset)
            val script = Character.UnicodeScript.of(cp)
            scripts.add(script)
            offset += Character.charCount(cp)
        }
        return scripts
    }

    private fun isPermittedScriptCombination(scripts: Set<Character.UnicodeScript>): Boolean {
        // Japanese: Han + Hiragana + Katakana
        val japanese = setOf(
            Character.UnicodeScript.HAN,
            Character.UnicodeScript.HIRAGANA,
            Character.UnicodeScript.KATAKANA
        )
        if (scripts.all { it in japanese }) return true

        // Korean: Hangul + Han
        val korean = setOf(
            Character.UnicodeScript.HANGUL,
            Character.UnicodeScript.HAN
        )
        if (scripts.all { it in korean }) return true

        // Chinese: Han + Bopomofo
        val chinese = setOf(
            Character.UnicodeScript.HAN,
            Character.UnicodeScript.BOPOMOFO
        )
        if (scripts.all { it in chinese }) return true

        return false
    }

    private fun hasNonAscii(text: String): Boolean {
        for (i in 0 until text.length) {
            if (text[i].code > 127) return true
        }
        return false
    }

    private fun hasInvisibleOrBidiChars(text: String): Boolean {
        var offset = 0
        while (offset < text.length) {
            val cp = text.codePointAt(offset)
            when (cp) {
                0x00AD, // Soft hyphen
                0x200B, 0x200C, 0x200D, // Zero-width space, non-joiner, joiner
                0x200E, 0x200F, // LTR / RTL marks
                0x2028, 0x2029, // Line/paragraph separator
                in 0x202A..0x202E, // Bidi embedding / override
                in 0x2066..0x2069, // Bidi isolates
                0xFEFF, // BOM / ZWNBSP
                in 0x0000..0x001F,
                in 0x007F..0x009F,
                in 0xFFF0..0xFFFF -> return true
            }
            offset += Character.charCount(cp)
        }
        return false
    }

    private fun hasFullwidthOrCompatibilityChars(text: String): Boolean {
        var offset = 0
        while (offset < text.length) {
            val cp = text.codePointAt(offset)
            // Fullwidth ASCII (FF01..FF5E)
            if (cp in 0xFF01..0xFF5E) return true
            offset += Character.charCount(cp)
        }
        return false
    }
}
