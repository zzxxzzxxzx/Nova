package com.example.security

import android.net.Uri
import android.webkit.WebResourceResponse
import com.example.data.db.CustomBlockRuleEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.io.ByteArrayInputStream
import java.util.LinkedHashMap
import java.util.concurrent.ConcurrentHashMap

enum class BlockCategory {
    NONE,
    AD,
    TRACKER,
    CUSTOM
}

data class BlockDecision(
    val shouldBlock: Boolean,
    val category: BlockCategory = BlockCategory.NONE,
    val matchedDomain: String? = null,
    val isThirdParty: Boolean = false
)

data class DomainPrivacyReport(
    val pageDomain: String,
    val adsBlocked: Int = 0,
    val trackersBlocked: Int = 0,
    val trackerDomains: Map<String, Int> = emptyMap(),
    val adDomains: Map<String, Int> = emptyMap(),
    val lastUpdatedAt: Long = System.currentTimeMillis()
)

class AdBlockerEngine {
    private val exceptionDomains = ConcurrentHashMap.newKeySet<String>()
    private val customBlockedDomains = ConcurrentHashMap.newKeySet<String>()
    private data class FilterSnapshot(val lists: Map<String, ParsedAdBlockFilterList>, val generation: Long)

    @Volatile
    private var filterSnapshot = FilterSnapshot(emptyMap(), 0L)
    private val filterMatchCache = object : LinkedHashMap<String, Boolean>(256, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Boolean>?): Boolean =
            size > MAX_FILTER_MATCH_CACHE
    }

    private val _domainReports = MutableStateFlow<Map<String, DomainPrivacyReport>>(emptyMap())
    val domainReports: StateFlow<Map<String, DomainPrivacyReport>> = _domainReports.asStateFlow()

    fun updateRules(rules: List<CustomBlockRuleEntity>) {
        exceptionDomains.clear()
        customBlockedDomains.clear()
        rules.forEach { rule ->
            val domain = rule.domain.trim().lowercase()
            if (domain.isNotEmpty()) {
                if (rule.isException) {
                    exceptionDomains.add(domain)
                } else {
                    customBlockedDomains.add(domain)
                }
            }
        }
    }

    fun isSiteExcepted(pageUrl: String): Boolean {
        val pageHost = extractHost(pageUrl) ?: return false
        return matchesDomainSet(pageHost, exceptionDomains) != null
    }

    fun builtInRuleCount(): Int =
        AD_DOMAINS.size + TRACKER_DOMAINS.size + PATH_AD_PATTERNS.size + PATH_TRACKER_PATTERNS.size +
            filterSnapshot.lists.values.filter { it.id != CUSTOM_FILTER_ID }.sumOf { it.rules.size }

    fun customRuleCount(): Int =
        customBlockedDomains.size + exceptionDomains.size +
            (filterSnapshot.lists[CUSTOM_FILTER_ID]?.rules?.size ?: 0)

    fun unsupportedFilterRuleCount(): Int = filterSnapshot.lists.values.sumOf { it.unsupportedLineCount }

    fun replaceFilterLists(lists: List<ParsedAdBlockFilterList>) {
        synchronized(filterMatchCache) {
            filterSnapshot = FilterSnapshot(lists.associateBy { it.id }, filterSnapshot.generation + 1L)
            filterMatchCache.clear()
        }
    }

    /**
     * Evaluates whether a network sub-request should be blocked based on:
     * 1. Essential safe services allowlist (prevents false positives on web fonts, cloudflare cdn, captchas).
     * 2. Per-site exception rules.
     * 3. First-party vs Third-party classification (eTLD+1 matching).
     * 4. Custom blocklists and exceptions.
     * 5. EasyList and EasyPrivacy domain anchors and path signatures.
     */
    fun evaluateRequest(
        requestUrl: String,
        pageUrl: String,
        adBlockerEnabled: Boolean,
        trackerProtectionEnabled: Boolean,
        resourceType: AdBlockResourceType = AdBlockResourceType.OTHER,
        isMainFrame: Boolean = false
    ): BlockDecision {
        if (!adBlockerEnabled && !trackerProtectionEnabled) {
            return BlockDecision(false, BlockCategory.NONE)
        }

        val pageHost = extractHost(pageUrl)
        val reqHost = extractHost(requestUrl) ?: return BlockDecision(false, BlockCategory.NONE)

        // Network filters apply to subresources; only an explicit user domain rule blocks navigation.
        if (isMainFrame && matchesDomainSet(reqHost, customBlockedDomains) == null) {
            return BlockDecision(false, BlockCategory.NONE)
        }

        // Check if page host is explicitly excepted by the user
        if (pageHost != null && matchesDomainSet(pageHost, exceptionDomains) != null) {
            return BlockDecision(false, BlockCategory.NONE)
        }

        val isThirdParty = if (pageHost != null) isThirdPartyDomain(pageHost, reqHost) else true
        val activeFilterSnapshot = filterSnapshot

        // Explicit user rules take precedence over built-in protection and safety exceptions.
        val matchedCustom = matchesDomainSet(reqHost, customBlockedDomains)
        if (matchedCustom != null) {
            recordDomainReport(pageHost ?: reqHost, reqHost, BlockCategory.CUSTOM)
            return BlockDecision(true, BlockCategory.CUSTOM, matchedCustom, isThirdParty)
        }

        // Essential Safe Domains allowlist (prevents false positives in strict mode)
        if (matchesDomainSet(reqHost, ESSENTIAL_ALLOWED_DOMAINS) != null) {
            return BlockDecision(false, BlockCategory.NONE, null, isThirdParty)
        }

        // Ad Blocker rules (EasyList compatibility)
        if (adBlockerEnabled) {
            if (matchesFilterExceptions(
                activeFilterSnapshot, AdBlockFilterKind.ADS, requestUrl, reqHost, pageHost, isThirdParty, resourceType
                )
            ) {
                return BlockDecision(false, BlockCategory.NONE, null, isThirdParty)
            }
            val matchedAd = matchesDomainSet(reqHost, AD_DOMAINS)
            if (matchedAd != null || (isThirdParty && matchesAdPath(requestUrl)) ||
                matchesFilterRules(activeFilterSnapshot, AdBlockFilterKind.ADS, requestUrl, reqHost, pageHost, isThirdParty, resourceType)
            ) {
                recordDomainReport(pageHost ?: reqHost, reqHost, BlockCategory.AD)
                return BlockDecision(true, BlockCategory.AD, matchedAd ?: reqHost, isThirdParty)
            }
        }

        // Tracker Protection rules (EasyPrivacy compatibility)
        if (trackerProtectionEnabled) {
            if (matchesFilterExceptions(
                activeFilterSnapshot, AdBlockFilterKind.TRACKERS, requestUrl, reqHost, pageHost, isThirdParty, resourceType
                )
            ) {
                return BlockDecision(false, BlockCategory.NONE, null, isThirdParty)
            }
            val matchedTracker = matchesDomainSet(reqHost, TRACKER_DOMAINS)
            if (matchedTracker != null || (isThirdParty && matchesTrackerPath(requestUrl)) ||
                matchesFilterRules(activeFilterSnapshot, AdBlockFilterKind.TRACKERS, requestUrl, reqHost, pageHost, isThirdParty, resourceType)
            ) {
                recordDomainReport(pageHost ?: reqHost, reqHost, BlockCategory.TRACKER)
                return BlockDecision(true, BlockCategory.TRACKER, matchedTracker ?: reqHost, isThirdParty)
            }
        }

        return BlockDecision(false, BlockCategory.NONE, null, isThirdParty)
    }

    private fun recordDomainReport(pageDomain: String, blockedHost: String, category: BlockCategory) {
        _domainReports.update { current ->
            val prev = current[pageDomain] ?: DomainPrivacyReport(pageDomain)
            val now = System.currentTimeMillis()
            val updated = when (category) {
                BlockCategory.TRACKER -> {
                    val map = prev.trackerDomains.toMutableMap()
                    if (map.containsKey(blockedHost) || map.size < MAX_TRACKED_HOSTS_PER_DOMAIN) {
                        map[blockedHost] = (map[blockedHost] ?: 0) + 1
                    }
                    prev.copy(
                        trackersBlocked = prev.trackersBlocked + 1,
                        trackerDomains = map,
                        lastUpdatedAt = now
                    )
                }

                BlockCategory.AD, BlockCategory.CUSTOM -> {
                    val map = prev.adDomains.toMutableMap()
                    if (map.containsKey(blockedHost) || map.size < MAX_TRACKED_HOSTS_PER_DOMAIN) {
                        map[blockedHost] = (map[blockedHost] ?: 0) + 1
                    }
                    prev.copy(
                        adsBlocked = prev.adsBlocked + 1,
                        adDomains = map,
                        lastUpdatedAt = now
                    )
                }

                BlockCategory.NONE -> prev
            }
            val next = LinkedHashMap<String, DomainPrivacyReport>(current.size + 1)
            next.putAll(current)
            next[pageDomain] = updated
            if (next.size > MAX_DOMAIN_REPORTS) {
                val oldestKey = next.entries
                    .filter { it.key != pageDomain }
                    .minByOrNull { it.value.lastUpdatedAt }
                    ?.key
                if (oldestKey != null) {
                    next.remove(oldestKey)
                }
            }
            next
        }
    }

    fun trimDomainReports(maxDomains: Int = 10) {
        if (maxDomains <= 0) {
            _domainReports.value = emptyMap()
            return
        }
        _domainReports.update { current ->
            if (current.size <= maxDomains) current
            else current.entries
                .sortedByDescending { it.value.lastUpdatedAt }
                .take(maxDomains)
                .associate { it.key to it.value }
        }
    }

    fun clearDomainReports() {
        _domainReports.value = emptyMap()
    }

    fun emptyWebResponse(): WebResourceResponse {
        return WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))
    }

    /**
     * Determines whether requestHost is third-party relative to pageHost by extracting
     * and comparing the effective registrable root domain (eTLD+1).
     */
    fun isThirdPartyDomain(pageHost: String, requestHost: String): Boolean {
        val rootPage = extractRegistrableDomain(pageHost)
        val rootReq = extractRegistrableDomain(requestHost)
        return rootPage.isNotEmpty() && rootReq.isNotEmpty() && !rootPage.equals(rootReq, ignoreCase = true)
    }

    private fun extractHost(url: String): String? {
        if (url.isEmpty()) return null
        val schemeIdx = url.indexOf("://")
        val authorityStart = when {
            schemeIdx >= 0 -> schemeIdx + 3
            url.startsWith("//") -> 2
            else -> return null
        }
        if (authorityStart >= url.length) return null

        var authorityEnd = url.length
        for (i in authorityStart until url.length) {
            val c = url[i]
            if (c == '/' || c == '?' || c == '#') {
                authorityEnd = i
                break
            }
        }
        if (authorityEnd <= authorityStart) return null

        val atIdx = url.lastIndexOf('@', authorityEnd - 1)
        val hostStart = if (atIdx >= authorityStart) atIdx + 1 else authorityStart
        if (hostStart >= authorityEnd) return null

        val rawHost = if (url[hostStart] == '[') {
            val closeIdx = url.indexOf(']', hostStart + 1)
            if (closeIdx in (hostStart + 1) until authorityEnd) {
                url.substring(hostStart, closeIdx + 1)
            } else {
                url.substring(hostStart, authorityEnd)
            }
        } else {
            val colonIdx = url.indexOf(':', hostStart)
            val hostEnd = if (colonIdx in hostStart until authorityEnd) colonIdx else authorityEnd
            url.substring(hostStart, hostEnd)
        }

        val normalized = rawHost.trimEnd('.').lowercase()
        if (normalized.isEmpty()) return null
        return normalized
    }

    private fun extractRegistrableDomain(host: String): String {
        val trimmed = host.trim().lowercase()
        val clean = if (trimmed.startsWith("www.")) trimmed.substring(4) else trimmed
        val lastDot = clean.lastIndexOf('.')
        if (lastDot <= 0) return clean
        val secondLastDot = clean.lastIndexOf('.', lastDot - 1)
        if (secondLastDot < 0) return clean

        val lastTwo = clean.substring(secondLastDot + 1)
        if (MULTI_PART_TLDS.contains(lastTwo)) {
            val thirdLastDot = clean.lastIndexOf('.', secondLastDot - 1)
            return if (thirdLastDot >= 0) clean.substring(thirdLastDot + 1) else clean
        }
        return lastTwo
    }

    private fun matchesDomainSet(host: String, domainSet: Set<String>): String? {
        if (domainSet.isEmpty()) return null
        var current = host
        while (current.isNotEmpty()) {
            if (domainSet.contains(current)) return current
            val dotIndex = current.indexOf('.')
            if (dotIndex < 0) break
            current = current.substring(dotIndex + 1)
        }
        return null
    }

    private fun matchesAdPath(url: String): Boolean {
        return PATH_AD_PATTERNS.any { url.contains(it, ignoreCase = true) }
    }

    private fun matchesTrackerPath(url: String): Boolean {
        return PATH_TRACKER_PATTERNS.any { url.contains(it, ignoreCase = true) }
    }

    private fun matchesFilterExceptions(
        snapshot: FilterSnapshot,
        kind: AdBlockFilterKind,
        url: String,
        requestHost: String,
        pageHost: String?,
        isThirdParty: Boolean,
        resourceType: AdBlockResourceType
    ): Boolean = snapshot.lists.values.any { list ->
        list.kind == kind &&
            matchesFilterList(snapshot.generation, list, true, url, requestHost, pageHost, isThirdParty, resourceType)
    }

    private fun matchesFilterRules(
        snapshot: FilterSnapshot,
        kind: AdBlockFilterKind,
        url: String,
        requestHost: String,
        pageHost: String?,
        isThirdParty: Boolean,
        resourceType: AdBlockResourceType
    ): Boolean = snapshot.lists.values.any { list ->
        list.kind == kind &&
            matchesFilterList(snapshot.generation, list, false, url, requestHost, pageHost, isThirdParty, resourceType)
    }

    private fun matchesFilterList(
        generation: Long,
        list: ParsedAdBlockFilterList,
        exception: Boolean,
        url: String,
        requestHost: String,
        pageHost: String?,
        isThirdParty: Boolean,
        resourceType: AdBlockResourceType
    ): Boolean {
        val key = buildString {
            append(generation).append('|').append(list.id).append('|').append(exception).append('|').append(url).append('|')
            append(pageHost.orEmpty()).append('|').append(isThirdParty).append('|').append(resourceType)
        }
        synchronized(filterMatchCache) {
            filterMatchCache[key]?.let { return it }
        }
        val matched = list.candidateRules(requestHost, exception).any { rule ->
            rule.matches(url, requestHost, pageHost, isThirdParty, resourceType)
        }
        synchronized(filterMatchCache) { filterMatchCache[key] = matched }
        return matched
    }

    companion object {
        const val MAX_DOMAIN_REPORTS = 30
        private const val MAX_FILTER_MATCH_CACHE = 2_048
        private const val CUSTOM_FILTER_ID = "custom"
        private const val MAX_TRACKED_HOSTS_PER_DOMAIN = 40
        private val MULTI_PART_TLDS = setOf(
            "co.uk", "org.uk", "gov.uk", "ac.uk",
            "com.au", "net.au", "org.au", "edu.au",
            "co.nz", "org.nz", "govt.nz",
            "co.jp", "ne.jp", "or.jp",
            "com.br", "org.br", "net.br",
            "com.mx", "org.mx",
            "co.za", "org.za",
            "com.sg", "edu.sg",
            "co.in", "net.in", "org.in", "gen.in"
        )

        // Essential CDNs, web fonts, captchas, and payment gateways that should never be false-positived
        private val ESSENTIAL_ALLOWED_DOMAINS = setOf(
            "fonts.googleapis.com",
            "fonts.gstatic.com",
            "cdnjs.cloudflare.com",
            "cdn.jsdelivr.net",
            "unpkg.com",
            "ajax.googleapis.com",
            "recaptcha.net",
            "www.recaptcha.net",
            "hcaptcha.com",
            "js.stripe.com",
            "paypal.com",
            "paypalobjects.com"
        )

        private val AD_DOMAINS = setOf(
            "doubleclick.net",
            "googlesyndication.com",
            "googleadservices.com",
            "adservice.google.com",
            "ads.youtube.com",
            "adnxs.com",
            "adsrvr.org",
            "advertising.com",
            "criteo.com",
            "criteo.net",
            "outbrain.com",
            "taboola.com",
            "pubmatic.com",
            "rubiconproject.com",
            "openx.net",
            "casalemedia.com",
            "moatads.com",
            "media.net",
            "amazon-adsystem.com",
            "adroll.com",
            "bidswitch.net",
            "smartadserver.com",
            "yieldmo.com",
            "teads.tv",
            "33across.com",
            "sharethrough.com",
            "mgid.com",
            "revcontent.com",
            "popads.net",
            "propellerads.com",
            "adcolony.com",
            "applovin.com",
            "unityads.unity3d.com",
            "inmobi.com",
            "vungle.com",
            "chartboost.com",
            "ironsrc.com",
            "admob.com",
            "flurry.com",
            "quantcount.com",
            "scorecardresearch.com",
            "serving-sys.com",
            "adtechus.com",
            "advertising.amazon.com",
            "a-ads.com",
            "coinzilla.com",
            "adblade.com",
            "adbutler.com",
            "adform.net",
            "admanmedia.com",
            "adserver.yahoo.com",
            "advertising.yahoo.com",
            "adzerk.net",
            "affinity.com",
            "appnexus.com",
            "chitika.com",
            "exponential.com",
            "gumgum.com",
            "indexexchange.com",
            "kargo.com",
            "lijit.com",
            "nativo.com",
            "onetag.com",
            "richaudience.com",
            "saymedia.com",
            "sovrn.com",
            "spotxchange.com",
            "triplelift.com",
            "undertone.com",
            "unruly.co",
            "zemanta.com"
        )

        private val TRACKER_DOMAINS = setOf(
            "google-analytics.com",
            "googletagmanager.com",
            "googletagservices.com",
            "scorecardresearch.com",
            "quantserve.com",
            "hotjar.com",
            "mixpanel.com",
            "segment.io",
            "segment.com",
            "amplitude.com",
            "fullstory.com",
            "mouseflow.com",
            "crazyegg.com",
            "clarity.ms",
            "connect.facebook.net",
            "pixel.facebook.com",
            "analytics.twitter.com",
            "ads-twitter.com",
            "bat.bing.com",
            "analytics.tiktok.com",
            "sc-static.net",
            "omtrdc.net",
            "demdex.net",
            "bluekai.com",
            "krxd.net",
            "exelator.com",
            "rlcdn.com",
            "tapad.com",
            "liadm.com",
            "branch.io",
            "appsflyer.com",
            "adjust.com",
            "newrelic.com",
            "nr-data.net",
            "sentry.io",
            "logentries.com",
            "bugsnag.com",
            "optimizely.com",
            "statcounter.com",
            "histats.com",
            "yandex.ru/metrika",
            "mc.yandex.ru",
            "matomo.cloud",
            "piwik.pro",
            "woopra.com",
            "kissmetrics.io",
            "chartbeat.com",
            "parsely.com",
            "heapanalytics.com",
            "intercom.io",
            "drift.com",
            "crisp.chat",
            "livechatinc.com",
            "smartlook.com",
            "inspectlet.com",
            "clicky.com"
        )

        private val PATH_AD_PATTERNS = listOf(
            "/pagead/",
            "/adserver/",
            "/ads/js/",
            "/ad_frame",
            "/adbanner",
            "/googleads.g.doubleclick.net",
            "googlesyndication.com/pagead",
            "doubleclick.net/gampad",
            "/wp-content/plugins/adrotate",
            "/wp-content/plugins/ad-inserter",
            "/sponsored_content"
        )

        private val PATH_TRACKER_PATTERNS = listOf(
            "/gtag/js",
            "/analytics.js",
            "/fbevents.js",
            "/pixel?",
            "/collect?",
            "/telemetry?",
            "/beacon?",
            "/tracking.js",
            "/tr?",
            "/track.php",
            "/stats.php"
        )

        fun resourceTypeFromHeaders(
            headers: Map<String, String>,
            isMainFrame: Boolean
        ): AdBlockResourceType {
            if (isMainFrame) return AdBlockResourceType.DOCUMENT
            fun header(name: String): String? =
                headers.entries.firstOrNull { it.key.equals(name, ignoreCase = true) }?.value?.lowercase()
            return when (header("sec-fetch-dest")) {
                "script" -> AdBlockResourceType.SCRIPT
                "image" -> AdBlockResourceType.IMAGE
                "style" -> AdBlockResourceType.STYLESHEET
                "font" -> AdBlockResourceType.FONT
                "audio", "video", "track" -> AdBlockResourceType.MEDIA
                "object", "embed" -> AdBlockResourceType.OBJECT
                "iframe", "frame" -> AdBlockResourceType.SUBDOCUMENT
                "document" -> AdBlockResourceType.DOCUMENT
                "empty" -> when (header("sec-fetch-mode")) {
                    "cors", "same-origin" -> AdBlockResourceType.XMLHTTPREQUEST
                    else -> AdBlockResourceType.OTHER
                }
                else -> AdBlockResourceType.OTHER
            }
        }
    }
}
