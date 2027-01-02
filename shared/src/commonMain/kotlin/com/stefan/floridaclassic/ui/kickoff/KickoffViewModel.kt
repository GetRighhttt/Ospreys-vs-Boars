package com.stefan.floridaclassic.ui.kickoff

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.setValue
import com.stefan.floridaclassic.data.records.DriveRecordStorage
import com.stefan.floridaclassic.data.records.DrivePlacements
import com.stefan.floridaclassic.data.records.PersonalBests
import com.stefan.floridaclassic.game.input.TouchSteering
import com.stefan.floridaclassic.game.model.DriveDifficulty
import com.stefan.floridaclassic.resources.Res
import com.stefan.floridaclassic.resources.choose_difficulty
import com.stefan.floridaclassic.resources.home
import org.jetbrains.compose.resources.StringResource
import com.stefan.floridaclassic.ui.difficultyLabelResource
import com.stefan.floridaclassic.ui.arena.DrivePlacementUi

/**
 * Owns menu navigation and builds the difficulty picker from the selected mode and saved records.
 *
 * @author Stefan Bayne
 * @since 2026-12-05
 */
internal class KickoffViewModel(
    private val personalBests: PersonalBests,
    private val placements: DrivePlacements,
    private val storage: DriveRecordStorage,
    screen: GameScreen? = null,
    difficulty: DriveDifficulty = DriveDifficulty.Easy,
    private var playbookReturn: GameScreen = GameScreen.Home,
    mode: DriveMode = DriveMode.Kickoff,
) {
    var isFirstPlaybook by mutableStateOf(storage.read(PLAYBOOK_SEEN_KEY) != "true")
        private set
    var steering by mutableStateOf(storage.read(STEERING_KEY)?.let { name -> TouchSteering.entries.firstOrNull { it.name == name } })
        private set
    var screen by mutableStateOf(screen ?: GameScreen.Splash)
        private set
    var difficulty by mutableStateOf(difficulty)
        private set
    var mode by mutableStateOf(mode)
        private set

    val homeState: DriveHomeUiState
        get() {
            val redZoneChallenge = mode == DriveMode.RedZone
            val displayedOptions = if (redZoneChallenge) options else options.map { option ->
                val record = personalBests.records[option.id] ?: return@map option
                option.copy(record = DriveDifficultyUi.Record(record.farthestYards, record.touchdowns))
            }
            return DriveHomeUiState(
                displayedOptions,
                displayedOptions.first { it.id == difficulty },
                redZoneChallenge,
                placements.read(difficulty, redZoneChallenge).mapIndexed { index, run ->
                    DrivePlacementUi(index + 1, run.yards, run.tenths, run.attempts)
                },
            )
        }

    val canAdvanceDifficulty: Boolean
        get() = mode == DriveMode.Kickoff && difficulty.next != null

    val playbookReturnLabel: StringResource
        get() = if (playbookReturn == GameScreen.Difficulty) Res.string.choose_difficulty else Res.string.home

    fun finishSplash() {
        if (screen == GameScreen.Splash) {
            screen = if (isFirstPlaybook) GameScreen.Intro else GameScreen.Home
        }
    }

    fun startPractice() {
        screen = GameScreen.Practice
    }

    fun finishPractice() = markPlaybookSeen()

    fun leavePractice(playKickoff: Boolean = false) {
        markPlaybookSeen()
        if (playKickoff) chooseMode(DriveMode.Kickoff) else showHome()
    }

    fun showHome() {
        screen = GameScreen.Home
    }

    fun chooseMode(mode: DriveMode) {
        this.mode = mode
        showDifficulty()
    }

    fun selectSteering(steering: TouchSteering) {
        storage.write(STEERING_KEY, steering.name)
        this.steering = steering
    }

    fun showDifficulty() {
        screen = GameScreen.Difficulty
    }

    fun showPlaybook() {
        playbookReturn = screen
        screen = GameScreen.Playbook
    }

    fun leavePlaybook() {
        markPlaybookSeen()
        screen = playbookReturn
    }

    private fun markPlaybookSeen() {
        if (isFirstPlaybook) {
            storage.write(PLAYBOOK_SEEN_KEY, "true")
            isFirstPlaybook = false
        }
    }

    fun selectDifficulty(option: DriveDifficulty) {
        difficulty = option
    }

    fun startDrive() {
        screen = GameScreen.Drive
    }

    fun advanceDifficulty() {
        difficulty.next?.let(::selectDifficulty)
    }

    companion object {
        private const val PLAYBOOK_SEEN_KEY = "playbook_seen"
        private const val STEERING_KEY = "touch_steering"
        private const val previewRushDistanceDp = 250f

        private val options = DriveDifficulty.entries.map { difficulty ->
            DriveDifficultyUi(
                id = difficulty,
                label = difficulty.difficultyLabelResource,
                yardsBetweenWaves = difficulty.yardsBetweenWaves,
                pressure = difficulty.ordinal + 1,
                kickoffDefenders = difficulty.kickoffDefenders,
                redZoneWaves = difficulty.redZoneWaves,
                rushDurationMillis = (previewRushDistanceDp / difficulty.defenderSpeedDp * 1000).toInt(),
            )
        }

        fun saver(
            personalBests: PersonalBests,
            placements: DrivePlacements,
            storage: DriveRecordStorage,
        ): Saver<KickoffViewModel, Any> = listSaver(
            save = { listOf(it.screen.name, it.difficulty.name, it.playbookReturn.name, it.mode.name) },
            restore = { saved ->
                val (screen, difficulty, playbookReturn) = saved
                val mode = saved.getOrNull(3)
                KickoffViewModel(
                    personalBests,
                    placements,
                    storage,
                    restoreScreen(screen, oldSave = mode == null),
                    DriveDifficulty.valueOf(difficulty),
                    restoreScreen(playbookReturn, oldSave = mode == null),
                    mode?.let(DriveMode::valueOf) ?: DriveMode.Kickoff,
                )
            },
        )

        private fun restoreScreen(name: String, oldSave: Boolean): GameScreen = when {
            name == "Settings" -> GameScreen.Home
            oldSave && name == "Kickoff" -> GameScreen.Home
            oldSave && name == "Home" -> GameScreen.Difficulty
            else -> GameScreen.valueOf(name)
        }
    }
}

internal enum class GameScreen { Splash, Intro, Home, Playbook, Difficulty, Drive, Practice }

internal enum class DriveMode { Kickoff, RedZone }
