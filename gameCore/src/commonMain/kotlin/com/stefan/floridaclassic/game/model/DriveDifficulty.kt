package com.stefan.floridaclassic.game.model

/**
 * Tunes Kickoff rushes and the starting formation in Redzone.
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
    val redZoneTiers: Int,
    val redZoneStartingYards: Int,
    val defenderCutSpeedRatio: Float,
    val singleDefenderSidelines: Boolean = false,
) {
    Easy(
        225f, 5, 2, kickoffDefenders = 4, redZoneTiers = 2, redZoneStartingYards = 20,
        defenderCutSpeedRatio = 0.32f,
    ),
    Medium(
        250f, 5, 2, kickoffDefenders = 4, redZoneTiers = 3, redZoneStartingYards = 25,
        defenderCutSpeedRatio = 0.68f, singleDefenderSidelines = true,
    ),
    Hard(
        270f, 4, 2, kickoffDefenders = 4, redZoneTiers = 4, redZoneStartingYards = 30,
        defenderCutSpeedRatio = 0.78f,
    ),
    Extreme(
        290f, 4, 2, kickoffDefenders = 4, redZoneTiers = 5, redZoneStartingYards = 35,
        defenderCutSpeedRatio = 1.20f,
    );

    val next: DriveDifficulty? get() = entries.getOrNull(ordinal + 1)
}
