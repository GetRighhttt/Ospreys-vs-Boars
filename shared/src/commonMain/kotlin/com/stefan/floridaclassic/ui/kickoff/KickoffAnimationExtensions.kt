package com.stefan.floridaclassic.ui.kickoff

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.graphics.Color

/**
 * Sets the timing for the tunnel entrance and difficulty previews. The screens decide when to
 * start each animation.
 *
 * @author Stefan Bayne
 * @since 2026-12-08
 */
internal suspend fun Animatable<Float, AnimationVector1D>.playTunnelEntrance() {
    animateTo(1f, tween(durationMillis = 3000, easing = FastOutSlowInEasing))
}

@Composable
internal fun rememberOspreyPulse(): State<Float> {
    val pulse = rememberInfiniteTransition(label = "Osprey")
    return pulse.animateFloat(
        initialValue = 1f,
        targetValue = 1.065f,
        animationSpec = infiniteRepeatable(tween(2700, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "Osprey scale",
    )
}

@Composable
internal fun rememberRushPreviewProgress(rushDurationMillis: Int): State<Float> {
    val rush = rememberInfiniteTransition(label = "Defensive rush")
    return rush.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(keyframes {
            durationMillis = rushDurationMillis + 450
            0f at 0 using LinearEasing
            1f at rushDurationMillis
        }),
        label = "Defender approach",
    )
}

@Composable
internal fun animateDifficultyColor(color: Color): State<Color> =
    animateColorAsState(color, tween(180))
