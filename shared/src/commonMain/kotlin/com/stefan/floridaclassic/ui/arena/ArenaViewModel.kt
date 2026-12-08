package com.stefan.floridaclassic.ui.arena

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import com.stefan.floridaclassic.data.records.PersonalBests
import com.stefan.floridaclassic.game.model.FieldSize
import com.stefan.floridaclassic.game.model.DriveDifficulty
import com.stefan.floridaclassic.game.model.FieldVector
import com.stefan.floridaclassic.game.model.Player
import com.stefan.floridaclassic.game.model.RunStatus
import com.stefan.floridaclassic.game.model.RunnerMove
import com.stefan.floridaclassic.game.state.ArenaState
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.ceil
import org.jetbrains.compose.resources.StringResource
import com.stefan.floridaclassic.ui.difficultyLabelResource

/**
 * Applies drive actions to the Kotlin engine and publishes a new render snapshot.
 * The renderer supplies clock ticks and converts screen dp values to pixels.
 *
 * @author Stefan Bayne
 * @since 2026-12-05
 */
internal class ArenaViewModel(
    playerRadius: Float,
    private val runningSpeed: Float,
    private val defenderSpeed: Float,
    private val scrollSpeed: Float,
    private val difficulty: DriveDifficulty,
    private val redZoneChallenge: Boolean = false,
    private val personalBests: PersonalBests? = null,
) {
    private val arena = if (redZoneChallenge) ArenaState.redZone(playerRadius, difficulty) else ArenaState(
        playerRadius,
        fieldScreens = 4f,
        extraEndZoneYards = 5f,
        defenderStartYards = 1f,
        defendersPerWave = difficulty.defendersPerWave,
        yardsBetweenWaves = difficulty.yardsBetweenWaves,
        singleDefenderSidelines = difficulty.singleDefenderSidelines,
        startingDefenders = difficulty.kickoffDefenders,
    )

    private var redZoneAttempt = 1

    var uiState by mutableStateOf(
        arena.toArenaUiState(difficultyLabel = difficulty.difficultyLabelResource, redZone = redZoneState()),
    )
        private set

    fun resize(bounds: Size) {
        arena.resize(FieldSize(bounds.width, bounds.height))
        publishFrame()
    }

    fun activateMove(move: RunnerMoveUi, steering: Offset) {
        if (arena.tryMove(move.toDomain(), FieldVector(steering.x, steering.y))) publishFrame(lastUsedMove = move)
    }

    fun retry() {
        if (redZoneChallenge) {
            redZoneAttempt = when (arena.status) {
                RunStatus.Running -> return
                RunStatus.Touchdown -> 1
                RunStatus.Tackled -> if (redZoneAttempt < RED_ZONE_ATTEMPTS) redZoneAttempt + 1 else 1
            }
        }
        arena.restart()
        publishFrame(lastUsedMove = null)
    }

    fun tick(direction: Offset, elapsedSeconds: Float) {
        arena.update(FieldVector(direction.x, direction.y), runningSpeed, defenderSpeed, elapsedSeconds, scrollSpeed)
        publishFrame()
    }

    private fun publishFrame(lastUsedMove: RunnerMoveUi? = uiState.lastUsedMove) {
        val newPersonalBest = when {
            arena.status == RunStatus.Running -> null
            uiState.outcome != null -> uiState.newPersonalBest
            !redZoneChallenge && personalBests?.recordResult(
                difficulty, arena.farthestYardsGained, touchdown = arena.status == RunStatus.Touchdown,
            ) == true -> arena.farthestYardsGained
            else -> null
        }
        uiState = arena.toArenaUiState(
            lastUsedMove, difficulty.difficultyLabelResource, newPersonalBest, redZoneState(),
        )
    }

    private fun redZoneState(): RedZoneUiState? =
        if (redZoneChallenge) RedZoneUiState(redZoneAttempt, RED_ZONE_ATTEMPTS, arena.redZoneReady) else null

    private companion object {
        const val RED_ZONE_ATTEMPTS = 3
    }
}

/** Copies the mutable camera and game state into the values needed for one frame. */
fun ArenaState.toArenaUiState(
    lastUsedMove: RunnerMoveUi? = null,
    difficultyLabel: StringResource? = null,
    newPersonalBest: Int? = null,
    redZone: RedZoneUiState? = null,
): ArenaUiState = ArenaUiState(
    player = player?.toPlayerUi(),
    defenders = defenders.map { it.toPlayerUi() },
    // Round up so the scoreboard shows one yard until the runner crosses the line.
    yardsToGoal = ceil(yardsRemaining).toInt(),
    isRunning = isRunning,
    outcome = when (status) {
        RunStatus.Running -> null
        RunStatus.Tackled -> ArenaUiState.Outcome.Tackled
        RunStatus.Touchdown -> ArenaUiState.Outcome.Touchdown
    },
    fieldSize = Size(camera.fieldSize.width, camera.fieldSize.height),
    endZoneHeight = camera.endZoneHeight,
    cameraOffsetY = camera.offsetY,
    runnerHeading = (atan2(runnerFacing.x, -runnerFacing.y) * 180.0 / PI).toFloat(),
    activeMove = activeMove?.move?.toUi(),
    moveProgress = activeMove?.progress ?: 0f,
    defenderKnockbacks = knockedBackDefenderIndices.associateWith { index ->
        ArenaUiState.DefenderKnockbackUi(knockbackProgress(index) ?: 0f, knockbackSpinDirection(index))
    },
    lastUsedMove = lastUsedMove,
    difficultyLabel = difficultyLabel,
    newPersonalBest = newPersonalBest,
    redZone = redZone,
)

private fun Player.toPlayerUi() = ArenaUiState.PlayerUi(Offset(position.x, position.y), radius)

private fun RunnerMoveUi.toDomain(): RunnerMove = when (this) {
    RunnerMoveUi.JukeLeft -> RunnerMove.JukeLeft
    RunnerMoveUi.JukeRight -> RunnerMove.JukeRight
    RunnerMoveUi.Spin -> RunnerMove.Spin
}

private fun RunnerMove.toUi(): RunnerMoveUi = when (this) {
    RunnerMove.JukeLeft -> RunnerMoveUi.JukeLeft
    RunnerMove.JukeRight -> RunnerMoveUi.JukeRight
    RunnerMove.Spin -> RunnerMoveUi.Spin
}
