package com.stefan.floridaclassic.ui.arena

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stefan.floridaclassic.game.input.LocalTouchSteering
import com.stefan.floridaclassic.game.input.TouchSteering
import com.stefan.floridaclassic.game.model.PracticeLesson
import com.stefan.floridaclassic.resources.*
import com.stefan.floridaclassic.ui.kickoff.KickoffButton
import com.stefan.floridaclassic.ui.theme.GameColors
import org.jetbrains.compose.resources.stringResource

/**
 * Shows the current lesson and how to perform its move with the active controls.
 *
 * @author Stefan Bayne <sbayne2122@gmail.com>
 * @since 2027-01-02
 */
@Composable
internal fun PracticeInstructions(lesson: PracticeLesson, keyboard: Boolean, onExit: () -> Unit) {
    val prompt = when (lesson) {
        PracticeLesson.Steer -> when {
            keyboard -> Res.string.practice_steer_keyboard
            LocalTouchSteering.current == TouchSteering.Thumbstick -> Res.string.practice_steer_fixed
            else -> Res.string.practice_steer
        }
        PracticeLesson.Juke -> if (keyboard) Res.string.practice_juke_keyboard else Res.string.practice_juke
        PracticeLesson.Spin -> if (keyboard) Res.string.practice_spin_keyboard else Res.string.practice_spin
        PracticeLesson.Chain -> if (keyboard) Res.string.practice_chain_keyboard else Res.string.practice_chain
        PracticeLesson.Score -> Res.string.practice_score
    }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(
            stringResource(prompt),
            Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
            style = TextStyle(color = GameColors.cream, fontSize = 16.sp),
        )
        KickoffButton(stringResource(Res.string.skip_intro), onExit, primary = false)
    }
}

@Composable
internal fun PracticeResult(complete: Boolean, onRetry: () -> Unit, onKickoff: () -> Unit, onHome: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        BasicText(
            stringResource(if (complete) Res.string.practice_touchdown else Res.string.practice_retry),
            style = TextStyle(color = GameColors.cream, fontSize = 24.sp),
        )
        if (complete) {
            KickoffButton(stringResource(Res.string.practice_play_kickoff), onKickoff)
            KickoffButton(stringResource(Res.string.home), onHome, primary = false)
        } else {
            KickoffButton(stringResource(Res.string.practice_retry_button), onRetry)
        }
    }
}
