package com.example

import android.Manifest
import com.example.data.db.PermissionPolicy
import com.example.data.db.SitePermissionEntity
import com.example.data.db.SitePermissionType
import com.example.security.GeolocationCallbackHandle
import com.example.security.OsPermissionChecker
import com.example.security.SitePermissionManager
import com.example.security.SitePermissionPolicyStore
import com.example.security.WebPermissionRequestHandle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SitePermissionManagerTest {

    private class FakePolicyStore : SitePermissionPolicyStore {
        private val state = MutableStateFlow<List<SitePermissionEntity>>(emptyList())
        private var nextId = 1L

        override val sitePermissions: Flow<List<SitePermissionEntity>> = state

        val currentEntities: List<SitePermissionEntity> get() = state.value

        override suspend fun setSitePermission(domain: String, type: String, policy: PermissionPolicy) {
            val clean = domain.trim().lowercase()
            val list = state.value.toMutableList()
            val idx = list.indexOfFirst { it.domain == clean && it.permissionType == type }
            if (idx >= 0) {
                list[idx] = list[idx].copy(policy = policy.name)
            } else {
                list.add(
                    SitePermissionEntity(
                        id = nextId++,
                        domain = clean,
                        permissionType = type,
                        policy = policy.name
                    )
                )
            }
            state.value = list
        }

        override suspend fun getSitePermissionsForDomain(domain: String): List<SitePermissionEntity> {
            val clean = domain.trim().lowercase()
            return state.value.filter { it.domain == clean }
        }

        override suspend fun deleteSitePermission(id: Long) {
            state.value = state.value.filterNot { it.id == id }
        }

        override suspend fun deleteSitePermissionsForDomain(domain: String) {
            val clean = domain.trim().lowercase()
            state.value = state.value.filterNot { it.domain == clean }
        }
    }

    private class FakeWebRequest(
        override val origin: String?,
        override val resources: Array<String>,
        override val identity: Any = Any()
    ) : WebPermissionRequestHandle {
        val grantCalls = mutableListOf<List<String>>()
        var denyCount = 0

        override fun grant(resources: Array<String>) {
            grantCalls.add(resources.toList())
        }

        override fun deny() {
            denyCount++
        }
    }

    private class FakeGeoCallback : GeolocationCallbackHandle {
        data class Call(val origin: String, val allow: Boolean, val retain: Boolean)
        val calls = mutableListOf<Call>()
        override fun invoke(origin: String, allow: Boolean, retain: Boolean) {
            calls.add(Call(origin, allow, retain))
        }
    }

    private val testScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)

    @After
    fun tearDown() {
        testScope.cancel()
    }

    private fun createManager(
        grantedOsPermissions: MutableSet<String> = mutableSetOf(
            Manifest.permission.CAMERA,
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ),
        store: FakePolicyStore = FakePolicyStore()
    ): Pair<SitePermissionManager, FakePolicyStore> {
        val manager = SitePermissionManager(
            policyStore = store,
            osPermissionChecker = OsPermissionChecker { perm -> perm in grantedOsPermissions },
            scope = testScope,
            ioDispatcher = Dispatchers.Unconfined
        )
        return manager to store
    }

    @Test
    fun `camera only allowed grants only video capture resource`() {
        val (manager, _) = createManager()
        val req = FakeWebRequest(
            origin = "https://meet.example.com",
            resources = arrayOf(SitePermissionManager.RESOURCE_VIDEO_CAPTURE)
        )

        manager.handleWebPermissionRequest(req, isIncognito = false) { _, onResult -> onResult(false) }

        val prompt = manager.pendingPrompt.value
        assertNotNull(prompt)
        assertEquals(SitePermissionType.CAMERA, prompt!!.type)
        prompt.onAllow(false)

        assertEquals(0, req.denyCount)
        assertEquals(listOf(listOf(SitePermissionManager.RESOURCE_VIDEO_CAPTURE)), req.grantCalls)
        assertNull(manager.pendingPrompt.value)
    }

    @Test
    fun `microphone only allowed grants only audio capture resource`() {
        val (manager, _) = createManager()
        val req = FakeWebRequest(
            origin = "https://voice.example.com",
            resources = arrayOf(SitePermissionManager.RESOURCE_AUDIO_CAPTURE)
        )

        manager.handleWebPermissionRequest(req, isIncognito = false) { _, onResult -> onResult(false) }

        val prompt = manager.pendingPrompt.value
        assertNotNull(prompt)
        assertEquals(SitePermissionType.MICROPHONE, prompt!!.type)
        prompt.onAllow(false)

        assertEquals(0, req.denyCount)
        assertEquals(listOf(listOf(SitePermissionManager.RESOURCE_AUDIO_CAPTURE)), req.grantCalls)
    }

    @Test
    fun `camera and microphone both allowed grants both resources`() {
        val (manager, _) = createManager()
        val req = FakeWebRequest(
            origin = "https://call.example.com",
            resources = arrayOf(
                SitePermissionManager.RESOURCE_VIDEO_CAPTURE,
                SitePermissionManager.RESOURCE_AUDIO_CAPTURE
            )
        )

        manager.handleWebPermissionRequest(req, isIncognito = false) { _, onResult -> onResult(false) }

        val camPrompt = manager.pendingPrompt.value!!
        assertEquals(SitePermissionType.CAMERA, camPrompt.type)
        camPrompt.onAllow(true)

        val micPrompt = manager.pendingPrompt.value!!
        assertEquals(SitePermissionType.MICROPHONE, micPrompt.type)
        micPrompt.onAllow(true)

        assertEquals(0, req.denyCount)
        assertEquals(
            listOf(
                listOf(
                    SitePermissionManager.RESOURCE_VIDEO_CAPTURE,
                    SitePermissionManager.RESOURCE_AUDIO_CAPTURE
                )
            ),
            req.grantCalls
        )
    }

    @Test
    fun `camera allowed while microphone denied grants only camera and never grants microphone`() {
        val (manager, _) = createManager()
        manager.setPolicy("call.example.com", SitePermissionType.MICROPHONE, PermissionPolicy.BLOCK, isIncognito = false)

        val req = FakeWebRequest(
            origin = "https://call.example.com",
            resources = arrayOf(
                SitePermissionManager.RESOURCE_VIDEO_CAPTURE,
                SitePermissionManager.RESOURCE_AUDIO_CAPTURE
            )
        )

        manager.handleWebPermissionRequest(req, isIncognito = false) { _, onResult -> onResult(false) }

        // Only Camera should prompt because Microphone is BLOCKED
        val camPrompt = manager.pendingPrompt.value!!
        assertEquals(SitePermissionType.CAMERA, camPrompt.type)
        camPrompt.onAllow(false)

        assertEquals(0, req.denyCount)
        assertEquals(listOf(listOf(SitePermissionManager.RESOURCE_VIDEO_CAPTURE)), req.grantCalls)
    }

    @Test
    fun `microphone allowed while camera denied during ask flow grants only microphone`() {
        val (manager, _) = createManager()
        val req = FakeWebRequest(
            origin = "https://call.example.com",
            resources = arrayOf(
                SitePermissionManager.RESOURCE_VIDEO_CAPTURE,
                SitePermissionManager.RESOURCE_AUDIO_CAPTURE
            )
        )

        manager.handleWebPermissionRequest(req, isIncognito = false) { _, onResult -> onResult(false) }

        val camPrompt = manager.pendingPrompt.value!!
        assertEquals(SitePermissionType.CAMERA, camPrompt.type)
        camPrompt.onBlock(false)

        val micPrompt = manager.pendingPrompt.value!!
        assertEquals(SitePermissionType.MICROPHONE, micPrompt.type)
        micPrompt.onAllow(false)

        assertEquals(0, req.denyCount)
        assertEquals(listOf(listOf(SitePermissionManager.RESOURCE_AUDIO_CAPTURE)), req.grantCalls)
    }

    @Test
    fun `unsupported or unknown resources are denied by default`() {
        val (manager, _) = createManager()
        val midiReq = FakeWebRequest(
            origin = "https://synth.example.com",
            resources = arrayOf("android.webkit.resource.MIDI_SYSEX")
        )
        val drmReq = FakeWebRequest(
            origin = "https://media.example.com",
            resources = arrayOf("android.webkit.resource.PROTECTED_MEDIA_ID")
        )

        manager.handleWebPermissionRequest(midiReq, isIncognito = false) { _, onResult -> onResult(true) }
        manager.handleWebPermissionRequest(drmReq, isIncognito = false) { _, onResult -> onResult(true) }

        assertTrue(midiReq.grantCalls.isEmpty())
        assertEquals(1, midiReq.denyCount)
        assertTrue(drmReq.grantCalls.isEmpty())
        assertEquals(1, drmReq.denyCount)
        assertNull(manager.pendingPrompt.value)
    }

    @Test
    fun `mixed supported and unsupported resources grant only authorized supported subset`() {
        val (manager, _) = createManager()
        manager.setPolicy("studio.example.com", SitePermissionType.CAMERA, PermissionPolicy.ALLOW, isIncognito = false)

        val req = FakeWebRequest(
            origin = "https://studio.example.com",
            resources = arrayOf(
                SitePermissionManager.RESOURCE_VIDEO_CAPTURE,
                "android.webkit.resource.MIDI_SYSEX",
                "com.evil.UNKNOWN_CAPABILITY"
            )
        )

        manager.handleWebPermissionRequest(req, isIncognito = false) { _, onResult -> onResult(true) }

        assertEquals(0, req.denyCount)
        assertEquals(listOf(listOf(SitePermissionManager.RESOURCE_VIDEO_CAPTURE)), req.grantCalls)
    }

    @Test
    fun `user denied or dismissed request calls deny and never grants`() {
        val (manager, _) = createManager()
        val blockedReq = FakeWebRequest(
            origin = "https://deny.example.com",
            resources = arrayOf(SitePermissionManager.RESOURCE_VIDEO_CAPTURE)
        )
        manager.handleWebPermissionRequest(blockedReq, isIncognito = false) { _, onResult -> onResult(true) }
        manager.pendingPrompt.value!!.onBlock(true)

        assertTrue(blockedReq.grantCalls.isEmpty())
        assertEquals(1, blockedReq.denyCount)
        assertEquals(PermissionPolicy.BLOCK, manager.getEffectivePolicy("https://deny.example.com", SitePermissionType.CAMERA, false))

        val dismissedReq = FakeWebRequest(
            origin = "https://dismiss.example.com",
            resources = arrayOf(SitePermissionManager.RESOURCE_AUDIO_CAPTURE)
        )
        manager.handleWebPermissionRequest(dismissedReq, isIncognito = false) { _, onResult -> onResult(true) }
        manager.pendingPrompt.value!!.onDismiss()

        assertTrue(dismissedReq.grantCalls.isEmpty())
        assertEquals(1, dismissedReq.denyCount)
    }

    @Test
    fun `os runtime permission denied rejects even when site policy allows`() {
        val (manager, _) = createManager(grantedOsPermissions = mutableSetOf(Manifest.permission.CAMERA))
        manager.setPolicy("meet.example.com", SitePermissionType.CAMERA, PermissionPolicy.ALLOW, isIncognito = false)
        manager.setPolicy("meet.example.com", SitePermissionType.MICROPHONE, PermissionPolicy.ALLOW, isIncognito = false)

        val req = FakeWebRequest(
            origin = "https://meet.example.com",
            resources = arrayOf(
                SitePermissionManager.RESOURCE_VIDEO_CAPTURE,
                SitePermissionManager.RESOURCE_AUDIO_CAPTURE
            )
        )

        // OS denies RECORD_AUDIO while CAMERA is already granted
        manager.handleWebPermissionRequest(req, isIncognito = false) { perm, onResult ->
            onResult(perm != Manifest.permission.RECORD_AUDIO)
        }

        assertEquals(0, req.denyCount)
        assertEquals(listOf(listOf(SitePermissionManager.RESOURCE_VIDEO_CAPTURE)), req.grantCalls)

        // Now both OS permissions denied -> full deny()
        val micOnlyReq = FakeWebRequest(
            origin = "https://meet.example.com",
            resources = arrayOf(SitePermissionManager.RESOURCE_AUDIO_CAPTURE)
        )
        manager.handleWebPermissionRequest(micOnlyReq, isIncognito = false) { _, onResult ->
            onResult(false)
        }
        assertTrue(micOnlyReq.grantCalls.isEmpty())
        assertEquals(1, micOnlyReq.denyCount)
    }

    @Test
    fun `revoking website permission reverts policy to ASK and blocks auto-grant`() {
        val (manager, store) = createManager()
        manager.setPolicy("trusted.example.com", SitePermissionType.CAMERA, PermissionPolicy.ALLOW, isIncognito = false)
        assertEquals(1, store.currentEntities.size)

        manager.revokePolicy("trusted.example.com", SitePermissionType.CAMERA)
        assertEquals(PermissionPolicy.ASK, manager.getEffectivePolicy("https://trusted.example.com", SitePermissionType.CAMERA, false))

        val req = FakeWebRequest(
            origin = "https://trusted.example.com",
            resources = arrayOf(SitePermissionManager.RESOURCE_VIDEO_CAPTURE)
        )
        manager.handleWebPermissionRequest(req, isIncognito = false) { _, onResult -> onResult(true) }

        // Must prompt instead of auto-granting after revocation
        assertNotNull(manager.pendingPrompt.value)
        assertTrue(req.grantCalls.isEmpty())
    }

    @Test
    fun `canceled or stale request settles at most once and ignores late callbacks`() {
        val (manager, _) = createManager(grantedOsPermissions = mutableSetOf())
        val reqIdentity = Any()
        val req = FakeWebRequest(
            origin = "https://stale.example.com",
            resources = arrayOf(SitePermissionManager.RESOURCE_VIDEO_CAPTURE),
            identity = reqIdentity
        )

        var capturedOsCallback: ((Boolean) -> Unit)? = null
        manager.handleWebPermissionRequest(req, isIncognito = false, tabId = "tab-1") { _, onResult ->
            capturedOsCallback = onResult
        }

        val prompt = manager.pendingPrompt.value!!
        prompt.onAllow(false)
        assertNotNull(capturedOsCallback)

        // WebView cancels request before OS callback returns
        manager.cancelWebPermissionRequestByIdentity(reqIdentity)
        capturedOsCallback?.invoke(true)
        capturedOsCallback?.invoke(true)

        assertTrue(req.grantCalls.isEmpty())
        assertEquals(0, req.denyCount)
        assertNull(manager.pendingPrompt.value)

        // Duplicate prompt callback on already settled tab request is also harmless
        val req2 = FakeWebRequest(
            origin = "https://tabclose.example.com",
            resources = arrayOf(SitePermissionManager.RESOURCE_AUDIO_CAPTURE)
        )
        manager.handleWebPermissionRequest(req2, isIncognito = false, tabId = "tab-2") { _, onResult -> onResult(true) }
        val prompt2 = manager.pendingPrompt.value!!
        manager.cancelRequestsForTab("tab-2")
        prompt2.onAllow(true)

        assertEquals(1, req2.denyCount)
        assertTrue(req2.grantCalls.isEmpty())
    }

    @Test
    fun `insecure origins and localhost spoofing domains are strictly rejected`() {
        val (manager, _) = createManager()
        val spoofed = FakeWebRequest(
            origin = "http://localhost.attacker.com",
            resources = arrayOf(SitePermissionManager.RESOURCE_VIDEO_CAPTURE)
        )
        val plainHttp = FakeWebRequest(
            origin = "http://example.com",
            resources = arrayOf(SitePermissionManager.RESOURCE_AUDIO_CAPTURE)
        )
        val realLocalhost = FakeWebRequest(
            origin = "http://localhost:8080",
            resources = arrayOf(SitePermissionManager.RESOURCE_VIDEO_CAPTURE)
        )

        manager.handleWebPermissionRequest(spoofed, isIncognito = false) { _, onResult -> onResult(true) }
        manager.handleWebPermissionRequest(plainHttp, isIncognito = false) { _, onResult -> onResult(true) }
        assertEquals(1, spoofed.denyCount)
        assertEquals(1, plainHttp.denyCount)
        assertNull(manager.pendingPrompt.value)

        // Real localhost is permitted to prompt and grant
        manager.handleWebPermissionRequest(realLocalhost, isIncognito = false) { _, onResult -> onResult(true) }
        assertNotNull(manager.pendingPrompt.value)
        manager.pendingPrompt.value!!.onAllow(false)
        assertEquals(listOf(listOf(SitePermissionManager.RESOURCE_VIDEO_CAPTURE)), realLocalhost.grantCalls)

        // Geolocation also blocks spoofed localhost
        val geoCallback = FakeGeoCallback()
        manager.handleGeolocationPrompt("http://localhost.attacker.com", geoCallback, isIncognito = false) { _, onResult ->
            onResult(true)
        }
        assertEquals(listOf(FakeGeoCallback.Call("http://localhost.attacker.com", allow = false, retain = false)), geoCallback.calls)
    }

    @Test
    fun `normal and private session permissions remain strictly isolated and private policies never persist`() {
        val (manager, store) = createManager()

        // Allow in Private with remember=true -> must NOT write to DB store or leak to Normal
        val privReq = FakeWebRequest(
            origin = "https://isolated.example.com",
            resources = arrayOf(SitePermissionManager.RESOURCE_VIDEO_CAPTURE)
        )
        manager.handleWebPermissionRequest(privReq, isIncognito = true) { _, onResult -> onResult(true) }
        manager.pendingPrompt.value!!.onAllow(true)

        assertTrue(store.currentEntities.isEmpty())
        assertEquals(PermissionPolicy.ALLOW, manager.getEffectivePolicy("https://isolated.example.com", SitePermissionType.CAMERA, isIncognito = true))
        assertEquals(PermissionPolicy.ASK, manager.getEffectivePolicy("https://isolated.example.com", SitePermissionType.CAMERA, isIncognito = false))

        // Normal request still prompts independently
        val normalReq = FakeWebRequest(
            origin = "https://isolated.example.com",
            resources = arrayOf(SitePermissionManager.RESOURCE_VIDEO_CAPTURE)
        )
        manager.handleWebPermissionRequest(normalReq, isIncognito = false) { _, onResult -> onResult(true) }
        assertNotNull(manager.pendingPrompt.value)
        assertFalse(manager.pendingPrompt.value!!.isIncognito)
        manager.pendingPrompt.value!!.onBlock(true)

        // Private policy cleared on private session exit without affecting Normal policy
        manager.clearPrivateSessionPermissions()
        assertEquals(PermissionPolicy.ASK, manager.getEffectivePolicy("https://isolated.example.com", SitePermissionType.CAMERA, isIncognito = true))
        assertEquals(PermissionPolicy.BLOCK, manager.getEffectivePolicy("https://isolated.example.com", SitePermissionType.CAMERA, isIncognito = false))
    }
}
