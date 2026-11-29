package com.example

import com.example.browser.BrowsingSessionMode
import com.example.browser.TabSession
import com.example.browser.TabSessionCoordinator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

class TabSessionCoordinatorTest {

    private fun webTab(id: String, incognito: Boolean, url: String = "https://example.com/$id"): TabSession =
        TabSession(
            id = id,
            isIncognito = incognito,
            isHomePage = false,
            url = url,
            title = "Page $id"
        )

    @Test
    fun `initial state starts in normal session with zero private tabs`() {
        val initial = TabSession(id = "n0", isIncognito = false)
        val coordinator = TabSessionCoordinator(initialNormalTab = initial)
        val snap = coordinator.currentSnapshot()

        assertEquals(BrowsingSessionMode.NORMAL, snap.activeMode)
        assertEquals(listOf("n0"), snap.normal.tabs.map { it.id })
        assertEquals("n0", snap.normal.activeTabId)
        assertTrue(snap.privateSession.tabs.isEmpty())
        assertNull(snap.privateSession.activeTabId)
        assertFalse(snap.activeTab.isIncognito)
    }

    @Test
    fun `closing normal tabs sequentially while private tabs exist never switches to private tab`() {
        val n0 = webTab("n0", incognito = false)
        val coordinator = TabSessionCoordinator(initialNormalTab = n0)
        coordinator.createTab(isIncognito = false, isDesktopMode = false, switchToTab = true, tabId = "n1")
        coordinator.createTab(isIncognito = false, isDesktopMode = false, switchToTab = true, tabId = "n2")
        coordinator.createTab(isIncognito = false, isDesktopMode = false, switchToTab = true, tabId = "n3")
        coordinator.createTab(isIncognito = true, isDesktopMode = false, switchToTab = false, tabId = "p0")
        coordinator.createTab(isIncognito = true, isDesktopMode = false, switchToTab = false, tabId = "p1")

        // Switch back to n2 and close multiple normal tabs repeatedly (reproduces reported ~2 tab close bug)
        coordinator.switchToTab("n2")
        assertEquals(BrowsingSessionMode.NORMAL, coordinator.currentSnapshot().activeMode)

        val close1 = coordinator.closeTab("n2")!!
        assertEquals(BrowsingSessionMode.NORMAL, close1.snapshot.activeMode)
        assertFalse(close1.snapshot.activeTab.isIncognito)
        assertEquals("n3", close1.snapshot.normal.activeTabId)

        val close2 = coordinator.closeTab("n3")!!
        assertEquals(BrowsingSessionMode.NORMAL, close2.snapshot.activeMode)
        assertFalse(close2.snapshot.activeTab.isIncognito)
        assertEquals("n1", close2.snapshot.normal.activeTabId)

        val close3 = coordinator.closeTab("n1")!!
        assertEquals(BrowsingSessionMode.NORMAL, close3.snapshot.activeMode)
        assertFalse(close3.snapshot.activeTab.isIncognito)
        assertEquals("n0", close3.snapshot.normal.activeTabId)

        // Private tabs remain untouched throughout
        assertEquals(listOf("p0", "p1"), close3.snapshot.privateSession.tabs.map { it.id })
        assertEquals("p0", close3.snapshot.privateSession.activeTabId)
    }

    @Test
    fun `closing final normal tab while private tabs exist creates fresh normal home tab and stays normal`() {
        val n0 = webTab("n0", incognito = false)
        val coordinator = TabSessionCoordinator(initialNormalTab = n0)
        coordinator.createTab(isIncognito = true, isDesktopMode = false, switchToTab = false, tabId = "p0")

        val outcome = coordinator.closeTab("n0")!!
        assertTrue(outcome.sessionBecameEmpty)
        assertEquals(BrowsingSessionMode.NORMAL, outcome.snapshot.activeMode)
        assertEquals(1, outcome.snapshot.normal.tabs.size)
        val replacement = outcome.snapshot.normal.tabs.first()
        assertNotEquals("n0", replacement.id)
        assertFalse(replacement.isIncognito)
        assertTrue(replacement.isHomePage)
        assertFalse(outcome.snapshot.activeTab.isIncognito)
        assertEquals(1, outcome.snapshot.privateSession.tabs.size)
    }

    @Test
    fun `closing private tabs resolves within private session and clears private state on final close`() {
        val n0 = webTab("n0", incognito = false)
        val coordinator = TabSessionCoordinator(initialNormalTab = n0)
        coordinator.createTab(isIncognito = true, isDesktopMode = false, switchToTab = true, tabId = "p0")
        coordinator.createTab(isIncognito = true, isDesktopMode = false, switchToTab = true, tabId = "p1")
        coordinator.createTab(isIncognito = true, isDesktopMode = false, switchToTab = true, tabId = "p2")

        // Close active p2 -> stays in private on p1
        val close1 = coordinator.closeTab("p2")!!
        assertFalse(close1.sessionBecameEmpty)
        assertEquals(BrowsingSessionMode.PRIVATE, close1.snapshot.activeMode)
        assertEquals("p1", close1.snapshot.privateSession.activeTabId)

        // Close active p1 -> stays in private on p0
        val close2 = coordinator.closeTab("p1")!!
        assertFalse(close2.sessionBecameEmpty)
        assertEquals(BrowsingSessionMode.PRIVATE, close2.snapshot.activeMode)
        assertEquals("p0", close2.snapshot.privateSession.activeTabId)

        // Close final p0 -> private session becomes empty & clears undo history; normal session untouched
        val close3 = coordinator.closeTab("p0")!!
        assertTrue(close3.sessionBecameEmpty)
        assertTrue(close3.destroyClosedImmediately)
        assertEquals(0, close3.remainingPrivateCount)
        assertTrue(close3.snapshot.privateSession.tabs.isEmpty())
        assertNull(close3.snapshot.privateSession.activeTabId)
        assertNull(close3.snapshot.privateSession.recentlyClosedTab)
        assertEquals(listOf("n0"), close3.snapshot.normal.tabs.map { it.id })

        // Explicit exit returns to preserved Normal tab
        val exited = coordinator.exitPrivateBrowsingToNormal()
        assertEquals(BrowsingSessionMode.NORMAL, exited.activeMode)
        assertEquals("n0", exited.activeTabId)
    }

    @Test
    fun `closing inactive private tab while in normal mode never disrupts normal active tab`() {
        val n0 = webTab("n0", incognito = false)
        val coordinator = TabSessionCoordinator(initialNormalTab = n0)
        coordinator.createTab(isIncognito = true, isDesktopMode = false, switchToTab = false, tabId = "p0")
        coordinator.createTab(isIncognito = true, isDesktopMode = false, switchToTab = false, tabId = "p1")

        val outcome = coordinator.closeTab("p0")!!
        assertFalse(outcome.closedWasActiveOverall)
        assertEquals(BrowsingSessionMode.NORMAL, outcome.snapshot.activeMode)
        assertEquals("n0", outcome.snapshot.activeTabId)
        assertEquals(listOf("p1"), outcome.snapshot.privateSession.tabs.map { it.id })
    }

    @Test
    fun `undo stacks are strictly isolated between normal and private sessions`() {
        val n0 = webTab("n0", incognito = false)
        val coordinator = TabSessionCoordinator(initialNormalTab = n0)
        coordinator.createTab(isIncognito = false, isDesktopMode = false, switchToTab = true, tabId = "n1")
        coordinator.createTab(isIncognito = true, isDesktopMode = false, switchToTab = false, tabId = "p0")
        coordinator.createTab(isIncognito = true, isDesktopMode = false, switchToTab = false, tabId = "p1")

        // Close a Private tab and a Normal tab
        coordinator.closeTab("p0")
        coordinator.closeTab("n1")

        val snap = coordinator.currentSnapshot()
        assertEquals("n1", snap.normal.recentlyClosedTab?.tab?.id)
        assertEquals("p0", snap.privateSession.recentlyClosedTab?.tab?.id)

        // Undoing Normal restores n1 only and leaves Private undo stack intact
        val undoneNormal = coordinator.undoCloseTab(forIncognito = false)!!
        assertEquals("n1", undoneNormal.restoredTab.id)
        assertNull(undoneNormal.snapshot.normal.recentlyClosedTab)
        assertEquals("p0", undoneNormal.snapshot.privateSession.recentlyClosedTab?.tab?.id)
        assertEquals(listOf("n0", "n1"), undoneNormal.snapshot.normal.tabs.map { it.id })
        assertEquals(listOf("p1"), undoneNormal.snapshot.privateSession.tabs.map { it.id })

        // Undoing Private restores p0 at original index 0 without touching Normal
        val undonePrivate = coordinator.undoCloseTab(forIncognito = true)!!
        assertEquals("p0", undonePrivate.restoredTab.id)
        assertNull(undonePrivate.snapshot.privateSession.recentlyClosedTab)
        assertEquals(listOf("p0", "p1"), undonePrivate.snapshot.privateSession.tabs.map { it.id })
        assertEquals(listOf("n0", "n1"), undonePrivate.snapshot.normal.tabs.map { it.id })
    }

    @Test
    fun `undoing private close when normal has one blank home tab does not replace normal home tab`() {
        val blankHome = TabSession(id = "home", isIncognito = false, isHomePage = true, url = "")
        val coordinator = TabSessionCoordinator(initialNormalTab = blankHome)
        coordinator.createTab(isIncognito = true, isDesktopMode = false, switchToTab = true, tabId = "p0")
        coordinator.createTab(isIncognito = true, isDesktopMode = false, switchToTab = true, tabId = "p1")

        coordinator.closeTab("p0")
        // Attempt Normal undo -> nothing in Normal history
        assertNull(coordinator.undoCloseTab(forIncognito = false))
        assertEquals(listOf("home"), coordinator.normalTabs().map { it.id })

        // Private undo restores p0 into Private only, preserving Normal's blank home tab
        val undonePrivate = coordinator.undoCloseTab(forIncognito = true)!!
        assertEquals(listOf("home"), undonePrivate.snapshot.normal.tabs.map { it.id })
        assertEquals(listOf("p0", "p1"), undonePrivate.snapshot.privateSession.tabs.map { it.id })
    }

    @Test
    fun `closeAllTabs affects only the targeted session`() {
        val n0 = webTab("n0", incognito = false)
        val coordinator = TabSessionCoordinator(initialNormalTab = n0)
        coordinator.createTab(isIncognito = false, isDesktopMode = false, switchToTab = true, tabId = "n1")
        coordinator.createTab(isIncognito = true, isDesktopMode = false, switchToTab = false, tabId = "p0")
        coordinator.createTab(isIncognito = true, isDesktopMode = false, switchToTab = false, tabId = "p1")

        val closePrivate = coordinator.closeAllTabs(incognitoOnly = true)
        assertEquals(2, closePrivate.closedTabs.size)
        assertTrue(closePrivate.snapshot.privateSession.tabs.isEmpty())
        assertEquals(listOf("n0", "n1"), closePrivate.snapshot.normal.tabs.map { it.id })

        coordinator.createTab(isIncognito = true, isDesktopMode = false, switchToTab = false, tabId = "p2")
        val closeNormal = coordinator.closeAllTabs(incognitoOnly = false)
        assertEquals(2, closeNormal.closedTabs.size)
        assertEquals(1, closeNormal.snapshot.normal.tabs.size)
        assertTrue(closeNormal.snapshot.normal.tabs.first().isHomePage)
        assertEquals(listOf("p2"), closeNormal.snapshot.privateSession.tabs.map { it.id })
    }

    @Test
    fun `topic grouping and tab reordering operate independently per session`() {
        val n0 = webTab("n0", incognito = false, url = "https://github.com/nova")
        val coordinator = TabSessionCoordinator(initialNormalTab = n0)
        coordinator.createTab(isIncognito = false, isDesktopMode = false, switchToTab = true, tabId = "n1")
        coordinator.createTab(isIncognito = true, isDesktopMode = false, switchToTab = false, tabId = "p0")
        coordinator.createTab(isIncognito = true, isDesktopMode = false, switchToTab = false, tabId = "p1")

        val (normalGrouped, afterNormalGroup) = coordinator.toggleTopicGrouping(forIncognito = false)
        assertTrue(normalGrouped)
        assertTrue(afterNormalGroup.normal.isTopicGroupingActive)
        assertFalse(afterNormalGroup.privateSession.isTopicGroupingActive)
        assertNotNull(afterNormalGroup.normal.tabs.first().topicGroup)
        assertNull(afterNormalGroup.privateSession.tabs.first().topicGroup)

        assertTrue(coordinator.reorderTab("n0", 1))
        assertEquals(listOf("n1", "n0"), coordinator.normalTabs().map { it.id })
        assertEquals(listOf("p0", "p1"), coordinator.privateTabs().map { it.id })

        assertTrue(coordinator.reorderTab("p1", 0))
        assertEquals(listOf("p1", "p0"), coordinator.privateTabs().map { it.id })
        assertEquals(listOf("n1", "n0"), coordinator.normalTabs().map { it.id })
    }

    @Test
    fun `replaceNormalSessionTabs preserves private tabs and strips any incognito flag`() {
        val n0 = webTab("n0", incognito = false)
        val coordinator = TabSessionCoordinator(initialNormalTab = n0)
        coordinator.createTab(isIncognito = true, isDesktopMode = false, switchToTab = true, tabId = "p0")

        val restored = listOf(
            webTab("r0", incognito = true), // deliberately pass true to test sanitization
            webTab("r1", incognito = false)
        )
        val (evicted, snap) = coordinator.replaceNormalSessionTabs(
            restoredTabs = restored,
            activeIndex = 1,
            switchToNormalMode = false
        )

        assertEquals(listOf("n0"), evicted.map { it.id })
        assertEquals(listOf("r0", "r1"), snap.normal.tabs.map { it.id })
        assertTrue(snap.normal.tabs.none { it.isIncognito })
        assertEquals("r1", snap.normal.activeTabId)
        assertEquals(listOf("p0"), snap.privateSession.tabs.map { it.id })
        assertEquals(BrowsingSessionMode.PRIVATE, snap.activeMode)
    }

    @Test
    fun `concurrent create switch and close operations maintain strict session invariants`() {
        val coordinator = TabSessionCoordinator(initialNormalTab = webTab("n_seed", incognito = false))
        val threadCount = 6
        val pool = Executors.newFixedThreadPool(threadCount)
        val startLatch = CountDownLatch(1)
        val doneLatch = CountDownLatch(threadCount)
        val failure = AtomicReference<Throwable?>(null)

        repeat(threadCount) { worker ->
            pool.submit {
                try {
                    startLatch.await(5, TimeUnit.SECONDS)
                    repeat(80) { step ->
                        val isPrivate = (worker + step) % 2 == 1
                        val id = "w${worker}_s$step"
                        coordinator.createTab(
                            isIncognito = isPrivate,
                            isDesktopMode = false,
                            switchToTab = step % 3 == 0,
                            tabId = id
                        )
                        if (step % 4 == 0) {
                            coordinator.switchToTab(id)
                        }
                        if (step % 2 == 0) {
                            coordinator.closeTab(id)
                        }
                        val snap = coordinator.currentSnapshot()
                        assertTrue(snap.normal.tabs.isNotEmpty())
                        assertTrue(snap.normal.tabs.all { !it.isIncognito })
                        assertTrue(snap.privateSession.tabs.all { it.isIncognito })
                        assertTrue(snap.normal.tabs.any { it.id == snap.normal.activeTabId })
                        val activePriv = snap.privateSession.activeTabId
                        if (snap.privateSession.tabs.isEmpty()) {
                            assertNull(activePriv)
                        } else {
                            assertTrue(snap.privateSession.tabs.any { it.id == activePriv })
                        }
                        val overlap = snap.normal.tabs.map { it.id }.toSet()
                            .intersect(snap.privateSession.tabs.map { it.id }.toSet())
                        assertTrue(overlap.isEmpty())
                    }
                } catch (t: Throwable) {
                    failure.compareAndSet(null, t)
                } finally {
                    doneLatch.countDown()
                }
            }
        }

        startLatch.countDown()
        assertTrue(doneLatch.await(15, TimeUnit.SECONDS))
        pool.shutdownNow()
        failure.get()?.let { throw AssertionError("Concurrency failure", it) }
    }

    @Test
    fun `closeOtherTabs keeps target tab and isolates Normal and Private sessions`() {
        val n0 = webTab("n0", incognito = false)
        val coordinator = TabSessionCoordinator(initialNormalTab = n0)
        coordinator.createTab(isIncognito = false, isDesktopMode = false, switchToTab = true, tabId = "n1")
        coordinator.createTab(isIncognito = false, isDesktopMode = false, switchToTab = true, tabId = "n2")
        coordinator.createTab(isIncognito = true, isDesktopMode = false, switchToTab = false, tabId = "p0")
        coordinator.createTab(isIncognito = true, isDesktopMode = false, switchToTab = false, tabId = "p1")

        // Keeping n1 closes n0 and n2, leaves Private tabs p0 and p1 intact
        val normalOutcome = coordinator.closeOtherTabs("n1")!!
        assertEquals(setOf("n0", "n2"), normalOutcome.closedTabs.map { it.id }.toSet())
        assertEquals(listOf("n1"), normalOutcome.snapshot.normal.tabs.map { it.id })
        assertEquals("n1", normalOutcome.snapshot.normal.activeTabId)
        assertEquals(listOf("p0", "p1"), normalOutcome.snapshot.privateSession.tabs.map { it.id })

        // Single tab in normal session returns null (nothing else to close)
        assertNull(coordinator.closeOtherTabs("n1"))

        // Keeping p0 closes p1 without touching Normal tab n1
        val privateOutcome = coordinator.closeOtherTabs("p0")!!
        assertEquals(listOf("p1"), privateOutcome.closedTabs.map { it.id })
        assertEquals(listOf("p0"), privateOutcome.snapshot.privateSession.tabs.map { it.id })
        assertEquals(listOf("n1"), privateOutcome.snapshot.normal.tabs.map { it.id })
    }
}
