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
        assertEquals(20f, state.yardsRemaining)
        assertEquals(20f, state.camera.yardsToGoal(runner.position.y - runner.radius), absoluteTolerance = 0.0001f)
        assertTrue(state.camera.offsetY > state.camera.endZoneHeight)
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
    fun advancesTheCameraWithoutReinforcementsAndReplaysTheFormation() {
        val state = arena()
        val runner = assertNotNull(state.player)
        val defenders = state.defenders
        val startOffset = state.camera.offsetY
        state.movePlayerTo(FieldVector(30f, runner.position.y))
        state.update(FieldVector(0f, -1f), 275f, 0f, 1f)
        assertTrue(state.camera.offsetY < startOffset)
        assertEquals(RunStatus.Running, state.status)
        assertEquals(defenders, state.defenders)

        state.update(FieldVector(0f, -1f), 275f, 0f, 4f)
        assertEquals(RunStatus.Touchdown, state.status)
        assertTrue(state.camera.offsetY <= state.camera.endZoneHeight)
        assertEquals(defenders, state.defenders)

        state.restart()
        assertTrue(state.redZoneReady)
        assertEquals(runner, state.player)
        assertEquals(defenders, state.defenders)
        assertEquals(startOffset, state.camera.offsetY)
        assertEquals(20f, state.yardsRemaining)
    }

    @Test
    fun eachDifficultyUsesAndResetsItsOwnStartingDistanceAndTiers() {
        val tiers = mapOf(
            DriveDifficulty.Easy to listOf(14, 8),
            DriveDifficulty.Medium to listOf(19, 13, 7),
            DriveDifficulty.Hard to listOf(24, 18, 12, 6),
            DriveDifficulty.Extreme to listOf(29, 23, 17, 11, 5),
        )
        for ((difficulty, tierYards) in tiers) {
            val state = ArenaState.redZone(18f, difficulty).apply { resize(FieldSize(480f, 330f)) }
            val formation = state.defenders
            val expectedRows = tierYards.map { state.camera.worldYAtYardsToGoal(it.toFloat()) }
            assertEquals(expectedRows, formation.map { it.position.y }.distinct())
            assertEquals(formation.size, formation.map { it.position }.distinct().size)
            assertTrue(state.redZoneReady)
            assertEquals(tierYards.first() + 6f, state.yardsRemaining)
            state.update(FieldVector(1f, 0f), 275f, difficulty.defenderSpeedDp, 0.1f)
            state.restart()
            assertEquals(formation, state.defenders)
            assertEquals(tierYards.first() + 6f, state.yardsRemaining)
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
