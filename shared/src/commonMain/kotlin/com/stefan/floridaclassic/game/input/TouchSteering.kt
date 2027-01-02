package com.stefan.floridaclassic.game.input

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Sets the thumb travel and turn response for drag and thumbstick controls.
 *
 * @author Stefan Bayne
 * @since 2026-12-07
 */
internal enum class TouchSteering(val fullSpeedRadiusDp: Float, val deadZoneDp: Float, val turnSeconds: Float) {
    Standard(fullSpeedRadiusDp = 68f, deadZoneDp = 0.5f, turnSeconds = 0.036f),
    Floating(fullSpeedRadiusDp = 32f, deadZoneDp = 1.5f, turnSeconds = 0.020f),
    Thumbstick(fullSpeedRadiusDp = 32f, deadZoneDp = 1.5f, turnSeconds = 0.020f),
}

internal val LocalTouchSteering = staticCompositionLocalOf { TouchSteering.Standard }
