package com.example.ui

sealed interface NavDestination {
    val screen: NovaScreen

    data object Browser : NavDestination {
        override val screen: NovaScreen = NovaScreen.BROWSER
    }

    data object TabOverview : NavDestination {
        override val screen: NovaScreen = NovaScreen.TAB_OVERVIEW
    }

    data class Settings(
        val category: SettingsCategory? = null,
        val highlightedKey: String? = null
    ) : NavDestination {
        override val screen: NovaScreen = NovaScreen.SETTINGS
    }

    data object Bookmarks : NavDestination {
        override val screen: NovaScreen = NovaScreen.BOOKMARKS
    }

    data object History : NavDestination {
        override val screen: NovaScreen = NovaScreen.HISTORY
    }

    data object Downloads : NavDestination {
        override val screen: NovaScreen = NovaScreen.DOWNLOADS
    }

    data object SecurityDashboard : NavDestination {
        override val screen: NovaScreen = NovaScreen.SECURITY_DASHBOARD
    }

    data object QrScanner : NavDestination {
        override val screen: NovaScreen = NovaScreen.QR_SCANNER
    }

    data object ReadingList : NavDestination {
        override val screen: NovaScreen = NovaScreen.READING_LIST
    }

    data object NotesClips : NavDestination {
        override val screen: NovaScreen = NovaScreen.NOTES_CLIPS
    }

    data object Diagnostics : NavDestination {
        override val screen: NovaScreen = NovaScreen.DIAGNOSTICS
    }

    data object WallpaperStudio : NavDestination {
        override val screen: NovaScreen = NovaScreen.WALLPAPER_STUDIO
    }

    data object Automation : NavDestination {
        override val screen: NovaScreen = NovaScreen.AUTOMATION
    }
}

/**
 * Pure, thread-safe navigation history manager maintaining the exact visited destination stack.
 * The root entry is always [NavDestination.Browser].
 */
class NavigationHistoryManager {
    private val lock = Any()
    private var stack: List<NavDestination> = listOf(NavDestination.Browser)

    fun current(): NavDestination = synchronized(lock) { stack.last() }

    fun snapshot(): List<NavDestination> = synchronized(lock) { stack }

    fun depth(): Int = synchronized(lock) { stack.size }

    fun canPop(): Boolean = synchronized(lock) { stack.size > 1 }

    fun push(destination: NavDestination): List<NavDestination> = synchronized(lock) {
        if (destination is NavDestination.Browser) {
            stack = listOf(NavDestination.Browser)
            return@synchronized stack
        }

        val top = stack.last()
        if (top is NavDestination.Settings && destination is NavDestination.Settings) {
            if (top.category == destination.category) {
                if (top.highlightedKey != destination.highlightedKey) {
                    stack = stack.dropLast(1) + destination
                }
                return@synchronized stack
            }
            // If currently on a Settings subpage and jumping to another Settings category (e.g. from search),
            // keep Settings(null) underneath so Back returns to Settings main screen.
            if (top.category != null && destination.category != null) {
                stack = stack.dropLast(1) + destination
                return@synchronized stack
            }
            if (top.category != null && destination.category == null) {
                // Navigating back up to Settings root
                val rootIdx = stack.indexOfLast { it is NavDestination.Settings && it.category == null }
                stack = if (rootIdx >= 0) {
                    stack.take(rootIdx + 1)
                } else {
                    stack.dropLast(1) + destination
                }
                return@synchronized stack
            }
        }

        if (top == destination) {
            return@synchronized stack
        }

        val combined = stack + destination
        stack = if (combined.size > MAX_HISTORY_DEPTH) {
            listOf(NavDestination.Browser) + combined.takeLast(MAX_HISTORY_DEPTH - 1)
        } else {
            combined
        }
        stack
    }

    fun pop(): NavDestination? = synchronized(lock) {
        if (stack.size <= 1) return@synchronized null
        stack = stack.dropLast(1)
        stack.last()
    }

    fun resetToBrowser(): List<NavDestination> = synchronized(lock) {
        stack = listOf(NavDestination.Browser)
        stack
    }

    companion object {
        private const val MAX_HISTORY_DEPTH = 32

        fun fromScreen(screen: NovaScreen): NavDestination = when (screen) {
            NovaScreen.BROWSER -> NavDestination.Browser
            NovaScreen.TAB_OVERVIEW -> NavDestination.TabOverview
            NovaScreen.SETTINGS -> NavDestination.Settings()
            NovaScreen.BOOKMARKS -> NavDestination.Bookmarks
            NovaScreen.HISTORY -> NavDestination.History
            NovaScreen.DOWNLOADS -> NavDestination.Downloads
            NovaScreen.SECURITY_DASHBOARD -> NavDestination.SecurityDashboard
            NovaScreen.QR_SCANNER -> NavDestination.QrScanner
            NovaScreen.READING_LIST -> NavDestination.ReadingList
            NovaScreen.NOTES_CLIPS -> NavDestination.NotesClips
            NovaScreen.DIAGNOSTICS -> NavDestination.Diagnostics
            NovaScreen.WALLPAPER_STUDIO -> NavDestination.WallpaperStudio
            NovaScreen.AUTOMATION -> NavDestination.Automation
        }
    }
}
