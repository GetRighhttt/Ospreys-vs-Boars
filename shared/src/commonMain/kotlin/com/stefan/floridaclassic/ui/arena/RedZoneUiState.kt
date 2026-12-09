package com.stefan.floridaclassic.ui.arena

/**
 * Describes the current attempt and shows the countdown until the ball is snapped.
 *
 * @author Stefan Bayne
 * @since 2026-12-07
 */
data class RedZoneUiState(val attempt: Int, val attemptLimit: Int, val secondsUntilSnap: Int?, val startingYards: Int) {
    val ready: Boolean get() = secondsUntilSnap != null
    val hasAttemptsLeft: Boolean get() = attempt < attemptLimit
}
