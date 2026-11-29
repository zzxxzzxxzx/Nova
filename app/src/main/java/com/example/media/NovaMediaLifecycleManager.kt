package com.example.media

import android.content.Context
import com.example.browser.TabSession
import java.util.concurrent.ConcurrentHashMap

class NovaMediaLifecycleManager(private val context: Context) {

    private val mediaSessions = ConcurrentHashMap<String, WebMediaSnapshot>()
    private val userDismissedMedia = ConcurrentHashMap<String, Boolean>()

    fun updateMediaSnapshot(tabId: String, snapshot: WebMediaSnapshot) {
        mediaSessions[tabId] = snapshot
    }

    fun markUserDismissed(tabId: String) {
        userDismissedMedia[tabId] = true
    }

    fun isUserDismissed(tabId: String): Boolean = userDismissedMedia[tabId] == true

    fun clearTabMedia(tabId: String) {
        mediaSessions.remove(tabId)
        userDismissedMedia.remove(tabId)
    }

    fun getActiveMediaCount(): Int = mediaSessions.values.count { it.isActivelyPlaying }

    fun syncBackgroundPlaybackService(
        backgroundPlaybackEnabled: Boolean,
        activeTab: TabSession?,
        allTabs: List<TabSession>
    ) {
        val hasActivePlayingTab = allTabs.any { tab ->
            tab.isMediaPlaying && !tab.isHomePage && !tab.isSuspended
        }

        if (backgroundPlaybackEnabled && hasActivePlayingTab) {
            val primaryPlayingTab = allTabs.firstOrNull { it.isMediaPlaying && !it.isHomePage && !it.isSuspended }
                ?: activeTab
            if (primaryPlayingTab != null && primaryPlayingTab.isMediaPlaying) {
                val host = com.example.browser.BrowserUrlUtils.extractDisplayHost(primaryPlayingTab.url)
                MediaPlaybackService.startOrUpdate(
                    context = context,
                    title = primaryPlayingTab.title.ifBlank { "NOVA Web Media" },
                    origin = host,
                    isPlaying = true
                )
            }
        } else {
            MediaPlaybackService.stop(context)
        }
    }
}
