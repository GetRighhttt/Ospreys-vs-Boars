package com.stefan.floridaclassic.game.state

import com.stefan.floridaclassic.game.model.DriveDifficulty
import com.stefan.floridaclassic.game.model.FieldVector
import com.stefan.floridaclassic.game.model.FieldSize
import com.stefan.floridaclassic.game.model.RunStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Checks yard-based defender additions through taps, movement, and camera travel.
 * Uses a one-screen field for exact threshold positions, then checks the scrolling field.
 *
 * @author Stefan Bayne
 * @since 2026-11-30
 */
class DefenderSpawningTest {
    private fun arena() = ArenaState(18f, fieldScreens = 1f).apply {
        resize(FieldSize(1000f, 1000f))
    }

    private fun ArenaState.moveToYardsRemaining(yards: Float) {
        val playingHeight = camera.fieldSize.height - 2f * camera.endZoneHeight
        val centerY = camera.endZoneHeight + playingHeight * yards / 100f + 18f
        movePlayerTo(FieldVector(100f, centerY))
    }

    @Test
    fun startsWithOneDefenderAndAddsEveryFifteenYards() {
        val state = arena()
        assertEquals(1, state.defenders.size)
        for ((index, yards) in listOf(85, 70, 55, 40, 25, 10).withIndex()) {
            state.moveToYardsRemaining(yards + 0.01f)
            assertEquals(index + 1, state.defenders.size)
            state.moveToYardsRemaining(yards.toFloat())
            assertEquals(index + 2, state.defenders.size)
        }
        state.moveToYardsRemaining(1f)
        assertEquals(7, state.defenders.size)
        assertEquals(RunStatus.Running, state.status)
    }

    @Test
    fun retreatingAndCrossingAgainDoesNotAddDuplicates() {
        val state = arena()
        state.moveToYardsRemaining(60f)
        assertEquals(3, state.defenders.size)
        repeat(3) {
            state.moveToYardsRemaining(95f)
            state.moveToYardsRemaining(60f)
        }
        assertEquals(3, state.defenders.size)
    }

    @Test
    fun crossingSeveralMilestonesTogetherAddsEveryDefender() {
        val state = arena()
        state.moveToYardsRemaining(20f)
        assertEquals(6, state.defenders.size)
        assertEquals(4, state.defenders.drop(1).map { it.position.x }.distinct().size)
    }

    @Test
    fun pairedWavesEnterFromBothSidelinesAndBothEnds() {
        val state = ArenaState(18f, fieldScreens = 1f, defendersPerWave = 2).apply {
            resize(FieldSize(1000f, 1000f))
        }
        assertEquals(2, state.defenders.size)
        state.moveToYardsRemaining(85.01f)
        assertEquals(2, state.defenders.size)
        state.moveToYardsRemaining(85f)
        assertEquals(listOf(18f, 982f), state.defenders.drop(2).map { it.position.x })
        state.moveToYardsRemaining(70f)
        assertEquals(listOf(18f, 982f), state.defenders.drop(4).map { it.position.y })
        state.moveToYardsRemaining(1f)
        assertEquals(14, state.defenders.size)
    }

    @Test
    fun difficultyControlsTheFirstWaveAndTotalDefenderCount() {
        val profiles = listOf(
            Triple(DriveDifficulty.Easy, 95f, 42),
            Triple(DriveDifficulty.Medium, 95f, 42),
            Triple(DriveDifficulty.Hard, 96f, 52),
            Triple(DriveDifficulty.Extreme, 96f, 52),
        )
        for ((difficulty, yardsToGoal, total) in profiles) {
            val state = ArenaState(
                18f, fieldScreens = 1f,
                defendersPerWave = difficulty.defendersPerWave,
                yardsBetweenWaves = difficulty.yardsBetweenWaves,
                singleDefenderSidelines = difficulty.singleDefenderSidelines,
                startingDefenders = difficulty.kickoffDefenders,
            ).apply { resize(FieldSize(1000f, 1000f)) }

            assertEquals(difficulty.kickoffDefenders, state.defenders.size)
            state.moveToYardsRemaining(yardsToGoal + 0.01f)
            assertEquals(difficulty.kickoffDefenders, state.defenders.size)
            state.moveToYardsRemaining(yardsToGoal)
            assertEquals(difficulty.kickoffDefenders + difficulty.defendersPerWave, state.defenders.size)
            state.moveToYardsRemaining(0.5f)
            assertEquals(total, state.defenders.size)
            state.restart()
            assertEquals(difficulty.kickoffDefenders, state.defenders.size)
        }
    }

    @Test
    fun continuousSteeringCrossesTheSameThresholdAsTapping() {
        val state = arena()
        state.moveToYardsRemaining(85.01f)
        state.update(FieldVector(0f, -1f), 10f, 0f, 0.01f)
        assertEquals(2, state.defenders.size)
    }

    @Test
    fun cameraCarryCanCrossAThresholdWithoutSteering() {
        val state = ArenaState(18f).apply { resize(FieldSize(1000f, 1000f)) }
        state.movePlayerTo(FieldVector(100f, 2484.1f))
        assertEquals(1, state.defenders.size)
        state.update(FieldVector.Zero, 0f, 0f, 0.01f, scrollSpeed = 32f)
        assertEquals(2, state.defenders.size)
        assertTrue(state.camera.worldToScreen(state.defenders.last().position).y < 0f)
    }

    @Test
    fun everyDefenderPursuesTheRunner() {
        val state = arena()
        state.moveToYardsRemaining(50f)
        val runner = assertNotNull(state.player)
        val before = state.defenders.map { (it.position - runner.position).getDistance() }
        state.update(FieldVector.Zero, 0f, 140f, 0.05f)
        state.defenders.forEachIndexed { index, defender ->
            assertTrue((defender.position - runner.position).getDistance() < before[index])
        }
    }

    @Test
    fun contactWithAnAddedDefenderStopsMovementAndSpawning() {
        val state = arena()
        state.moveToYardsRemaining(20f)
        state.movePlayerTo(state.defenders.last().position)
        assertEquals(RunStatus.Tackled, state.status)
        val stopped = state.defenders
        state.update(FieldVector(0f, -1f), 240f, 140f, 0.05f, scrollSpeed = 32f)
        assertEquals(stopped, state.defenders)
        state.restart()
        assertEquals(1, state.defenders.size)
        assertEquals(RunStatus.Running, state.status)
        state.moveToYardsRemaining(85f)
        assertEquals(2, state.defenders.size)
    }

    @Test
    fun resizingKeepsTheExistingDefenders() {
        val state = arena()
        state.moveToYardsRemaining(60f)
        state.resize(FieldSize(1200f, 1100f))
        assertEquals(3, state.defenders.size)
    }
}
