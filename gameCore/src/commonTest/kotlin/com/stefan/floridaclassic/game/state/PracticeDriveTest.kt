package com.stefan.floridaclassic.game.state

import com.stefan.floridaclassic.game.model.FieldSize
import com.stefan.floridaclassic.game.model.FieldVector
import com.stefan.floridaclassic.game.model.PracticeLesson
import com.stefan.floridaclassic.game.model.RunStatus
import com.stefan.floridaclassic.game.model.RunnerMove
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Checks that match controls can complete every practice lesson and that
 * a retry restores the starting formation after a tackle.
 *
 * @author Stefan Bayne <sbayne2122@gmail.com>
 * @since 2027-01-02
 */
class PracticeDriveTest {
    private val upfield = FieldVector(0f, -1f)

    @Test
    fun practiceCanBeCompletedUsingTheMatchMoves() {
        val steering = arena(PracticeLesson.Steer)
        steering.run(0.5f)
        assertTrue(steering.practiceComplete)

        val juke = arena(PracticeLesson.Juke)
        juke.run(0.4f)
        assertTrue(juke.tryMove(RunnerMove.JukeLeft, upfield))
        juke.run(0.9f)
        assertTrue(juke.practiceComplete)

        val spin = arena(PracticeLesson.Spin)
        spin.run(0.36f)
        assertTrue(spin.tryMove(RunnerMove.Spin, upfield))
        spin.run(0.8f)
        assertTrue(spin.practiceComplete)

        val chain = arena(PracticeLesson.Chain)
        chain.run(0.14f)
        assertTrue(chain.tryMove(RunnerMove.JukeLeft, upfield))
        chain.run(0.20f)
        assertTrue(chain.tryMove(RunnerMove.Spin, upfield))
        chain.run(1.1f)
        assertTrue(chain.practiceComplete)

        val score = arena(PracticeLesson.Score)
        score.run(1.6f)
        assertTrue(score.practiceComplete)
    }

    @Test
    fun aTackleRestoresTheSamePracticeFormationOnRetry() {
        val arena = arena(PracticeLesson.Spin)
        val startingPlayer = arena.player
        val startingDefenders = arena.defenders
        arena.run(0.9f)
        assertEquals(RunStatus.Tackled, arena.status)
        assertFalse(arena.practiceComplete)
        arena.restart()
        assertEquals(startingPlayer, arena.player)
        assertEquals(startingDefenders, arena.defenders)
        assertEquals(RunStatus.Running, arena.status)
    }

    private fun arena(lesson: PracticeLesson) = ArenaState(
        playerRadius = 18f,
        fieldScreens = 1f,
        defendersAreObstacles = true,
        practice = lesson,
    ).apply { resize(FieldSize(390f, 530f)) }

    private fun ArenaState.run(seconds: Float) {
        repeat((seconds * 100).toInt()) {
            if (!practiceComplete) update(upfield, 275f, 0f, 0.01f)
        }
    }
}
