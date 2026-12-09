package com.stefan.floridaclassic.ui.sound

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.stefan.floridaclassic.resources.Res
import kotlinx.cinterop.ExperimentalForeignApi
import platform.AVFAudio.AVAudioPlayer
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryAmbient
import platform.Foundation.NSURL

/**
 * Loads and restarts one player per cue. The ambient audio session follows the device Silent mode
 * and mixes with other audio.
 *
 * @author Stefan Bayne
 * @since 2026-12-09
 */
@Composable
internal actual fun rememberSoundOutput(): SoundOutput = remember { IosSoundOutput() }

@OptIn(ExperimentalForeignApi::class)
private class IosSoundOutput : SoundOutput {
    private val players = mutableMapOf<GameSound, AVAudioPlayer?>()

    override fun play(sound: GameSound) {
        if (players.isEmpty()) {
            AVAudioSession.sharedInstance().setCategory(AVAudioSessionCategoryAmbient, error = null)
        }
        if (sound !in players) {
            val url = NSURL.URLWithString(Res.getUri(sound.path))
            players[sound] = url?.let { AVAudioPlayer(contentsOfURL = it, error = null) }
        }
        players[sound]?.apply {
            currentTime = 0.0
            play()
        }
    }

    override fun stop() {
        players.values.forEach { it?.stop() }
    }

    override fun close() {
        stop()
        players.clear()
    }
}
