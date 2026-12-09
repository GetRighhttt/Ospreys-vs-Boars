package com.stefan.floridaclassic.ui.arena

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stefan.floridaclassic.resources.Res
import com.stefan.floridaclassic.resources.app_name
import com.stefan.floridaclassic.resources.red_zone_attempt
import com.stefan.floridaclassic.resources.red_zone_ready
import com.stefan.floridaclassic.resources.team_daytona
import com.stefan.floridaclassic.resources.team_miami
import com.stefan.floridaclassic.resources.yards_remaining_description
import com.stefan.floridaclassic.resources.yards_remaining_label
import com.stefan.floridaclassic.ui.GameControls
import com.stefan.floridaclassic.ui.LocalGameSettings
import com.stefan.floridaclassic.ui.sound.LocalSoundEffectsControl
import com.stefan.floridaclassic.ui.theme.GameColors
import com.stefan.floridaclassic.ui.theme.GameTypography
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Keeps the matchup and distance to the goal in screen coordinates while the field scrolls.
 *
 * @author Stefan Bayne
 * @since 2026-11-27
 */
@Composable
internal fun MatchupStrip() {
    val showsSettings = LocalGameSettings.current != null
    val showsSoundControl = LocalSoundEffectsControl.current != null
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = if (showsSettings) 2.dp else 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (!showsSoundControl) Canvas(Modifier.size(26.dp, 21.dp)) {
            for (stripe in 0..2) {
                val x = size.width * (0.07f + stripe * 0.26f)
                drawLine(
                    if (stripe == 0) GameColors.cream else GameColors.miamiOrange,
                    Offset(x, size.height * 0.85f), Offset(x + size.width * 0.26f, size.height * 0.15f),
                    strokeWidth = size.width * 0.13f,
                )
            }
        }
        BasicText(
            stringResource(Res.string.app_name), modifier = Modifier.weight(1f),
            style = GameTypography.wordmark.copy(color = GameColors.cream, fontSize = 21.sp),
        )
        TeamLabel(stringResource(Res.string.team_miami), GameColors.arenaSurface)
        TeamLabel(stringResource(Res.string.team_daytona), GameColors.daytonaMaroon)
        GameControls(GameColors.cream, inMatch = true)
    }
}

@Composable
private fun TeamLabel(name: String, background: Color) {
    BasicText(
        name, modifier = Modifier.background(background).padding(horizontal = 7.dp, vertical = 3.dp),
        style = TextStyle(color = GameColors.cream, fontWeight = FontWeight.Black, fontSize = 12.sp),
    )
}

/** The strip sits below the Canvas so the drive stays readable as the field scrolls. */
@Composable
internal fun DriveStrip(
    yardsToGoal: Int,
    difficultyLabel: StringResource?,
    redZone: RedZoneUiState?,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            YardsRemaining(yardsToGoal)
            if (difficultyLabel != null) {
                BasicText(
                    stringResource(difficultyLabel),
                    style = TextStyle(color = GameColors.fieldLine, fontSize = 12.sp, fontWeight = FontWeight.Bold),
                )
            }
        }
        if (redZone != null) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                BasicText(
                    stringResource(Res.string.red_zone_attempt, redZone.attempt, redZone.attemptLimit),
                    style = TextStyle(color = GameColors.cream, fontSize = 12.sp, fontWeight = FontWeight.Bold),
                )
                // Keep the field the same height when the ready hint wraps.
                val hintModifier = if (redZone.ready) Modifier else {
                    Modifier.alpha(0f).clearAndSetSemantics {}
                }
                BasicText(
                    stringResource(Res.string.red_zone_ready, redZone.secondsUntilSnap ?: 1),
                    modifier = hintModifier,
                    style = TextStyle(color = GameColors.fieldLine, fontSize = 12.sp),
                )
            }
        }
        DriveMeter(yardsToGoal, totalYards = redZone?.startingYards ?: 100)
    }
}

@Composable
private fun YardsRemaining(yards: Int) {
    val label = pluralStringResource(Res.plurals.yards_remaining_label, yards, yards)
    val description = pluralStringResource(Res.plurals.yards_remaining_description, yards, yards)
    val number = yards.toString()
    val numberStart = label.indexOf(number)
    BasicText(
        buildAnnotatedString {
            append(label)
            if (numberStart >= 0) {
                addStyle(
                    SpanStyle(color = GameColors.cream, fontSize = 26.sp, fontWeight = FontWeight.Black),
                    numberStart, numberStart + number.length,
                )
            }
        },
        modifier = Modifier.clearAndSetSemantics { contentDescription = description },
        style = TextStyle(color = GameColors.fieldLine, fontSize = 11.sp, fontWeight = FontWeight.Bold),
    )
}

/**
 * Each segment covers ten yards. Subtract its starting yard before clamping the
 * fill fraction, so a runner 24 yards upfield fills two segments and 40% of the third.
 */
@Composable
private fun DriveMeter(yardsToGoal: Int, totalYards: Int) {
    Canvas(Modifier.fillMaxWidth().height(5.dp)) {
        val gap = 2.dp.toPx().coerceAtMost(size.width / 20f)
        val segments = totalYards / 10
        val width = (size.width - (segments - 1) * gap) / segments
        val yardsUpfield = totalYards - yardsToGoal
        repeat(segments) { segment ->
            val left = Offset(segment * (width + gap), 0f)
            val fill = ((yardsUpfield - segment * 10) / 10f).coerceIn(0f, 1f)
            drawRect(GameColors.rail, left, Size(width, size.height))
            drawRect(GameColors.miamiOrange, left, Size(width * fill, size.height))
        }
    }
}
