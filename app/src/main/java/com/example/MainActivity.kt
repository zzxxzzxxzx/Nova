package com.example

import android.Manifest
import android.app.PictureInPictureParams
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.example.diagnostics.NovaDiagnostics
import com.example.media.MediaPlaybackService
import com.example.performance.DisplayPerformanceManager
import com.example.ui.NovaBrowserApp
import com.example.ui.NovaBrowserViewModel

class MainActivity : FragmentActivity() {

    private val viewModel: NovaBrowserViewModel by viewModels()

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Notification permission is optional; downloads continue silently if denied */ }

    private val mediaCommandReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val cmd = intent?.getStringExtra(MediaPlaybackService.EXTRA_COMMAND) ?: return
            viewModel.handleMediaBroadcastCommand(cmd)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        NovaDiagnostics.markAppLaunchStart()
        super.onCreate(savedInstanceState)

        NovaDiagnostics.installCrashHandler(applicationContext)
        DisplayPerformanceManager.inspectDisplay(this)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                lightScrim = AndroidColor.TRANSPARENT,
                darkScrim = AndroidColor.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.auto(
                lightScrim = AndroidColor.TRANSPARENT,
                darkScrim = AndroidColor.TRANSPARENT
            )
        )

        val filter = IntentFilter(MediaPlaybackService.ACTION_MEDIA_COMMAND)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(mediaCommandReceiver, filter, RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            registerReceiver(mediaCommandReceiver, filter)
        }

        handleViewIntent(intent)

        setContent {
            NovaBrowserApp(
                viewModel = viewModel,
                onRequestPipMode = ::tryEnterPictureInPicture
            )
        }

        window?.decorView?.post {
            NovaDiagnostics.markFirstFrameReady()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                window?.decorView?.postDelayed({
                    if (!isFinishing && !isDestroyed &&
                        ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED
                    ) {
                        runCatching {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                }, 650L)
            }
            window?.decorView?.postDelayed({
                if (!isFinishing && !isDestroyed) {
                    viewModel.checkForUpdates(manual = false)
                }
            }, 1500L)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleViewIntent(intent)
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (viewModel.shouldEnterPipOnLeave()) {
            tryEnterPictureInPicture()
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        viewModel.setPipMode(isInPictureInPictureMode)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        DisplayPerformanceManager.applyRefreshMode(this, viewModel.settings.value.displayRefreshMode)
    }

    private fun tryEnterPictureInPicture() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)) {
                runCatching {
                    val params = PictureInPictureParams.Builder()
                        .setAspectRatio(Rational(16, 9))
                        .build()
                    enterPictureInPictureMode(params)
                }.onFailure {
                    viewModel.showMessage("Picture-in-Picture unavailable")
                }
            } else {
                viewModel.showMessage("Picture-in-Picture not supported on this device")
            }
        } else {
            viewModel.showMessage("Picture-in-Picture requires Android 8.0+")
        }
    }

    override fun onStart() {
        super.onStart()
        window?.decorView?.post {
            if (!isFinishing && !isDestroyed) {
                window?.let { DisplayPerformanceManager.startFrameMetricsMonitoring(it) }
            }
        }
        DisplayPerformanceManager.registerDisplayListener(this) {
            viewModel.settings.value.displayRefreshMode
        }
        DisplayPerformanceManager.applyRefreshMode(this, viewModel.settings.value.displayRefreshMode)
        viewModel.onAppForegrounded()
    }

    override fun onPause() {
        viewModel.flushNormalSessionSync()
        super.onPause()
    }

    override fun onStop() {
        super.onStop()
        DisplayPerformanceManager.unregisterDisplayListener(this)
        window?.let { DisplayPerformanceManager.stopFrameMetricsMonitoring(it) }
        viewModel.onAppBackgrounded()
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        viewModel.onTrimMemory(level)
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(mediaCommandReceiver) }
        if (isFinishing && !isChangingConfigurations) {
            MediaPlaybackService.stop(this)
            viewModel.performExitCleanupIfEnabled()
        }
        super.onDestroy()
    }

    private fun handleViewIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_VIEW) {
            val url = intent.dataString
            if (!url.isNullOrBlank()) {
                viewModel.handleExternalUrl(url)
            }
        }
    }
}
