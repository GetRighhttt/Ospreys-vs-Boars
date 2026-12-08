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
    fun showsTheGoalAndKeepsTheFormationStillUntilTheSnap() {
        val state = arena()
        val runner = assertNotNull(state.player)
        val defenders = state.defenders
        assertTrue(state.redZoneReady)
        assertEquals(20f, state.yardsRemaining)
        assertEquals(20f, state.camera.yardsToGoal(runner.position.y - runner.radius), absoluteTolerance = 0.0001f)
        assertEquals(0f, state.camera.offsetY)
        assertEquals(3, defenders.size)
        assertTrue(defenders.all { it.position.y < runner.position.y })

        state.update(FieldVector.Zero, 275f, 170f, 1f, scrollSpeed = 32f)
        assertEquals(runner, state.player)
        assertEquals(defenders, state.defenders)

        state.update(FieldVector(1f, 0f), 275f, 170f, 0.05f)
        assertFalse(state.redZoneReady)
        assertTrue(defenders != state.defenders)
    }

    @Test
    fun canScoreWithoutCameraTravelOrReinforcementsAndReplaysTheFormation() {
        val state = arena()
        val runner = state.player
        val defenders = state.defenders
        val nineYardLine = state.camera.worldYAtYardsToGoal(9f)
        state.movePlayerTo(FieldVector(30f, nineYardLine + 18f))
        assertEquals(defenders, state.defenders)
        state.movePlayerTo(FieldVector(30f, state.camera.endZoneHeight))
        assertEquals(RunStatus.Touchdown, state.status)
        assertEquals(0f, state.camera.offsetY)

        state.restart()
        assertTrue(state.redZoneReady)
        assertEquals(runner, state.player)
        assertEquals(defenders, state.defenders)
        assertEquals(20f, state.yardsRemaining)
    }

    @Test
    fun eachDifficultyResetsItsOwnFormation() {
        val counts = mapOf(DriveDifficulty.Easy to 3, DriveDifficulty.Medium to 4, DriveDifficulty.Hard to 5)
        for ((difficulty, count) in counts) {
            val state = ArenaState.redZone(18f, difficulty).apply { resize(FieldSize(480f, 330f)) }
            val formation = state.defenders
            assertEquals(count, formation.size)
            assertEquals(count, formation.map { it.position }.distinct().size)
            assertTrue(state.redZoneReady)
            state.update(FieldVector(1f, 0f), 275f, difficulty.defenderSpeedDp, 0.1f)
            assertEquals(count, state.defenders.size)
            state.restart()
            assertEquals(formation, state.defenders)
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
}
