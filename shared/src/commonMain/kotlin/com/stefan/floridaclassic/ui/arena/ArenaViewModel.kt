package com.stefan.floridaclassic.ui.arena

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import com.stefan.floridaclassic.data.records.PersonalBests
import com.stefan.floridaclassic.data.records.DrivePlacements
import com.stefan.floridaclassic.game.model.FieldSize
import com.stefan.floridaclassic.game.model.DriveDifficulty
import com.stefan.floridaclassic.game.model.FieldVector
import com.stefan.floridaclassic.game.model.PracticeLesson
import com.stefan.floridaclassic.game.model.Player
import com.stefan.floridaclassic.game.model.RunStatus
import com.stefan.floridaclassic.game.model.RankedDrive
import com.stefan.floridaclassic.game.model.RunnerMove
import com.stefan.floridaclassic.game.state.ArenaState
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.StringResource
import com.stefan.floridaclassic.ui.difficultyLabelResource

/**
 * Applies drive actions to the Kotlin engine and publishes a new render snapshot.
 * The renderer supplies clock ticks and pixel measurements. The ViewModel tracks time in play
 * and saves a finished run once, when the engine first reports its outcome.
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
    private val onSnap: () -> Unit = {},
    private val placements: DrivePlacements? = null,
    practice: PracticeLesson? = null,
) {
    private val arena = if (redZoneChallenge) ArenaState.redZone(playerRadius, difficulty) else ArenaState(
        playerRadius,
        fieldScreens = if (practice == null) 9f else 1f,
        followRunner = practice == null,
        defendersAreObstacles = true,
        defenderCutSpeedRatio = difficulty.defenderCutSpeedRatio,
        knockbackFieldScreens = 4f,
        extraEndZoneYards = if (practice == null) 5f else 0f,
        defendersPerWave = difficulty.defendersPerWave,
        yardsBetweenWaves = difficulty.yardsBetweenWaves,
        singleDefenderSidelines = difficulty.singleDefenderSidelines,
        startingDefenders = difficulty.kickoffDefenders,
        practice = practice,
    )

    private var redZoneAttempt = 1
    private var hasSnapped = false
    private var elapsedSecondsInPlay = 0.0

    var uiState by mutableStateOf(
        arena.toArenaUiState(difficultyLabel = difficulty.difficultyLabelResource, redZone = redZoneState()),
    )
        private set

    val practiceComplete: Boolean get() = arena.practiceComplete

    fun resize(bounds: Size) {
        arena.resize(FieldSize(bounds.width, bounds.height))
        publishFrame()
    }

    fun activateMove(move: RunnerMoveUi, steering: Offset) {
        if (arena.tryMove(move.toDomain(), FieldVector(steering.x, steering.y))) publishFrame(lastUsedMove = move)
    }

    fun clearPendingMove() = arena.clearPendingMove()

    fun retry() {
        if (redZoneChallenge) {
            redZoneAttempt = when (arena.status) {
                RunStatus.Running -> return
                RunStatus.Touchdown -> 1
                RunStatus.Tackled -> if (redZoneAttempt < RED_ZONE_ATTEMPTS) redZoneAttempt + 1 else 1
            }
        }
        arena.restart()
        hasSnapped = false
        elapsedSecondsInPlay = 0.0
        publishFrame(lastUsedMove = null)
    }

    fun tick(direction: Offset, elapsedSeconds: Float) {
        val wasRunning = arena.isRunning
        val secondsInPlay = arena.update(
            FieldVector(direction.x, direction.y), runningSpeed, defenderSpeed, elapsedSeconds, scrollSpeed,
        )
        elapsedSecondsInPlay += secondsInPlay
        if (wasRunning && !arena.redZoneReady) {
            if (!hasSnapped) {
                hasSnapped = true
                onSnap()
            }
        }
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
        val result = when {
            arena.status == RunStatus.Running -> null
            uiState.outcome != null -> uiState.result
            else -> finishResult()
        }
        uiState = arena.toArenaUiState(
            lastUsedMove, difficulty.difficultyLabelResource, newPersonalBest, redZoneState(),
        ).copy(result = result)
    }

    /** Measures yards from the starting line. Only touchdowns qualify for Redzone standings. */
    private fun finishResult(): DriveResultUi {
        val startingYards = if (redZoneChallenge) DriveDifficulty.RED_ZONE_STARTING_YARDS else 100
        val touchdown = arena.status == RunStatus.Touchdown
        val yards = if (touchdown) startingYards else {
            (arena.farthestYardsGained - (100 - startingYards)).coerceIn(0, startingYards)
        }
        val tenths = (elapsedSecondsInPlay * 10).roundToInt().coerceAtLeast(1)
        val rank = if (yards > 0 && (!redZoneChallenge || touchdown)) {
            placements?.record(difficulty, redZoneChallenge, RankedDrive(yards, redZoneAttempt, tenths))
        } else null
        return DriveResultUi(yards, tenths, rank)
    }

    private fun redZoneState(): RedZoneUiState? =
        if (redZoneChallenge) {
            RedZoneUiState(
                redZoneAttempt,
                RED_ZONE_ATTEMPTS,
                secondsUntilSnap = arena.secondsUntilRedZoneSnap?.let { ceil(it).toInt() },
                startingYards = DriveDifficulty.RED_ZONE_STARTING_YARDS,
            )
        } else null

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
    player = player?.toPlayerUi(enlargeSprite = defendersAreObstacles),
    defenders = defenders.map { it.toPlayerUi(enlargeSprite = defendersAreObstacles) },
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
    defendersRushDownfield = defendersAreObstacles,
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

private fun Player.toPlayerUi(enlargeSprite: Boolean): ArenaUiState.PlayerUi {
    val visualRadius = if (enlargeSprite) radius * 1.14f else radius
    return ArenaUiState.PlayerUi(Offset(position.x, position.y), visualRadius)
}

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
