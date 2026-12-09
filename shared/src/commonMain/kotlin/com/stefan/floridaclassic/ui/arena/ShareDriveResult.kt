package com.stefan.floridaclassic.ui.arena

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.stefan.floridaclassic.resources.Res
import com.stefan.floridaclassic.resources.app_name
import com.stefan.floridaclassic.resources.drive_result_copied
import com.stefan.floridaclassic.resources.drive_result_copy
import com.stefan.floridaclassic.resources.drive_result_placement
import com.stefan.floridaclassic.resources.drive_result_share
import com.stefan.floridaclassic.resources.drive_result_share_body
import com.stefan.floridaclassic.resources.drive_result_share_heading
import com.stefan.floridaclassic.resources.drive_result_share_unavailable
import com.stefan.floridaclassic.resources.drive_result_stats
import com.stefan.floridaclassic.resources.kickoff
import com.stefan.floridaclassic.resources.scorecard_context
import com.stefan.floridaclassic.resources.scorecard_end_zone
import com.stefan.floridaclassic.resources.scorecard_final_attempt_time
import com.stefan.floridaclassic.resources.scorecard_start
import com.stefan.floridaclassic.resources.scorecard_time
import com.stefan.floridaclassic.resources.scorecard_time_label
import com.stefan.floridaclassic.resources.scorecard_yardage
import com.stefan.floridaclassic.resources.scorecard_yards_gained
import com.stefan.floridaclassic.resources.red_zone_attempt
import com.stefan.floridaclassic.resources.red_zone_lost
import com.stefan.floridaclassic.resources.redzone
import com.stefan.floridaclassic.resources.result_tackled
import com.stefan.floridaclassic.resources.result_touchdown
import com.stefan.floridaclassic.ui.theme.GameTypography
import com.stefan.floridaclassic.ui.theme.LocalGameColors
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Builds the scorecard and its caption from the finished run. The platform shares or copies both.
 *
 * @author Stefan Bayne
 * @since 2026-12-09
 */
@Composable
internal fun ShareDriveResult(
    outcome: ArenaUiState.Outcome,
    result: DriveResultUi,
    difficulty: StringResource,
    redZone: RedZoneUiState?,
) {
    val share = rememberResultShare()
    val textMeasurer = rememberTextMeasurer()
    val game = stringResource(Res.string.app_name)
    val mode = stringResource(if (redZone == null) Res.string.kickoff else Res.string.redzone)
    val difficultyLabel = stringResource(difficulty)
    val title = stringResource(Res.string.drive_result_share_heading, game, mode, difficultyLabel)
    val scored = outcome == ArenaUiState.Outcome.Touchdown
    val outcomeLabel = stringResource(
        when {
            scored -> Res.string.result_touchdown
            redZone != null -> Res.string.red_zone_lost
            else -> Res.string.result_tackled
        },
    )
    val stats = stringResource(Res.string.drive_result_stats, result.yards, result.tenths / 10, result.tenths % 10)
    val body = stringResource(Res.string.drive_result_share_body, outcomeLabel, stats)
    val attempt = redZone?.let { stringResource(Res.string.red_zone_attempt, it.attempt, it.attemptLimit) }
    val placement = result.placement?.let { stringResource(Res.string.drive_result_placement, it) }
    val caption = listOfNotNull(title, body, attempt, placement).joinToString("\n")
    val goal = redZone?.startingYards ?: 100
    val scorecard = DriveScorecard(
        game = game,
        modeAndDifficulty = stringResource(Res.string.scorecard_context, mode, difficultyLabel),
        outcome = outcomeLabel,
        scored = scored,
        yards = result.yards,
        goal = goal,
        yardage = stringResource(Res.string.scorecard_yardage, result.yards, goal),
        yardageLabel = stringResource(Res.string.scorecard_yards_gained),
        time = stringResource(Res.string.scorecard_time, result.tenths / 10, result.tenths % 10),
        timeLabel = stringResource(
            if (redZone != null && !scored) Res.string.scorecard_final_attempt_time else Res.string.scorecard_time_label,
        ),
        startLabel = stringResource(Res.string.scorecard_start),
        endZoneLabel = stringResource(Res.string.scorecard_end_zone),
        attempt = attempt,
        placement = placement,
    )
    var shareLabel by remember(caption) { mutableStateOf<StringResource?>(null) }
    val action = if (resultShareUsesClipboard) Res.string.drive_result_copy else Res.string.drive_result_share

    Box(
        Modifier.fillMaxWidth()
            .clickable(role = Role.Button) {
                shareLabel = when {
                    !share(scorecard.render(textMeasurer), caption) -> Res.string.drive_result_share_unavailable
                    resultShareUsesClipboard -> Res.string.drive_result_copied
                    else -> null
                }
            }
            .heightIn(min = 48.dp)
            .padding(8.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            stringResource(shareLabel ?: action),
            style = GameTypography.action.copy(color = LocalGameColors.current.text),
        )
    }
}

internal expect val resultShareUsesClipboard: Boolean

@Composable
internal expect fun rememberResultShare(): (ImageBitmap, String) -> Boolean
