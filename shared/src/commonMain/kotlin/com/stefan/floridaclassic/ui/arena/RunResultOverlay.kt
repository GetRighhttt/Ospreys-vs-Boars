package com.stefan.floridaclassic.ui.arena

import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stefan.floridaclassic.ui.arena.ArenaUiState.Outcome
import com.stefan.floridaclassic.ui.theme.GameColors
import com.stefan.floridaclassic.ui.theme.GameTypography
import com.stefan.floridaclassic.ui.theme.LocalGameColors
import com.stefan.floridaclassic.resources.Res
import com.stefan.floridaclassic.resources.choose_difficulty
import com.stefan.floridaclassic.resources.drive_result_placement
import com.stefan.floridaclassic.resources.drive_result_stats
import com.stefan.floridaclassic.resources.next_difficulty
import com.stefan.floridaclassic.resources.play_again
import com.stefan.floridaclassic.resources.red_zone_attempt
import com.stefan.floridaclassic.resources.red_zone_lost
import com.stefan.floridaclassic.resources.red_zone_play_again
import com.stefan.floridaclassic.resources.red_zone_try_again
import com.stefan.floridaclassic.resources.red_zone_won
import com.stefan.floridaclassic.resources.result_defense
import com.stefan.floridaclassic.resources.result_end_zone
import com.stefan.floridaclassic.resources.result_offense
import com.stefan.floridaclassic.resources.result_personal_best
import com.stefan.floridaclassic.resources.result_tackled
import com.stefan.floridaclassic.resources.result_touchdown
import com.stefan.floridaclassic.resources.result_yards_short
import com.stefan.floridaclassic.resources.try_again
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Shows the run result and a keyboard-accessible action to restart the run.
 * The parent arena places this card above the stopped field.
 *
 * @author Stefan Bayne
 * @since 2026-11-27
 */
@Composable
fun RunResultOverlay(
    status: Outcome,
    yardsToGoal: Int,
    onRestart: () -> Unit,
    onHome: (() -> Unit)? = null,
    onNextDifficulty: (() -> Unit)? = null,
    newPersonalBest: Int? = null,
    redZone: RedZoneUiState? = null,
    result: DriveResultUi? = null,
    difficultyLabel: StringResource? = null,
) {
    val colors = LocalGameColors.current
    val scored = status == Outcome.Touchdown
    val teamColor = if (scored) GameColors.arenaSurface else GameColors.daytonaMaroon
    val advance = if (scored) onNextDifficulty else null
    val challengeComplete = redZone != null && (scored || !redZone.hasAttemptsLeft)
    Column(
        modifier = Modifier.widthIn(max = 320.dp).fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(colors.resultSurface).verticalScroll(rememberScrollState()),
    ) {
        BasicText(
            stringResource(if (scored) Res.string.result_offense else Res.string.result_defense),
            modifier = Modifier.fillMaxWidth().background(teamColor).padding(horizontal = 18.dp, vertical = 8.dp),
            style = TextStyle(color = GameColors.cream, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
        )
        Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BasicText(
                stringResource(when {
                    challengeComplete && scored -> Res.string.red_zone_won
                    challengeComplete -> Res.string.red_zone_lost
                    scored -> Res.string.result_touchdown
                    else -> Res.string.result_tackled
                }),
                modifier = Modifier.semantics {
                    heading()
                    liveRegion = LiveRegionMode.Polite
                },
                style = TextStyle(color = colors.text, fontSize = 34.sp, fontWeight = FontWeight.Black, fontStyle = FontStyle.Italic),
            )
            BasicText(
                if (scored) stringResource(Res.string.result_end_zone)
                else pluralStringResource(Res.plurals.result_yards_short, yardsToGoal, yardsToGoal),
                style = TextStyle(color = colors.text, fontSize = 16.sp),
            )
            if (redZone != null) {
                BasicText(
                    stringResource(Res.string.red_zone_attempt, redZone.attempt, redZone.attemptLimit),
                    style = TextStyle(color = colors.text, fontSize = 14.sp, fontWeight = FontWeight.Bold),
                )
            }
            if (newPersonalBest != null) {
                BasicText(
                    stringResource(Res.string.result_personal_best, newPersonalBest),
                    style = TextStyle(color = colors.text, fontSize = 14.sp, fontWeight = FontWeight.Bold),
                )
            }
            if (result != null) {
                val stats = stringResource(Res.string.drive_result_stats, result.yards, result.tenths / 10, result.tenths % 10)
                val placement = result.placement?.let { stringResource(Res.string.drive_result_placement, it) }
                BasicText(
                    placement?.let { "$it · $stats" } ?: stats,
                    style = GameTypography.action.copy(color = colors.text),
                )
            }
            Box(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                    .clip(RoundedCornerShape(14.dp)).background(teamColor)
                    .clickable(role = Role.Button, onClick = advance ?: onRestart).heightIn(min = 48.dp).padding(8.dp),
                contentAlignment = Alignment.Center,
            ) {
                val action = when {
                    challengeComplete -> Res.string.red_zone_play_again
                    redZone != null -> Res.string.red_zone_try_again
                    advance != null -> Res.string.next_difficulty
                    scored -> Res.string.play_again
                    else -> Res.string.try_again
                }
                BasicText(
                    stringResource(action),
                    style = GameTypography.action.copy(color = GameColors.cream),
                )
            }
            if (result != null && difficultyLabel != null && (redZone == null || challengeComplete)) {
                ShareDriveResult(status, result, difficultyLabel, redZone)
            }
            if (onHome != null) {
                Box(
                    Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onHome)
                        .heightIn(min = 48.dp).padding(8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        stringResource(Res.string.choose_difficulty),
                        style = GameTypography.action.copy(color = if (colors.isDark) colors.text else teamColor),
                    )
                }
            }
        }
    }
}
