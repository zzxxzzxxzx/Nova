package com.example.security

import android.content.Context
import android.content.pm.PackageManager
import android.webkit.GeolocationPermissions
import android.webkit.PermissionRequest
import androidx.core.content.ContextCompat
import com.example.data.db.PermissionPolicy
import com.example.data.db.SitePermissionEntity
import com.example.data.db.SitePermissionType
import com.example.diagnostics.DiagnosticCategory
import com.example.diagnostics.DiagnosticSeverity
import com.example.diagnostics.NovaDiagnostics
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.net.URI
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

interface SitePermissionPolicyStore {
    val sitePermissions: Flow<List<SitePermissionEntity>>
    suspend fun setSitePermission(domain: String, type: String, policy: PermissionPolicy)
    suspend fun getSitePermissionsForDomain(domain: String): List<SitePermissionEntity>
    suspend fun deleteSitePermission(id: Long)
    suspend fun deleteSitePermissionsForDomain(domain: String)
}

interface WebPermissionRequestHandle {
    val origin: String?
    val resources: Array<String>
    val identity: Any?
    fun grant(resources: Array<String>)
    fun deny()
}

interface GeolocationCallbackHandle {
    fun invoke(origin: String, allow: Boolean, retain: Boolean)
}

fun interface OsPermissionChecker {
    fun isGranted(permission: String): Boolean
}

data class PermissionPromptRequest(
    val id: String = UUID.randomUUID().toString(),
    val domain: String,
    val origin: String,
    val type: SitePermissionType,
    val isIncognito: Boolean,
    val onAllow: (remember: Boolean) -> Unit,
    val onBlock: (remember: Boolean) -> Unit,
    val onDismiss: () -> Unit
)

class SitePermissionManager(
    private val policyStore: SitePermissionPolicyStore,
    private val osPermissionChecker: OsPermissionChecker,
    private val scope: CoroutineScope,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    constructor(
        appContext: Context,
        repository: SitePermissionPolicyStore,
        scope: CoroutineScope
    ) : this(
        policyStore = repository,
        osPermissionChecker = OsPermissionChecker { permission ->
            ContextCompat.checkSelfPermission(appContext, permission) == PackageManager.PERMISSION_GRANTED
        },
        scope = scope
    )

    data class ValidatedOrigin(
        val origin: String,
        val domainKey: String,
        val displayDomain: String
    )

    private class PendingWebSession(
        val sessionId: String = UUID.randomUUID().toString(),
        val tabId: String?,
        val domainKey: String,
        val displayDomain: String,
        val origin: String,
        val isIncognito: Boolean,
        val handle: WebPermissionRequestHandle,
        val supportedPairs: List<Pair<String, SitePermissionType>>,
        val askQueue: ArrayDeque<SitePermissionType>,
        val decisions: MutableMap<SitePermissionType, Boolean>
    ) {
        val settled = AtomicBoolean(false)
    }

    private class PendingGeoSession(
        val sessionId: String = UUID.randomUUID().toString(),
        val tabId: String?,
        val origin: String,
        val isIncognito: Boolean,
        val callback: GeolocationCallbackHandle
    ) {
        val settled = AtomicBoolean(false)
    }

    private data class ActivePromptTracker(
        val sessionId: String,
        val promptId: String,
        val tabId: String?,
        val isIncognito: Boolean,
        val abort: () -> Unit
    )

    private val lock = Any()

    // In-memory policy cache for Normal sessions (persisted to Room)
    private val inMemoryNormalPolicies = ConcurrentHashMap<String, PermissionPolicy>()

    // In-memory policy cache for Private sessions: NEVER persisted to Room
    private val inMemoryPrivatePolicies = ConcurrentHashMap<String, PermissionPolicy>()

    // Active unsettled web requests keyed by identity (or sessionId when identity is null)
    private val activeWebSessions = ConcurrentHashMap<Any, PendingWebSession>()
    private val activeGeoSessions = ConcurrentHashMap<String, PendingGeoSession>()
    private var activePromptTracker: ActivePromptTracker? = null

    private val _pendingPrompt = MutableStateFlow<PermissionPromptRequest?>(null)
    val pendingPrompt: StateFlow<PermissionPromptRequest?> = _pendingPrompt.asStateFlow()

    init {
        scope.launch(ioDispatcher) {
            policyStore.sitePermissions.collect { list ->
                val latestKeys = HashSet<String>(list.size)
                list.forEach { entity ->
                    val policy = runCatching { PermissionPolicy.valueOf(entity.policy) }
                        .getOrDefault(PermissionPolicy.ASK)
                    val key = "${entity.domain}:${entity.permissionType}"
                    latestKeys.add(key)
                    inMemoryNormalPolicies[key] = policy
                }
                inMemoryNormalPolicies.keys.forEach { existingKey ->
                    if (existingKey !in latestKeys) {
                        inMemoryNormalPolicies.remove(existingKey)
                    }
                }
            }
        }
    }

    fun clearPrivateSessionPermissions() {
        inMemoryPrivatePolicies.clear()
        val toDenyWeb = activeWebSessions.values.filter { it.isIncognito }
        toDenyWeb.forEach { session -> denyWebSession(session) }
        val toDenyGeo = activeGeoSessions.values.filter { it.isIncognito }
        toDenyGeo.forEach { geo -> settleGeo(geo, allow = false) }
        synchronized(lock) {
            val current = activePromptTracker
            if (current != null && current.isIncognito) {
                activePromptTracker = null
                _pendingPrompt.value = null
            }
        }
    }

    fun cancelRequestsForTab(tabId: String) {
        activeWebSessions.values
            .filter { it.tabId == tabId }
            .forEach { session -> denyWebSession(session) }
        activeGeoSessions.values
            .filter { it.tabId == tabId }
            .forEach { geo -> settleGeo(geo, allow = false) }
        synchronized(lock) {
            val current = activePromptTracker
            if (current != null && current.tabId == tabId) {
                activePromptTracker = null
                _pendingPrompt.value = null
            }
        }
    }

    fun cancelWebPermissionRequest(request: PermissionRequest?) {
        if (request == null) return
        cancelWebPermissionRequestByIdentity(request)
    }

    fun cancelWebPermissionRequestByIdentity(identity: Any?) {
        if (identity == null) return
        val session = activeWebSessions.remove(identity) ?: return
        session.settled.set(true)
        synchronized(lock) {
            if (activePromptTracker?.sessionId == session.sessionId) {
                activePromptTracker = null
                _pendingPrompt.value = null
            }
        }
    }

    fun handleWebPermissionRequest(
        request: PermissionRequest,
        isIncognito: Boolean,
        tabId: String? = null,
        onRequireOsPermission: (permission: String, onResult: (Boolean) -> Unit) -> Unit
    ) {
        val handle = object : WebPermissionRequestHandle {
            override val origin: String? get() = request.origin?.toString()
            override val resources: Array<String> get() = request.resources ?: emptyArray()
            override val identity: Any get() = request
            override fun grant(resources: Array<String>) {
                request.grant(resources)
            }

            override fun deny() {
                request.deny()
            }
        }
        handleWebPermissionRequest(handle, isIncognito, tabId, onRequireOsPermission)
    }

    fun handleWebPermissionRequest(
        handle: WebPermissionRequestHandle,
        isIncognito: Boolean,
        tabId: String? = null,
        onRequireOsPermission: (permission: String, onResult: (Boolean) -> Unit) -> Unit
    ) {
        val validated = parseSecureOrigin(handle.origin)
        if (validated == null) {
            NovaDiagnostics.log(
                category = DiagnosticCategory.NAVIGATION_ERROR,
                severity = DiagnosticSeverity.WARNING,
                title = "Insecure or invalid WebView permission origin blocked",
                detail = "Origin=${NovaDiagnostics.sanitizeUrlHost(handle.origin.orEmpty())} denied."
            )
            runCatching { handle.deny() }
            return
        }

        val rawResources = handle.resources
        val unsupportedResources = mutableListOf<String>()
        val supportedPairs = mutableListOf<Pair<String, SitePermissionType>>()
        val seenTypes = HashSet<SitePermissionType>()

        rawResources.forEach { res ->
            val mappedType = SUPPORTED_WEB_RESOURCES[res]
            if (mappedType == null) {
                unsupportedResources.add(res)
            } else if (seenTypes.add(mappedType)) {
                supportedPairs.add(res to mappedType)
            }
        }

        if (unsupportedResources.isNotEmpty()) {
            NovaDiagnostics.log(
                category = DiagnosticCategory.NAVIGATION_ERROR,
                severity = DiagnosticSeverity.WARNING,
                title = "Unsupported WebView permission resource rejected",
                detail = "Origin=${validated.displayDomain} unsupported=${unsupportedResources.joinToString(",")}"
            )
        }

        if (supportedPairs.isEmpty()) {
            runCatching { handle.deny() }
            return
        }

        val policyMap = if (isIncognito) inMemoryPrivatePolicies else inMemoryNormalPolicies
        val decisions = LinkedHashMap<SitePermissionType, Boolean>()
        val askQueue = ArrayDeque<SitePermissionType>()

        supportedPairs.forEach { (_, type) ->
            val key = "${validated.domainKey}:${type.name}"
            when (policyMap[key] ?: PermissionPolicy.ASK) {
                PermissionPolicy.BLOCK -> decisions[type] = false
                PermissionPolicy.ALLOW -> decisions[type] = true
                PermissionPolicy.ASK -> askQueue.addLast(type)
            }
        }

        val session = PendingWebSession(
            tabId = tabId,
            domainKey = validated.domainKey,
            displayDomain = validated.displayDomain,
            origin = validated.origin,
            isIncognito = isIncognito,
            handle = handle,
            supportedPairs = supportedPairs,
            askQueue = askQueue,
            decisions = decisions
        )

        val identityKey = handle.identity ?: session.sessionId
        val previousSameIdentity = activeWebSessions.put(identityKey, session)
        if (previousSameIdentity != null && previousSameIdentity !== session) {
            denyWebSession(previousSameIdentity, removeKey = false)
        }

        if (askQueue.isEmpty()) {
            resolveOsAndFinalize(session, onRequireOsPermission)
        } else {
            presentNextWebPrompt(session, onRequireOsPermission)
        }
    }

    private fun presentNextWebPrompt(
        session: PendingWebSession,
        onRequireOsPermission: (permission: String, onResult: (Boolean) -> Unit) -> Unit
    ) {
        if (session.settled.get()) return
        val nextType = if (session.askQueue.isEmpty()) null else session.askQueue.removeFirst()
        if (nextType == null) {
            resolveOsAndFinalize(session, onRequireOsPermission)
            return
        }

        val promptId = UUID.randomUUID().toString()
        val prompt = PermissionPromptRequest(
            id = promptId,
            domain = session.displayDomain,
            origin = session.origin,
            type = nextType,
            isIncognito = session.isIncognito,
            onAllow = { remember ->
                clearPromptIfCurrent(promptId)
                if (!session.settled.get()) {
                    if (remember) {
                        setPolicy(session.domainKey, nextType, PermissionPolicy.ALLOW, session.isIncognito)
                    }
                    session.decisions[nextType] = true
                    presentNextWebPrompt(session, onRequireOsPermission)
                }
            },
            onBlock = { remember ->
                clearPromptIfCurrent(promptId)
                if (!session.settled.get()) {
                    if (remember) {
                        setPolicy(session.domainKey, nextType, PermissionPolicy.BLOCK, session.isIncognito)
                    }
                    session.decisions[nextType] = false
                    presentNextWebPrompt(session, onRequireOsPermission)
                }
            },
            onDismiss = {
                clearPromptIfCurrent(promptId)
                if (!session.settled.get()) {
                    session.decisions[nextType] = false
                    while (session.askQueue.isNotEmpty()) {
                        session.decisions[session.askQueue.removeFirst()] = false
                    }
                    resolveOsAndFinalize(session, onRequireOsPermission)
                }
            }
        )

        publishPrompt(
            ActivePromptTracker(
                sessionId = session.sessionId,
                promptId = promptId,
                tabId = session.tabId,
                isIncognito = session.isIncognito,
                abort = { denyWebSession(session) }
            ),
            prompt
        )
    }

    private fun resolveOsAndFinalize(
        session: PendingWebSession,
        onRequireOsPermission: (permission: String, onResult: (Boolean) -> Unit) -> Unit
    ) {
        if (session.settled.get()) return
        val approvedPairs = session.supportedPairs.filter { (_, type) ->
            // Re-verify live policy wasn't explicitly revoked to BLOCK while prompt was open unless consented this request
            session.decisions[type] == true
        }
        if (approvedPairs.isEmpty()) {
            denyWebSession(session)
            return
        }

        verifyOsPermissionsSequentially(
            session = session,
            remaining = approvedPairs,
            index = 0,
            verifiedResources = ArrayList(approvedPairs.size),
            onRequireOsPermission = onRequireOsPermission
        )
    }

    private fun verifyOsPermissionsSequentially(
        session: PendingWebSession,
        remaining: List<Pair<String, SitePermissionType>>,
        index: Int,
        verifiedResources: MutableList<String>,
        onRequireOsPermission: (permission: String, onResult: (Boolean) -> Unit) -> Unit
    ) {
        if (session.settled.get()) return
        if (index >= remaining.size) {
            finalizeWebSessionGrant(session, verifiedResources)
            return
        }

        val (resource, type) = remaining[index]
        val osPerm = type.androidPermission
        if (osPerm == null || osPermissionChecker.isGranted(osPerm)) {
            verifiedResources.add(resource)
            verifyOsPermissionsSequentially(
                session,
                remaining,
                index + 1,
                verifiedResources,
                onRequireOsPermission
            )
            return
        }

        val callbackConsumed = AtomicBoolean(false)
        onRequireOsPermission(osPerm) { granted ->
            if (!callbackConsumed.compareAndSet(false, true)) return@onRequireOsPermission
            if (session.settled.get()) return@onRequireOsPermission
            if (granted) {
                verifiedResources.add(resource)
            }
            verifyOsPermissionsSequentially(
                session,
                remaining,
                index + 1,
                verifiedResources,
                onRequireOsPermission
            )
        }
    }

    private fun finalizeWebSessionGrant(
        session: PendingWebSession,
        verifiedResources: List<String>
    ) {
        if (!session.settled.compareAndSet(false, true)) return
        val identityKey = session.handle.identity ?: session.sessionId
        activeWebSessions.remove(identityKey, session)
        clearTrackerForSession(session.sessionId)

        val safeResources = verifiedResources
            .filter { it in SUPPORTED_WEB_RESOURCES }
            .distinct()
        if (safeResources.isNotEmpty()) {
            runCatching { session.handle.grant(safeResources.toTypedArray()) }
                .onFailure { runCatching { session.handle.deny() } }
        } else {
            runCatching { session.handle.deny() }
        }
    }

    private fun denyWebSession(session: PendingWebSession, removeKey: Boolean = true) {
        if (removeKey) {
            val identityKey = session.handle.identity ?: session.sessionId
            activeWebSessions.remove(identityKey, session)
        }
        clearTrackerForSession(session.sessionId)
        if (session.settled.compareAndSet(false, true)) {
            runCatching { session.handle.deny() }
        }
    }

    fun handleGeolocationPrompt(
        origin: String?,
        callback: GeolocationPermissions.Callback?,
        isIncognito: Boolean,
        tabId: String? = null,
        onRequireOsPermission: (permission: String, onResult: (Boolean) -> Unit) -> Unit
    ) {
        if (origin == null || callback == null) return
        val handle = object : GeolocationCallbackHandle {
            override fun invoke(origin: String, allow: Boolean, retain: Boolean) {
                callback.invoke(origin, allow, retain)
            }
        }
        handleGeolocationPrompt(origin, handle, isIncognito, tabId, onRequireOsPermission)
    }

    fun handleGeolocationPrompt(
        origin: String?,
        callback: GeolocationCallbackHandle?,
        isIncognito: Boolean,
        tabId: String? = null,
        onRequireOsPermission: (permission: String, onResult: (Boolean) -> Unit) -> Unit
    ) {
        if (origin == null || callback == null) return
        val validated = parseSecureOrigin(origin)
        if (validated == null) {
            NovaDiagnostics.log(
                category = DiagnosticCategory.NAVIGATION_ERROR,
                severity = DiagnosticSeverity.WARNING,
                title = "Insecure or invalid geolocation request blocked",
                detail = "Origin=${NovaDiagnostics.sanitizeUrlHost(origin)} denied."
            )
            runCatching { callback.invoke(origin, false, false) }
            return
        }

        val permissionType = SitePermissionType.LOCATION
        val policyMap = if (isIncognito) inMemoryPrivatePolicies else inMemoryNormalPolicies
        val key = "${validated.domainKey}:${permissionType.name}"
        val existingPolicy = policyMap[key] ?: PermissionPolicy.ASK

        val geoSession = PendingGeoSession(
            tabId = tabId,
            origin = origin,
            isIncognito = isIncognito,
            callback = callback
        )
        activeGeoSessions[geoSession.sessionId] = geoSession

        when (existingPolicy) {
            PermissionPolicy.BLOCK -> {
                settleGeo(geoSession, allow = false)
            }

            PermissionPolicy.ALLOW -> {
                verifyLocationAndGrant(geoSession, onRequireOsPermission)
            }

            PermissionPolicy.ASK -> {
                val promptId = UUID.randomUUID().toString()
                val prompt = PermissionPromptRequest(
                    id = promptId,
                    domain = validated.displayDomain,
                    origin = validated.origin,
                    type = permissionType,
                    isIncognito = isIncognito,
                    onAllow = { remember ->
                        clearPromptIfCurrent(promptId)
                        if (!geoSession.settled.get()) {
                            if (remember) {
                                setPolicy(validated.domainKey, permissionType, PermissionPolicy.ALLOW, isIncognito)
                            }
                            verifyLocationAndGrant(geoSession, onRequireOsPermission)
                        }
                    },
                    onBlock = { remember ->
                        clearPromptIfCurrent(promptId)
                        if (!geoSession.settled.get()) {
                            if (remember) {
                                setPolicy(validated.domainKey, permissionType, PermissionPolicy.BLOCK, isIncognito)
                            }
                            settleGeo(geoSession, allow = false)
                        }
                    },
                    onDismiss = {
                        clearPromptIfCurrent(promptId)
                        settleGeo(geoSession, allow = false)
                    }
                )
                publishPrompt(
                    ActivePromptTracker(
                        sessionId = geoSession.sessionId,
                        promptId = promptId,
                        tabId = tabId,
                        isIncognito = isIncognito,
                        abort = { settleGeo(geoSession, allow = false) }
                    ),
                    prompt
                )
            }
        }
    }

    private fun verifyLocationAndGrant(
        geoSession: PendingGeoSession,
        onRequireOsPermission: (String, (Boolean) -> Unit) -> Unit
    ) {
        if (geoSession.settled.get()) return
        val osPerm = SitePermissionType.LOCATION.androidPermission
        if (osPerm == null || osPermissionChecker.isGranted(osPerm)) {
            settleGeo(geoSession, allow = true)
        } else {
            val consumed = AtomicBoolean(false)
            onRequireOsPermission(osPerm) { granted ->
                if (!consumed.compareAndSet(false, true)) return@onRequireOsPermission
                settleGeo(geoSession, allow = granted)
            }
        }
    }

    private fun settleGeo(geoSession: PendingGeoSession, allow: Boolean) {
        activeGeoSessions.remove(geoSession.sessionId, geoSession)
        clearTrackerForSession(geoSession.sessionId)
        if (geoSession.settled.compareAndSet(false, true)) {
            runCatching { geoSession.callback.invoke(geoSession.origin, allow, false) }
        }
    }

    private fun publishPrompt(tracker: ActivePromptTracker, prompt: PermissionPromptRequest) {
        val previousAbort: (() -> Unit)?
        synchronized(lock) {
            previousAbort = activePromptTracker?.abort
            activePromptTracker = tracker
            _pendingPrompt.value = prompt
        }
        previousAbort?.invoke()
    }

    private fun clearPromptIfCurrent(promptId: String) {
        synchronized(lock) {
            if (activePromptTracker?.promptId == promptId) {
                activePromptTracker = null
                _pendingPrompt.value = null
            }
        }
    }

    private fun clearTrackerForSession(sessionId: String) {
        synchronized(lock) {
            if (activePromptTracker?.sessionId == sessionId) {
                activePromptTracker = null
                _pendingPrompt.value = null
            }
        }
    }

    fun setPolicy(
        domain: String,
        type: SitePermissionType,
        policy: PermissionPolicy,
        isIncognito: Boolean
    ) {
        val cleanDomain = normalizeStoredDomain(domain)
        if (cleanDomain.isBlank()) return
        val key = "$cleanDomain:${type.name}"
        if (isIncognito) {
            inMemoryPrivatePolicies[key] = policy
        } else {
            inMemoryNormalPolicies[key] = policy
            scope.launch(ioDispatcher) {
                policyStore.setSitePermission(cleanDomain, type.name, policy)
            }
        }
    }

    fun getEffectivePolicy(domainOrOrigin: String, type: SitePermissionType, isIncognito: Boolean): PermissionPolicy {
        val domainKey = parseSecureOrigin(domainOrOrigin)?.domainKey
            ?: normalizeStoredDomain(domainOrOrigin)
        val policyMap = if (isIncognito) inMemoryPrivatePolicies else inMemoryNormalPolicies
        return policyMap["$domainKey:${type.name}"] ?: PermissionPolicy.ASK
    }

    fun revokePolicy(domain: String, type: SitePermissionType) {
        val cleanDomain = normalizeStoredDomain(domain)
        if (cleanDomain.isBlank()) return
        inMemoryNormalPolicies.remove("$cleanDomain:${type.name}")
        inMemoryPrivatePolicies.remove("$cleanDomain:${type.name}")
        scope.launch(ioDispatcher) {
            val list = policyStore.getSitePermissionsForDomain(cleanDomain)
            list.firstOrNull { it.permissionType == type.name }?.let {
                policyStore.deleteSitePermission(it.id)
            }
        }
    }

    fun revokeById(id: Long, knownDomain: String? = null, knownType: SitePermissionType? = null) {
        if (!knownDomain.isNullOrBlank() && knownType != null) {
            val clean = normalizeStoredDomain(knownDomain)
            inMemoryNormalPolicies.remove("$clean:${knownType.name}")
        }
        scope.launch(ioDispatcher) {
            policyStore.deleteSitePermission(id)
        }
    }

    fun revokeAllForDomain(domain: String) {
        val cleanDomain = normalizeStoredDomain(domain)
        if (cleanDomain.isBlank()) return
        inMemoryNormalPolicies.keys.filter { it.startsWith("$cleanDomain:") }.forEach { inMemoryNormalPolicies.remove(it) }
        inMemoryPrivatePolicies.keys.filter { it.startsWith("$cleanDomain:") }.forEach { inMemoryPrivatePolicies.remove(it) }
        scope.launch(ioDispatcher) {
            policyStore.deleteSitePermissionsForDomain(cleanDomain)
        }
    }

    private fun normalizeStoredDomain(domainOrOrigin: String): String {
        val trimmed = domainOrOrigin.trim().lowercase()
        if (trimmed.isBlank()) return ""
        if (trimmed.contains("://")) {
            return parseSecureOrigin(trimmed)?.domainKey ?: ""
        }
        return trimmed.removePrefix("www.")
    }

    internal fun parseSecureOrigin(rawOrigin: String?): ValidatedOrigin? {
        val trimmed = rawOrigin?.trim()?.takeIf { it.isNotBlank() } ?: return null
        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return null
        if (!uri.userInfo.isNullOrBlank()) return null

        val scheme = uri.scheme?.lowercase() ?: return null
        val rawHost = uri.host?.trim()?.takeIf { it.isNotBlank() } ?: return null
        val hostLower = rawHost.lowercase().trimStart('[').trimEnd(']')
        if (hostLower.isBlank()) return null

        val isLoopbackHost = hostLower in LOOPBACK_HOSTS
        val isSecure = when (scheme) {
            "https" -> true
            "http" -> isLoopbackHost
            else -> false
        }
        if (!isSecure) return null

        val normalizedHost = hostLower.removePrefix("www.")
        val port = uri.port
        val hasExplicitNonDefaultPort = port > 0 && !(
            (scheme == "https" && port == 443) || (scheme == "http" && port == 80)
            )
        val displayDomain = if (hasExplicitNonDefaultPort) "$normalizedHost:$port" else normalizedHost
        val domainKey = if (scheme == "http") "http://$displayDomain" else displayDomain
        val canonicalOrigin = buildString {
            append(scheme)
            append("://")
            if (hostLower.contains(":")) append("[$hostLower]") else append(hostLower)
            if (hasExplicitNonDefaultPort) append(":$port")
        }
        return ValidatedOrigin(
            origin = canonicalOrigin,
            domainKey = domainKey,
            displayDomain = displayDomain
        )
    }

    companion object {
        const val RESOURCE_VIDEO_CAPTURE = "android.webkit.resource.VIDEO_CAPTURE"
        const val RESOURCE_AUDIO_CAPTURE = "android.webkit.resource.AUDIO_CAPTURE"

        private val LOOPBACK_HOSTS = setOf("localhost", "127.0.0.1", "::1")

        private val SUPPORTED_WEB_RESOURCES: Map<String, SitePermissionType> = mapOf(
            RESOURCE_VIDEO_CAPTURE to SitePermissionType.CAMERA,
            RESOURCE_AUDIO_CAPTURE to SitePermissionType.MICROPHONE
        )
    }
}
