package com.stefan.floridaclassic

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.unit.dp
import com.stefan.floridaclassic.data.records.PersonalBests
import com.stefan.floridaclassic.data.records.DrivePlacements
import com.stefan.floridaclassic.data.records.rememberDriveRecordStorage
import com.stefan.floridaclassic.data.records.rememberPersonalBests
import com.stefan.floridaclassic.game.model.DriveDifficulty
import com.stefan.floridaclassic.game.model.PracticeLesson
import com.stefan.floridaclassic.ui.arena.PracticeInstructions
import com.stefan.floridaclassic.ui.arena.PracticeResult
import com.stefan.floridaclassic.game.input.KeyboardState
import com.stefan.floridaclassic.game.input.LocalTouchSteering
import com.stefan.floridaclassic.game.input.TouchState
import com.stefan.floridaclassic.game.input.keyboardControls
import com.stefan.floridaclassic.game.loop.GameLoop
import com.stefan.floridaclassic.ui.GameControls
import com.stefan.floridaclassic.ui.GameSettingsAction
import com.stefan.floridaclassic.ui.LocalGameSettings
import com.stefan.floridaclassic.ui.arena.ArenaViewModel
import com.stefan.floridaclassic.ui.arena.RunnerMoveUi
import com.stefan.floridaclassic.ui.arena.PlayDriveSounds
import com.stefan.floridaclassic.ui.arena.Arena
import com.stefan.floridaclassic.ui.intro.LaunchArtwork
import com.stefan.floridaclassic.ui.kickoff.DriveMode
import com.stefan.floridaclassic.ui.kickoff.KickoffScreen
import com.stefan.floridaclassic.ui.kickoff.DriveHomeScreen
import com.stefan.floridaclassic.ui.kickoff.GameScreen
import com.stefan.floridaclassic.ui.kickoff.KickoffViewModel
import com.stefan.floridaclassic.ui.kickoff.PlaybookScreen
import com.stefan.floridaclassic.ui.kickoff.SettingsScreen
import com.stefan.floridaclassic.ui.sound.LocalGameSounds
import com.stefan.floridaclassic.ui.sound.LocalSoundEffectsControl
import com.stefan.floridaclassic.ui.sound.rememberGameSounds
import com.stefan.floridaclassic.ui.theme.GameColors
import com.stefan.floridaclassic.ui.theme.GameTheme
import com.stefan.floridaclassic.ui.theme.LocalGameColors

internal val LocalGameActive = staticCompositionLocalOf { true }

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
    enableSoundEffects: Boolean = false,
    onDarkSystemBarIcons: (Boolean) -> Unit = {},
) = GameTheme {
    GameScreenContent(useKeyboardHints, enableSoundEffects, onDarkSystemBarIcons)
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun GameScreenContent(
    useKeyboardHints: Boolean,
    enableSoundEffects: Boolean,
    onDarkSystemBarIcons: (Boolean) -> Unit,
) {
    val storage = rememberDriveRecordStorage()
    val personalBests = rememberPersonalBests(storage)
    val placements = remember(storage) { DrivePlacements(storage) }
    val defaultSteering = LocalTouchSteering.current
    val kickoffSaver = remember(personalBests, placements, storage) {
        KickoffViewModel.saver(personalBests, placements, storage)
    }
    val kickoff = rememberSaveable(personalBests, placements, storage, saver = kickoffSaver) {
        KickoffViewModel(personalBests, placements, storage)
    }
    var settingsOpen by rememberSaveable { mutableStateOf(false) }
    val effects = if (enableSoundEffects) rememberGameSounds(storage) else null
    val gameActive = LocalGameActive.current
    val focused = LocalWindowInfo.current.isWindowFocused
    val allowGameSounds = gameActive && focused && !settingsOpen
    val playingSounds = effects?.takeIf { it.enabled && allowGameSounds }
    LaunchedEffect(effects, allowGameSounds) {
        if (!allowGameSounds) effects?.stop()
    }
    val settingsAction = remember(settingsOpen) { GameSettingsAction(settingsOpen) { settingsOpen = !settingsOpen } }
    val focusManager = LocalFocusManager.current
    LaunchedEffect(settingsOpen) {
        if (settingsOpen) focusManager.clearFocus(force = true)
    }
    val colors = LocalGameColors.current
    val onDifficulty = kickoff.screen == GameScreen.Difficulty
    val darkSystemBarIcons = onDifficulty && !settingsOpen && !colors.isDark
    SideEffect { onDarkSystemBarIcons(darkSystemBarIcons) }
    CompositionLocalProvider(
        LocalTouchSteering provides (kickoff.steering ?: defaultSteering),
        LocalSoundEffectsControl provides effects,
        LocalGameSounds provides playingSounds,
        LocalGameSettings provides settingsAction,
    ) {
        Box(Modifier.fillMaxSize()) {
            val inDrive = kickoff.screen == GameScreen.Drive || kickoff.screen == GameScreen.Practice
            val inOpening = kickoff.screen == GameScreen.Splash || kickoff.screen == GameScreen.Intro
            val contentModifier = if (settingsOpen) {
                Modifier.focusProperties { canFocus = false }.clearAndSetSemantics { hideFromAccessibility() }
            } else Modifier
            val toolbarBackground = when {
                onDifficulty -> colors.background
                inOpening || kickoff.screen == GameScreen.Home -> GameColors.tunnelBackground
                else -> GameColors.background
            }
            Column(
                Modifier.fillMaxSize().then(contentModifier).background(toolbarBackground)
                    .then(if (inDrive || inOpening) Modifier else Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))),
            ) {
                if (!inDrive && !onDifficulty && !inOpening) MenuControlBar()
                Box(Modifier.weight(1f)) {
                    GameScreenContent(kickoff, personalBests, placements, useKeyboardHints, settingsOpen)
                }
            }
            if (settingsOpen) {
                BackHandler(onBack = { settingsOpen = false })
                Column(
                    Modifier.fillMaxSize().background(GameColors.background)
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
                        // Give the panel the full hit area so touches never reach the paused screen.
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) awaitPointerEvent()
                            }
                        },
                ) {
                    MenuControlBar()
                    SettingsScreen(
                        steering = LocalTouchSteering.current,
                        showTouchSettings = !useKeyboardHints,
                        onSteeringChange = kickoff::selectSteering,
                        onLeaveMatch = if (inDrive) {
                            {
                                settingsOpen = false
                                if (kickoff.screen == GameScreen.Practice) kickoff.leavePractice() else kickoff.showHome()
                            }
                        } else null,
                    )
                }
            }
        }
    }
}

@Composable
private fun MenuControlBar() {
    Box(
        Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .padding(horizontal = 8.dp).fillMaxWidth(),
        contentAlignment = Alignment.CenterEnd,
    ) {
        GameControls(GameColors.cream)
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun GameScreenContent(
    kickoff: KickoffViewModel,
    personalBests: PersonalBests,
    placements: DrivePlacements,
    useKeyboardHints: Boolean,
    settingsOpen: Boolean,
) {
    BackHandler(enabled = !settingsOpen && kickoff.screen == GameScreen.Difficulty, onBack = kickoff::showHome)
    BackHandler(enabled = !settingsOpen && kickoff.screen == GameScreen.Drive, onBack = kickoff::showDifficulty)
    BackHandler(enabled = !settingsOpen && kickoff.screen == GameScreen.Practice) { kickoff.leavePractice() }
    when (kickoff.screen) {
        GameScreen.Splash, GameScreen.Intro -> LaunchArtwork(
            isSplash = kickoff.screen == GameScreen.Splash,
            onSplashFinished = kickoff::finishSplash,
            onBegin = kickoff::startPractice,
            onSkip = { kickoff.leavePractice() },
        )
        GameScreen.Home -> KickoffScreen(
            onKickoff = { kickoff.chooseMode(DriveMode.Kickoff) },
            onRedZone = { kickoff.chooseMode(DriveMode.RedZone) },
            onPlaybook = kickoff::showPlaybook,
        )
        GameScreen.Playbook -> PlaybookScreen(
            useKeyboardHints = useKeyboardHints,
            firstLaunch = kickoff.isFirstPlaybook,
            returnLabel = kickoff.playbookReturnLabel,
            onExit = kickoff::leavePlaybook,
            onPractice = kickoff::startPractice,
        )
        GameScreen.Difficulty -> DriveHomeScreen(
            state = kickoff.homeState,
            onDifficultyChange = kickoff::selectDifficulty,
            onPlaybook = kickoff::showPlaybook,
            onBack = kickoff::showHome,
            onStart = kickoff::startDrive,
        )
        GameScreen.Practice -> {
            var lesson by rememberSaveable { mutableStateOf(PracticeLesson.Steer) }
            key(lesson) {
                Drive(
                    difficulty = DriveDifficulty.Easy,
                    personalBests = null,
                    placements = null,
                    redZoneChallenge = false,
                    paused = settingsOpen || !LocalGameActive.current || !LocalWindowInfo.current.isWindowFocused,
                    onChooseDifficulty = { kickoff.leavePractice() },
                    onNext = null,
                    practice = lesson,
                    useKeyboardHints = useKeyboardHints,
                    onPracticeAdvance = {
                        lesson = PracticeLesson.entries[lesson.ordinal + 1]
                    },
                    onPracticeComplete = kickoff::finishPractice,
                    onPracticeKickoff = { kickoff.leavePractice(playKickoff = true) },
                )
            }
        }
        // The arena and its frame clock enter composition together when a drive starts.
        GameScreen.Drive -> key(kickoff.mode, kickoff.difficulty) {
            Drive(
                difficulty = kickoff.difficulty,
                personalBests = personalBests,
                placements = placements,
                redZoneChallenge = kickoff.mode == DriveMode.RedZone,
                paused = settingsOpen || !LocalGameActive.current || !LocalWindowInfo.current.isWindowFocused,
                onChooseDifficulty = kickoff::showDifficulty,
                onNext = if (kickoff.canAdvanceDifficulty) kickoff::advanceDifficulty else null,
            )
        }
    }
}

@Composable
private fun Drive(
    difficulty: DriveDifficulty,
    personalBests: PersonalBests?,
    placements: DrivePlacements?,
    redZoneChallenge: Boolean,
    paused: Boolean,
    onChooseDifficulty: () -> Unit,
    onNext: (() -> Unit)?,
    practice: PracticeLesson? = null,
    useKeyboardHints: Boolean = false,
    onPracticeAdvance: () -> Unit = {},
    onPracticeComplete: () -> Unit = {},
    onPracticeKickoff: () -> Unit = {},
) {
    val playerRadius = with(LocalDensity.current) { 18.dp.toPx() }
    val pixelsPerDp = LocalDensity.current.density
    val runningSpeed = with(LocalDensity.current) { 275.dp.toPx() }
    val scrollSpeed = with(LocalDensity.current) { if (practice == null) 48.dp.toPx() else 0f }
    val defenderSpeedDp = if (redZoneChallenge) difficulty.redZoneDefenderSpeedDp else difficulty.defenderSpeedDp
    val defenderSpeed = with(LocalDensity.current) { if (practice == null) defenderSpeedDp.dp.toPx() else 0f }
    val sounds by rememberUpdatedState(LocalGameSounds.current)
    val viewModel = remember(playerRadius, runningSpeed, defenderSpeed, scrollSpeed) {
        ArenaViewModel(
            playerRadius, runningSpeed, defenderSpeed, scrollSpeed, difficulty, redZoneChallenge, personalBests,
            onSnap = { sounds?.playSnap() },
            placements = placements,
            practice = practice,
        )
    }
    val keyboardState = remember { KeyboardState() }
    val touchSteering = LocalTouchSteering.current
    val touchState = remember(pixelsPerDp, touchSteering) { TouchState(pixelsPerDp, touchSteering) }
    LaunchedEffect(paused, touchState) {
        if (paused) {
            keyboardState.clear()
            touchState.clear()
            viewModel.clearPendingMove()
        }
    }
    val activateMove: (RunnerMoveUi) -> Unit = { move ->
        val heading = if (touchState.isDragging || !keyboardState.hasSteeringInput) {
            touchState.moveDirection()
        } else keyboardState.direction()
        viewModel.activateMove(move, heading)
    }

    val state = viewModel.uiState
    PlayDriveSounds(state.outcome)
    val playing = state.isRunning && !paused
    val restart: () -> Unit = {
        sounds?.stop()
        keyboardState.clear()
        touchState.clear()
        viewModel.retry()
    }
    GameLoop(running = playing) { elapsedSeconds ->
        val direction = when {
            !touchState.isDragging && keyboardState.hasSteeringInput -> {
                touchState.stopMotion()
                keyboardState.direction()
            }
            else -> touchState.steeringForFrame(elapsedSeconds)
        }
        viewModel.tick(direction, elapsedSeconds)
        if (viewModel.practiceComplete) {
            if (practice == PracticeLesson.Score) onPracticeComplete() else onPracticeAdvance()
        }
    }

    // Recreate measurement callbacks if display density creates a new arena state.
    key(viewModel) {
        Arena(
            state = state,
            touchState = touchState,
            inputEnabled = playing,
            modifier = if (playing) Modifier.keyboardControls(keyboardState, activateMove) else Modifier,
            onRestart = restart,
            instructions = practice?.let { lesson ->
                { PracticeInstructions(lesson, useKeyboardHints, onChooseDifficulty) }
            },
            practiceResult = practice?.let {
                { PracticeResult(viewModel.practiceComplete, restart, onPracticeKickoff, onChooseDifficulty) }
            },
            practiceLine = 0.62f.takeIf { practice == PracticeLesson.Steer },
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
