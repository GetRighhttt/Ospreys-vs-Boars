package com.stefan.floridaclassic.game.state

import com.stefan.floridaclassic.game.model.FieldSize
import com.stefan.floridaclassic.game.model.FieldVector
import com.stefan.floridaclassic.game.model.RunStatus
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Checks how defenders cut toward the runner, pass downfield, and join the field in waves.
 *
 * @author Stefan Bayne
 * @since 2026-12-09
 */
class DefenderObstacleTest {
    private fun arena(
        defendersPerWave: Int = 1,
        yardsBetweenWaves: Int = 100,
        startingDefenders: Int = defendersPerWave,
        seed: Int = 0,
    ) = ArenaState(
        playerRadius = 18f,
        fieldScreens = 1f,
        defendersPerWave = defendersPerWave,
        yardsBetweenWaves = yardsBetweenWaves,
        startingDefenders = startingDefenders,
        defendersAreObstacles = true,
        random = Random(seed),
    ).apply { resize(FieldSize(360f, 640f)) }

    @Test
    fun defenderCutsTowardTheRunnerThenContinuesDownfieldAfterPassing() {
        val state = arena()
        val defender = state.defenders.single()
        val runnerPosition = FieldVector(62f, 300f)
        state.movePlayerTo(runnerPosition)

        state.update(FieldVector.Zero, 0f, 200f, 2f)

        val pastRunner = state.defenders.single().position
        assertTrue(pastRunner.x < defender.position.x)
        assertTrue(pastRunner.x - runnerPosition.x > 36f)
        assertTrue(pastRunner.y > runnerPosition.y)
        assertEquals(RunStatus.Running, state.status)

        state.movePlayerTo(FieldVector(30f, pastRunner.y + 120f))
        state.update(FieldVector.Zero, 0f, 200f, 0.2f)

        val afterRetreat = state.defenders.single().position
        assertEquals(pastRunner.x, afterRetreat.x)
        assertTrue(afterRetreat.y > pastRunner.y)
    }

    @Test
    fun aCutCanTackleARunnerHoldingAGapBeyondTheStartingLane() {
        val state = arena()
        val runnerPosition = FieldVector(100f, 300f)
        state.movePlayerTo(runnerPosition)
        assertTrue(state.defenders.single().position.x - runnerPosition.x > 36f)

        state.update(FieldVector.Zero, 0f, 200f, 2f)

        assertEquals(RunStatus.Tackled, state.status)
        assertTrue(state.defenders.single().position.x < 135f)
    }

    @Test
    fun defenderCrossingTheRunnerBetweenFramesStillTackles() {
        val state = arena()
        state.movePlayerTo(FieldVector(180f, 300f))

        state.update(FieldVector.Zero, 0f, 100_000f, 0.02f)

        assertEquals(RunStatus.Tackled, state.status)
        assertTrue(state.defenders.single().position.y < 300f)
    }

    @Test
    fun reinforcementPairsEnterAheadAndLeaveDifferentGaps() {
        val state = arena(defendersPerWave = 2, yardsBetweenWaves = 20)
        fun advanceTo(yardsToGoal: Float) {
            state.movePlayerTo(FieldVector(100f, state.camera.worldYAtYardsToGoal(yardsToGoal) + 18f))
        }

        advanceTo(79f)
        val firstWave = state.defenders.drop(2)
        advanceTo(59f)
        val secondWave = state.defenders.drop(4)
        assertEquals(2, firstWave.size)
        assertEquals(2, secondWave.size)
        assertTrue(firstWave.all { it.position.y < state.camera.worldYAtYardsToGoal(79f) })
        assertTrue(secondWave.all { it.position.y < state.camera.worldYAtYardsToGoal(59f) })
        assertTrue(firstWave.map { it.position.x } != secondWave.map { it.position.x })
    }

    @Test
    fun openingRushAndReinforcementsVaryTheirOrderAndUseMidfield() {
        val openings = mutableSetOf<List<FieldVector>>()
        val waveOrders = mutableSetOf<List<List<Float>>>()
        repeat(8) { seed ->
            val state = arena(defendersPerWave = 2, yardsBetweenWaves = 10, startingDefenders = 4, seed = seed)
            val opening = state.defenders.map { it.position }
            openings.add(opening)
            assertEquals(1, opening.count { it.x == 180f })

            state.movePlayerTo(FieldVector(100f, state.camera.worldYAtYardsToGoal(39f) + 18f))
            val waves = state.defenders.drop(4).chunked(2).map { pair -> pair.map { it.position.x } }
            assertEquals(6, waves.size)
            assertTrue(waves.chunked(3).all { cycle ->
                cycle.distinct().size == 3 && cycle.count { 180f in it } == 2
            })
            assertTrue(waves.zipWithNext().all { (first, second) -> first != second })
            waveOrders.add(waves)
        }
        assertTrue(openings.size > 1)
        assertTrue(waveOrders.size > 1)
    }
}
