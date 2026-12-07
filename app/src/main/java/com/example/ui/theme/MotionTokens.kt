package com.example.ui.theme

import android.content.Context
import android.provider.Settings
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
    private val StandardDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
    private val StandardAccelerate = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)
    private val EmphasizedEasing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)

    fun isReducedMotionSystem(context: Context): Boolean {
        return runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }

    @Composable
    fun rememberAnimationsEnabled(): Boolean {
        val glass = LocalNovaGlass.current
        val context = LocalContext.current
        val sysReduced = remember(context) { isReducedMotionSystem(context) }
        return glass.smoothAnimations && !sysReduced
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
