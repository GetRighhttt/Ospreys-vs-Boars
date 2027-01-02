package com.stefan.floridaclassic.ui.intro

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.stefan.floridaclassic.resources.Res
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import com.stefan.floridaclassic.resources.start_practice
import com.stefan.floridaclassic.resources.skip_intro
import com.stefan.floridaclassic.resources.stadium_tunnel_blue
import com.stefan.floridaclassic.ui.kickoff.KickoffButton
import com.stefan.floridaclassic.ui.theme.GameColors
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * Brings the stadium tunnel artwork forward at launch. The first-launch screen
 * lets the player open the playbook.
 *
 * @author Stefan Bayne
 * @since 2026-12-09
 */
@Composable
internal fun LaunchArtwork(
    isSplash: Boolean,
    onSplashFinished: () -> Unit,
    onBegin: () -> Unit,
    onSkip: () -> Unit,
) {
    val reduceMotion = remember { reduceOpeningMotion() }
    val scale = remember { Animatable(if (isSplash && !reduceMotion) 0.78f else 1f) }
    val finishSplash = rememberUpdatedState(onSplashFinished)
    LaunchedEffect(isSplash) {
        if (isSplash) {
            if (!reduceMotion) scale.bringArtworkForward()
            finishSplash.value()
        }
    }

    val artwork = painterResource(Res.drawable.stadium_tunnel_blue)
    val shadow = GameColors.tunnelBackground
    Box(Modifier.fillMaxSize().background(shadow)) {
        Box(
            Modifier.align(Alignment.Center)
                .aspectRatio(artwork.intrinsicSize.width / artwork.intrinsicSize.height)
                .graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                },
        ) {
            Image(artwork, contentDescription = null, modifier = Modifier.matchParentSize())
            Box(Modifier.matchParentSize().background(Brush.verticalGradient(
                0f to shadow, 0.08f to Color.Transparent, 0.88f to Color.Transparent, 1f to shadow,
            )))
        }
        if (!isSplash) {
            Box(Modifier.matchParentSize().safeDrawingPadding().padding(24.dp)) {
                Column(
                    Modifier.align(Alignment.BottomCenter).widthIn(max = 320.dp).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    KickoffButton(stringResource(Res.string.start_practice), onBegin, Modifier.fillMaxWidth())
                    KickoffButton(stringResource(Res.string.skip_intro), onSkip, Modifier.fillMaxWidth(), primary = false)
                }
            }
        }
    }
}
