package com.example

import com.example.browser.BrowsingSessionMode
import com.example.browser.NormalSessionBackend
import com.example.browser.NormalSessionCodec
import com.example.browser.NormalSessionPersistenceController
import com.example.browser.NormalSessionReconciler
import com.example.browser.PersistedTabRecord
import com.example.browser.RestoredNormalSession
import com.example.browser.SessionDecodeReport
import com.example.browser.SessionRestorationState
import com.example.browser.TabSession
import com.example.browser.TabSessionCoordinator
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NormalSessionPersistenceTest {

    private fun isWebUrl(url: String): Boolean =
        url.startsWith("https://", ignoreCase = true) || url.startsWith("http://", ignoreCase = true)

    private class FakeSessionBackend(
        var failRoomSaves: Boolean = false
    ) : NormalSessionBackend {
        var roomRecords: List<PersistedTabRecord> = emptyList()
        var roomActiveTabId: String? = null
        var roomSavedAt: Long = 0L
        var roomSaveCalls: Int = 0

        var backupJson: String? = null
        var backupSaveCalls: Int = 0

        override suspend fun saveToRoom(
            tabs: List<TabSession>,
            activeTabId: String,
            savedAt: Long,
            profileId: String
        ): Result<Int> {
            roomSaveCalls++
            if (failRoomSaves) {
                return Result.failure(IllegalStateException("Simulated SQLite write failure"))
            }
            val normalRecords = NormalSessionCodec.toPersistedRecords(tabs)
            roomRecords = normalRecords
            roomActiveTabId = normalRecords.firstOrNull { it.id == activeTabId }?.id
                ?: normalRecords.firstOrNull()?.id
            roomSavedAt = savedAt
            return Result.success(normalRecords.size)
        }

        override fun saveToFastBackupSync(
            tabs: List<TabSession>,
            activeTabId: String,
            savedAt: Long,
            profileId: String
        ): Boolean {
            backupSaveCalls++
            val normal = tabs.filter { !it.isIncognito }
            if (normal.isEmpty()) return false
            backupJson = NormalSessionCodec.encode(normal, activeTabId, nowMillis = savedAt)
            return true
        }

        override suspend fun clearRoom(profileId: String): Result<Unit> {
            roomRecords = emptyList()
            roomActiveTabId = null
            roomSavedAt = 0L
            return Result.success(Unit)
        }

        override fun clearFastBackupSync(profileId: String) {
            backupJson = null
        }

        fun loadRoomReport(
            isAllowedUrl: (String) -> Boolean,
            restorePages: Boolean = true
        ): SessionDecodeReport =
            NormalSessionCodec.validateRecords(
                records = roomRecords,
                activeTabId = roomActiveTabId,
                savedAt = roomSavedAt,
                source = "room",
                isAllowedUrl = isAllowedUrl,
                restorePages = restorePages
            )

        fun loadBackupReport(isAllowedUrl: (String) -> Boolean): SessionDecodeReport? =
            backupJson?.let {
                NormalSessionCodec.decodeToTabSessionsWithReport(
                    rawJson = it,
                    isAllowedUrl = isAllowedUrl,
                    source = "file"
                )
            }
    }

    private fun TestScope.newController(backend: FakeSessionBackend): NormalSessionPersistenceController =
        NormalSessionPersistenceController(
            backend = backend,
            scope = this
        )

    private fun simulateRestart(
        backend: FakeSessionBackend,
        restorePages: Boolean
    ): Pair<TabSessionCoordinator, RestoredNormalSession> {
        val coordinator = TabSessionCoordinator(TabSession(id = "default-boot", isIncognito = false))
        val reconciled = NormalSessionReconciler.selectBestSession(
            roomReport = backend.loadRoomReport(::isWebUrl),
            fileReport = backend.loadBackupReport(::isWebUrl),
            legacyReport = null
        )
        assertNotNull(reconciled.session)
        val policyApplied = NormalSessionReconciler.applyRestorePolicy(
            session = reconciled.session!!,
            restorePages = restorePages
        )
        coordinator.replaceNormalSessionTabs(
            restoredTabs = policyApplied.tabs,
            activeIndex = policyApplied.activeIndex,
            switchToNormalMode = true
        )
        return coordinator to policyApplied
    }

    @Test
    fun `round-trip preserves normal tab order active tab metadata and marks background tabs suspended`() {
        val tabs = listOf(
            TabSession(
                id = "tab-1",
                isIncognito = false,
                isHomePage = false,
                url = "https://developer.android.com",
                title = "Android Developers",
                isDesktopMode = true,
                topicGroup = "Work",
                lastActiveAt = 1_000L,
                updatedAt = 2_000L
            ),
            TabSession(
                id = "tab-2",
                isIncognito = false,
                isHomePage = false,
                url = "https://kotlinlang.org",
                title = "Kotlin",
                isDesktopMode = false,
                lastActiveAt = 3_000L,
                updatedAt = 4_000L
            ),
            TabSession(
                id = "tab-3",
                isIncognito = false,
                isHomePage = true,
                url = "",
                title = "New Tab",
                lastActiveAt = 5_000L,
                updatedAt = 6_000L
            )
        )

        val json = NormalSessionCodec.encode(tabs = tabs, activeTabId = "tab-2", nowMillis = 9_999L)
        val restored = NormalSessionCodec.decodeToTabSessions(json, isAllowedUrl = ::isWebUrl)

        assertNotNull(restored)
        restored!!
        assertEquals(3, restored.tabs.size)
        assertEquals(1, restored.activeIndex)
        assertEquals(listOf("tab-1", "tab-2", "tab-3"), restored.tabs.map { it.id })

        // Background web tab is marked suspended for lazy restoration; active tab loads eagerly
        assertTrue(restored.tabs[0].isSuspended)
        assertTrue(restored.tabs[0].isDesktopMode)
        assertEquals("Work", restored.tabs[0].topicGroup)
        assertEquals("Android Developers", restored.tabs[0].title)

        assertFalse(restored.tabs[1].isSuspended)
        assertEquals("https://kotlinlang.org", restored.tabs[1].url)
        assertEquals("Kotlin", restored.tabs[1].title)

        // Home tab stays home and is not marked suspended
        assertTrue(restored.tabs[2].isHomePage)
        assertFalse(restored.tabs[2].isSuspended)
    }

    @Test
    fun `test A - restore pages ON restores 3 normal tabs ordering and loads active second tab eagerly`() = runTest {
        val backend = FakeSessionBackend()
        val controller = newController(backend)
        val coordinator1 = TabSessionCoordinator(
            TabSession(id = "tab-1", isIncognito = false, isHomePage = false, url = "https://one.example", title = "One")
        )
        controller.markRestorationCompleted()

        val (tab2, _) = coordinator1.createTab(isIncognito = false, isDesktopMode = false, switchToTab = true, tabId = "tab-2")
        coordinator1.updateTab(tab2.id) {
            it.copy(isHomePage = false, url = "https://two.example", title = "Two", isDesktopMode = true)
        }
        val (tab3, _) = coordinator1.createTab(isIncognito = false, isDesktopMode = false, switchToTab = true, tabId = "tab-3")
        coordinator1.updateTab(tab3.id) {
            it.copy(isHomePage = false, url = "https://three.example", title = "Three")
        }
        coordinator1.switchToTab("tab-2")

        val snap = coordinator1.currentSnapshot()
        controller.saveImmediate(snap.normal.tabs, snap.normal.activeTabId, reason = "switch_tab", nowMillis = 10_000L)
        advanceUntilIdle()

        val (coordinator2, restored) = simulateRestart(backend, restorePages = true)
        val afterRestart = coordinator2.currentSnapshot()
        assertEquals(listOf("tab-1", "tab-2", "tab-3"), afterRestart.normal.tabs.map { it.id })
        assertEquals("tab-2", afterRestart.normal.activeTabId)
        assertEquals(listOf("https://one.example", "https://two.example", "https://three.example"), afterRestart.normal.tabs.map { it.url })
        assertEquals(listOf("One", "Two", "Three"), afterRestart.normal.tabs.map { it.title })
        assertTrue(restored.tabs[0].isSuspended)
        assertFalse(restored.tabs[1].isSuspended)
        assertTrue(restored.tabs[1].isDesktopMode)
        assertTrue(restored.tabs[2].isSuspended)
    }

    @Test
    fun `test B - restore pages OFF still persists and restores 3 tabs deferred without auto reloading`() = runTest {
        val backend = FakeSessionBackend()
        val controller = newController(backend)
        val coordinator1 = TabSessionCoordinator(
            TabSession(id = "tab-1", isIncognito = false, isHomePage = false, url = "https://alpha.example", title = "Alpha")
        )
        controller.markRestorationCompleted()

        val (tab2, _) = coordinator1.createTab(isIncognito = false, isDesktopMode = false, switchToTab = true, tabId = "tab-2")
        coordinator1.updateTab(tab2.id) {
            it.copy(isHomePage = false, url = "https://beta.example", title = "Beta")
        }
        val (tab3, _) = coordinator1.createTab(isIncognito = false, isDesktopMode = false, switchToTab = true, tabId = "tab-3")
        coordinator1.updateTab(tab3.id) {
            it.copy(isHomePage = false, url = "https://gamma.example", title = "Gamma")
        }
        coordinator1.switchToTab("tab-2")

        // Persistence remains active even though Restore Pages is OFF
        val snap = coordinator1.currentSnapshot()
        controller.saveImmediate(snap.normal.tabs, snap.normal.activeTabId, reason = "restore_pages_off", nowMillis = 12_000L)
        advanceUntilIdle()

        val (coordinator2, _) = simulateRestart(backend, restorePages = false)
        val afterRestart = coordinator2.currentSnapshot()
        assertEquals(listOf("tab-1", "tab-2", "tab-3"), afterRestart.normal.tabs.map { it.id })
        assertEquals("tab-2", afterRestart.normal.activeTabId)
        assertEquals(listOf("https://alpha.example", "https://beta.example", "https://gamma.example"), afterRestart.normal.tabs.map { it.url })
        assertEquals(listOf("Alpha", "Beta", "Gamma"), afterRestart.normal.tabs.map { it.title })

        // With Restore Pages OFF, ALL restored web tabs (including active tab-2) remain deferred/unloaded
        assertTrue(afterRestart.normal.tabs.all { it.isSuspended })

        // Selecting tab-2 (or tab-1) loads only that selected tab on demand
        val selected = coordinator2.switchToTab("tab-2")
        assertNotNull(selected)
        coordinator2.updateTab("tab-2") { it.copy(isSuspended = false) }
        val afterManualLoad = coordinator2.currentSnapshot()
        assertTrue(afterManualLoad.normal.tabs[0].isSuspended)
        assertFalse(afterManualLoad.normal.tabs[1].isSuspended)
        assertTrue(afterManualLoad.normal.tabs[2].isSuspended)
    }

    @Test
    fun `test C - toggling restore pages ON to OFF to ON never deletes saved normal session`() = runTest {
        val backend = FakeSessionBackend()
        val controller = newController(backend)
        controller.markRestorationCompleted()

        val savedTabs = listOf(
            TabSession(id = "t1", isIncognito = false, isHomePage = false, url = "https://one.example", title = "One"),
            TabSession(id = "t2", isIncognito = false, isHomePage = false, url = "https://two.example", title = "Two")
        )
        controller.saveImmediate(savedTabs, activeTabId = "t2", reason = "initial_on", nowMillis = 15_000L)
        advanceUntilIdle()

        // Turn Restore Pages OFF and restart: tabs remain, deferred (suspended)
        val (coordOff, _) = simulateRestart(backend, restorePages = false)
        assertEquals(listOf("t1", "t2"), coordOff.normalTabs().map { it.id })
        assertEquals("t2", coordOff.currentSnapshot().normal.activeTabId)
        assertTrue(coordOff.normalTabs().all { it.isSuspended })

        // Simulate flush while Restore Pages is OFF; metadata must stay intact
        val controllerOff = newController(backend)
        controllerOff.markRestorationCompleted()
        controllerOff.flushSync(coordOff.normalTabs(), coordOff.currentSnapshot().normal.activeTabId, reason = "pause_while_off", nowMillis = 16_000L)
        advanceUntilIdle()

        // Turn Restore Pages ON again and restart: tabs remain, active tab loads eagerly
        val (coordOnAgain, _) = simulateRestart(backend, restorePages = true)
        assertEquals(listOf("t1", "t2"), coordOnAgain.normalTabs().map { it.id })
        assertEquals("t2", coordOnAgain.currentSnapshot().normal.activeTabId)
        assertTrue(coordOnAgain.normalTabs()[0].isSuspended)
        assertFalse(coordOnAgain.normalTabs()[1].isSuspended)
    }

    @Test
    fun `test D - create close reorder and switch tab changes persist across restarts`() = runTest {
        val backend = FakeSessionBackend()
        val controller1 = newController(backend)
        val coord1 = TabSessionCoordinator(
            TabSession(id = "tab-1", isIncognito = false, isHomePage = false, url = "https://one.example", title = "One")
        )
        controller1.markRestorationCompleted()

        // Create tab-2 and tab-3
        val (t2, _) = coord1.createTab(isIncognito = false, isDesktopMode = false, switchToTab = true, tabId = "tab-2")
        coord1.updateTab(t2.id) { it.copy(isHomePage = false, url = "https://two.example", title = "Two") }
        val (t3, _) = coord1.createTab(isIncognito = false, isDesktopMode = false, switchToTab = true, tabId = "tab-3")
        coord1.updateTab(t3.id) { it.copy(isHomePage = false, url = "https://three.example", title = "Three") }
        controller1.saveImmediate(coord1.normalTabs(), coord1.currentSnapshot().normal.activeTabId, reason = "create", nowMillis = 1_000L)
        advanceUntilIdle()

        // Restart 1 (Restore Pages OFF) -> verify create persisted
        val (coord2, _) = simulateRestart(backend, restorePages = false)
        val controller2 = newController(backend)
        controller2.markRestorationCompleted()
        assertEquals(listOf("tab-1", "tab-2", "tab-3"), coord2.normalTabs().map { it.id })

        // Reorder tab-3 to index 0 and switch active to tab-1
        assertTrue(coord2.reorderTab("tab-3", 0))
        coord2.switchToTab("tab-1")
        controller2.saveImmediate(coord2.normalTabs(), coord2.currentSnapshot().normal.activeTabId, reason = "reorder_switch", nowMillis = 2_000L)
        advanceUntilIdle()

        // Restart 2 -> verify reorder and switch persisted
        val (coord3, _) = simulateRestart(backend, restorePages = false)
        val controller3 = newController(backend)
        controller3.markRestorationCompleted()
        assertEquals(listOf("tab-3", "tab-1", "tab-2"), coord3.normalTabs().map { it.id })
        assertEquals("tab-1", coord3.currentSnapshot().normal.activeTabId)

        // Close tab-2
        coord3.closeTab("tab-2")
        controller3.saveImmediate(coord3.normalTabs(), coord3.currentSnapshot().normal.activeTabId, reason = "close", nowMillis = 3_000L)
        advanceUntilIdle()

        // Restart 3 -> verify close persisted
        val (coord4, _) = simulateRestart(backend, restorePages = true)
        assertEquals(listOf("tab-3", "tab-1"), coord4.normalTabs().map { it.id })
        assertEquals("tab-1", coord4.currentSnapshot().normal.activeTabId)
    }

    @Test
    fun `startup restoration blocks empty default overwrites until completed`() = runTest {
        val backend = FakeSessionBackend()
        val seedTabs = listOf(
            TabSession(id = "saved-1", isIncognito = false, isHomePage = false, url = "https://saved.example", title = "Saved")
        )
        backend.saveToFastBackupSync(seedTabs, "saved-1", 5_000L)
        backend.saveToRoom(seedTabs, "saved-1", 5_000L)

        val controller = newController(backend)
        val defaultBootTab = listOf(TabSession(id = "empty-default", isIncognito = false, isHomePage = true))

        // While IDLE or RESTORING, flushSync/saveImmediate/scheduleCoalescedSave must all be ignored
        assertEquals(SessionRestorationState.IDLE, controller.restorationState)
        assertFalse(controller.flushSync(defaultBootTab, "empty-default", reason = "early_pause", nowMillis = 6_000L))
        controller.markRestoring()
        controller.saveImmediate(defaultBootTab, "empty-default", reason = "premature_save", nowMillis = 6_100L)
        controller.scheduleCoalescedSave(defaultBootTab, "empty-default", reason = "premature_debounce", nowMillis = 6_200L)
        advanceUntilIdle()

        assertEquals(listOf("saved-1"), backend.roomRecords.map { it.id })
        assertEquals("saved-1", backend.roomActiveTabId)
        assertEquals(1, backend.roomSaveCalls)
        assertEquals(1, backend.backupSaveCalls)
    }

    @Test
    fun `reconciler selects newer pause backup over stale room and flags backfill`() {
        val roomSession = RestoredNormalSession(
            tabs = listOf(TabSession(id = "r1", isIncognito = false, isHomePage = false, url = "https://old.example", title = "Old")),
            activeIndex = 0,
            savedAt = 1_000L,
            source = "room"
        )
        val newerPauseBackup = RestoredNormalSession(
            tabs = listOf(
                TabSession(id = "r1", isIncognito = false, isHomePage = false, url = "https://old.example", title = "Old"),
                TabSession(id = "r2", isIncognito = false, isHomePage = false, url = "https://fresh.example", title = "Fresh")
            ),
            activeIndex = 1,
            savedAt = 2_500L,
            source = "file"
        )

        val result = NormalSessionReconciler.selectBestSession(
            roomReport = SessionDecodeReport(roomSession),
            fileReport = SessionDecodeReport(newerPauseBackup),
            legacyReport = null
        )

        assertNotNull(result.session)
        assertTrue(result.needsRoomBackfill)
        assertEquals(listOf("r1", "r2"), result.session!!.tabs.map { it.id })
        assertEquals(1, result.session!!.activeIndex)

        // When Room is equally fresh or newer, Room remains authoritative without backfill
        val roomAuthoritative = NormalSessionReconciler.selectBestSession(
            roomReport = SessionDecodeReport(roomSession.copy(savedAt = 3_000L)),
            fileReport = SessionDecodeReport(newerPauseBackup),
            legacyReport = null
        )
        assertFalse(roomAuthoritative.needsRoomBackfill)
        assertEquals(listOf("r1"), roomAuthoritative.session!!.tabs.map { it.id })
    }

    @Test
    fun `room write failure preserves last valid room session instead of wiping`() = runTest {
        val backend = FakeSessionBackend(failRoomSaves = false)
        val controller = newController(backend)
        controller.markRestorationCompleted()

        val initial = listOf(
            TabSession(id = "t1", isIncognito = false, isHomePage = false, url = "https://valid.example", title = "Valid")
        )
        controller.saveImmediate(initial, "t1", reason = "initial", nowMillis = 1_000L)
        advanceUntilIdle()
        assertEquals(listOf("t1"), backend.roomRecords.map { it.id })

        // Now fail Room writes while adding a second tab
        backend.failRoomSaves = true
        val updated = initial + TabSession(id = "t2", isIncognito = false, isHomePage = false, url = "https://second.example", title = "Second")
        controller.saveImmediate(updated, "t2", reason = "second_tab", nowMillis = 2_000L)
        advanceUntilIdle()

        // Previous valid Room snapshot was preserved, and synchronous backup captured the newer snapshot
        assertEquals(listOf("t1"), backend.roomRecords.map { it.id })
        assertEquals(1_000L, backend.roomSavedAt)
        val backupReport = backend.loadBackupReport(::isWebUrl)
        assertNotNull(backupReport?.session)
        assertEquals(listOf("t1", "t2"), backupReport!!.session!!.tabs.map { it.id })
    }

    @Test
    fun `encode decode and controller strictly exclude incognito tabs`() = runTest {
        val backend = FakeSessionBackend()
        val controller = newController(backend)
        controller.markRestorationCompleted()

        val mixedTabs = listOf(
            TabSession(id = "norm-1", isIncognito = false, isHomePage = false, url = "https://example.com", title = "Example"),
            TabSession(id = "priv-1", isIncognito = true, isHomePage = false, url = "https://secret.example", title = "Secret")
        )

        controller.saveImmediate(mixedTabs, "priv-1", reason = "mixed", nowMillis = 5_000L)
        advanceUntilIdle()

        assertEquals(listOf("norm-1"), backend.roomRecords.map { it.id })
        assertEquals("norm-1", backend.roomActiveTabId)
        assertFalse(backend.backupJson.orEmpty().contains("priv-1"))
        assertFalse(backend.backupJson.orEmpty().contains("secret.example"))

        // If user only has private tabs (or coordinator has normal + private), private session stays isolated
        val coordinator = TabSessionCoordinator(TabSession(id = "n1", isIncognito = false, isHomePage = true))
        coordinator.createTab(isIncognito = true, isDesktopMode = false, switchToTab = true, tabId = "p1")
        assertEquals(BrowsingSessionMode.PRIVATE, coordinator.currentSnapshot().activeMode)
        assertEquals(listOf("n1"), coordinator.normalTabs().map { it.id })

        val encoded = NormalSessionCodec.encode(mixedTabs, activeTabId = "priv-1")
        assertFalse(encoded.contains("priv-1"))
        assertFalse(encoded.contains("secret.example"))

        // Even if a tampered JSON file includes an incognito entry, decode drops it
        val tamperedJson = """
            {
              "version": 2,
              "activeTabId": "priv-raw",
              "activeIndex": 0,
              "tabs": [
                {"id":"priv-raw","url":"https://private.test","title":"Private","isHomePage":false,"isIncognito":true},
                {"id":"norm-raw","url":"https://public.test","title":"Public","isHomePage":false,"isIncognito":false}
              ]
            }
        """.trimIndent()
        val restored = NormalSessionCodec.decodeToTabSessions(tamperedJson, isAllowedUrl = ::isWebUrl)
        assertNotNull(restored)
        restored!!
        assertEquals(1, restored.tabs.size)
        assertEquals("norm-raw", restored.tabs.single().id)
        assertFalse(restored.tabs.single().isIncognito)
        assertEquals(0, restored.activeIndex)
    }

    @Test
    fun `decode handles corrupted json disallowed urls and duplicate ids safely`() {
        assertNull(NormalSessionCodec.decodeToTabSessions("", ::isWebUrl))
        assertNull(NormalSessionCodec.decodeToTabSessions("{not valid json", ::isWebUrl))
        assertNull(NormalSessionCodec.decodeToTabSessions("""{"version":2,"tabs":[]}""", ::isWebUrl))

        val dirtyJson = """
            {
              "version": 2,
              "activeTabId": "good-2",
              "activeIndex": 99,
              "tabs": [
                {"id":"bad-js","url":"javascript:alert(1)","title":"Bad","isHomePage":false},
                {"id":"bad-file","url":"file:///etc/passwd","title":"File","isHomePage":false},
                {"id":"dup-id","url":"https://one.example","title":"One","isHomePage":false},
                {"id":"dup-id","url":"https://two.example","title":"Two","isHomePage":false},
                {"id":"good-2","url":"https://active.example","title":"","isHomePage":false}
              ]
            }
        """.trimIndent()

        val restored = NormalSessionCodec.decodeToTabSessions(dirtyJson, isAllowedUrl = ::isWebUrl)
        assertNotNull(restored)
        restored!!
        assertEquals(3, restored.tabs.size)
        assertEquals(2, restored.activeIndex)
        assertEquals("good-2", restored.tabs[restored.activeIndex].id)
        assertEquals("https://active.example", restored.tabs[restored.activeIndex].title)
        assertEquals(3, restored.tabs.map { it.id }.toSet().size)
    }

    @Test
    fun `legacy v1 array json format restores cleanly and migrates via reconciler`() {
        val legacyJson = """
            [
              {"id":"legacy-1","url":"https://news.ycombinator.com","title":"HN","isHomePage":false,"isDesktopMode":false},
              {"id":"legacy-2","url":"https://wikipedia.org","title":"Wiki","isHomePage":false,"isDesktopMode":true}
            ]
        """.trimIndent()

        val legacyReport = NormalSessionCodec.decodeToTabSessionsWithReport(legacyJson, isAllowedUrl = ::isWebUrl, source = "legacy_datastore")
        assertNotNull(legacyReport.session)
        val restored = legacyReport.session!!
        assertEquals(2, restored.tabs.size)
        assertEquals(0, restored.activeIndex)
        assertFalse(restored.tabs[0].isSuspended)
        assertTrue(restored.tabs[1].isSuspended)
        assertTrue(restored.tabs[1].isDesktopMode)

        val reconciled = NormalSessionReconciler.selectBestSession(
            roomReport = SessionDecodeReport(session = null, failureReason = "empty_tabs_list"),
            fileReport = SessionDecodeReport(session = null, failureReason = "no_file_or_backup"),
            legacyReport = legacyReport
        )
        assertTrue(reconciled.needsRoomBackfill)
        assertEquals(listOf("legacy-1", "legacy-2"), reconciled.session!!.tabs.map { it.id })
    }
}
