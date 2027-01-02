package com.stefan.floridaclassic.ui.arena

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stefan.floridaclassic.ui.theme.GameColors
import com.stefan.floridaclassic.resources.Res
import com.stefan.floridaclassic.resources.juke
import com.stefan.floridaclassic.resources.juke_left
import com.stefan.floridaclassic.resources.juke_right
import com.stefan.floridaclassic.resources.move_active
import com.stefan.floridaclassic.resources.move_last_used
import com.stefan.floridaclassic.resources.move_ready
import com.stefan.floridaclassic.resources.move_unavailable
import com.stefan.floridaclassic.resources.move_waiting
import com.stefan.floridaclassic.resources.spin
import org.jetbrains.compose.resources.stringResource

/**
 * Shows the move buttons beside the steering bubble or below the field.
 * The shared engine decides when each move is available.
 *
 * @author Stefan Bayne
 * @since 2026-12-05
 */
@Composable
internal fun RunnerMoveControls(
    activeMove: RunnerMoveUi?,
    lastUsedMove: RunnerMoveUi?,
    enabled: Boolean,
    onMove: (RunnerMoveUi) -> Unit,
    modifier: Modifier = Modifier,
    stacked: Boolean = false,
    alignEnd: Boolean = false,
) {
    if (stacked) {
        Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (move in RunnerMoveUi.entries) {
                MoveButton(move, activeMove, lastUsedMove, enabled, onMove, Modifier.fillMaxWidth())
            }
        }
        return
    }
    Box(modifier, contentAlignment = if (alignEnd) Alignment.CenterEnd else Alignment.Center) {
        Row(
            Modifier.widthIn(max = 360.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            for (move in RunnerMoveUi.entries) {
                MoveButton(move, activeMove, lastUsedMove, enabled, onMove, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun MoveButton(
    move: RunnerMoveUi,
    activeMove: RunnerMoveUi?,
    lastUsedMove: RunnerMoveUi?,
    enabled: Boolean,
    onMove: (RunnerMoveUi) -> Unit,
    modifier: Modifier,
) {
    val active = enabled && move == activeMove
    val ready = enabled && activeMove == null
    val highlighted = enabled && move == lastUsedMove
    val label = stringResource(if (move == RunnerMoveUi.Spin) Res.string.spin else Res.string.juke)
    val spokenLabel = stringResource(when (move) {
        RunnerMoveUi.JukeLeft -> Res.string.juke_left
        RunnerMoveUi.JukeRight -> Res.string.juke_right
        RunnerMoveUi.Spin -> Res.string.spin
    })
    val spokenStatus = stringResource(when {
        !enabled -> Res.string.move_unavailable
        active -> Res.string.move_active
        ready && highlighted -> Res.string.move_last_used
        ready -> Res.string.move_ready
        else -> Res.string.move_waiting
    })
    var pressed by remember { mutableStateOf(false) }
    val currentOnMove by rememberUpdatedState(onMove)
    val surface = when {
        pressed && highlighted -> GameColors.ospreyIce.copy(alpha = 0.78f)
        highlighted -> GameColors.ospreyIce
        pressed -> GameColors.cream.copy(alpha = 0.22f)
        ready -> GameColors.cream.copy(alpha = 0.11f)
        else -> GameColors.cream.copy(alpha = 0.05f)
    }
    val ink = when {
        highlighted -> GameColors.background
        ready -> GameColors.cream
        else -> GameColors.fieldLine.copy(alpha = 0.67f)
    }
    val shape = RoundedCornerShape(percent = 50)

    Column(
        modifier.defaultMinSize(minWidth = 48.dp, minHeight = 54.dp)
            .clip(shape)
            .background(surface)
            .border(1.dp, GameColors.cream.copy(alpha = if (active) 0.7f else 0.12f), shape)
            .semantics {
                contentDescription = spokenLabel
                stateDescription = spokenStatus
                role = Role.Button
                if (enabled) {
                    onClick {
                        currentOnMove(move)
                        true
                    }
                } else {
                    disabled()
                }
            }
            .pointerInput(enabled, move) {
                if (enabled) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        down.consume()
                        pressed = true
                        try {
                            currentOnMove(move)
                            waitForUpOrCancellation()
                        } finally {
                            pressed = false
                        }
                    }
                }
            }
            .onKeyEvent { event ->
                if (enabled && (event.key == Key.Enter || event.key == Key.Spacebar)) {
                    if (event.type == KeyEventType.KeyDown && !pressed) {
                        pressed = true
                        currentOnMove(move)
                    } else if (event.type == KeyEventType.KeyUp) {
                        pressed = false
                    }
                    true
                } else {
                    false
                }
            }
            .onFocusChanged { if (!it.isFocused) pressed = false }
            .focusable(enabled)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
    ) {
        MoveGlyph(move, ink)
        BasicText(
            label, Modifier.clearAndSetSemantics { },
            style = TextStyle(color = ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center),
        )
    }
}

@Composable
private fun MoveGlyph(move: RunnerMoveUi, ink: Color) {
    Canvas(Modifier.size(17.dp).clearAndSetSemantics { }) {
        val stroke = 1.8.dp.toPx()
        fun mark(x1: Float, y1: Float, x2: Float, y2: Float) {
            drawLine(
                ink, Offset(size.width * x1, size.height * y1), Offset(size.width * x2, size.height * y2),
                stroke, cap = StrokeCap.Round,
            )
        }
        when (move) {
            RunnerMoveUi.JukeLeft, RunnerMoveUi.JukeRight -> {
                val left = move == RunnerMoveUi.JukeLeft
                val tip = if (left) 0.15f else 0.85f
                val bend = if (left) 0.47f else 0.53f
                mark(1f - tip, 0.50f, tip, 0.50f)
                mark(tip, 0.50f, bend, 0.18f)
                mark(tip, 0.50f, bend, 0.82f)
            }
            RunnerMoveUi.Spin -> {
                drawArc(
                    ink, startAngle = 34f, sweepAngle = 288f, useCenter = false,
                    topLeft = Offset(size.width * 0.17f, size.height * 0.17f),
                    size = Size(size.width * 0.66f, size.height * 0.66f),
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
                mark(0.76f, 0.30f, 0.76f, 0.10f)
                mark(0.76f, 0.30f, 0.56f, 0.29f)
            }
        }
    }
}
