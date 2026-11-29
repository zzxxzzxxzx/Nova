package com.example

import com.example.media.MediaPlaybackPolicy
import com.example.media.MediaTransitionEvent
import com.example.media.TabMediaStatus
import com.example.media.WebMediaSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaPlaybackPolicyTest {

    @Test
    fun `inert or unplayed video elements do not activate media controls`() {
        val noMedia = MediaPlaybackPolicy.evaluateMediaSession(
            snapshot = WebMediaSnapshot(hasPlayableMedia = false, isActivelyPlaying = false, hasVideo = false),
            previousHasActiveSession = false,
            userDismissedCurrentPage = false
        )
        assertFalse(noMedia.isMediaPlaying)
        assertFalse(noMedia.hasActiveMediaSession)
        assertFalse(noMedia.hasVideoElement)

        val unplayedVideo = MediaPlaybackPolicy.evaluateMediaSession(
            snapshot = WebMediaSnapshot(hasPlayableMedia = true, isActivelyPlaying = false, hasVideo = true),
            previousHasActiveSession = false,
            userDismissedCurrentPage = false
        )
        assertFalse(unplayedVideo.isMediaPlaying)
        assertFalse(unplayedVideo.hasActiveMediaSession)
        assertFalse(unplayedVideo.hasVideoElement)
    }

    @Test
    fun `active playback establishes session and preserves paused controls until dismissed or reset`() {
        val started = MediaPlaybackPolicy.evaluateMediaSession(
            snapshot = WebMediaSnapshot(
                hasPlayableMedia = true,
                isActivelyPlaying = true,
                hasVideo = true,
                playbackRate = 1.5f
            ),
            previousHasActiveSession = false,
            userDismissedCurrentPage = false
        )
        assertTrue(started.isMediaPlaying)
        assertTrue(started.hasActiveMediaSession)
        assertTrue(started.hasVideoElement)
        assertEquals(1.5f, started.playbackRate, 0.001f)

        // Pausing keeps active session so user can resume from the pill
        val paused = MediaPlaybackPolicy.evaluateMediaSession(
            snapshot = WebMediaSnapshot(
                hasPlayableMedia = true,
                isActivelyPlaying = false,
                hasVideo = true
            ),
            previousHasActiveSession = started.hasActiveMediaSession,
            userDismissedCurrentPage = false
        )
        assertFalse(paused.isMediaPlaying)
        assertTrue(paused.hasActiveMediaSession)

        // Once user dismissed controls, paused snapshots stay dismissed
        val afterDismiss = MediaPlaybackPolicy.evaluateMediaSession(
            snapshot = WebMediaSnapshot(
                hasPlayableMedia = true,
                isActivelyPlaying = false,
                hasVideo = true
            ),
            previousHasActiveSession = false,
            userDismissedCurrentPage = true
        )
        assertFalse(afterDismiss.hasActiveMediaSession)

        // If playback actively restarts again, controls reappear cleanly
        val restarted = MediaPlaybackPolicy.evaluateMediaSession(
            snapshot = WebMediaSnapshot(
                hasPlayableMedia = true,
                isActivelyPlaying = true,
                hasVideo = true
            ),
            previousHasActiveSession = false,
            userDismissedCurrentPage = true
        )
        assertTrue(restarted.isMediaPlaying)
        assertTrue(restarted.hasActiveMediaSession)
    }

    @Test
    fun `lifecycle transitions reset media flags completely`() {
        MediaTransitionEvent.entries.forEach { event ->
            val reset = MediaPlaybackPolicy.applyLifecycleReset(event)
            assertFalse("Event $event must clear isMediaPlaying", reset.isMediaPlaying)
            assertFalse("Event $event must clear hasActiveMediaSession", reset.hasActiveMediaSession)
            assertFalse("Event $event must clear hasVideoElement", reset.hasVideoElement)
            assertEquals(1.0f, reset.playbackRate, 0.001f)
        }
    }

    @Test
    fun `floating pill stays disabled while PiP eligibility and background service enforce gating conditions`() {
        assertFalse(
            MediaPlaybackPolicy.shouldShowFloatingMediaPill(
                isInPipMode = true,
                isHomePage = false,
                isReaderMode = false,
                hasBlockingError = false,
                isMediaPlaying = true,
                hasActiveMediaSession = true
            )
        )
        assertFalse(
            MediaPlaybackPolicy.shouldShowFloatingMediaPill(
                isInPipMode = false,
                isHomePage = true,
                isReaderMode = false,
                hasBlockingError = false,
                isMediaPlaying = true,
                hasActiveMediaSession = true
            )
        )
        assertFalse(
            MediaPlaybackPolicy.shouldShowFloatingMediaPill(
                isInPipMode = false,
                isHomePage = false,
                isReaderMode = true,
                hasBlockingError = false,
                isMediaPlaying = true,
                hasActiveMediaSession = true
            )
        )
        assertFalse(
            MediaPlaybackPolicy.shouldShowFloatingMediaPill(
                isInPipMode = false,
                isHomePage = false,
                isReaderMode = false,
                hasBlockingError = true,
                isMediaPlaying = true,
                hasActiveMediaSession = true
            )
        )
        assertFalse(
            MediaPlaybackPolicy.shouldShowFloatingMediaPill(
                isInPipMode = false,
                isHomePage = false,
                isReaderMode = false,
                hasBlockingError = false,
                isMediaPlaying = true,
                hasActiveMediaSession = true
            )
        )

        assertFalse(
            MediaPlaybackPolicy.shouldEnterPipOnLeave(
                isFullscreenVideo = false,
                isMediaPlaying = false,
                hasVideoElement = true,
                isHomePage = false
            )
        )
        assertTrue(
            MediaPlaybackPolicy.shouldEnterPipOnLeave(
                isFullscreenVideo = false,
                isMediaPlaying = true,
                hasVideoElement = true,
                isHomePage = false
            )
        )

        assertFalse(
            MediaPlaybackPolicy.shouldRunBackgroundService(
                backgroundMediaPlaybackEnabled = false,
                tabs = listOf(TabMediaStatus(isMediaPlaying = true, hasActiveMediaSession = true))
            )
        )
        assertFalse(
            MediaPlaybackPolicy.shouldRunBackgroundService(
                backgroundMediaPlaybackEnabled = true,
                tabs = listOf(TabMediaStatus(isMediaPlaying = true, isHomePage = true))
            )
        )
        assertFalse(
            MediaPlaybackPolicy.shouldRunBackgroundService(
                backgroundMediaPlaybackEnabled = true,
                tabs = listOf(TabMediaStatus(isMediaPlaying = true, isSuspended = true))
            )
        )
        assertTrue(
            MediaPlaybackPolicy.shouldRunBackgroundService(
                backgroundMediaPlaybackEnabled = true,
                tabs = listOf(TabMediaStatus(isMediaPlaying = true, hasActiveMediaSession = true))
            )
        )
    }
}
