package com.stefan.floridaclassic.game.state

import com.stefan.floridaclassic.game.model.DriveDifficulty
import com.stefan.floridaclassic.game.model.FieldSize
import com.stefan.floridaclassic.game.model.FieldVector
import com.stefan.floridaclassic.game.model.RunStatus
import com.stefan.floridaclassic.game.model.RunnerMove
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Checks how the short field starts, scores, and resets its defense.
 *
 * @author Stefan Bayne
 * @since 2026-12-07
 */
class RedZoneArenaTest {
    private fun arena() = ArenaState.redZone(18f).apply {
        resize(FieldSize(360f, 640f))
    }

    @Test
    fun startsWithTheGoalOffscreenAndKeepsTheFormationStillUntilTheSnap() {
        val state = arena()
        val runner = assertNotNull(state.player)
        val defenders = state.defenders
        assertTrue(state.redZoneReady)
        assertEquals(35f, state.yardsRemaining)
        assertEquals(35f, state.camera.yardsToGoal(runner.position.y - runner.radius), absoluteTolerance = 0.0001f)
        assertTrue(state.camera.offsetY > state.camera.endZoneHeight)
        assertEquals(2, defenders.size)
        assertTrue(defenders.all { it.position.y == state.camera.worldYAtYardsToGoal(20f) })
        assertTrue(defenders.all { state.camera.worldToScreen(it.position).y in 0f..state.size.height })
        assertTrue(defenders.all { it.position.y < runner.position.y })

        state.update(FieldVector.Zero, 275f, 170f, 1f, scrollSpeed = 32f)
        assertEquals(runner, state.player)
        assertEquals(defenders, state.defenders)

        state.update(FieldVector(1f, 0f), 275f, 170f, 0.05f)
        assertFalse(state.redZoneReady)
        assertTrue(defenders != state.defenders)
    }

    @Test
    fun advancesTheCameraAndReplaysOnlyTheOpeningWaveOnRetry() {
        val state = arena()
        val runner = assertNotNull(state.player)
        val defenders = state.defenders
        val startOffset = state.camera.offsetY
        state.movePlayerTo(FieldVector(20f, runner.position.y))
        state.update(FieldVector(0f, -1f), 275f, 0f, 1f)
        assertTrue(state.camera.offsetY < startOffset)
        assertEquals(RunStatus.Running, state.status)
        assertEquals(defenders, state.defenders)

        state.update(FieldVector(0f, -1f), 275f, 0f, 4f)
        assertEquals(RunStatus.Touchdown, state.status)
        assertTrue(state.camera.offsetY <= state.camera.endZoneHeight)
        assertEquals(6, state.defenders.size)

        state.restart()
        assertTrue(state.redZoneReady)
        assertEquals(runner, state.player)
        assertEquals(defenders, state.defenders)
        assertEquals(startOffset, state.camera.offsetY)
        assertEquals(35f, state.yardsRemaining)
    }

    @Test
    fun laterPairsWaitUntilTheRunnerPassesThePreviousWave() {
        for (difficulty in DriveDifficulty.entries) {
            val state = ArenaState.redZone(18f, difficulty).apply { resize(FieldSize(390f, 585f)) }
            val opening = state.defenders
            val runner = assertNotNull(state.player)
            assertEquals(35f, state.yardsRemaining)
            assertEquals(2, opening.size)
            assertTrue(opening.all { it.position.y == state.camera.worldYAtYardsToGoal(20f) })
            state.movePlayerTo(FieldVector(20f, runner.position.y))
            state.update(FieldVector(0f, -1f), 275f, 0f, 0.75f)
            assertEquals(opening, state.defenders)

            var defendersSeen = opening.size
            var wavesSeen = 1
            repeat(600) {
                if (!state.isRunning) return@repeat
                state.update(FieldVector(0f, -1f), 275f, 0f, 1f / 120f)
                if (state.defenders.size == defendersSeen) return@repeat
                val runnerY = assertNotNull(state.player).position.y
                assertEquals(defendersSeen + 2, state.defenders.size)
                assertTrue(state.defenders.take(defendersSeen).all { it.position.y >= runnerY })
                assertTrue(state.defenders.drop(defendersSeen).all { it.position.y < runnerY })
                defendersSeen = state.defenders.size
                wavesSeen += 1
            }
            assertEquals(RunStatus.Touchdown, state.status)
            assertEquals(3 + difficulty.ordinal, wavesSeen)

            state.restart()
            assertEquals(opening, state.defenders)
            assertEquals(35f, state.yardsRemaining)
        }
    }

    @Test
    fun aRunnerMoveStartsTheDefenseWithoutSteering() {
        val state = arena()
        val defenders = state.defenders
        assertTrue(state.tryMove(RunnerMove.Spin))
        assertFalse(state.redZoneReady)
        state.update(FieldVector.Zero, 275f, 170f, 0.05f)
        assertTrue(defenders != state.defenders)
    }

    @Test
    fun waitingSnapsTheBallAndGivesTheDefenseTheRestOfTheFrame() {
        val state = arena()
        val defenders = state.defenders
        val offset = state.camera.offsetY

        assertEquals(0.0, state.update(FieldVector.Zero, 275f, 225f, 1.5f, scrollSpeed = 32f))
        assertEquals(0.5, state.secondsUntilRedZoneSnap)
        assertEquals(defenders, state.defenders)
        assertEquals(offset, state.camera.offsetY)

        assertEquals(0.25, state.update(FieldVector.Zero, 275f, 225f, 0.75f, scrollSpeed = 32f))
        assertFalse(state.redZoneReady)
        assertTrue(state.defenders.first().position.y > defenders.first().position.y)
        assertEquals(offset - 8f, state.camera.offsetY, absoluteTolerance = 0.01f)

        state.update(FieldVector.Zero, 275f, 225f, 3f, scrollSpeed = 32f)
        assertEquals(RunStatus.Tackled, state.status)
        state.restart()
        assertEquals(2.0, state.secondsUntilRedZoneSnap)
    }
}
