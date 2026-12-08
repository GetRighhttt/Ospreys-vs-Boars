package com.stefan.floridaclassic.game.input

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Sets the thumb travel and turn response for drag and thumbstick controls.
 *
 * @author Stefan Bayne
 * @since 2026-12-07
 */
internal enum class TouchSteering(val fullSpeedRadiusDp: Float, val deadZoneDp: Float, val turnSeconds: Float) {
    Standard(fullSpeedRadiusDp = 68f, deadZoneDp = 6f, turnSeconds = 0.036f),
    Thumbstick(fullSpeedRadiusDp = 44f, deadZoneDp = 44f * 0.10f, turnSeconds = 0.020f),
}

internal val LocalTouchSteering = staticCompositionLocalOf { TouchSteering.Standard }
