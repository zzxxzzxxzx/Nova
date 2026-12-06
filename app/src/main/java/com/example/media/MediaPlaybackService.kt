package com.example.media

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.IBinder
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

class MediaPlaybackService : Service() {

    private lateinit var mediaSession: MediaSessionCompat
    private lateinit var audioManager: AudioManager
    private var audioFocusRequest: AudioFocusRequest? = null
    private var isPlaying = false
    private var wasPlayingBeforeTransientLoss = false
    private var currentTitle = "Playing web media"
    private var currentOrigin = "NOVA Browser"

    private val audioFocusListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS -> {
                wasPlayingBeforeTransientLoss = false
                isPlaying = false
                sendBroadcast(Intent(ACTION_MEDIA_COMMAND).setPackage(packageName).putExtra(EXTRA_COMMAND, CMD_PAUSE))
                updatePlaybackState()
                updateNotification()
            }

            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                if (isPlaying) {
                    wasPlayingBeforeTransientLoss = true
                    isPlaying = false
                    sendBroadcast(Intent(ACTION_MEDIA_COMMAND).setPackage(packageName).putExtra(EXTRA_COMMAND, CMD_PAUSE))
                    updatePlaybackState()
                    updateNotification()
                }
            }

            AudioManager.AUDIOFOCUS_GAIN -> {
                if (wasPlayingBeforeTransientLoss) {
                    wasPlayingBeforeTransientLoss = false
                    isPlaying = true
                    sendBroadcast(Intent(ACTION_MEDIA_COMMAND).setPackage(packageName).putExtra(EXTRA_COMMAND, CMD_PLAY))
                    updatePlaybackState()
                    updateNotification()
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        ensureChannel()

        mediaSession = MediaSessionCompat(this, "NovaMediaSession").apply {
            setCallback(object : MediaSessionCompat.Callback() {
                override fun onPlay() {
                    requestAudioFocus()
                    isPlaying = true
                    sendBroadcast(Intent(ACTION_MEDIA_COMMAND).setPackage(packageName).putExtra(EXTRA_COMMAND, CMD_PLAY))
                    updatePlaybackState()
                    updateNotification()
                }

                override fun onPause() {
                    isPlaying = false
                    sendBroadcast(Intent(ACTION_MEDIA_COMMAND).setPackage(packageName).putExtra(EXTRA_COMMAND, CMD_PAUSE))
                    updatePlaybackState()
                    updateNotification()
                }

                override fun onFastForward() {
                    sendBroadcast(Intent(ACTION_MEDIA_COMMAND).setPackage(packageName).putExtra(EXTRA_COMMAND, CMD_FORWARD))
                }

                override fun onRewind() {
                    sendBroadcast(Intent(ACTION_MEDIA_COMMAND).setPackage(packageName).putExtra(EXTRA_COMMAND, CMD_REWIND))
                }

                override fun onSkipToNext() {
                    sendBroadcast(Intent(ACTION_MEDIA_COMMAND).setPackage(packageName).putExtra(EXTRA_COMMAND, CMD_FORWARD))
                }

                override fun onSkipToPrevious() {
                    sendBroadcast(Intent(ACTION_MEDIA_COMMAND).setPackage(packageName).putExtra(EXTRA_COMMAND, CMD_REWIND))
                }

                override fun onStop() {
                    stopSelfSafely()
                }
            })
            isActive = true
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_OR_UPDATE -> {
                currentTitle = intent.getStringExtra(EXTRA_TITLE)?.ifBlank { "Web Media" } ?: "Web Media"
                currentOrigin = intent.getStringExtra(EXTRA_ORIGIN)?.ifBlank { "NOVA Browser" } ?: "NOVA Browser"
                isPlaying = intent.getBooleanExtra(EXTRA_IS_PLAYING, true)
                if (isPlaying) {
                    requestAudioFocus()
                }
                updateMetadata()
                updatePlaybackState()
                startForeground(NOTIFICATION_ID, buildNotification())
            }

            ACTION_TOGGLE_PLAY -> {
                isPlaying = !isPlaying
                if (isPlaying) {
                    requestAudioFocus()
                    sendBroadcast(Intent(ACTION_MEDIA_COMMAND).setPackage(packageName).putExtra(EXTRA_COMMAND, CMD_PLAY))
                } else {
                    sendBroadcast(Intent(ACTION_MEDIA_COMMAND).setPackage(packageName).putExtra(EXTRA_COMMAND, CMD_PAUSE))
                }
                updatePlaybackState()
                startForeground(NOTIFICATION_ID, buildNotification())
            }

            ACTION_FAST_FORWARD -> {
                sendBroadcast(Intent(ACTION_MEDIA_COMMAND).setPackage(packageName).putExtra(EXTRA_COMMAND, CMD_FORWARD))
            }

            ACTION_REWIND -> {
                sendBroadcast(Intent(ACTION_MEDIA_COMMAND).setPackage(packageName).putExtra(EXTRA_COMMAND, CMD_REWIND))
            }

            ACTION_STOP -> {
                stopSelfSafely()
            }
        }
        return START_NOT_STICKY
    }

    private fun requestAudioFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setOnAudioFocusChangeListener(audioFocusListener)
                .build()
            audioFocusRequest = req
            audioManager.requestAudioFocus(req)
        } else {
            @Suppress("DEPRECATION")
            audioManager.requestAudioFocus(
                audioFocusListener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN
            )
        }
    }

    private fun abandonAudioFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            audioFocusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
        } else {
            @Suppress("DEPRECATION")
            audioManager.abandonAudioFocus(audioFocusListener)
        }
    }

    private fun updateMetadata() {
        mediaSession.setMetadata(
            MediaMetadataCompat.Builder()
                .putString(MediaMetadataCompat.METADATA_KEY_TITLE, currentTitle)
                .putString(MediaMetadataCompat.METADATA_KEY_ARTIST, currentOrigin)
                .build()
        )
    }

    private fun updatePlaybackState() {
        val state = if (isPlaying) PlaybackStateCompat.STATE_PLAYING else PlaybackStateCompat.STATE_PAUSED
        mediaSession.setPlaybackState(
            PlaybackStateCompat.Builder()
                .setActions(
                    PlaybackStateCompat.ACTION_PLAY or
                        PlaybackStateCompat.ACTION_PAUSE or
                        PlaybackStateCompat.ACTION_STOP or
                        PlaybackStateCompat.ACTION_FAST_FORWARD or
                        PlaybackStateCompat.ACTION_REWIND or
                        PlaybackStateCompat.ACTION_SKIP_TO_NEXT or
                        PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS
                )
                .setState(state, PlaybackStateCompat.PLAYBACK_POSITION_UNKNOWN, 1f)
                .build()
        )
    }

    private fun updateNotification() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIFICATION_ID, buildNotification())
    }

    private fun buildNotification(): android.app.Notification {
        val contentIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val rewindIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, MediaPlaybackService::class.java).setAction(ACTION_REWIND),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val toggleIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, MediaPlaybackService::class.java).setAction(ACTION_TOGGLE_PLAY),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val forwardIntent = PendingIntent.getService(
            this,
            3,
            Intent(this, MediaPlaybackService::class.java).setAction(ACTION_FAST_FORWARD),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val stopIntent = PendingIntent.getService(
            this,
            4,
            Intent(this, MediaPlaybackService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val toggleIcon = if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
        val toggleLabel = if (isPlaying) "Pause" else "Play"

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(currentTitle)
            .setContentText(currentOrigin)
            .setContentIntent(contentIntent)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(isPlaying)
            .addAction(android.R.drawable.ic_media_rew, "-10s", rewindIntent)
            .addAction(toggleIcon, toggleLabel, toggleIntent)
            .addAction(android.R.drawable.ic_media_ff, "+10s", forwardIntent)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Stop", stopIntent)
            .setStyle(
                androidx.media.app.NotificationCompat.MediaStyle()
                    .setMediaSession(mediaSession.sessionToken)
                    .setShowActionsInCompactView(0, 1, 2)
            )
            .build()
    }

    private fun stopSelfSafely() {
        isPlaying = false
        abandonAudioFocus()
        mediaSession.isActive = false
        stopForeground(STOP_FOREGROUND_REMOVE)
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        nm?.cancel(NOTIFICATION_ID)
        stopSelf()
    }

    override fun onDestroy() {
        abandonAudioFocus()
        mediaSession.release()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Background Media Playback",
                NotificationManager.IMPORTANCE_LOW
            )
            nm.createNotificationChannel(channel)
        }
    }

    companion object {
        const val CHANNEL_ID = "nova_media_playback_channel"
        const val NOTIFICATION_ID = 5201
        const val ACTION_START_OR_UPDATE = "com.example.media.START_OR_UPDATE"
        const val ACTION_TOGGLE_PLAY = "com.example.media.TOGGLE_PLAY"
        const val ACTION_FAST_FORWARD = "com.example.media.FAST_FORWARD"
        const val ACTION_REWIND = "com.example.media.REWIND"
        const val ACTION_STOP = "com.example.media.STOP"
        const val ACTION_MEDIA_COMMAND = "com.example.media.COMMAND"

        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_ORIGIN = "extra_origin"
        const val EXTRA_IS_PLAYING = "extra_is_playing"
        const val EXTRA_COMMAND = "extra_command"
        const val CMD_PLAY = "play"
        const val CMD_PAUSE = "pause"
        const val CMD_FORWARD = "forward"
        const val CMD_REWIND = "rewind"

        fun startOrUpdate(context: Context, title: String, origin: String, isPlaying: Boolean) {
            val intent = Intent(context, MediaPlaybackService::class.java).apply {
                action = ACTION_START_OR_UPDATE
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_ORIGIN, origin)
                putExtra(EXTRA_IS_PLAYING, isPlaying)
            }
            runCatching {
                ContextCompat.startForegroundService(context, intent)
            }
        }

        fun stop(context: Context) {
            runCatching {
                context.stopService(Intent(context, MediaPlaybackService::class.java))
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                nm?.cancel(NOTIFICATION_ID)
            }
        }
    }
}
