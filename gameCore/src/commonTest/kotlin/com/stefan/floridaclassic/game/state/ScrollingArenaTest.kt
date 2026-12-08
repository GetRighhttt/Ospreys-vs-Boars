package com.stefan.floridaclassic.game.state

import com.stefan.floridaclassic.game.model.FieldVector
import com.stefan.floridaclassic.game.model.FieldSize
import com.stefan.floridaclassic.game.model.RunStatus
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Checks world-space gameplay under camera movement and touchdown transitions.
 *
 * @author Stefan Bayne
 * @since 2026-11-27
 */
class ScrollingArenaTest {
    private fun arena() = ArenaState(18f).apply { resize(FieldSize(600f, 1000f)) }
    @Test fun addingFiveYardsToEachEndKeepsThePlayingFieldLength() {
        val base = FieldCamera(fieldScreens = 4f).apply { resize(FieldSize(600f, 1000f)) }
        val deeper = FieldCamera(fieldScreens = 4f, extraEndZoneYards = 5f).apply { resize(base.viewport) }
        assertEquals(base.playingHeight, deeper.playingHeight)
        assertEquals(base.playingHeight / 20f, deeper.endZoneHeight - base.endZoneHeight)
        assertEquals(base.fieldSize.height + base.playingHeight / 10f, deeper.fieldSize.height)
    }
    @Test fun runnerStartsAndRestartsInsideTheNearEndZone() {
        val state = arena()
        val nearGoalLine = state.camera.fieldSize.height - state.camera.endZoneHeight
        val kickoff = assertNotNull(state.player)
        assertTrue(kickoff.position.y - kickoff.radiusIn(state.size) > nearGoalLine)
        assertEquals(100f, state.yardsRemaining)
        state.movePlayerTo(FieldVector(100f, nearGoalLine - 50f))
        assertTrue(state.yardsRemaining < 100f)
        state.restart()
        assertEquals(kickoff, state.player)
        assertEquals(100f, state.yardsRemaining)
    }

    @Test fun idleRunnerStaysAtTheSameScreenPositionWhileTheFieldScrolls() {
        val state = arena()
        val before = state.camera.worldToScreen(assertNotNull(state.player).position)
        state.update(FieldVector.Zero, 240f, 0f, 0.05f, scrollSpeed = 32f)
        val after = state.camera.worldToScreen(assertNotNull(state.player).position)
        assertTrue(abs(before.y - after.y) < 0.001f)
        assertTrue(state.camera.offsetY < state.camera.maxOffset)
    }
    @Test fun screenTapIsConvertedToTheCorrectWorldPosition() {
        val state = arena()
        val screenPosition = FieldVector(100f, 700f)
        state.movePlayerTo(state.camera.screenToWorld(screenPosition))
        assertEquals(screenPosition, state.camera.worldToScreen(assertNotNull(state.player).position))
    }
    @Test fun runnerCannotSkipTheCameraJourneyByMovingToHiddenWorldCoordinates() {
        val state = arena()
        state.movePlayerTo(FieldVector(100f, 18f))
        assertEquals(RunStatus.Running, state.status)
        assertTrue(assertNotNull(state.player).position.y > state.camera.endZoneHeight)
    }
    @Test fun reachingTheRevealedFarEndZoneWinsAndFreezesTheRun() {
        val state = arena()
        state.update(FieldVector.Zero, 0f, 0f, 1f, scrollSpeed = 2000f)
        state.movePlayerTo(FieldVector(100f, 100f))
        assertEquals(RunStatus.Touchdown, state.status)
        val winner = state.player
        state.update(FieldVector(1f, 0f), 240f, 140f, 0.05f, scrollSpeed = 32f)
        assertEquals(winner, state.player)
        assertEquals(0f, state.camera.offsetY)
        state.restart()
        assertEquals(RunStatus.Running, state.status)
        assertEquals(2000f, state.camera.offsetY)
        assertEquals(FieldVector(300f, 2940f), state.player?.position)
    }
    @Test fun tackleWinsWhenContactAndTheGoalOccurTogether() {
        val state = ArenaState(18f, fieldScreens = 1f)
        state.resize(FieldSize(600f, 1000f))
        state.movePlayerTo(FieldVector(300f, 136f))
        assertEquals(RunStatus.Tackled, state.status)
    }
    @Test fun tackleAlsoFreezesTheCamera() {
        val state = arena()
        state.movePlayerTo(assertNotNull(state.defenders.firstOrNull()).position)
        val offset = state.camera.offsetY
        state.update(FieldVector.Zero, 240f, 140f, 1f, scrollSpeed = 32f)
        assertEquals(offset, state.camera.offsetY)
    }

    @Test fun farthestProgressSurvivesARetreatAndResetsForTheNextDrive() {
        val state = ArenaState(18f, fieldScreens = 1f, yardsBetweenWaves = 100)
        state.resize(FieldSize(600f, 1000f))
        state.movePlayerTo(FieldVector(100f, state.camera.worldYAtYardsToGoal(27.5f) + 18f))
        assertEquals(72, state.farthestYardsGained)
        state.movePlayerTo(FieldVector(100f, state.camera.worldYAtYardsToGoal(35f) + 18f))
        state.update(FieldVector.Zero, 0f, 1000f, 2f)
        assertEquals(RunStatus.Tackled, state.status)
        assertEquals(72, state.farthestYardsGained)

        state.restart()
        assertEquals(0, state.farthestYardsGained)
    }

    @Test fun progressIncludesTheTerminalFrame() {
        val state = ArenaState(18f, fieldScreens = 1f)
        state.resize(FieldSize(600f, 1000f))
        state.movePlayerTo(FieldVector(100f, state.camera.endZoneHeight))
        assertEquals(RunStatus.Touchdown, state.status)
        assertEquals(100, state.farthestYardsGained)
    }
}
