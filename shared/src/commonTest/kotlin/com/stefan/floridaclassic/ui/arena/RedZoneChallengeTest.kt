package com.stefan.floridaclassic.ui.arena

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import com.stefan.floridaclassic.game.model.DriveDifficulty
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Checks the attempt counter and formation when the player retries from the result card.
 *
 * @author Stefan Bayne
 * @since 2026-12-07
 */
class RedZoneChallengeTest {
    private fun challenge(runningSpeed: Float, defenderSpeed: Float) = ArenaViewModel(
        playerRadius = 18f,
        runningSpeed = runningSpeed,
        defenderSpeed = defenderSpeed,
        scrollSpeed = 32f,
        difficulty = DriveDifficulty.Medium,
        redZoneChallenge = true,
    ).apply { resize(Size(360f, 640f)) }

    @Test
    fun tacklesUseOneAttemptEachAndTheThirdTackleEndsTheChallenge() {
        val viewModel = challenge(runningSpeed = 0f, defenderSpeed = 170f)
        val formation = viewModel.uiState.defenders
        val attemptLimit = assertNotNull(viewModel.uiState.redZone).attemptLimit
        assertEquals(3, attemptLimit)
        repeat(attemptLimit) { index ->
            assertTrue(assertNotNull(viewModel.uiState.redZone).ready)
            assertEquals(formation, viewModel.uiState.defenders)
            viewModel.retry()
            assertEquals(index + 1, assertNotNull(viewModel.uiState.redZone).attempt)
            viewModel.tick(Offset(1f, 0f), 2f)
            assertEquals(ArenaUiState.Outcome.Tackled, viewModel.uiState.outcome)
            viewModel.retry()
        }

        val restarted = assertNotNull(viewModel.uiState.redZone)
        assertEquals(1, restarted.attempt)
        assertTrue(restarted.ready)
        assertNull(viewModel.uiState.outcome)
        assertEquals(formation, viewModel.uiState.defenders)
    }

    @Test
    fun touchdownEndsTheChallengeOnTheCurrentAttempt() {
        val viewModel = challenge(runningSpeed = 275f, defenderSpeed = 0f)
        viewModel.tick(Offset(1f, 0f), 1f)
        viewModel.tick(Offset(0f, -1f), 2f)
        assertEquals(ArenaUiState.Outcome.Touchdown, viewModel.uiState.outcome)
        assertEquals(1, assertNotNull(viewModel.uiState.redZone).attempt)

        viewModel.retry()
        assertNull(viewModel.uiState.outcome)
        assertTrue(assertNotNull(viewModel.uiState.redZone).ready)
    }
}
