package com.stefan.floridaclassic.ui.kickoff

import com.stefan.floridaclassic.game.model.DriveDifficulty
import com.stefan.floridaclassic.ui.arena.DrivePlacementUi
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
    val placements: List<DrivePlacementUi>,
)

internal data class DriveDifficultyUi(
    val id: DriveDifficulty,
    val label: StringResource,
    val yardsBetweenWaves: Int,
    val pressure: Int,
    val kickoffDefenders: Int,
    val redZoneTiers: Int,
    val redZoneStartingYards: Int,
    val rushDurationMillis: Int,
    val record: Record? = null,
) {
    data class Record(val farthestYards: Int, val touchdowns: Int)
}
