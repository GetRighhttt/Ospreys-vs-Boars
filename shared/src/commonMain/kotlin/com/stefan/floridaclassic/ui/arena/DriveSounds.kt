package com.stefan.floridaclassic.ui.arena

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import com.stefan.floridaclassic.ui.sound.GameSound
import com.stefan.floridaclassic.ui.sound.LocalGameSounds
import kotlinx.coroutines.delay

/**
 * Times the tackle, whistle, and touchdown sounds with the outcome. Leaving the arena stops playback
 * and cancels any cue still waiting to play.
 *
 * @author Stefan Bayne
 * @since 2026-12-09
 */
@Composable
internal fun PlayDriveSounds(outcome: ArenaUiState.Outcome?) {
    val sounds = LocalGameSounds.current
    val currentSounds by rememberUpdatedState(sounds)
    DisposableEffect(sounds) {
        onDispose { sounds?.stop() }
    }
    LaunchedEffect(outcome) {
        val output = currentSounds ?: return@LaunchedEffect
        when (outcome) {
            ArenaUiState.Outcome.Tackled -> {
                output.playTackle()
                delay(160)
                currentSounds?.play(GameSound.Whistle)
            }
            ArenaUiState.Outcome.Touchdown -> {
                output.play(GameSound.Whistle)
                delay(260)
                currentSounds?.play(GameSound.Touchdown)
            }
            null -> Unit
        }
    }
}
