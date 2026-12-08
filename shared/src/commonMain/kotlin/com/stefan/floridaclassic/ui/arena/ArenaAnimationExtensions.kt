package com.stefan.floridaclassic.ui.arena

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.tween

internal suspend fun Animatable<Float, AnimationVector1D>.playTackleImpact() {
    animateTo(1f, tween(durationMillis = 220))
}
