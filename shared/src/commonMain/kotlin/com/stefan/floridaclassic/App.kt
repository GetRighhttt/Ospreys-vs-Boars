package com.stefan.floridaclassic

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.stefan.floridaclassic.data.records.PersonalBests
import com.stefan.floridaclassic.data.records.rememberPersonalBests
import com.stefan.floridaclassic.game.model.DriveDifficulty
import com.stefan.floridaclassic.game.input.KeyboardState
import com.stefan.floridaclassic.game.input.LocalTouchSteering
import com.stefan.floridaclassic.game.input.TouchState
import com.stefan.floridaclassic.game.input.keyboardControls
import com.stefan.floridaclassic.game.loop.GameLoop
import com.stefan.floridaclassic.ui.arena.ArenaViewModel
import com.stefan.floridaclassic.ui.arena.RunnerMoveUi
import com.stefan.floridaclassic.ui.arena.Arena
import com.stefan.floridaclassic.ui.kickoff.DriveMode
import com.stefan.floridaclassic.ui.kickoff.KickoffScreen
import com.stefan.floridaclassic.ui.kickoff.DriveHomeScreen
import com.stefan.floridaclassic.ui.kickoff.GameScreen
import com.stefan.floridaclassic.ui.kickoff.KickoffViewModel
import com.stefan.floridaclassic.ui.kickoff.PlaybookScreen
import com.stefan.floridaclassic.ui.music.LocalGameMusic
import com.stefan.floridaclassic.ui.music.rememberGameMusic
import com.stefan.floridaclassic.ui.theme.GameTheme
import com.stefan.floridaclassic.ui.theme.LocalGameColors

/**
 * Connects input, frame timing, and arena state for the runner and chasing defenders.
 * Screen-specific dp values become pixels here before entering game calculations.
 *
 * @author Stefan Bayne
 * @since 2026-11-27
 */
@Composable
fun App(
    useKeyboardHints: Boolean = false,
    enableSoundtrack: Boolean = false,
    onDarkSystemBarIcons: (Boolean) -> Unit = {},
) = GameTheme {
    val music = if (enableSoundtrack) rememberGameMusic() else null
    CompositionLocalProvider(LocalGameMusic provides music) {
        GameScreenContent(useKeyboardHints, onDarkSystemBarIcons)
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun GameScreenContent(useKeyboardHints: Boolean, onDarkSystemBarIcons: (Boolean) -> Unit) {
    val personalBests = rememberPersonalBests()
    val kickoffSaver = remember(personalBests) { KickoffViewModel.saver(personalBests) }
    val kickoff = rememberSaveable(personalBests, saver = kickoffSaver) { KickoffViewModel(personalBests) }
    val darkSystemBarIcons = kickoff.screen == GameScreen.Difficulty && !LocalGameColors.current.isDark
    SideEffect { onDarkSystemBarIcons(darkSystemBarIcons) }
    BackHandler(enabled = kickoff.screen == GameScreen.Difficulty, onBack = kickoff::showHome)
    BackHandler(enabled = kickoff.screen == GameScreen.Drive, onBack = kickoff::showDifficulty)
    when (kickoff.screen) {
        GameScreen.Home -> KickoffScreen(
            onKickoff = { kickoff.chooseMode(DriveMode.Kickoff) },
            onRedZone = { kickoff.chooseMode(DriveMode.RedZone) },
            onPlaybook = kickoff::showPlaybook,
        )
        GameScreen.Playbook -> PlaybookScreen(
            useKeyboardHints = useKeyboardHints,
            returnLabel = kickoff.playbookReturnLabel,
            onExit = kickoff::leavePlaybook,
        )
        GameScreen.Difficulty -> DriveHomeScreen(
            state = kickoff.homeState,
            onDifficultyChange = kickoff::selectDifficulty,
            onPlaybook = kickoff::showPlaybook,
            onBack = kickoff::showHome,
            onStart = kickoff::startDrive,
        )
        // The arena and its frame clock enter composition together when a drive starts.
        GameScreen.Drive -> key(kickoff.mode, kickoff.difficulty) {
            Drive(
                difficulty = kickoff.difficulty,
                personalBests = personalBests,
                redZoneChallenge = kickoff.mode == DriveMode.RedZone,
                onChooseDifficulty = kickoff::showDifficulty,
                onNext = if (kickoff.canAdvanceDifficulty) kickoff::advanceDifficulty else null,
            )
        }
    }
}

@Composable
private fun Drive(
    difficulty: DriveDifficulty,
    personalBests: PersonalBests,
    redZoneChallenge: Boolean,
    onChooseDifficulty: () -> Unit,
    onNext: (() -> Unit)?,
) {
    val playerRadius = with(LocalDensity.current) { 18.dp.toPx() }
    val pixelsPerDp = LocalDensity.current.density
    val runningSpeed = with(LocalDensity.current) { 275.dp.toPx() }
    val scrollSpeed = with(LocalDensity.current) { 32.dp.toPx() }
    val defenderSpeed = with(LocalDensity.current) { difficulty.defenderSpeedDp.dp.toPx() }
    val viewModel = remember(playerRadius, runningSpeed, defenderSpeed, scrollSpeed) {
        ArenaViewModel(
            playerRadius, runningSpeed, defenderSpeed, scrollSpeed, difficulty, redZoneChallenge, personalBests,
        )
    }
    val keyboardState = remember { KeyboardState() }
    val touchSteering = LocalTouchSteering.current
    val touchState = remember(pixelsPerDp, touchSteering) { TouchState(pixelsPerDp, touchSteering) }
    val activateMove: (RunnerMoveUi) -> Unit = { move ->
        val heading = if (touchState.isDragging || !keyboardState.hasSteeringInput) {
            touchState.moveDirection()
        } else keyboardState.direction()
        viewModel.activateMove(move, heading)
    }

    val state = viewModel.uiState
    val playing = state.isRunning
    GameLoop(running = playing) { elapsedSeconds ->
        val direction = when {
            !touchState.isDragging && keyboardState.hasSteeringInput -> {
                touchState.stopMotion()
                keyboardState.direction()
            }
            else -> touchState.steeringForFrame(elapsedSeconds)
        }
        viewModel.tick(direction, elapsedSeconds)
    }

    // Recreate measurement callbacks if display density creates a new arena state.
    key(viewModel) {
        Arena(
            state = state,
            touchState = touchState,
            modifier = if (playing) Modifier.keyboardControls(keyboardState, activateMove) else Modifier,
            onRestart = {
                keyboardState.clear()
                touchState.clear()
                viewModel.retry()
            },
            onMove = activateMove,
            onHome = onChooseDifficulty,
            onNextDifficulty = onNext,
            onArenaSizeChanged = { bounds ->
                touchState.clear()
                viewModel.resize(bounds)
            },
        )
    }
}
