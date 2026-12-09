package com.stefan.floridaclassic.ui.intro

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.stefan.floridaclassic.resources.Res
import com.stefan.floridaclassic.resources.begin
import com.stefan.floridaclassic.ui.kickoff.KickoffButton
import com.stefan.floridaclassic.ui.theme.GameColors
import org.jetbrains.compose.resources.stringResource

/**
 * Shows the animated splash and tells the caller when it finishes. The first-launch screen
 * lets the player open the playbook.
 *
 * @author Stefan Bayne
 * @since 2026-12-09
 */
@Composable
internal fun FootballOpening(
    isSplash: Boolean,
    onSplashFinished: () -> Unit,
    onBegin: () -> Unit,
) {
    val reduceMotion = remember { reduceFootballOpeningMotion() }
    val arrival = remember { Animatable(if (isSplash && !reduceMotion) 0f else 1f) }
    val finishSplash = rememberUpdatedState(onSplashFinished)
    LaunchedEffect(isSplash) {
        if (isSplash) {
            if (!reduceMotion) arrival.approachCamera()
            finishSplash.value()
        }
    }

    Box(Modifier.fillMaxSize().background(GameColors.background)) {
        Box(
            Modifier.matchParentSize().drawOpeningFootball {
                if (isSplash) arrival.value else 1f
            },
        )
        if (!isSplash) {
            Box(Modifier.matchParentSize().safeDrawingPadding().padding(24.dp)) {
                KickoffButton(
                    label = stringResource(Res.string.begin),
                    onClick = onBegin,
                    modifier = Modifier.align(Alignment.BottomCenter).widthIn(max = 320.dp).fillMaxWidth(),
                )
            }
        }
    }
}
