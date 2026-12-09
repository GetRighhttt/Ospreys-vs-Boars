package com.stefan.floridaclassic.ui.sound

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import com.stefan.floridaclassic.data.records.DriveRecordStorage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/**
 * Shares the bundled cue names and playback timing across platforms. Each platform owns its player,
 * and Compose releases it when the app leaves composition.
 *
 * @author Stefan Bayne
 * @since 2026-12-09
 */
internal enum class GameSound(fileName: String) {
    Hike("hike.wav"),
    HikeTwo("hike_two.wav"),
    HikeThree("hike_three.wav"),
    Whistle("whistle.wav"),
    Tackle("tackle.wav"),
    TackleTwo("tackle_two.wav"),
    Touchdown("touchdown.wav");

    val path = "files/audio/$fileName"
}

internal interface SoundOutput {
    fun play(sound: GameSound)
    fun stop()
    fun close()
}

/** Chooses cue variations and keeps the opening whistle from covering the snap call. */
internal class GameSounds(
    private val output: SoundOutput,
    private val scope: CoroutineScope,
    private val preferences: DriveRecordStorage,
) {
    var enabled by mutableStateOf(preferences.read(SOUND_EFFECTS_KEY) != "false")
        private set

    private var lastSnap: GameSound? = null
    private var lastTackle: GameSound? = null
    private var scoreboardWhistle: TimeMark? = null
    private var pendingSnap: Job? = null

    fun setEffectsEnabled(value: Boolean) {
        if (enabled == value) return
        enabled = value
        if (!value) stop()
        preferences.write(SOUND_EFFECTS_KEY, value.toString())
    }

    fun playScoreboardWhistle() {
        if (!enabled) return
        scoreboardWhistle = TimeSource.Monotonic.markNow()
        output.play(GameSound.Whistle)
    }

    fun playSnap() {
        if (!enabled) return
        pendingSnap?.cancel()
        pendingSnap = scope.launch {
            scoreboardWhistle?.let { delay(450.milliseconds - it.elapsedNow()) }
            val cue = listOf(GameSound.Hike, GameSound.HikeTwo, GameSound.HikeThree)
                .filterNot { it == lastSnap }.random()
            lastSnap = cue
            output.play(cue)
        }
    }

    fun playTackle() {
        val cue = if (lastTackle == GameSound.Tackle) GameSound.TackleTwo else GameSound.Tackle
        lastTackle = cue
        play(cue)
    }

    fun play(sound: GameSound) {
        if (!enabled) return
        pendingSnap?.cancel()
        output.play(sound)
    }

    fun stop() {
        pendingSnap?.cancel()
        output.stop()
    }

    private companion object {
        const val SOUND_EFFECTS_KEY = "sound_effects_enabled"
    }
}

internal val LocalGameSounds = staticCompositionLocalOf<GameSounds?> { null }
internal val LocalSoundEffectsControl = staticCompositionLocalOf<GameSounds?> { null }

@Composable
internal expect fun rememberSoundOutput(): SoundOutput

@Composable
internal fun rememberGameSounds(preferences: DriveRecordStorage): GameSounds {
    val output = rememberSoundOutput()
    val scope = rememberCoroutineScope()
    val sounds = remember(output, scope, preferences) { GameSounds(output, scope, preferences) }
    DisposableEffect(output) {
        onDispose { output.close() }
    }
    return sounds
}
