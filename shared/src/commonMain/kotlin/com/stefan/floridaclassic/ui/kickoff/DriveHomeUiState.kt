package com.stefan.floridaclassic.ui.kickoff

import com.stefan.floridaclassic.game.model.DriveDifficulty
import org.jetbrains.compose.resources.StringResource

/**
 * Holds the selected difficulty and the details shown for each option.
 *
 * @author Stefan Bayne
 * @since 2026-12-05
 */
internal data class DriveHomeUiState(
    val options: List<DriveDifficultyUi>,
    val selected: DriveDifficultyUi,
    val redZoneChallenge: Boolean,
)

internal data class DriveDifficultyUi(
    val id: DriveDifficulty,
    val label: StringResource,
    val yardsBetweenWaves: Int,
    val pressure: Int,
    val defendersPerWave: Int,
    val kickoffDefenders: Int,
    val redZoneDefenders: Int,
    val rushDurationMillis: Int,
    val record: Record? = null,
) {
    data class Record(val farthestYards: Int, val touchdowns: Int)
}
