package com.stefan.floridaclassic.ui.intro

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween

/**
 * Defines the launch artwork timing and the platform check for reduced motion.
 *
 * @author Stefan Bayne
 * @since 2026-12-09
 */
private val approachEasing = CubicBezierEasing(0.56f, 0.04f, 0.82f, 0.70f)

internal suspend fun Animatable<Float, AnimationVector1D>.bringArtworkForward() {
    animateTo(1f, tween(durationMillis = 1050, easing = approachEasing))
}

internal expect fun reduceOpeningMotion(): Boolean
