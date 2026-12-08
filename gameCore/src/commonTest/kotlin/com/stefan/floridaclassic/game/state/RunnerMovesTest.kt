package com.stefan.floridaclassic.game.state

import com.stefan.floridaclassic.game.model.FieldSize
import com.stefan.floridaclassic.game.model.FieldVector
import com.stefan.floridaclassic.game.model.RunStatus
import com.stefan.floridaclassic.game.model.RunnerMove
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Verifies move timing and contact using the same commands as the game screens.
 *
 * @author Stefan Bayne
 * @since 2026-12-05
 */
class RunnerMovesTest {
    @Test
    fun aDifferentMoveCanStartAsSoonAsTheCurrentMoveFinishes() {
        val arena = newArena()
        assertTrue(arena.tryMove(RunnerMove.JukeLeft))
        assertEquals(RunnerMove.JukeLeft, arena.activeMove?.move)
        assertFalse(arena.tryMove(RunnerMove.Spin))

        idle(arena, 0.2f)
        assertFalse(arena.tryMove(RunnerMove.Spin))
        idle(arena, 0.18f)
        assertNull(arena.activeMove)
        assertTrue(arena.tryMove(RunnerMove.JukeRight))
    }

    @Test
    fun theSameMoveCanStartAgainAsSoonAsRecoveryEnds() {
        val arena = newArena()
        assertTrue(arena.tryMove(RunnerMove.Spin))
        idle(arena, 0.49f)
        assertFalse(arena.tryMove(RunnerMove.Spin))
        idle(arena, 0.01f)
        assertTrue(arena.tryMove(RunnerMove.Spin))
    }

    @Test
    fun spinFollowsTheLastSteeringDirectionAfterRelease() {
        val arena = newArena()
        val left = FieldVector(-1f, 0f)
        arena.update(left, runnerSpeed = 260f, defenderSpeed = 0f, elapsedSeconds = 0.1f)
        val before = arena.player!!.position
        idle(arena, 0.3f)
        assertEquals(left, arena.runnerFacing)
        assertTrue(arena.tryMove(RunnerMove.Spin))
        idle(arena, 0.5f)

        assertEquals(before.x - 84f, arena.player!!.position.x, absoluteTolerance = 0.002f)
        assertEquals(before.y, arena.player!!.position.y)
        assertEquals(left, arena.runnerFacing)

        arena.restart()
        assertEquals(FieldVector(0f, -1f), arena.runnerFacing)
    }

    @Test
    fun spinCanPushAPlayerOnSideContact() {
        val arena = newArena()
        arena.movePlayerTo(arena.camera.screenToWorld(FieldVector(410f, 150f)))
        assertTrue(arena.tryMove(RunnerMove.Spin, FieldVector(1f, 0f)))
        idle(arena, 0.17f)
        assertEquals(setOf(0), arena.knockedBackDefenderIndices)
        assertEquals(1f, arena.knockbackSpinDirection(0))
        assertEquals(RunStatus.Running, arena.status)
        idle(arena, 0.32f)

        val expected = 500f + 3f * arena.camera.playingHeight / 100f + 80f
        assertEquals(expected, arena.defenders.first().position.x, absoluteTolerance = 0.002f)
    }

    @Test
    fun spinKnocksAFrontalDefenderAwayDuringTheStrike() {
        val arena = newArena()
        arena.movePlayerTo(arena.camera.screenToWorld(FieldVector(500f, 238f)))
        val before = arena.defenders.first().position
        assertTrue(arena.tryMove(RunnerMove.Spin))
        idle(arena, 0.07f)

        arena.update(FieldVector(0f, -1f), runnerSpeed = 1600f, defenderSpeed = 0f, elapsedSeconds = 0.18f)

        assertEquals(RunStatus.Running, arena.status)
        assertEquals(setOf(0), arena.knockedBackDefenderIndices)
        assertEquals(1f, arena.knockbackSpinDirection(0))
        assertEquals(before.x, arena.defenders.first().position.x)
        assertTrue(arena.defenders.first().position.y < before.y)
    }

    @Test
    fun spinPushesBothDefendersDuringOneStrike() {
        for (framesPerSecond in listOf(60, 120)) {
            for (runnerX in listOf(60f, 61f)) {
                val arena = ArenaState(18f, fieldScreens = 1f, startingDefenders = 2, yardsBetweenWaves = 100)
                arena.resize(FieldSize(120f, 1000f))
                arena.movePlayerTo(FieldVector(runnerX, 200f))
                val before = arena.defenders.map { it.position }
                assertTrue(arena.tryMove(RunnerMove.Spin))

                repeat(framesPerSecond * 3 / 20) { idle(arena, 1f / framesPerSecond) }

                assertEquals(RunStatus.Running, arena.status)
                assertEquals(setOf(0, 1), arena.knockedBackDefenderIndices)
                assertTrue(arena.defenders[0].position.x < before[0].x)
                assertTrue(arena.defenders[1].position.x > before[1].x)
            }
        }
    }

    @Test
    fun jukeAndSpinCanShoveAcrossASmallGap() {
        for (move in listOf(RunnerMove.JukeRight, RunnerMove.Spin)) {
            for (gap in listOf(3f, 5f)) {
                val arena = newArena()
                val startX = 500f - move.travelDp - 36f - gap
                arena.movePlayerTo(arena.camera.screenToWorld(FieldVector(startX, 150f)))
                assertTrue(arena.tryMove(move, FieldVector(1f, 0f)))

                idle(arena, 0.29f)

                assertEquals(RunStatus.Running, arena.status)
                assertEquals(if (gap == 3f) setOf(0) else emptySet(), arena.knockedBackDefenderIndices)
            }
        }
    }

    @Test
    fun aFrontalNearMissDuringJukeDoesNotBecomeATackle() {
        val arena = newArena()
        arena.movePlayerTo(arena.camera.screenToWorld(FieldVector(400f, 189f)))
        assertTrue(arena.tryMove(RunnerMove.JukeRight))

        idle(arena, 0.29f)

        assertEquals(RunStatus.Running, arena.status)
        assertTrue(arena.knockedBackDefenderIndices.isEmpty())
    }

    @Test
    fun frontalContactDuringSpinWindupStillTacklesTheRunner() {
        val arena = newArena()
        arena.movePlayerTo(arena.camera.screenToWorld(FieldVector(500f, 191f)))
        assertTrue(arena.tryMove(RunnerMove.Spin))

        arena.update(FieldVector(0f, -1f), runnerSpeed = 260f, defenderSpeed = 0f, elapsedSeconds = 0.03f)

        assertEquals(RunStatus.Tackled, arena.status)
        assertTrue(arena.knockedBackDefenderIndices.isEmpty())
    }

    @Test
    fun restartClearsTheActiveMove() {
        val arena = newArena()
        assertTrue(arena.tryMove(RunnerMove.Spin))

        arena.restart()

        assertNull(arena.activeMove)
        assertTrue(arena.knockedBackDefenderIndices.isEmpty())
        assertTrue(arena.tryMove(RunnerMove.Spin))
    }

    @Test
    fun burstsTravelTheSameDistanceWithDifferentFrameSizes() {
        val moves = listOf(
            Triple(RunnerMove.JukeLeft, FieldVector.Zero, FieldVector(-100f, 0f)),
            Triple(RunnerMove.Spin, FieldVector(1f, 0f), FieldVector(84f, 0f)),
            Triple(RunnerMove.Spin, FieldVector.Zero, FieldVector(0f, -84f)),
        )
        for ((move, steering, expected) in moves) {
            for (frames in listOf(1, 60, 120)) {
                val arena = newArena()
                val start = arena.player!!.position
                assertTrue(arena.tryMove(move, steering))
                repeat(frames) { idle(arena, 1f / frames) }
                val displacement = arena.player!!.position - start
                assertEquals(expected.x, displacement.x, absoluteTolerance = 0.002f)
                assertEquals(expected.y, displacement.y, absoluteTolerance = 0.002f)
            }
        }
    }

    private fun newArena() = ArenaState(18f).apply {
        resize(FieldSize(1000f, 1000f))
    }

    private fun idle(arena: ArenaState, seconds: Float) {
        arena.update(FieldVector.Zero, runnerSpeed = 0f, defenderSpeed = 0f, elapsedSeconds = seconds)
    }
}
