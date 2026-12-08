package com.stefan.floridaclassic.game.model

/**
 * Tunes the defense without changing the field, runner, or move timing.
 * Speeds use dp per second so each platform can apply its display density.
 */
enum class DriveDifficulty(
    val defenderSpeedDp: Float,
    val yardsBetweenWaves: Int,
    val defendersPerWave: Int,
    val kickoffDefenders: Int,
    val redZoneDefenders: Int,
    val singleDefenderSidelines: Boolean = false,
) {
    Easy(150f, 20, 1, kickoffDefenders = 2, redZoneDefenders = 3),
    Medium(170f, 15, 1, kickoffDefenders = 3, redZoneDefenders = 4, singleDefenderSidelines = true),
    Hard(195f, 10, 2, kickoffDefenders = 4, redZoneDefenders = 5);

    val next: DriveDifficulty? get() = entries.getOrNull(ordinal + 1)
}
