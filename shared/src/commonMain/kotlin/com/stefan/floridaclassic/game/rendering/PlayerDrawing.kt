package com.stefan.floridaclassic.game.rendering

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import com.stefan.floridaclassic.ui.arena.ArenaUiState.PlayerUi
import com.stefan.floridaclassic.ui.arena.RunnerMoveUi
import com.stefan.floridaclassic.ui.theme.GameColors

/**
 * Draws the Miami ball carrier at the position supplied by the arena.
 * Move and tackle progress pose the uniform around that position without moving
 * the collision center. Both uniforms use an 18-unit drawing radius.
 *
 * @author Stefan Bayne
 * @since 2026-11-27
 */
fun DrawScope.drawPlayer(
    player: PlayerUi,
    color: Color = GameColors.miamiJersey,
    move: RunnerMoveUi? = null,
    moveProgress: Float = 0f,
    tackleProgress: Float? = null,
    facingDegrees: Float = 0f,
    stride: Float = 0f,
) {
    val progress = moveProgress.coerceIn(0f, 1f)
    val tackle = tackleProgress?.coerceIn(0f, 1f)
    val pose = runnerPose(move, progress, tackle)
    drawRunnerMotion(player, move, progress, tackle)
    drawFootballPlayer(
        player, jersey = color, helmet = GameColors.miamiHelmet, heading = facingDegrees + pose.heading,
        carriesBall = true, widthScale = pose.widthScale, lengthScale = pose.lengthScale, stride = stride,
    )
}

private data class RunnerPose(val heading: Float, val widthScale: Float, val lengthScale: Float)

private val standingPose = RunnerPose(0f, 1f, 1f)

private fun runnerPose(move: RunnerMoveUi?, progress: Float, tackle: Float?): RunnerPose {
    if (tackle != null) {
        val fall = easeBetween(tackle, 0f, 0.82f)
        return RunnerPose(100f * fall, 1f + 0.12f * fall, 1f - 0.32f * fall)
    }
    return when (move) {
        RunnerMoveUi.JukeLeft, RunnerMoveUi.JukeRight -> {
            val side = if (move == RunnerMoveUi.JukeLeft) -1 else 1
            val plant = poseEnvelope(progress, 0f, 0.125f, 0.28f)
            val cut = poseEnvelope(progress, 0.125f, 0.36f, 0.86f)
            RunnerPose(side * (27f * cut - 11f * plant), 1f, 1f - 0.16f * plant + 0.08f * cut)
        }
        RunnerMoveUi.Spin -> {
            val windup = poseEnvelope(progress, 0f, 0.15f, 0.29f)
            val turn = easeBetween(progress, 0.155f, 0.65f)
            val tuck = poseEnvelope(progress, 0.1f, 0.38f, 0.76f)
            RunnerPose(360f * turn - 15f * windup, 1f - 0.23f * tuck, 1f - 0.12f * tuck)
        }
        null -> standingPose
    }
}

private fun DrawScope.drawRunnerMotion(player: PlayerUi, move: RunnerMoveUi?, progress: Float, tackle: Float?) {
    if (move == null && tackle == null) return
    val unit = minOf(player.radius, size.minDimension / 2f) / 18f
    if (unit <= 0f) return
    val center = player.position

    if (tackle != null) {
        val impact = 1f - easeBetween(tackle, 0f, 0.5f)
        if (impact > 0f) {
            drawCircle(
                GameColors.cream.copy(alpha = impact * 0.58f),
                radius = (16f + 13f * (1f - impact)) * unit,
                center = center,
                style = Stroke(width = 1.5f * unit),
            )
        }
        return
    }

    when (move) {
        RunnerMoveUi.JukeLeft, RunnerMoveUi.JukeRight -> {
            val cut = poseEnvelope(progress, 0.13f, 0.35f, 0.72f)
            if (cut <= 0f) return
            val side = if (move == RunnerMoveUi.JukeLeft) -1 else 1
            val chalk = GameColors.cream.copy(alpha = 0.58f * cut)
            for (row in 0..1) {
                val y = (2f + 7f * row) * unit
                drawLine(
                    chalk, center + Offset(-side * 16f * unit, y),
                    center + Offset(-side * (25f - 3f * row) * unit, y + 2f * unit),
                    strokeWidth = 1.5f * unit, cap = StrokeCap.Round,
                )
            }
        }
        RunnerMoveUi.Spin -> {
            val turn = poseEnvelope(progress, 0.15f, 0.38f, 0.73f)
            if (turn <= 0f) return
            val radius = 19f * unit
            drawArc(
                GameColors.cream.copy(alpha = 0.6f * turn),
                startAngle = 360f * easeBetween(progress, 0.155f, 0.65f),
                sweepAngle = -110f * turn,
                useCenter = false,
                topLeft = center - Offset(radius, radius),
                size = Size(radius * 2f, radius * 2f),
                style = Stroke(width = 1.5f * unit, cap = StrokeCap.Round),
            )
        }
        null -> Unit
    }
}

/** Eases into a pose and returns to neutral by the end of its visible window. */
private fun poseEnvelope(progress: Float, start: Float, peak: Float, end: Float): Float =
    easeBetween(progress, start, peak) * (1f - easeBetween(progress, peak, end))

private fun easeBetween(progress: Float, start: Float, end: Float): Float {
    val t = ((progress - start) / (end - start)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

/**
 * Draw the uniform around local (0, 0), with the helmet pointing up.
 * Scale those local coordinates from the 18-unit art radius to the visible radius,
 * rotate them clockwise by heading degrees, then place them at the world position.
 * The transform block scopes these changes to this player drawing.
 */
internal fun DrawScope.drawFootballPlayer(
    player: PlayerUi,
    jersey: Color,
    helmet: Color,
    heading: Float,
    carriesBall: Boolean,
    widthScale: Float = 1f,
    lengthScale: Float = 1f,
    stride: Float = 0f,
) {
    val scale = minOf(player.radius, size.minDimension / 2f) / 18f
    if (scale <= 0f) return
    val gear = GameColors.background
    withTransform({
        translate(player.position.x, player.position.y)
        rotate(heading, Offset.Zero)
        scale(scale * widthScale, scale * lengthScale, Offset.Zero)
    }) {
        // The feet and gloves sit underneath the jersey and shoulder pads.
        for (side in -1..1 step 2) {
            val x = side.toFloat()
            val footY = 12.5f + x * (1.5f + 5f * stride)
            val gloveY = 5f - x * 4f * stride
            drawLine(gear, Offset(x * 5f, 5f), Offset(x * 6f, footY), 4.5f, StrokeCap.Round)
            drawLine(Color.White, Offset(x * 4f, 4f), Offset(x * 6f, footY - 3f), 5f, StrokeCap.Round)
            drawLine(jersey, Offset(x * 10f, -3f), Offset(x * 13f, gloveY - 2f), 6f, StrokeCap.Round)
            drawCircle(Color.White, radius = 2.6f, center = Offset(x * 13f, gloveY))
        }
        drawOval(jersey, Offset(-8f, -6f), Size(16f, 17f))
        drawOval(jersey, Offset(-14f, -7f), Size(28f, 11f))
        drawLine(helmet, Offset(-11f, -4f), Offset(-10f, 0f), 2f)
        drawLine(helmet, Offset(11f, -4f), Offset(10f, 0f), 2f)
        if (carriesBall) {
            drawOval(GameColors.footballLeather, Offset(7.5f, -1f), Size(7f, 12f))
            drawLine(Color.White, Offset(11f, 2f), Offset(11f, 5f), 1.2f)
        }

        // The facemask projects past the front of the helmet.
        drawOval(gear, Offset(-6f, -16f), Size(12f, 10f), style = Stroke(width = 1.6f))
        drawOval(helmet, Offset(-7.5f, -13f), Size(15f, 15f))
        drawLine(Color.White, Offset(0f, -12.5f), Offset(0f, 1f), 2f)
    }
}
