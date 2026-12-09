package com.stefan.floridaclassic.ui.intro

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.util.lerp
import com.stefan.floridaclassic.ui.theme.GameColors
import kotlin.random.Random

/**
 * Draws the football used in the opening. The drawing caches the shapes and scales them together as
 * the ball approaches.
 *
 * @author Stefan Bayne
 * @since 2026-12-09
 */
private const val BALL_LENGTH = 200f
private val leatherLight = Color(0xFFCA7D48)
private val leatherShadow = Color(0xFF492416)

internal fun Modifier.drawOpeningFootball(progress: () -> Float): Modifier = drawWithCache {
    // Draw the ball in a centered 200-unit coordinate system so its details scale together.
    val body = Path().apply {
        moveTo(-100f, 0f)
        cubicTo(-70f, -40f, -37f, -56f, 0f, -56f)
        cubicTo(37f, -56f, 70f, -40f, 100f, 0f)
        cubicTo(70f, 40f, 37f, 56f, 0f, 56f)
        cubicTo(-37f, 56f, -70f, 40f, -100f, 0f)
        close()
    }
    val panelSeam = Path().apply {
        moveTo(-100f, 0f)
        cubicTo(-47f, 37f, 47f, 37f, 100f, 0f)
    }
    val lacingSeam = Path().apply {
        moveTo(-100f, 0f)
        cubicTo(-49f, -29f, 49f, -29f, 100f, 0f)
    }
    val stripe = Path().apply {
        moveTo(-76f, -51f)
        cubicTo(-62f, -22f, -63f, 21f, -76f, 51f)
        lineTo(-64f, 51f)
        cubicTo(-50f, 21f, -49f, -22f, -64f, -51f)
        close()
    }
    val leather = Brush.linearGradient(
        colors = listOf(leatherLight, GameColors.footballLeather, leatherShadow),
        start = Offset(-29f, -55f),
        end = Offset(43f, 54f),
    )
    val bands = Brush.verticalGradient(
        colors = listOf(GameColors.cream, Color(0xFFB69A78)),
        startY = -56f,
        endY = 56f,
    )
    val grain = Random(17)
    val pores = List(430) {
        Offset(lerp(-99f, 99f, grain.nextFloat()), lerp(-55f, 55f, grain.nextFloat()))
    }
    val portrait = size.height >= size.width
    val length = if (portrait) minOf(size.width * 1.73f, size.height * 0.87f)
        else minOf(size.width * 0.9f, size.height * 1.6f)
    val landingRotation = if (portrait) -67f else -16f

    onDrawBehind {
        val approach = progress()
        val scale = length / BALL_LENGTH * lerp(0.07f, 1f, approach)
        withTransform({
            translate(center.x, center.y - size.height * lerp(0.19f, 0.045f, approach))
            rotate(landingRotation + (1f - approach) * 68f, pivot = Offset.Zero)
            scale(scale, scale, pivot = Offset.Zero)
        }) {
            drawPath(body, leather)
            clipPath(body) {
                drawPath(stripe, bands)
                withTransform({ scale(-1f, 1f, pivot = Offset.Zero) }) {
                    drawPath(stripe, bands)
                }
                for (pore in pores) {
                    drawCircle(leatherShadow.copy(alpha = 0.23f), 0.45f, pore)
                }
                drawPath(panelSeam, leatherShadow.copy(alpha = 0.62f), style = Stroke(1.1f))
                drawPath(lacingSeam, leatherShadow, style = Stroke(1.2f))
                drawRoundRect(
                    color = leatherShadow,
                    topLeft = Offset(-25f, -24f),
                    size = Size(50f, 8f),
                    cornerRadius = CornerRadius(4f),
                )
                drawLine(GameColors.cream, Offset(-22f, -20f), Offset(22f, -20f), 2.9f, StrokeCap.Round)
                for (x in -18..18 step 6) {
                    drawLine(
                        GameColors.cream, Offset(x - 0.8f, -24.6f), Offset(x + 0.8f, -15.4f),
                        2.0f, StrokeCap.Round,
                    )
                }
            }
            drawPath(body, leatherShadow, style = Stroke(1.25f))
        }
    }
}
