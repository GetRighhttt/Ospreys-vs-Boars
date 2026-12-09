package com.stefan.floridaclassic.game.rendering

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.stefan.floridaclassic.ui.arena.ArenaUiState.DefenderKnockbackUi
import com.stefan.floridaclassic.ui.arena.ArenaUiState.PlayerUi
import com.stefan.floridaclassic.ui.theme.GameColors
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.sin

/**
 * The uniform faces up at zero degrees. Rushers face downfield and turn
 * toward the runner when they pass within a few player widths.
 * A hit flashes at the defender and the brace pose relaxes as their glide slows.
 *
 * @author Stefan Bayne
 * @since 2026-11-27
 */
fun DrawScope.drawDefender(
    defender: PlayerUi,
    target: Offset? = null,
    knockback: DefenderKnockbackUi? = null,
    stride: Float = 0f,
    rushesDownfield: Boolean = false,
) {
    val direction = target?.minus(defender.position)
    val heading = when {
        direction == null || direction == Offset.Zero -> 180f
        rushesDownfield -> rushHeading(direction, defender.radius)
        else -> (atan2(direction.x, -direction.y) * 180f / PI).toFloat()
    }
    val uniformWidth = if (rushesDownfield) 1.10f else 1f
    val progress = knockback?.progress ?: 1f
    val remaining = 1f - progress
    val brace = remaining * remaining
    val turn = (knockback?.spinDirection ?: 0f) * 155f * sin(PI.toFloat() * progress)
    if (remaining > 0.68f) {
        val flash = (remaining - 0.68f) / 0.32f
        val radius = minOf(defender.radius, size.minDimension / 2f)
        drawCircle(
            GameColors.daytonaGold.copy(alpha = 0.53f * flash),
            radius = radius * (1.16f + 0.45f * (1f - flash)),
            center = defender.position,
            style = Stroke(width = radius * 0.09f),
        )
    }
    drawFootballPlayer(
        defender, jersey = GameColors.daytonaJersey, helmet = GameColors.daytonaHelmet, heading = heading + turn,
        carriesBall = false, widthScale = uniformWidth * (1f + 0.16f * brace),
        lengthScale = 1f - 0.20f * brace, stride = stride,
    )
}

private fun rushHeading(toRunner: Offset, radius: Float): Float {
    if (radius <= 0f) return 180f
    val proximity = ((radius * 8f - toRunner.getDistance()) / (radius * 5f)).coerceIn(0f, 1f)
    val passing = (1f + toRunner.y / (radius * 3f)).coerceIn(0f, 1f)
    val turn = (atan2(-toRunner.x, toRunner.y) * 180f / PI).toFloat().coerceIn(-80f, 80f)
    return 180f + turn * proximity * passing
}
