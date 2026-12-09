package com.stefan.floridaclassic.game.model

/**
 * Tunes the rush cadence and defender speed in Kickoff and Redzone.
 * Speeds use dp per second. The cut ratio sets the lateral speed limit relative to the rush speed.
 *
 * @author Stefan Bayne
 * @since 2026-12-05
 */
enum class DriveDifficulty(
    val defenderSpeedDp: Float,
    val yardsBetweenWaves: Int,
    val defendersPerWave: Int,
    val kickoffDefenders: Int,
    val redZoneWaves: Int,
    val defenderCutSpeedRatio: Float,
    val singleDefenderSidelines: Boolean = false,
) {
    Easy(
        225f, 5, 2, kickoffDefenders = 4, redZoneWaves = 3,
        defenderCutSpeedRatio = 0.32f,
    ),
    Medium(
        250f, 5, 2, kickoffDefenders = 4, redZoneWaves = 4,
        defenderCutSpeedRatio = 0.68f, singleDefenderSidelines = true,
    ),
    Hard(
        270f, 4, 2, kickoffDefenders = 4, redZoneWaves = 5,
        defenderCutSpeedRatio = 0.78f,
    ),
    Extreme(
        290f, 4, 2, kickoffDefenders = 4, redZoneWaves = 6,
        defenderCutSpeedRatio = 1.20f,
    );

    val redZoneDefenderSpeedDp: Float get() = defenderSpeedDp + 40f

    val next: DriveDifficulty? get() = entries.getOrNull(ordinal + 1)

    companion object {
        const val RED_ZONE_STARTING_YARDS = 35
    }
}
