package com.example.browser

import com.example.ui.RecentlyClosedTab
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

enum class BrowsingSessionMode {
    NORMAL,
    PRIVATE
}

data class NormalSessionState(
    val profileId: String = "default",
    val tabs: List<TabSession>,
    val activeTabId: String,
    val closedTabHistory: List<RecentlyClosedTab> = emptyList(),
    val isTopicGroupingActive: Boolean = false
) {
    val recentlyClosedTab: RecentlyClosedTab?
        get() = closedTabHistory.lastOrNull()

    val activeTab: TabSession
        get() = tabs.firstOrNull { it.id == activeTabId } ?: tabs.first()
}

data class PrivateSessionState(
    val tabs: List<TabSession> = emptyList(),
    val activeTabId: String? = null,
    val closedTabHistory: List<RecentlyClosedTab> = emptyList(),
    val isTopicGroupingActive: Boolean = false
) {
    val recentlyClosedTab: RecentlyClosedTab?
        get() = closedTabHistory.lastOrNull()

    val activeTab: TabSession?
        get() = tabs.firstOrNull { it.id == activeTabId } ?: tabs.lastOrNull()
}

data class TabSessionsSnapshot(
    val activeMode: BrowsingSessionMode,
    val normal: NormalSessionState,
    val privateSession: PrivateSessionState
) {
    val activeTab: TabSession
        get() = when (activeMode) {
            BrowsingSessionMode.NORMAL -> normal.activeTab
            BrowsingSessionMode.PRIVATE -> privateSession.activeTab ?: normal.activeTab
        }

    val activeTabId: String
        get() = activeTab.id

    val activeSessionTabs: List<TabSession>
        get() = when (activeMode) {
            BrowsingSessionMode.NORMAL -> normal.tabs
            BrowsingSessionMode.PRIVATE -> privateSession.tabs
        }

    val combinedTabs: List<TabSession>
        get() = normal.tabs + privateSession.tabs
}

data class TabCloseOutcome(
    val closedTab: TabSession,
    val closedWasActiveOverall: Boolean,
    val sessionBecameEmpty: Boolean,
    val evictedUndoTab: TabSession? = null,
    val evictedUndoTabs: List<TabSession> = listOfNotNull(evictedUndoTab),
    val destroyClosedImmediately: Boolean,
    val remainingPrivateCount: Int,
    val snapshot: TabSessionsSnapshot
)

data class CloseAllOutcome(
    val closedTabs: List<TabSession>,
    val clearedPendingUndoTabs: List<TabSession>,
    val activeWasClosed: Boolean,
    val remainingPrivateCount: Int,
    val snapshot: TabSessionsSnapshot
)

data class UndoCloseOutcome(
    val restoredTab: TabSession,
    val snapshot: TabSessionsSnapshot
)

/**
 * Thread-safe coordinator enforcing strict separation between Normal and Private tab sessions.
 *
 * Normal and Private sessions maintain independent tab lists, active tab IDs, closed-tab undo
 * histories, and topic grouping flags. Closing, selecting, reordering, restoring, or bulk-closing
 * tabs in one session can never activate or mutate tabs in the other session.
 */
class TabSessionCoordinator(
    initialNormalTab: TabSession = TabSession(isIncognito = false)
) {
    private val lock = Any()

    private val _snapshot = MutableStateFlow(
        TabSessionsSnapshot(
            activeMode = BrowsingSessionMode.NORMAL,
            normal = NormalSessionState(
                tabs = listOf(initialNormalTab.copy(isIncognito = false)),
                activeTabId = initialNormalTab.id
            ),
            privateSession = PrivateSessionState()
        )
    )
    val snapshot: StateFlow<TabSessionsSnapshot> = _snapshot.asStateFlow()

    fun currentSnapshot(): TabSessionsSnapshot = _snapshot.value

    fun getActiveTab(): TabSession = _snapshot.value.activeTab

    fun findTab(tabId: String): TabSession? {
        val current = _snapshot.value
        return current.normal.tabs.firstOrNull { it.id == tabId }
            ?: current.privateSession.tabs.firstOrNull { it.id == tabId }
    }

    fun normalTabs(): List<TabSession> = _snapshot.value.normal.tabs

    fun privateTabs(): List<TabSession> = _snapshot.value.privateSession.tabs

    fun createTab(
        isIncognito: Boolean,
        isDesktopMode: Boolean,
        switchToTab: Boolean = true,
        tabId: String = UUID.randomUUID().toString(),
        profileId: String = _snapshot.value.normal.profileId
    ): Pair<TabSession, TabSessionsSnapshot> = synchronized(lock) {
        val prev = _snapshot.value
        val newTab = TabSession(
            id = tabId,
            profileId = if (isIncognito) "incognito" else profileId,
            isIncognito = isIncognito,
            isDesktopMode = isDesktopMode
        )
        val next = if (!isIncognito) {
            val updatedNormal = prev.normal.copy(
                tabs = prev.normal.tabs + newTab,
                activeTabId = if (switchToTab) newTab.id else prev.normal.activeTabId
            )
            prev.copy(
                activeMode = if (switchToTab) BrowsingSessionMode.NORMAL else prev.activeMode,
                normal = updatedNormal
            )
        } else {
            val updatedPrivate = prev.privateSession.copy(
                tabs = prev.privateSession.tabs + newTab,
                activeTabId = if (switchToTab || prev.privateSession.activeTabId == null) {
                    newTab.id
                } else {
                    prev.privateSession.activeTabId
                }
            )
            prev.copy(
                activeMode = if (switchToTab) BrowsingSessionMode.PRIVATE else prev.activeMode,
                privateSession = updatedPrivate
            )
        }
        _snapshot.value = next
        newTab to next
    }

    fun switchToTab(tabId: String, nowMillis: Long = System.currentTimeMillis()): TabSession? =
        synchronized(lock) {
            val prev = _snapshot.value
            val normalMatch = prev.normal.tabs.firstOrNull { it.id == tabId }
            if (normalMatch != null) {
                val updated = normalMatch.copy(lastActiveAt = nowMillis)
                val next = prev.copy(
                    activeMode = BrowsingSessionMode.NORMAL,
                    normal = prev.normal.copy(
                        tabs = prev.normal.tabs.map { if (it.id == tabId) updated else it },
                        activeTabId = tabId
                    )
                )
                _snapshot.value = next
                return@synchronized updated
            }

            val privateMatch = prev.privateSession.tabs.firstOrNull { it.id == tabId }
            if (privateMatch != null) {
                val updated = privateMatch.copy(lastActiveAt = nowMillis)
                val next = prev.copy(
                    activeMode = BrowsingSessionMode.PRIVATE,
                    privateSession = prev.privateSession.copy(
                        tabs = prev.privateSession.tabs.map { if (it.id == tabId) updated else it },
                        activeTabId = tabId
                    )
                )
                _snapshot.value = next
                return@synchronized updated
            }

            null
        }

    fun exitPrivateBrowsingToNormal(): TabSessionsSnapshot = synchronized(lock) {
        val prev = _snapshot.value
        if (prev.activeMode == BrowsingSessionMode.NORMAL) return@synchronized prev
        val next = prev.copy(activeMode = BrowsingSessionMode.NORMAL)
        _snapshot.value = next
        next
    }

    fun closeTab(tabId: String): TabCloseOutcome? = synchronized(lock) {
        val prev = _snapshot.value

        // Check Normal session first
        val normalIndex = prev.normal.tabs.indexOfFirst { it.id == tabId }
        if (normalIndex >= 0) {
            val target = prev.normal.tabs[normalIndex]
            val closedWasActiveOverall =
                prev.activeMode == BrowsingSessionMode.NORMAL && prev.normal.activeTabId == tabId
            val remaining = prev.normal.tabs.filterNot { it.id == tabId }

            val canOfferUndo = !target.isHomePage || prev.normal.tabs.size > 1
            val evictedUndo = if (canOfferUndo && prev.normal.closedTabHistory.size >= MAX_UNDO_HISTORY) {
                prev.normal.closedTabHistory.firstOrNull()?.tab
            } else {
                null
            }
            val nextHistory = if (canOfferUndo) {
                val candidate = RecentlyClosedTab(
                    tab = target.copy(isMediaPlaying = false, hasActiveMediaSession = false),
                    index = normalIndex
                )
                (prev.normal.closedTabHistory + candidate).takeLast(MAX_UNDO_HISTORY)
            } else {
                prev.normal.closedTabHistory
            }

            val updatedNormal = if (remaining.isEmpty()) {
                val replacement = TabSession(profileId = prev.normal.profileId, isIncognito = false)
                prev.normal.copy(
                    tabs = listOf(replacement),
                    activeTabId = replacement.id,
                    closedTabHistory = nextHistory
                )
            } else {
                val nextActiveNormalId = if (prev.normal.activeTabId == tabId) {
                    remaining[normalIndex.coerceAtMost(remaining.lastIndex)].id
                } else {
                    prev.normal.activeTabId
                }
                prev.normal.copy(
                    tabs = remaining,
                    activeTabId = nextActiveNormalId,
                    closedTabHistory = nextHistory
                )
            }

            // Closing a Normal tab NEVER switches activeMode to PRIVATE
            val next = prev.copy(
                activeMode = prev.activeMode,
                normal = updatedNormal
            )
            _snapshot.value = next
            return@synchronized TabCloseOutcome(
                closedTab = target,
                closedWasActiveOverall = closedWasActiveOverall,
                sessionBecameEmpty = remaining.isEmpty(),
                evictedUndoTab = evictedUndo,
                destroyClosedImmediately = !canOfferUndo,
                remainingPrivateCount = prev.privateSession.tabs.size,
                snapshot = next
            )
        }

        // Check Private session
        val privateIndex = prev.privateSession.tabs.indexOfFirst { it.id == tabId }
        if (privateIndex >= 0) {
            val target = prev.privateSession.tabs[privateIndex]
            val closedWasActiveOverall =
                prev.activeMode == BrowsingSessionMode.PRIVATE && prev.privateSession.activeTabId == tabId
            val remaining = prev.privateSession.tabs.filterNot { it.id == tabId }

            if (remaining.isEmpty()) {
                val evictedUndoList = prev.privateSession.closedTabHistory.map { it.tab }
                val updatedPrivate = prev.privateSession.copy(
                    tabs = emptyList(),
                    activeTabId = null,
                    closedTabHistory = emptyList()
                )
                // Keep activeMode unchanged here; UI/navigation explicitly decides exit from empty Private session
                val next = prev.copy(privateSession = updatedPrivate)
                _snapshot.value = next
                return@synchronized TabCloseOutcome(
                    closedTab = target,
                    closedWasActiveOverall = closedWasActiveOverall,
                    sessionBecameEmpty = true,
                    evictedUndoTab = evictedUndoList.lastOrNull(),
                    evictedUndoTabs = evictedUndoList,
                    destroyClosedImmediately = true,
                    remainingPrivateCount = 0,
                    snapshot = next
                )
            } else {
                val evictedUndo = if (prev.privateSession.closedTabHistory.size >= MAX_UNDO_HISTORY) {
                    prev.privateSession.closedTabHistory.firstOrNull()?.tab
                } else {
                    null
                }
                val nextActivePrivateId = if (prev.privateSession.activeTabId == tabId) {
                    remaining[privateIndex.coerceAtMost(remaining.lastIndex)].id
                } else {
                    prev.privateSession.activeTabId
                }
                val candidate = RecentlyClosedTab(
                    tab = target.copy(isMediaPlaying = false, hasActiveMediaSession = false),
                    index = privateIndex
                )
                val updatedPrivate = prev.privateSession.copy(
                    tabs = remaining,
                    activeTabId = nextActivePrivateId,
                    closedTabHistory = (prev.privateSession.closedTabHistory + candidate).takeLast(MAX_UNDO_HISTORY)
                )
                val next = prev.copy(privateSession = updatedPrivate)
                _snapshot.value = next
                return@synchronized TabCloseOutcome(
                    closedTab = target,
                    closedWasActiveOverall = closedWasActiveOverall,
                    sessionBecameEmpty = false,
                    evictedUndoTab = evictedUndo,
                    destroyClosedImmediately = false,
                    remainingPrivateCount = remaining.size,
                    snapshot = next
                )
            }
        }

        null
    }

    fun undoCloseTab(forIncognito: Boolean): UndoCloseOutcome? = synchronized(lock) {
        val prev = _snapshot.value
        if (!forIncognito) {
            val pending = prev.normal.recentlyClosedTab ?: return@synchronized null
            val restHistory = prev.normal.closedTabHistory.dropLast(1)
            val mutable = prev.normal.tabs.toMutableList()
            if (mutable.size == 1 &&
                mutable.first().isHomePage &&
                mutable.first().url.isBlank() &&
                mutable.first().id != pending.tab.id &&
                !pending.tab.isHomePage
            ) {
                mutable[0] = pending.tab
            } else if (mutable.none { it.id == pending.tab.id }) {
                val insertAt = pending.index.coerceIn(0, mutable.size)
                mutable.add(insertAt, pending.tab)
            }
            val next = prev.copy(
                activeMode = BrowsingSessionMode.NORMAL,
                normal = prev.normal.copy(
                    tabs = mutable,
                    activeTabId = pending.tab.id,
                    closedTabHistory = restHistory
                )
            )
            _snapshot.value = next
            return@synchronized UndoCloseOutcome(restoredTab = pending.tab, snapshot = next)
        } else {
            val pending = prev.privateSession.recentlyClosedTab ?: return@synchronized null
            val restHistory = prev.privateSession.closedTabHistory.dropLast(1)
            val mutable = prev.privateSession.tabs.toMutableList()
            if (mutable.none { it.id == pending.tab.id }) {
                val insertAt = pending.index.coerceIn(0, mutable.size)
                mutable.add(insertAt, pending.tab)
            }
            val next = prev.copy(
                activeMode = BrowsingSessionMode.PRIVATE,
                privateSession = prev.privateSession.copy(
                    tabs = mutable,
                    activeTabId = pending.tab.id,
                    closedTabHistory = restHistory
                )
            )
            _snapshot.value = next
            return@synchronized UndoCloseOutcome(restoredTab = pending.tab, snapshot = next)
        }
    }

    fun consumeTopUndoTab(forIncognito: Boolean): TabSession? = synchronized(lock) {
        val prev = _snapshot.value
        if (!forIncognito) {
            val top = prev.normal.recentlyClosedTab ?: return@synchronized null
            _snapshot.value = prev.copy(
                normal = prev.normal.copy(closedTabHistory = prev.normal.closedTabHistory.dropLast(1))
            )
            top.tab
        } else {
            val top = prev.privateSession.recentlyClosedTab ?: return@synchronized null
            _snapshot.value = prev.copy(
                privateSession = prev.privateSession.copy(
                    closedTabHistory = prev.privateSession.closedTabHistory.dropLast(1)
                )
            )
            top.tab
        }
    }

    fun clearClosedTabHistory(forIncognito: Boolean): List<TabSession> = synchronized(lock) {
        val prev = _snapshot.value
        if (!forIncognito) {
            val pending = prev.normal.closedTabHistory.map { it.tab }
            if (pending.isNotEmpty()) {
                _snapshot.value = prev.copy(normal = prev.normal.copy(closedTabHistory = emptyList()))
            }
            pending
        } else {
            val pending = prev.privateSession.closedTabHistory.map { it.tab }
            if (pending.isNotEmpty()) {
                _snapshot.value = prev.copy(
                    privateSession = prev.privateSession.copy(closedTabHistory = emptyList())
                )
            }
            pending
        }
    }

    fun closeAllTabs(incognitoOnly: Boolean): CloseAllOutcome = synchronized(lock) {
        val prev = _snapshot.value
        if (!incognitoOnly) {
            val toClose = prev.normal.tabs
            val pendingUndo = prev.normal.closedTabHistory.map { it.tab }
            val fresh = TabSession(profileId = prev.normal.profileId, isIncognito = false)
            val activeWasClosed = prev.activeMode == BrowsingSessionMode.NORMAL
            val next = prev.copy(
                activeMode = prev.activeMode,
                normal = prev.normal.copy(
                    tabs = listOf(fresh),
                    activeTabId = fresh.id,
                    closedTabHistory = emptyList()
                )
            )
            _snapshot.value = next
            CloseAllOutcome(
                closedTabs = toClose,
                clearedPendingUndoTabs = pendingUndo,
                activeWasClosed = activeWasClosed,
                remainingPrivateCount = prev.privateSession.tabs.size,
                snapshot = next
            )
        } else {
            val toClose = prev.privateSession.tabs
            val pendingUndo = prev.privateSession.closedTabHistory.map { it.tab }
            val activeWasClosed = prev.activeMode == BrowsingSessionMode.PRIVATE
            val next = prev.copy(
                activeMode = prev.activeMode,
                privateSession = prev.privateSession.copy(
                    tabs = emptyList(),
                    activeTabId = null,
                    closedTabHistory = emptyList()
                )
            )
            _snapshot.value = next
            CloseAllOutcome(
                closedTabs = toClose,
                clearedPendingUndoTabs = pendingUndo,
                activeWasClosed = activeWasClosed,
                remainingPrivateCount = 0,
                snapshot = next
            )
        }
    }

    fun closeOtherTabs(keepTabId: String): CloseAllOutcome? = synchronized(lock) {
        val prev = _snapshot.value
        val normalKeep = prev.normal.tabs.firstOrNull { it.id == keepTabId }
        if (normalKeep != null) {
            val toClose = prev.normal.tabs.filterNot { it.id == keepTabId }
            val pendingUndo = prev.normal.closedTabHistory.map { it.tab }
            if (toClose.isEmpty() && pendingUndo.isEmpty()) return@synchronized null
            val activeWasClosed = prev.activeMode == BrowsingSessionMode.NORMAL && prev.normal.activeTabId != keepTabId
            val next = prev.copy(
                activeMode = prev.activeMode,
                normal = prev.normal.copy(
                    tabs = listOf(normalKeep),
                    activeTabId = normalKeep.id,
                    closedTabHistory = emptyList()
                )
            )
            _snapshot.value = next
            return@synchronized CloseAllOutcome(
                closedTabs = toClose,
                clearedPendingUndoTabs = pendingUndo,
                activeWasClosed = activeWasClosed,
                remainingPrivateCount = prev.privateSession.tabs.size,
                snapshot = next
            )
        }

        val privateKeep = prev.privateSession.tabs.firstOrNull { it.id == keepTabId }
        if (privateKeep != null) {
            val toClose = prev.privateSession.tabs.filterNot { it.id == keepTabId }
            val pendingUndo = prev.privateSession.closedTabHistory.map { it.tab }
            if (toClose.isEmpty() && pendingUndo.isEmpty()) return@synchronized null
            val activeWasClosed = prev.activeMode == BrowsingSessionMode.PRIVATE && prev.privateSession.activeTabId != keepTabId
            val next = prev.copy(
                activeMode = prev.activeMode,
                privateSession = prev.privateSession.copy(
                    tabs = listOf(privateKeep),
                    activeTabId = privateKeep.id,
                    closedTabHistory = emptyList()
                )
            )
            _snapshot.value = next
            return@synchronized CloseAllOutcome(
                closedTabs = toClose,
                clearedPendingUndoTabs = pendingUndo,
                activeWasClosed = activeWasClosed,
                remainingPrivateCount = 1,
                snapshot = next
            )
        }
        null
    }

    fun reorderTab(tabId: String, targetIndex: Int): Boolean = synchronized(lock) {
        val prev = _snapshot.value
        val normalIdx = prev.normal.tabs.indexOfFirst { it.id == tabId }
        if (normalIdx >= 0) {
            val mutable = prev.normal.tabs.toMutableList()
            val item = mutable.removeAt(normalIdx)
            val clamped = targetIndex.coerceIn(0, mutable.size)
            mutable.add(clamped, item)
            _snapshot.value = prev.copy(normal = prev.normal.copy(tabs = mutable))
            return@synchronized true
        }

        val privateIdx = prev.privateSession.tabs.indexOfFirst { it.id == tabId }
        if (privateIdx >= 0) {
            val mutable = prev.privateSession.tabs.toMutableList()
            val item = mutable.removeAt(privateIdx)
            val clamped = targetIndex.coerceIn(0, mutable.size)
            mutable.add(clamped, item)
            _snapshot.value = prev.copy(privateSession = prev.privateSession.copy(tabs = mutable))
            return@synchronized true
        }
        false
    }

    fun updateTab(tabId: String, transform: (TabSession) -> TabSession): TabSessionsSnapshot =
        synchronized(lock) {
            val prev = _snapshot.value
            val inNormal = prev.normal.tabs.any { it.id == tabId }
            val next = if (inNormal) {
                prev.copy(
                    normal = prev.normal.copy(
                        tabs = prev.normal.tabs.map { if (it.id == tabId) transform(it) else it }
                    )
                )
            } else if (prev.privateSession.tabs.any { it.id == tabId }) {
                prev.copy(
                    privateSession = prev.privateSession.copy(
                        tabs = prev.privateSession.tabs.map { if (it.id == tabId) transform(it) else it }
                    )
                )
            } else {
                prev
            }
            _snapshot.value = next
            next
        }

    fun updateAllTabsInSession(
        isIncognito: Boolean,
        transform: (TabSession) -> TabSession
    ): TabSessionsSnapshot = synchronized(lock) {
        val prev = _snapshot.value
        val next = if (!isIncognito) {
            prev.copy(normal = prev.normal.copy(tabs = prev.normal.tabs.map(transform)))
        } else {
            prev.copy(privateSession = prev.privateSession.copy(tabs = prev.privateSession.tabs.map(transform)))
        }
        _snapshot.value = next
        next
    }

    fun toggleTopicGrouping(forIncognito: Boolean): Pair<Boolean, TabSessionsSnapshot> =
        synchronized(lock) {
            val prev = _snapshot.value
            if (!forIncognito) {
                val enable = !prev.normal.isTopicGroupingActive
                val updated = prev.normal.tabs.map { tab ->
                    tab.copy(
                        topicGroup = if (!enable) null else if (tab.isHomePage) "NOVA Home" else TopicClassifier.inferTopic(tab.title, tab.url)
                    )
                }
                val next = prev.copy(
                    normal = prev.normal.copy(tabs = updated, isTopicGroupingActive = enable)
                )
                _snapshot.value = next
                enable to next
            } else {
                val enable = !prev.privateSession.isTopicGroupingActive
                val updated = prev.privateSession.tabs.map { tab ->
                    tab.copy(
                        topicGroup = if (!enable) null else if (tab.isHomePage) "Private Home" else TopicClassifier.inferTopic(tab.title, tab.url)
                    )
                }
                val next = prev.copy(
                    privateSession = prev.privateSession.copy(tabs = updated, isTopicGroupingActive = enable)
                )
                _snapshot.value = next
                enable to next
            }
        }

    fun replaceNormalSessionTabs(
        restoredTabs: List<TabSession>,
        activeIndex: Int = 0,
        switchToNormalMode: Boolean = true,
        profileId: String = _snapshot.value.normal.profileId
    ): Pair<List<TabSession>, TabSessionsSnapshot> = synchronized(lock) {
        val prev = _snapshot.value
        val sanitized = restoredTabs.map { it.copy(isIncognito = false, profileId = profileId) }
        if (sanitized.isEmpty()) return@synchronized emptyList<TabSession>() to prev

        val evictedNormalTabs = prev.normal.tabs
        val chosen = sanitized[activeIndex.coerceIn(0, sanitized.lastIndex)]
        val next = prev.copy(
            activeMode = if (switchToNormalMode) BrowsingSessionMode.NORMAL else prev.activeMode,
            normal = prev.normal.copy(
                profileId = profileId,
                tabs = sanitized,
                activeTabId = chosen.id,
                closedTabHistory = emptyList()
            )
        )
        _snapshot.value = next
        evictedNormalTabs to next
    }

    fun resetNormalSessionForProfileSwitch(
        profileId: String,
        restoredTabs: List<TabSession>?,
        activeIndex: Int = 0,
        defaultDesktopMode: Boolean = false,
        switchToNormalMode: Boolean = true
    ): Pair<List<TabSession>, TabSessionsSnapshot> = synchronized(lock) {
        val prev = _snapshot.value
        val cleanProfileId = profileId.trim().ifBlank { "default" }
        val evictedNormalTabs = prev.normal.tabs + prev.normal.closedTabHistory.map { it.tab }
        val nextTabs = if (!restoredTabs.isNullOrEmpty()) {
            restoredTabs.map { it.copy(isIncognito = false, profileId = cleanProfileId) }
        } else {
            listOf(
                TabSession(
                    profileId = cleanProfileId,
                    isIncognito = false,
                    isDesktopMode = defaultDesktopMode
                )
            )
        }
        val chosen = nextTabs[activeIndex.coerceIn(0, nextTabs.lastIndex)]
        val next = prev.copy(
            activeMode = if (switchToNormalMode) BrowsingSessionMode.NORMAL else prev.activeMode,
            normal = NormalSessionState(
                profileId = cleanProfileId,
                tabs = nextTabs,
                activeTabId = chosen.id,
                closedTabHistory = emptyList(),
                isTopicGroupingActive = false
            )
        )
        _snapshot.value = next
        evictedNormalTabs to next
    }

    companion object {
        private const val MAX_UNDO_HISTORY = 10
    }
}
