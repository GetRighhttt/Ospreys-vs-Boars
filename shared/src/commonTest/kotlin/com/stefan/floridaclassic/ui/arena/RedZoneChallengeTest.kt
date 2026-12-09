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
    private fun challenge(runningSpeed: Float, defenderSpeed: Float, onSnap: () -> Unit = {}) = ArenaViewModel(
        playerRadius = 18f,
        runningSpeed = runningSpeed,
        defenderSpeed = defenderSpeed,
        scrollSpeed = 32f,
        difficulty = DriveDifficulty.Medium,
        redZoneChallenge = true,
        onSnap = onSnap,
    ).apply { resize(Size(360f, 640f)) }

    @Test
    fun snapPlaysOncePerAttemptAfterSteeringBegins() {
        var snaps = 0
        val viewModel = challenge(runningSpeed = 275f, defenderSpeed = 170f, onSnap = { snaps++ })

        repeat(2) {
            viewModel.tick(Offset.Zero, 0.05f)
            assertEquals(it, snaps)
            viewModel.tick(Offset(-1f, 0f), 0.33f)
            viewModel.tick(Offset.Zero, 2f)
            assertEquals(it + 1, snaps)
            assertEquals(ArenaUiState.Outcome.Tackled, viewModel.uiState.outcome)
            viewModel.retry()
        }
    }

    @Test
    fun autoSnapPlaysTheCallAndKeepsTheDriveMovingWithoutInput() {
        var snaps = 0
        val viewModel = challenge(runningSpeed = 275f, defenderSpeed = 250f, onSnap = { snaps++ })
        viewModel.tick(Offset.Zero, 1.25f)
        assertEquals(1, viewModel.uiState.redZone?.secondsUntilSnap)
        assertEquals(0, snaps)
        val before = viewModel.uiState.defenders

        viewModel.tick(Offset.Zero, 1f)
        assertNull(viewModel.uiState.redZone?.secondsUntilSnap)
        assertEquals(1, snaps)
        assertTrue(viewModel.uiState.defenders.first().position.y > before.first().position.y)

        viewModel.tick(Offset.Zero, 3f)
        assertEquals(ArenaUiState.Outcome.Tackled, viewModel.uiState.outcome)
        assertEquals(1, snaps)
    }

    @Test
    fun tacklesUseOneAttemptEachAndTheThirdTackleEndsTheChallenge() {
        val viewModel = challenge(runningSpeed = 275f, defenderSpeed = 170f)
        val formation = viewModel.uiState.defenders
        val opening = assertNotNull(viewModel.uiState.redZone)
        assertEquals(25, opening.startingYards)
        assertEquals(25, viewModel.uiState.yardsToGoal)
        val attemptLimit = opening.attemptLimit
        assertEquals(3, attemptLimit)
        repeat(attemptLimit) { index ->
            assertTrue(assertNotNull(viewModel.uiState.redZone).ready)
            assertEquals(formation, viewModel.uiState.defenders)
            viewModel.retry()
            assertEquals(index + 1, assertNotNull(viewModel.uiState.redZone).attempt)
            // Step into the outside Boar's lane, then let the rush reach the runner.
            viewModel.tick(Offset(-1f, 0f), 0.33f)
            viewModel.tick(Offset.Zero, 2f)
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
        repeat(40) { viewModel.tick(Offset(0f, -1f), 0.1f) }
        assertEquals(ArenaUiState.Outcome.Touchdown, viewModel.uiState.outcome)
        assertEquals(1, assertNotNull(viewModel.uiState.redZone).attempt)

        viewModel.retry()
        assertNull(viewModel.uiState.outcome)
        assertTrue(assertNotNull(viewModel.uiState.redZone).ready)
    }
}
