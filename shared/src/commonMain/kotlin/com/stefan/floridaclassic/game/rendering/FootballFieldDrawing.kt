package com.stefan.floridaclassic.game.rendering

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.stefan.floridaclassic.ui.theme.GameColors
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt
import androidx.compose.runtime.Composable
import com.stefan.floridaclassic.resources.Res
import com.stefan.floridaclassic.resources.field_end_zone_scoring
import com.stefan.floridaclassic.resources.field_end_zone_start
import com.stefan.floridaclassic.resources.field_midfield
import org.jetbrains.compose.resources.stringResource

/**
 * Draws the world-sized field, numbered yard lines, one-yard hash marks, end-zone lettering, and goalposts.
 *
 * Coordinates belong to the full field. The caller applies camera translation
 * and clipping before drawing players above it.
 *
 * Subtract both end zones, then divide by ten to find one ten-yard section.
 * Divide again by ten for one yard. These distances use world pixels, so marks
 * scroll together. Stroke widths use dp converted to pixels for display density.
 *
 * @author Stefan Bayne
 * @since 2026-11-27
 */
fun DrawScope.drawFootballField(
    fieldSize: Size,
    endZoneHeight: Float,
    textMeasurer: TextMeasurer,
    lettering: FootballFieldLettering,
    visibleTop: Float? = null,
    endZoneMark: ImageBitmap? = null,
) {
    if (fieldSize.width <= 0f || fieldSize.height <= 0f) return
    drawRect(color = GameColors.arenaSurface, size = fieldSize)
    val sectionHeight = (fieldSize.height - 2f * endZoneHeight) / 10f
    for (band in 0 until 20 step 2) {
        drawRect(
            GameColors.turfBand, Offset(0f, endZoneHeight + sectionHeight * band / 2f),
            Size(fieldSize.width, sectionHeight / 2f),
        )
    }
    val endZoneSize = Size(fieldSize.width, endZoneHeight)
    drawEndZone(endZoneSize, textMeasurer, endZoneMark, lettering.scoringEndZone, scoring = true)
    translate(top = fieldSize.height - endZoneHeight) {
        drawEndZone(endZoneSize, textMeasurer, endZoneMark, lettering.startingEndZone, scoring = false)
    }
    for (line in 0..10) {
        val y = endZoneHeight + sectionHeight * line
        val isGoalLine = line == 0 || line == 10
        drawLine(
            color = if (isGoalLine) GameColors.cream else GameColors.fieldLine,
            start = Offset(0f, y), end = Offset(fieldSize.width, y),
            strokeWidth = if (isGoalLine) 4.dp.toPx() else 2.5.dp.toPx(),
        )
    }
    val hashWidth = minOf(8.dp.toPx(), fieldSize.width * 0.025f)
    val yardHeight = sectionHeight / 10f
    val markingWidth = minOf(1.75.dp.toPx(), yardHeight * 0.4f)
    // Convert the viewport edges to yard indices and keep neighboring rows for clipping.
    val visibleYards = if (visibleTop != null && yardHeight > 0f) {
        val first = floor((visibleTop - endZoneHeight) / yardHeight).toInt()
        val last = ceil((visibleTop + size.height - endZoneHeight) / yardHeight).toInt()
        maxOf(1, first)..minOf(99, last)
    } else {
        1..99
    }
    val sidelineInset = minOf(10.dp.toPx(), fieldSize.width * 0.04f)
    val innerLeft = fieldSize.width * 0.375f
    val hashCenters = floatArrayOf(sidelineInset, innerLeft, fieldSize.width - innerLeft, fieldSize.width - sidelineInset)
    val hashMarks = Path()
    for (yard in visibleYards) {
        if (yard % 10 == 0) continue
        val y = endZoneHeight + yardHeight * yard
        if (yard % 5 == 0) {
            drawLine(GameColors.fieldLine, Offset(0f, y), Offset(fieldSize.width, y), markingWidth)
        } else {
            for (center in hashCenters) {
                hashMarks.moveTo(center - hashWidth / 2f, y)
                hashMarks.lineTo(center + hashWidth / 2f, y)
            }
        }
    }
    // All four rows share a stroke, so the sidelines add no separate draw calls.
    drawPath(hashMarks, GameColors.fieldLine, style = Stroke(width = markingWidth))
    for (yard in 1..9) {
        val number = if (yard <= 5) yard * 10 else (10 - yard) * 10
        val text = textMeasurer.measure(number.toString(), style = TextStyle(
            color = GameColors.fieldLine, fontSize = 17.sp, fontWeight = FontWeight.Bold,
        ))
        val y = endZoneHeight + sectionHeight * yard - text.size.height / 2f
        val margin = minOf(20.dp.toPx(), fieldSize.width * 0.04f)
        for (x in listOf(margin, fieldSize.width - margin - text.size.width)) {
            drawRect(
                color = GameColors.arenaSurface,
                topLeft = Offset(x - 3.dp.toPx(), y),
                size = Size(text.size.width + 6.dp.toPx(), text.size.height.toFloat()),
            )
            drawRect(
                GameColors.turfBand, Offset(x - 3.dp.toPx(), endZoneHeight + sectionHeight * yard),
                Size(text.size.width + 6.dp.toPx(), text.size.height / 2f),
            )
            drawText(text, topLeft = Offset(x, y))
        }
    }
    drawMidfieldEmblem(fieldSize, sectionHeight, textMeasurer, lettering.midfield)
}

data class FootballFieldLettering(val scoringEndZone: String, val startingEndZone: String, val midfield: String)

/** Resolves field paint in composition before the canvas draw pass. */
@Composable
fun footballFieldLettering(): FootballFieldLettering = FootballFieldLettering(
    scoringEndZone = stringResource(Res.string.field_end_zone_scoring),
    startingEndZone = stringResource(Res.string.field_end_zone_start),
    midfield = stringResource(Res.string.field_midfield),
)

/** Paint the scoring end orange and leave open green turf behind the runner at kickoff. */
private fun DrawScope.drawEndZone(
    zone: Size,
    textMeasurer: TextMeasurer,
    mark: ImageBitmap?,
    label: String,
    scoring: Boolean,
) {
    if (zone.height <= 0f) return
    val top = if (scoring) GameColors.endZoneDeepOrange else GameColors.endZoneDeepGreen
    val bottom = if (scoring) GameColors.miamiOrange else GameColors.endZoneBrightGreen
    val accent = if (scoring) GameColors.endZoneDeepGreen else GameColors.miamiOrange
    drawRect(Brush.verticalGradient(listOf(top, bottom), endY = zone.height), size = zone)

    // Mirror the corner wedges to frame the lettering and keep the middle clear.
    val wing = zone.width * 0.16f
    for (edge in listOf(0f, zone.width)) {
        val inward = if (edge == 0f) 1f else -1f
        val stripes = Path().apply {
            moveTo(edge, 0f)
            lineTo(edge + inward * wing, 0f)
            lineTo(edge + inward * wing * 0.42f, zone.height)
            lineTo(edge, zone.height)
            close()
            moveTo(edge + inward * wing * 1.1f, 0f)
            lineTo(edge + inward * wing * 1.26f, 0f)
            lineTo(edge + inward * wing * 0.68f, zone.height)
            lineTo(edge + inward * wing * 0.52f, zone.height)
            close()
        }
        drawPath(stripes, accent)
    }
    val backLineY = if (scoring) 0f else zone.height
    drawLine(accent, Offset(0f, backLineY), Offset(zone.width, backLineY), 4.dp.toPx())

    if (mark != null) {
        val markSize = minOf(176.dp.toPx(), zone.width * 0.48f, zone.height * 0.57f).roundToInt()
        if (markSize > 0) {
            drawImage(
                mark,
                dstOffset = IntOffset(((zone.width - markSize) / 2f).roundToInt(), ((zone.height - markSize) / 2f).roundToInt()),
                dstSize = IntSize(markSize, markSize),
            )
        }
    }
    if (scoring) drawGoalposts(zone.width, zone.height * if (mark == null) 1f else 0.58f)
    val center = if (scoring) Offset(zone.width / 2f, zone.height * if (mark == null) 0.73f else 0.79f)
        else Offset(zone.width * 0.29f, zone.height * if (mark == null) 0.5f else 0.67f)
    val fontSize = if (scoring) minOf(44.dp.toPx(), zone.height * 0.42f, zone.width * 0.095f)
        else minOf(25.dp.toPx(), zone.height * 0.44f, zone.width * 0.06f)
    val lettering = textMeasurer.measure(
        label,
        style = TextStyle(
            color = if (scoring) GameColors.background else GameColors.cream,
            fontSize = fontSize.toSp(),
            fontWeight = FontWeight.Black,
            fontStyle = FontStyle.Italic,
            letterSpacing = (fontSize * 0.08f).toSp(),
            shadow = Shadow(
                color = (if (scoring) GameColors.cream else GameColors.background).copy(alpha = 0.64f),
                offset = Offset(0f, 1.5.dp.toPx()),
            ),
        ),
    )
    drawText(lettering, topLeft = center - Offset(lettering.size.width / 2f, lettering.size.height / 2f))
}

private fun DrawScope.drawMidfieldEmblem(field: Size, sectionHeight: Float, textMeasurer: TextMeasurer, label: String) {
    val halfWidth = minOf(70.dp.toPx(), field.width * 0.23f, sectionHeight * 0.68f)
    if (halfWidth <= 0f) return
    translate(field.width / 2f, field.height / 2f) {
        val halfHeight = halfWidth * 0.44f
        val diamond = Path().apply {
            moveTo(-halfWidth, 0f)
            lineTo(0f, -halfHeight)
            lineTo(halfWidth, 0f)
            lineTo(0f, halfHeight)
            close()
        }
        drawPath(diamond, GameColors.background)
        drawPath(diamond, GameColors.miamiOrange, style = Stroke(width = halfWidth * 0.035f))
        val lettering = textMeasurer.measure(label, style = TextStyle(
            color = GameColors.cream, fontWeight = FontWeight.Black, fontStyle = FontStyle.Italic,
            fontSize = (halfWidth * 0.24f).toSp(),
        ))
        drawText(lettering, topLeft = Offset(-lettering.size.width / 2f, -lettering.size.height / 2f))
    }
}

private fun DrawScope.drawGoalposts(fieldWidth: Float, endZoneHeight: Float) {
    val centerX = fieldWidth / 2f
    val halfWidth = minOf(36.dp.toPx(), fieldWidth * 0.15f)
    val crossbarY = endZoneHeight * 0.33f
    val topY = endZoneHeight * 0.08f
    val stemY = endZoneHeight * 0.5f
    val goalposts = Path().apply {
        moveTo(centerX - halfWidth, topY)
        lineTo(centerX - halfWidth, crossbarY)
        lineTo(centerX + halfWidth, crossbarY)
        lineTo(centerX + halfWidth, topY)
        moveTo(centerX, crossbarY)
        lineTo(centerX, stemY)
    }
    drawPath(goalposts, GameColors.background, style = Stroke(width = 5.dp.toPx()))
    drawPath(goalposts, GameColors.daytonaGold, style = Stroke(width = 2.5.dp.toPx()))
}
