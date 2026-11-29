package com.example.media

data class WebMediaSnapshot(
    val hasPlayableMedia: Boolean = false,
    val isActivelyPlaying: Boolean = false,
    val hasVideo: Boolean = false,
    val hasAudibleOutput: Boolean = false,
    val isFullscreen: Boolean = false,
    val playbackRate: Float = 1.0f
)

data class TabMediaStatus(
    val isMediaPlaying: Boolean = false,
    val hasActiveMediaSession: Boolean = false,
    val hasVideoElement: Boolean = false,
    val isHomePage: Boolean = false,
    val isSuspended: Boolean = false
)

enum class MediaTransitionEvent {
    PAGE_STARTED,
    PAGE_ERROR,
    GO_HOME,
    TAB_SUSPENDED,
    TAB_CLOSED,
    MEDIA_ENDED,
    USER_DISMISSED
}

data class MediaSessionFlags(
    val isMediaPlaying: Boolean,
    val hasActiveMediaSession: Boolean,
    val hasVideoElement: Boolean,
    val playbackRate: Float
)

/**
 * Pure-Kotlin media state policy governing floating controls, PiP eligibility,
 * and background playback service lifecycle so normal/static pages never trigger media UI.
 */
object MediaPlaybackPolicy {

    fun evaluateMediaSession(
        snapshot: WebMediaSnapshot,
        previousHasActiveSession: Boolean,
        userDismissedCurrentPage: Boolean
    ): MediaSessionFlags {
        if (!snapshot.hasPlayableMedia) {
            return MediaSessionFlags(
                isMediaPlaying = false,
                hasActiveMediaSession = false,
                hasVideoElement = false,
                playbackRate = 1.0f
            )
        }

        // Only activate controls when genuine media actually plays (never from static/unplayed <video> tags)
        val activeSession = when {
            snapshot.isActivelyPlaying -> true
            userDismissedCurrentPage -> false
            previousHasActiveSession && snapshot.hasPlayableMedia -> true
            else -> false
        }

        return MediaSessionFlags(
            isMediaPlaying = snapshot.isActivelyPlaying,
            hasActiveMediaSession = activeSession,
            hasVideoElement = snapshot.hasVideo && activeSession,
            playbackRate = snapshot.playbackRate.coerceIn(0.5f, 2.0f)
        )
    }

    fun applyLifecycleReset(event: MediaTransitionEvent): MediaSessionFlags =
        when (event) {
            MediaTransitionEvent.PAGE_STARTED,
            MediaTransitionEvent.PAGE_ERROR,
            MediaTransitionEvent.GO_HOME,
            MediaTransitionEvent.TAB_SUSPENDED,
            MediaTransitionEvent.TAB_CLOSED,
            MediaTransitionEvent.MEDIA_ENDED,
            MediaTransitionEvent.USER_DISMISSED -> MediaSessionFlags(
                isMediaPlaying = false,
                hasActiveMediaSession = false,
                hasVideoElement = false,
                playbackRate = 1.0f
            )
        }

    @Suppress("UNUSED_PARAMETER")
    fun shouldShowFloatingMediaPill(
        isInPipMode: Boolean,
        isHomePage: Boolean,
        isReaderMode: Boolean,
        hasBlockingError: Boolean,
        isMediaPlaying: Boolean,
        hasActiveMediaSession: Boolean
    ): Boolean = false

    fun shouldEnterPipOnLeave(
        isFullscreenVideo: Boolean,
        isMediaPlaying: Boolean,
        hasVideoElement: Boolean,
        isHomePage: Boolean
    ): Boolean {
        if (isFullscreenVideo) return true
        return !isHomePage && isMediaPlaying && hasVideoElement
    }

    fun shouldRunBackgroundService(
        backgroundMediaPlaybackEnabled: Boolean,
        tabs: List<TabMediaStatus>
    ): Boolean {
        if (!backgroundMediaPlaybackEnabled) return false
        return tabs.any { it.isMediaPlaying && !it.isHomePage && !it.isSuspended }
    }
}
