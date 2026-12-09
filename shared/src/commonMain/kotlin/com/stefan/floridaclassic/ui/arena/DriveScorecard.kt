package com.stefan.floridaclassic.ui.arena

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import com.stefan.floridaclassic.ui.theme.GameColors

/** The localized text and drive progress used in the shared image. */
internal data class DriveScorecard(
    val game: String,
    val modeAndDifficulty: String,
    val outcome: String,
    val scored: Boolean,
    val yards: Int,
    val goal: Int,
    val yardage: String,
    val yardageLabel: String,
    val time: String,
    val timeLabel: String,
    val startLabel: String,
    val endZoneLabel: String,
    val attempt: String?,
    val placement: String?,
)

private const val ScorecardSize = 1080
private val ScorecardDensity = Density(1f, 1f)

/** Draws the export at the same size on every device, independently of the result overlay. */
internal fun DriveScorecard.render(textMeasurer: TextMeasurer): ImageBitmap {
    val bitmap = ImageBitmap(ScorecardSize, ScorecardSize, hasAlpha = false)
    val accent = if (scored) GameColors.miamiOrange else GameColors.daytonaGold
    val scorecardSize = Size(ScorecardSize.toFloat(), ScorecardSize.toFloat())
    CanvasDrawScope().draw(ScorecardDensity, LayoutDirection.Ltr, Canvas(bitmap), scorecardSize) {
        drawRect(GameColors.background)
        drawRect(accent, size = Size(scorecardSize.width, 12f))
        drawLine(GameColors.rail, Offset(58f, 162f), Offset(1022f, 162f), strokeWidth = 2f)
        placeText(textMeasurer, game.uppercase(), 58f, 63f, 600, 53, italic = true)
        placeText(textMeasurer, modeAndDifficulty, 658f, 76f, 364, 37, align = TextAlign.End)

        drawDriveField((yards.toFloat() / goal).coerceIn(0f, 1f), accent)
        placeText(textMeasurer, endZoneLabel, 62f, 224f, 426, 40, GameColors.background, align = TextAlign.Center)
        placeText(textMeasurer, startLabel, 62f, 937f, 426, 36, align = TextAlign.Center)

        placeText(
            textMeasurer, outcome.uppercase(), 554f, 210f, 468, 72, accent,
            italic = true, maxLines = if (scored) 1 else 2,
        )
        placeText(textMeasurer, yardage, 554f, 399f, 468, 113)
        placeText(textMeasurer, yardageLabel, 554f, 528f, 468, 42)
        drawLine(GameColors.rail, Offset(554f, 604f), Offset(1022f, 604f), strokeWidth = 2f)
        placeText(textMeasurer, time, 554f, 644f, 468, 82)
        placeText(textMeasurer, timeLabel, 554f, 745f, 468, 42)
        attempt?.let { placeText(textMeasurer, it, 554f, 865f, 468, 38) }
        placement?.let { placeText(textMeasurer, it, 554f, if (attempt == null) 865f else 925f, 468, 38) }
    }
    return bitmap
}

private fun DrawScope.drawDriveField(progress: Float, accent: Color) {
    val left = 62f
    val right = 488f
    val width = right - left
    val endZoneTop = 205f
    val goalLine = 303f
    val startLine = 917f
    val fieldBottom = 1006f
    val center = (left + right) / 2f
    drawRect(GameColors.arenaSurface, Offset(left, endZoneTop), Size(width, fieldBottom - endZoneTop))
    drawRect(GameColors.endZoneDeepGreen, Offset(left, startLine), Size(width, fieldBottom - startLine))
    drawRect(GameColors.miamiOrange, Offset(left, endZoneTop), Size(width, goalLine - endZoneTop))
    clipRect(left, endZoneTop, right, goalLine) {
        for (x in 0..14) {
            val stripe = left + x * 42f
            drawLine(GameColors.cream.copy(alpha = .19f), Offset(stripe, endZoneTop), Offset(stripe - 100f, goalLine), 18f)
        }
    }

    val fieldHeight = startLine - goalLine
    for (division in 0..4) {
        val y = goalLine + division * fieldHeight / 5
        if (division % 2 == 0) {
            drawRect(GameColors.turfBand, Offset(left, y), Size(width, fieldHeight / 5))
        }
        drawLine(GameColors.fieldLine.copy(alpha = .58f), Offset(left, y), Offset(right, y), 3f)
    }
    drawLine(GameColors.fieldLine, Offset(left, startLine), Offset(right, startLine), 4f)
    drawLine(GameColors.fieldLine.copy(alpha = .58f), Offset(left, endZoneTop), Offset(left, fieldBottom), 3f)
    drawLine(GameColors.fieldLine.copy(alpha = .58f), Offset(right, endZoneTop), Offset(right, fieldBottom), 3f)

    val marker = Offset(center, startLine - fieldHeight * progress)
    if (progress > 0f) {
        drawLine(GameColors.background, Offset(center, startLine), marker, 18f)
        drawLine(accent, Offset(center, startLine), marker, 10f)
    }
    drawCircle(GameColors.background, 25f, marker)
    drawCircle(accent, 17f, marker)
}

private fun DrawScope.placeText(
    measurer: TextMeasurer,
    text: String,
    x: Float,
    y: Float,
    width: Int,
    fontSize: Int,
    color: Color = GameColors.cream,
    italic: Boolean = false,
    align: TextAlign = TextAlign.Start,
    maxLines: Int = 1,
) {
    val style = TextStyle(
        color = color,
        fontSize = fontSize.sp,
        fontWeight = if (fontSize >= 50) FontWeight.Black else FontWeight.Bold,
        fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
        textAlign = align,
        lineHeight = (fontSize + 5).sp,
        fontFeatureSettings = "tnum",
    )
    val textWidth = measurer.measure(
        text, style, maxLines = 1, softWrap = false, density = ScorecardDensity, layoutDirection = LayoutDirection.Ltr,
    ).size.width
    val exportStyle = if (maxLines == 1 && textWidth > width) {
        style.copy(fontSize = (fontSize * (width - 2f) / textWidth).sp)
    } else {
        style
    }
    val layout = measurer.measure(
        text = text,
        style = exportStyle,
        maxLines = maxLines,
        softWrap = maxLines > 1,
        constraints = Constraints.fixedWidth(width),
        density = ScorecardDensity,
        layoutDirection = LayoutDirection.Ltr,
    )
    drawText(layout, topLeft = Offset(x, y))
}
