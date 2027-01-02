package com.stefan.floridaclassic.ui.arena

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.rememberTextMeasurer
import com.stefan.floridaclassic.ui.arena.ArenaUiState.Outcome
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import com.stefan.floridaclassic.resources.Res
import com.stefan.floridaclassic.resources.osprey_mascot_blue
import org.jetbrains.compose.resources.imageResource
import com.stefan.floridaclassic.game.input.LocalTouchSteering
import com.stefan.floridaclassic.game.input.TouchState
import com.stefan.floridaclassic.game.input.TouchSteering
import com.stefan.floridaclassic.game.input.touchControls
import com.stefan.floridaclassic.game.input.floatingSteeringControls
import androidx.compose.ui.graphics.drawscope.Stroke
import com.stefan.floridaclassic.game.rendering.drawDefender
import com.stefan.floridaclassic.game.rendering.drawFootballField
import com.stefan.floridaclassic.game.rendering.drawPlayer
import com.stefan.floridaclassic.ui.theme.GameColors
import com.stefan.floridaclassic.ui.sound.LocalGameSounds
import com.stefan.floridaclassic.resources.field_completed
import com.stefan.floridaclassic.resources.field_description
import com.stefan.floridaclassic.resources.field_joystick
import com.stefan.floridaclassic.resources.field_steering
import com.stefan.floridaclassic.resources.field_stopped
import org.jetbrains.compose.resources.stringResource
import com.stefan.floridaclassic.game.rendering.footballFieldLettering

/**
 * Translates world drawings through the camera and overlays a stopped-run result.
 * The steering bubble and the field each receive touch input in their own layouts.
 *
 * @author Stefan Bayne
 * @since 2026-11-27
 */
@Composable
fun Arena(
    state: ArenaUiState,
    touchState: TouchState,
    onRestart: () -> Unit,
    onArenaSizeChanged: (Size) -> Unit,
    modifier: Modifier = Modifier,
    onMove: ((RunnerMoveUi) -> Unit)? = null,
    onHome: (() -> Unit)? = null,
    onNextDifficulty: (() -> Unit)? = null,
    inputEnabled: Boolean = state.isRunning,
    instructions: (@Composable () -> Unit)? = null,
    practiceResult: (@Composable () -> Unit)? = null,
    practiceLine: Float? = null,
) {
    val hasSteeringBubble = onMove != null && LocalTouchSteering.current == TouchSteering.Thumbstick
    val hasFloatingSteering = onMove != null && LocalTouchSteering.current == TouchSteering.Floating
    val field = @Composable { fieldModifier: Modifier ->
        ArenaField(
            state, touchState, hasSteeringBubble, hasFloatingSteering, inputEnabled, onArenaSizeChanged,
            onRestart, onHome, onNextDifficulty, practiceResult, practiceLine, fieldModifier,
        )
    }
    val moves = @Composable { moveModifier: Modifier, stacked: Boolean ->
        if (onMove != null) {
            RunnerMoveControls(
                activeMove = state.activeMove,
                lastUsedMove = state.lastUsedMove,
                enabled = inputEnabled,
                onMove = onMove,
                modifier = moveModifier,
                stacked = stacked,
                alignEnd = hasSteeringBubble,
            )
        }
    }
    val sounds = LocalGameSounds.current
    var scoreboardVisible by remember { mutableStateOf(false) }
    LaunchedEffect(scoreboardVisible) {
        if (scoreboardVisible) sounds?.playScoreboardWhistle()
    }
    val scoreboard = @Composable {
        DriveStrip(
            state.yardsToGoal,
            state.difficultyLabel,
            state.redZone,
            modifier = Modifier.onGloballyPositioned { coordinates ->
                if (!coordinates.boundsInWindow().isEmpty) scoreboardVisible = true
            },
        )
    }
    BoxWithConstraints(
        modifier.fillMaxSize()
            .background(GameColors.background)
            .safeDrawingPadding()
            .padding(horizontal = 6.dp, vertical = 4.dp),
    ) {
        val useSideControls = maxWidth > maxHeight && maxWidth >= 550.dp &&
            (hasSteeringBubble || maxHeight < 500.dp)
        Column(Modifier.fillMaxSize()) {
            MatchupStrip()
            instructions?.invoke()
            if (useSideControls) {
                Row(
                    Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (hasSteeringBubble) SteeringBubble(touchState, inputEnabled)
                    field(Modifier.weight(1f).fillMaxHeight())
                    Column(
                        Modifier.width(152.dp).fillMaxHeight().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.Center,
                    ) {
                        moves(Modifier.fillMaxWidth(), true)
                        scoreboard()
                    }
                }
            } else {
                field(Modifier.weight(1f).fillMaxWidth())
                if (hasSteeringBubble) {
                    Row(
                        Modifier.fillMaxWidth().padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SteeringBubble(touchState, inputEnabled)
                        moves(Modifier.weight(1f), false)
                    }
                } else {
                    moves(Modifier.fillMaxWidth().padding(vertical = 4.dp), false)
                }
                scoreboard()
            }
        }
    }
}

@Composable
private fun ArenaField(
    state: ArenaUiState,
    touchState: TouchState,
    hasSteeringBubble: Boolean,
    hasFloatingSteering: Boolean,
    inputEnabled: Boolean,
    onArenaSizeChanged: (Size) -> Unit,
    onRestart: () -> Unit,
    onHome: (() -> Unit)?,
    onNextDifficulty: (() -> Unit)?,
    practiceResult: (@Composable () -> Unit)?,
    practiceLine: Float?,
    modifier: Modifier,
) {
    val textMeasurer = rememberTextMeasurer()
    val endZoneMark = imageResource(Res.drawable.osprey_mascot_blue)
    val fieldLettering = footballFieldLettering()
    val fieldStatus = stringResource(when (state.outcome) {
        Outcome.Tackled -> Res.string.field_stopped
        Outcome.Touchdown -> Res.string.field_completed
        null -> if (hasSteeringBubble) Res.string.field_joystick else Res.string.field_steering
    })
    val fieldDescription = stringResource(Res.string.field_description, fieldStatus)
    val tackle = remember(state.outcome) { Animatable(0f) }
    LaunchedEffect(state.outcome) {
        if (state.outcome == Outcome.Tackled) tackle.playTackleImpact()
    }
    Box(modifier) {
        Canvas(
            modifier = Modifier.fillMaxSize()
                .border(1.dp, GameColors.rail)
                .clipToBounds()
                .onSizeChanged { onArenaSizeChanged(it.toSize()) }
                .then(
                    when {
                        !inputEnabled || hasSteeringBubble -> Modifier
                        hasFloatingSteering -> Modifier.floatingSteeringControls(touchState)
                        else -> Modifier.touchControls(touchState)
                    }
                )
                .semantics {
                    contentDescription = fieldDescription
                },
        ) {
            translate(top = -state.cameraOffsetY) {
                drawFootballField(
                    state.fieldSize, state.endZoneHeight, textMeasurer, fieldLettering,
                    visibleTop = state.cameraOffsetY, endZoneMark = endZoneMark,
                )
                state.defenders.forEachIndexed { index, defender ->
                    drawDefender(
                        defender,
                        target = state.player?.position,
                        knockback = state.defenderKnockbacks[index],
                        rushesDownfield = state.defendersRushDownfield,
                    )
                }
                state.player?.let { player ->
                    drawPlayer(
                        player,
                        move = state.activeMove,
                        facingDegrees = state.runnerHeading,
                        moveProgress = state.moveProgress,
                        tackleProgress = if (state.outcome == Outcome.Tackled) tackle.value else null,
                    )
                }
            }
            if (practiceLine != null) {
                val y = size.height * practiceLine
                drawLine(GameColors.ospreyIce, Offset(0f, y), Offset(size.width, y), 3.dp.toPx())
            }
            if (hasFloatingSteering && inputEnabled && touchState.isDragging) {
                val baseRadius = 44.dp.toPx()
                val thumbRadius = 14.dp.toPx()
                val center = touchState.origin
                drawCircle(GameColors.arenaSurface.copy(alpha = 0.65f), baseRadius, center)
                drawCircle(GameColors.fieldLine.copy(alpha = 0.55f), baseRadius, center, style = Stroke(1.dp.toPx()))
                drawCircle(GameColors.ospreyIce, thumbRadius, center + touchState.bubbleDeflection() * (baseRadius - thumbRadius))
            }
        }
        val outcome = state.outcome
        if (outcome != null && (outcome != Outcome.Tackled || tackle.value == 1f)) {
            Box(
                modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.48f)).padding(16.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (practiceResult != null) practiceResult() else RunResultOverlay(
                    outcome, state.yardsToGoal, onRestart, onHome, onNextDifficulty,
                    state.newPersonalBest, state.redZone, state.result, state.difficultyLabel,
                )
            }
        }
    }
}
