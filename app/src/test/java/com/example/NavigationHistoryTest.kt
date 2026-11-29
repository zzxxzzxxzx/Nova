package com.example

import com.example.ui.NavDestination
import com.example.ui.NavigationHistoryManager
import com.example.ui.SettingsCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NavigationHistoryTest {

    @Test
    fun `initial state sits at Browser root and cannot pop`() {
        val manager = NavigationHistoryManager()
        assertEquals(NavDestination.Browser, manager.current())
        assertEquals(1, manager.depth())
        assertFalse(manager.canPop())
        assertNull(manager.pop())
    }

    @Test
    fun `multi-step nested settings and security dashboard navigation unwinds in exact reverse order`() {
        val manager = NavigationHistoryManager()

        manager.push(NavDestination.Settings())
        manager.push(NavDestination.Settings(SettingsCategory.PRIVACY_SECURITY, "third_party_cookies"))
        manager.push(NavDestination.SecurityDashboard)

        assertEquals(NavDestination.SecurityDashboard, manager.current())
        assertEquals(4, manager.depth())
        assertTrue(manager.canPop())

        val backToCategory = manager.pop()
        assertEquals(
            NavDestination.Settings(SettingsCategory.PRIVACY_SECURITY, "third_party_cookies"),
            backToCategory
        )

        val backToSettingsRoot = manager.pop()
        assertEquals(NavDestination.Settings(null, null), backToSettingsRoot)

        val backToBrowser = manager.pop()
        assertEquals(NavDestination.Browser, backToBrowser)

        assertFalse(manager.canPop())
        assertNull(manager.pop())
    }

    @Test
    fun `consecutive duplicate destinations are ignored and switching settings categories preserves settings root`() {
        val manager = NavigationHistoryManager()
        manager.push(NavDestination.Downloads)
        manager.push(NavDestination.Downloads)
        assertEquals(2, manager.depth())

        manager.push(NavDestination.Settings())
        manager.push(NavDestination.Settings(SettingsCategory.GENERAL, "desktop_mode"))
        manager.push(NavDestination.Settings(SettingsCategory.PERFORMANCE, "display_refresh"))
        assertEquals(4, manager.depth())

        assertEquals(NavDestination.Settings(null, null), manager.pop())
        assertEquals(NavDestination.Downloads, manager.pop())
        assertEquals(NavDestination.Browser, manager.pop())
    }

    @Test
    fun `resetToBrowser clears entire stack back to root`() {
        val manager = NavigationHistoryManager()
        manager.push(NavDestination.TabOverview)
        manager.push(NavDestination.Settings())
        manager.push(NavDestination.QrScanner)
        assertTrue(manager.depth() > 1)

        manager.resetToBrowser()
        assertEquals(NavDestination.Browser, manager.current())
        assertEquals(1, manager.depth())
        assertFalse(manager.canPop())
    }

    @Test
    fun `browser to bookmarks to history unwinds in exact reverse sequence`() {
        val manager = NavigationHistoryManager()

        manager.push(NavDestination.Bookmarks)
        manager.push(NavDestination.History)

        assertEquals(
            listOf(NavDestination.Browser, NavDestination.Bookmarks, NavDestination.History),
            manager.snapshot()
        )
        assertEquals(NavDestination.Bookmarks, manager.pop())
        assertEquals(NavDestination.Browser, manager.pop())
        assertNull(manager.pop())
    }

    @Test
    fun `tab overview to browser back sequence unwinds cleanly even after repeated pushes`() {
        val manager = NavigationHistoryManager()
        manager.push(NavDestination.TabOverview)
        manager.push(NavDestination.TabOverview)
        assertEquals(2, manager.depth())

        assertEquals(NavDestination.Browser, manager.pop())
        assertFalse(manager.canPop())
    }
}
