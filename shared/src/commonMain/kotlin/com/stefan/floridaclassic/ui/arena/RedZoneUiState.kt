package com.stefan.floridaclassic.ui.arena

/**
 * Describes the current attempt and whether the defense is waiting for input.
 *
 * @author Stefan Bayne
 * @since 2026-12-07
 */
data class RedZoneUiState(val attempt: Int, val attemptLimit: Int, val ready: Boolean) {
    val hasAttemptsLeft: Boolean get() = attempt < attemptLimit
}
