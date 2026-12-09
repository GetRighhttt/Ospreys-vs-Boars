package com.stefan.floridaclassic.ui.sound

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.stefan.floridaclassic.resources.Res
import java.io.IOException

/**
 * Preloads short cues with SoundPool so they can start during play. Queues a request if its sample
 * is still loading and clears pending requests when playback stops.
 *
 * @author Stefan Bayne
 * @since 2026-12-09
 */
@Composable
internal actual fun rememberSoundOutput(): SoundOutput {
    val context = LocalContext.current.applicationContext
    return remember(context) { AndroidSoundOutput(context) }
}

private class AndroidSoundOutput(context: Context) : SoundOutput {
    private val soundPool = SoundPool.Builder()
        .setMaxStreams(GameSound.entries.size)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()
    private val samples = mutableMapOf<GameSound, Int>()
    private val loaded = mutableSetOf<Int>()
    private val pending = mutableSetOf<Int>()
    private val streams = mutableMapOf<Int, Int>()

    init {
        soundPool.setOnLoadCompleteListener { _, sample, status ->
            val playWhenLoaded = pending.remove(sample)
            if (status == 0) {
                loaded.add(sample)
                if (playWhenLoaded) playSample(sample)
            } else {
                samples.values.remove(sample)
            }
        }
        for (sound in GameSound.entries) {
            val path = Res.getUri(sound.path).removePrefix("file:///android_asset/")
            try {
                context.assets.openFd(path).use { descriptor ->
                    val sample = soundPool.load(descriptor, 1)
                    if (sample != 0) samples[sound] = sample
                }
            } catch (_: IOException) {
                // Keep gameplay available if an audio asset cannot be opened.
            }
        }
    }

    override fun play(sound: GameSound) {
        val sample = samples[sound] ?: return
        if (sample in loaded) playSample(sample) else pending.add(sample)
    }

    private fun playSample(sample: Int) {
        streams.remove(sample)?.let(soundPool::stop)
        streams[sample] = soundPool.play(sample, 1f, 1f, 1, 0, 1f)
    }

    override fun stop() {
        pending.clear()
        streams.values.forEach(soundPool::stop)
        streams.clear()
    }

    override fun close() {
        stop()
        soundPool.setOnLoadCompleteListener(null)
        soundPool.release()
    }
}
