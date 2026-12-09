package com.stefan.floridaclassic.ui.arena

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import org.jetbrains.compose.resources.StringResource

/**
 * Captures the field and scoreboard values for a single rendered frame.
 *
 * @author Stefan Bayne
 * @since 2026-12-05
 */
data class ArenaUiState(
    val player: PlayerUi?,
    val defenders: List<PlayerUi>,
    val yardsToGoal: Int,
    val isRunning: Boolean,
    val outcome: Outcome?,
    val fieldSize: Size,
    val endZoneHeight: Float,
    val cameraOffsetY: Float,
    val defendersRushDownfield: Boolean = false,
    val runnerHeading: Float = 0f,
    val activeMove: RunnerMoveUi? = null,
    val moveProgress: Float = 0f,
    val defenderKnockbacks: Map<Int, DefenderKnockbackUi> = emptyMap(),
    val lastUsedMove: RunnerMoveUi? = null,
    val difficultyLabel: StringResource? = null,
    val newPersonalBest: Int? = null,
    val redZone: RedZoneUiState? = null,
    val result: DriveResultUi? = null,
) {
    enum class Outcome { Tackled, Touchdown }

    data class PlayerUi(val position: Offset, val radius: Float)

    data class DefenderKnockbackUi(val progress: Float, val spinDirection: Float)
}
