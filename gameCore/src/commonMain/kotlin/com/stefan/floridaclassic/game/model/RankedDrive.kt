package com.stefan.floridaclassic.game.model

/**
 * A finished run eligible for the local standings. Distance comes first, then fewer attempts and
 * faster times. Timing uses tenths of a second so the displayed time matches the tiebreaker.
 *
 * @author Stefan Bayne
 * @since 2026-12-09
 */
data class RankedDrive(val yards: Int, val attempts: Int, val tenths: Int) {
    companion object {
        val bestFirst = compareByDescending<RankedDrive> { it.yards }
            .thenBy { it.attempts }
            .thenBy { it.tenths }
    }
}
