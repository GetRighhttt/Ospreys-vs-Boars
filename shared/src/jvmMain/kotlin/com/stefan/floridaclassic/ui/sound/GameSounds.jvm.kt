package com.stefan.floridaclassic.ui.sound

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.stefan.floridaclassic.resources.Res
import java.net.URI
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.Clip

/**
 * Loads the bundled cues into Java Sound clips on first use. Cached clips replay from the start and
 * close when the game releases its audio output.
 *
 * @author Stefan Bayne
 * @since 2026-12-09
 */
@Composable
internal actual fun rememberSoundOutput(): SoundOutput = remember { DesktopSoundOutput() }

private class DesktopSoundOutput : SoundOutput {
    private val clips = mutableMapOf<GameSound, Clip?>()

    override fun play(sound: GameSound) {
        if (sound !in clips) clips[sound] = loadClip(sound)
        clips[sound]?.apply {
            stop()
            framePosition = 0
            start()
        }
    }

    private fun loadClip(sound: GameSound): Clip? = runCatching {
        val clip = AudioSystem.getClip()
        try {
            val file = URI(Res.getUri(sound.path)).toURL()
            AudioSystem.getAudioInputStream(file).use { clip.open(it) }
            clip
        } catch (error: Exception) {
            clip.close()
            throw error
        }
    }.getOrNull()

    override fun stop() {
        clips.values.forEach { it?.stop() }
    }

    override fun close() {
        clips.values.forEach { it?.close() }
        clips.clear()
    }
}
