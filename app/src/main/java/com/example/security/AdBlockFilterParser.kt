package com.example.security

import java.util.Locale

enum class AdBlockFilterKind {
    ADS,
    TRACKERS
}

enum class AdBlockResourceType {
    DOCUMENT,
    SCRIPT,
    IMAGE,
    STYLESHEET,
    OBJECT,
    XMLHTTPREQUEST,
    FONT,
    MEDIA,
    SUBDOCUMENT,
    WEBSOCKET,
    OTHER
}

data class ParsedAdBlockRule(
    val pattern: CompiledUrlPattern,
    val exception: Boolean,
    val includedTypes: Set<AdBlockResourceType>,
    val excludedTypes: Set<AdBlockResourceType>,
    val thirdParty: Boolean?,
    val includedDomains: Set<String>,
    val excludedDomains: Set<String>,
    val kind: AdBlockFilterKind
) {
    fun matches(
        url: String,
        requestHost: String,
        pageHost: String?,
        isThirdParty: Boolean,
        resourceType: AdBlockResourceType
    ): Boolean {
        if (!pattern.matches(url, requestHost)) return false
        if (includedTypes.isNotEmpty() && resourceType !in includedTypes) return false
        if (resourceType in excludedTypes) return false
        if (thirdParty != null && isThirdParty != thirdParty) return false
        if (pageHost != null) {
            if (includedDomains.isNotEmpty() && includedDomains.none { matchesDomain(pageHost, it) }) return false
            if (excludedDomains.any { matchesDomain(pageHost, it) }) return false
        } else if (includedDomains.isNotEmpty()) {
            return false
        }
        return true
    }

    private fun matchesDomain(host: String, domain: String): Boolean =
        host == domain || host.endsWith(".$domain")
}

class CompiledUrlPattern private constructor(
    private val tokens: List<Token>,
    private val anchoredAtStart: Boolean,
    private val anchoredAtEnd: Boolean,
    val domainAnchor: String?
) {
    fun matches(url: String, requestHost: String?): Boolean {
        val normalizedUrl = url.lowercase(Locale.ROOT)
        if (domainAnchor != null) {
            val host = requestHost?.lowercase(Locale.ROOT) ?: return false
            if (host != domainAnchor && !host.endsWith(".$domainAnchor")) return false
            val schemeEnd = normalizedUrl.indexOf("://")
            if (schemeEnd < 0) return false
            val authorityStart = schemeEnd + 3
            val authorityEnd = normalizedUrl.indexOfAny(DELIMITERS, authorityStart)
                .let { if (it < 0) normalizedUrl.length else it }
            val authority = normalizedUrl.substring(authorityStart, authorityEnd)
            val hostPortStart = authority.lastIndexOf('@') + 1
            val hostPort = authority.substring(hostPortStart)
            val hostLength = if (hostPort.startsWith('[')) {
                hostPort.indexOf(']').let { if (it < 0) hostPort.length else it + 1 }
            } else {
                hostPort.indexOf(':').let { if (it < 0) hostPort.length else it }
            }
            val suffixStart = authorityStart + hostPortStart + hostLength
            return matchesTokens(normalizedUrl.substring(suffixStart), implicitPrefix = false)
        }
        return matchesTokens(normalizedUrl, implicitPrefix = !anchoredAtStart)
    }

    private fun matchesTokens(value: String, implicitPrefix: Boolean): Boolean {
        val input = value
        var current = BooleanArray(input.length + 1)
        if (implicitPrefix) {
            current.fill(true)
        } else {
            current[0] = true
        }
        for (token in tokens) {
            val next = BooleanArray(input.length + 1)
            when (token) {
                Token.Star -> {
                    for (index in current.indices) {
                        if (current[index]) next[index] = true
                        if (index > 0 && next[index - 1]) next[index] = true
                    }
                }
                Token.Separator -> {
                    for (index in current.indices) {
                        if (!current[index]) continue
                        if (index == input.length) next[index] = true
                        else if (isSeparator(input[index])) next[index + 1] = true
                    }
                }
                is Token.Literal -> {
                    val literal = token.value
                    for (index in 0..input.length - literal.length) {
                        if (current[index] && input.regionMatches(index, literal, 0, literal.length, ignoreCase = true)) {
                            next[index + literal.length] = true
                        }
                    }
                }
            }
            current = next
        }
        return if (anchoredAtEnd) current[input.length] else current.any { it }
    }

    private fun isSeparator(char: Char): Boolean =
        !(char.isLetterOrDigit() || char == '_' || char == '.' || char == '%' || char == '-')

    private sealed interface Token {
        data object Star : Token
        data object Separator : Token
        data class Literal(val value: String) : Token
    }

    companion object {
        private val DELIMITERS = charArrayOf('/', '?', '#')

        fun compile(rawPattern: String): CompiledUrlPattern? {
            if (rawPattern.isEmpty() || rawPattern.length > AdBlockFilterParser.MAX_PATTERN_LENGTH) return null
            val domainAnchored = rawPattern.startsWith("||")
            val startAnchored = rawPattern.startsWith('|') && !domainAnchored
            val endAnchored = rawPattern.endsWith('|')
            val body = when {
                domainAnchored -> rawPattern.substring(2)
                startAnchored -> rawPattern.substring(1)
                else -> rawPattern
            }.let { if (endAnchored) it.dropLast(1) else it }

            var domainAnchor: String? = null
            val patternBody: String
            if (domainAnchored) {
                val hostEnd = body.indexOfFirst { it == '/' || it == '?' || it == '#' || it == '^' || it == '*' }
                    .let { if (it < 0) body.length else it }
                val host = body.substring(0, hostEnd).trimEnd('.').lowercase(Locale.ROOT)
                if (!DOMAIN_PATTERN.matches(host)) return null
                domainAnchor = host
                patternBody = body.substring(hostEnd)
            } else {
                patternBody = body
            }

            val tokens = ArrayList<Token>()
            val literal = StringBuilder()
            fun flushLiteral() {
                if (literal.isNotEmpty()) {
                    tokens += Token.Literal(literal.toString().lowercase(Locale.ROOT))
                    literal.clear()
                }
            }
            for (char in patternBody) {
                when (char) {
                    '*' -> {
                        flushLiteral()
                        if (tokens.lastOrNull() != Token.Star) tokens += Token.Star
                    }
                    '^' -> {
                        flushLiteral()
                        tokens += Token.Separator
                    }
                    else -> literal.append(char)
                }
            }
            flushLiteral()
            return CompiledUrlPattern(tokens, startAnchored || domainAnchored, endAnchored, domainAnchor)
        }

        private val DOMAIN_PATTERN = Regex("^(?:[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\\.)*[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?$")
    }
}

data class ParsedAdBlockFilterList(
    val id: String,
    val kind: AdBlockFilterKind,
    val rules: List<ParsedAdBlockRule>,
    val unsupportedLineCount: Int,
    val sourceUrl: String? = null
) {
    private data class RuleIndex(
        val domainBuckets: Map<String, List<ParsedAdBlockRule>>,
        val genericRules: List<ParsedAdBlockRule>
    )

    private val blockIndex = createIndex(exception = false)
    private val exceptionIndex = createIndex(exception = true)

    fun candidateRules(requestHost: String, exception: Boolean): Sequence<ParsedAdBlockRule> = sequence {
        val index = if (exception) exceptionIndex else blockIndex
        var host = requestHost
        while (host.isNotEmpty()) {
            yieldAll(index.domainBuckets[host].orEmpty())
            val dot = host.indexOf('.')
            if (dot < 0) break
            host = host.substring(dot + 1)
        }
        yieldAll(index.genericRules)
    }

    private fun createIndex(exception: Boolean): RuleIndex {
        val selected = rules.filter { it.exception == exception }
        return RuleIndex(
            domainBuckets = selected
                .filter { it.pattern.domainAnchor != null }
                .groupBy { it.pattern.domainAnchor!! },
            genericRules = selected.filter { it.pattern.domainAnchor == null }
        )
    }
}

object AdBlockFilterParser {
    const val MAX_RULES_PER_LIST = 120_000
    const val MAX_LINES_PER_LIST = 200_000
    const val MAX_PATTERN_LENGTH = 512
    private val resourceOptions = mapOf(
        "document" to AdBlockResourceType.DOCUMENT,
        "script" to AdBlockResourceType.SCRIPT,
        "image" to AdBlockResourceType.IMAGE,
        "stylesheet" to AdBlockResourceType.STYLESHEET,
        "object" to AdBlockResourceType.OBJECT,
        "xmlhttprequest" to AdBlockResourceType.XMLHTTPREQUEST,
        "xhr" to AdBlockResourceType.XMLHTTPREQUEST,
        "font" to AdBlockResourceType.FONT,
        "media" to AdBlockResourceType.MEDIA,
        "subdocument" to AdBlockResourceType.SUBDOCUMENT,
        "websocket" to AdBlockResourceType.WEBSOCKET,
        "other" to AdBlockResourceType.OTHER
    )
    private val hostLinePattern = Regex("^(?:0\\.0\\.0\\.0|127\\.0\\.0\\.1|::1)\\s+(.+)$")
    private val validDomainPattern = Regex("^(?:[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\\.)*[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?$")

    fun parse(
        id: String,
        kind: AdBlockFilterKind,
        text: String,
        sourceUrl: String? = null
    ): ParsedAdBlockFilterList {
        val parsedRules = ArrayList<ParsedAdBlockRule>()
        var unsupported = 0
        var consideredRules = 0
        var lineCount = 0
        for (line in text.lineSequence()) {
            if (++lineCount > MAX_LINES_PER_LIST) {
                unsupported++
                break
            }
            val ruleText = line.trim()
            if (ruleText.isEmpty() || ruleText.startsWith("!") ||
                ruleText.startsWith("[Adblock Plus") || ruleText.startsWith("[uBlock")
            ) {
                continue
            }

            val hostMatch = hostLinePattern.matchEntire(ruleText)
            if (hostMatch != null) {
                hostMatch.groupValues[1].split(Regex("\\s+")).forEach { host ->
                    if (consideredRules >= MAX_RULES_PER_LIST) {
                        unsupported++
                        return@forEach
                    }
                    val normalizedHost = host.trim().trimEnd('.').lowercase(Locale.ROOT)
                    if (validDomainPattern.matches(normalizedHost) && normalizedHost !in HOSTS_FILE_IGNORED_DOMAINS) {
                        consideredRules++
                        parsedRules += ParsedAdBlockRule(
                            pattern = CompiledUrlPattern.compile("||$normalizedHost^")!!,
                            exception = false,
                            includedTypes = emptySet(),
                            excludedTypes = emptySet(),
                            thirdParty = null,
                            includedDomains = emptySet(),
                            excludedDomains = emptySet(),
                            kind = kind
                        )
                    } else {
                        unsupported++
                    }
                }
                continue
            }

            if (ruleText.startsWith("#") && !ruleText.startsWith("##")) continue
            consideredRules++
            if (consideredRules > MAX_RULES_PER_LIST) {
                unsupported++
                continue
            }
            val parsed = parseRule(ruleText, kind)
            if (parsed == null) {
                unsupported++
            } else {
                parsedRules += parsed
            }
        }
        return ParsedAdBlockFilterList(id, kind, parsedRules, unsupported, sourceUrl)
    }

    private fun parseRule(rawRule: String, kind: AdBlockFilterKind): ParsedAdBlockRule? {
        if (rawRule.contains("##") || rawRule.contains("#@#") || rawRule.contains("#\$#") ||
            rawRule.contains("#?#") || rawRule.startsWith("/") || rawRule.startsWith("+js(")
        ) return null

        val exception = rawRule.startsWith("@@")
        val body = if (exception) rawRule.substring(2) else rawRule
        val separator = body.indexOf('$')
        val rawPattern = if (separator >= 0) body.substring(0, separator) else body
        if (rawPattern.isBlank() || rawPattern.length > MAX_PATTERN_LENGTH) return null

        val includedTypes = LinkedHashSet<AdBlockResourceType>()
        val excludedTypes = LinkedHashSet<AdBlockResourceType>()
        val includedDomains = LinkedHashSet<String>()
        val excludedDomains = LinkedHashSet<String>()
        var thirdParty: Boolean? = null
        if (separator >= 0) {
            val options = body.substring(separator + 1).split(',')
            for (rawOption in options) {
                val option = rawOption.trim().lowercase(Locale.ROOT)
                if (option.isEmpty()) return null
                when {
                    option == "third-party" || option == "3p" -> thirdParty = true
                    option == "~third-party" || option == "~3p" -> thirdParty = false
                    option.startsWith("domain=") -> {
                        val domains = option.substringAfter('=').split('|')
                        if (domains.isEmpty()) return null
                        for (rawDomain in domains) {
                            val excluded = rawDomain.startsWith("~")
                            val domain = rawDomain.removePrefix("~").trim('.')
                            if (!validDomainPattern.matches(domain)) return null
                            if (excluded) excludedDomains += domain else includedDomains += domain
                        }
                    }
                    else -> {
                        val excluded = option.startsWith("~")
                        val type = resourceOptions[option.removePrefix("~")]
                        if (type == null) return null
                        if (excluded) excludedTypes += type else includedTypes += type
                    }
                }
            }
        }
        val pattern = CompiledUrlPattern.compile(rawPattern) ?: return null
        return ParsedAdBlockRule(
            pattern = pattern,
            exception = exception,
            includedTypes = includedTypes,
            excludedTypes = excludedTypes,
            thirdParty = thirdParty,
            includedDomains = includedDomains,
            excludedDomains = excludedDomains,
            kind = kind
        )
    }

    private val HOSTS_FILE_IGNORED_DOMAINS = setOf("localhost", "localhost.localdomain", "broadcasthost", "local")
}
