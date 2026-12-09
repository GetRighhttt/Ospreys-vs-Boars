package com.stefan.floridaclassic.ui.arena

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.tween

/**
 * Runs the tackle animation to its final frame so the arena knows when to show the result card.
 *
 * @author Stefan Bayne
 * @since 2026-12-08
 */
internal suspend fun Animatable<Float, AnimationVector1D>.playTackleImpact() {
    animateTo(1f, tween(durationMillis = 220))
}
