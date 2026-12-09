package com.stefan.floridaclassic

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import com.stefan.floridaclassic.game.input.LocalTouchSteering
import com.stefan.floridaclassic.game.input.TouchSteering

/**
 * Starts the shared game with touch controls and forwards system bar appearance to Android.
 *
 * @author Stefan Bayne
 * @since 2026-12-08
 */
@Composable
fun AndroidGame(resumed: Boolean = true, onDarkSystemBarIcons: (Boolean) -> Unit) {
    CompositionLocalProvider(
        LocalTouchSteering provides TouchSteering.Thumbstick,
        LocalGameActive provides resumed,
    ) {
        App(enableSoundEffects = true, onDarkSystemBarIcons = onDarkSystemBarIcons)
    }
}
