package com.stefan.floridaclassic.ui.kickoff

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween

/**
 * Advances the playbook diagram through one route. The screen starts a fresh reveal when the
 * lesson changes.
 *
 * @author Stefan Bayne
 * @since 2026-12-08
 */
internal suspend fun Animatable<Float, AnimationVector1D>.playDiagramReveal() {
    animateTo(1f, tween(durationMillis = 2600, delayMillis = 180, easing = LinearEasing))
}
