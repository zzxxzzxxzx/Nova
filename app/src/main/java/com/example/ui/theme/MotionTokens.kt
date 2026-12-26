package com.example.ui.theme

import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

object NovaMotion {
    val StandardDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
    val StandardAccelerate = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)
    private val EmphasizedEasing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)
    val EaseOutStrong = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)

    fun isReducedMotionSystem(context: Context): Boolean {
        return runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }

    /** Live system animator scale (re-read when the user toggles "Remove animations"). */
    @Composable
    fun rememberAnimatorScale(): Float {
        val context = LocalContext.current
        var scale by remember(context) { mutableFloatStateOf(readAnimatorScale(context)) }
        DisposableEffect(context) {
            val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) {
                    scale = readAnimatorScale(context)
                }
            }
            runCatching {
                context.contentResolver.registerContentObserver(
                    Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE), false, observer
                )
            }
            onDispose { runCatching { context.contentResolver.unregisterContentObserver(observer) } }
        }
        return scale
    }

    private fun readAnimatorScale(context: Context): Float = runCatching {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    }.getOrDefault(1f)

    @Composable
    fun rememberAnimationsEnabled(): Boolean {
        val glass = LocalNovaGlass.current
        val scale = rememberAnimatorScale()
        return glass.smoothAnimations && scale > 0f
    }

    fun <T> fastSpec(enabled: Boolean): FiniteAnimationSpec<T> =
        tween(durationMillis = if (enabled) 160 else 0, easing = EmphasizedEasing)

    fun <T> mediumSpec(enabled: Boolean): FiniteAnimationSpec<T> =
        tween(durationMillis = if (enabled) 240 else 0, easing = EmphasizedEasing)

    fun <T> gentleSpring(enabled: Boolean): FiniteAnimationSpec<T> =
        if (enabled) {
            spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
        } else {
            tween(durationMillis = 0)
        }

    fun overlayFadeEnter(enabled: Boolean): EnterTransition =
        if (!enabled) fadeIn(tween(0))
        else fadeIn(tween(180, easing = StandardDecelerate)) +
            scaleIn(initialScale = 0.98f, animationSpec = tween(180, easing = EmphasizedEasing))

    fun overlayFadeExit(enabled: Boolean): ExitTransition =
        if (!enabled) fadeOut(tween(0))
        else fadeOut(tween(140, easing = StandardAccelerate)) +
            scaleOut(targetScale = 0.98f, animationSpec = tween(140))
}
