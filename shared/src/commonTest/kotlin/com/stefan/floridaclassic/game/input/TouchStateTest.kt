package com.stefan.floridaclassic.game.input

import androidx.compose.ui.geometry.Offset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Checks the held drag response, stopping distance, and short glides.
 *
 * @author Stefan Bayne
 * @since 2026-11-27
 */
class TouchStateTest {
    @Test
    fun thumbstickIgnoresTheFirstTenthOfTravelAndUsesTheLatestDirectionForMoves() {
        val state = TouchState(1f, TouchSteering.Thumbstick)
        state.start(Offset.Zero)
        state.dragTo(Offset(4.4f, 0f))
        assertEquals(Offset.Zero, state.steeringForFrame(1f / 60f))
        state.dragTo(Offset(4.5f, 0f))
        assertTrue(state.steeringForFrame(1f / 60f).x > 0f)

        state.dragTo(Offset(44f, 0f))
        state.steeringForFrame(0.2f)
        state.dragTo(Offset(0f, -44f))
        assertEquals(Offset(0f, -1f), state.moveDirection())
        assertEquals(Offset(0f, -1f), state.bubbleDeflection())
        state.release(Offset.Zero)
        assertEquals(Offset.Zero, state.bubbleDeflection())
    }

    @Test
    fun smallDeflectionsSteerGentlyAndFullDeflectionBuildsSpeed() {
        val state = TouchState()
        state.start(Offset(100f, 100f))
        state.dragTo(Offset(106f, 100f))
        assertEquals(Offset.Zero, state.steeringForFrame(0.10f))

        state.dragTo(Offset(107f, 100f))
        assertTrue(state.steeringForFrame(0.10f).x in 0.001f..0.02f)

        state.dragTo(Offset(120f, 100f))
        repeat(12) { state.steeringForFrame(1f / 60f) }
        assertTrue(state.steeringForFrame(1f / 60f).x in 0.16f..0.19f)

        state.dragTo(Offset(168f, 100f))
        assertTrue(state.steeringForFrame(1f / 60f).x in 0.28f..0.38f)
        repeat(5) { state.steeringForFrame(1f / 60f) }
        assertTrue(state.direction().x in 0.9f..1f)
        assertTrue(state.isDragging)
    }

    @Test
    fun changingDirectionTurnsThroughTheCurrentMovement() {
        val state = TouchState()
        state.start(Offset.Zero)
        state.dragTo(Offset(68f, 0f))
        state.steeringForFrame(0.20f)

        state.dragTo(Offset(0f, -68f))
        val firstTurn = state.steeringForFrame(1f / 60f)
        assertTrue(firstTurn.x > 0.6f && firstTurn.y in -0.30f..-0.1f)
        repeat(7) { state.steeringForFrame(1f / 60f) }
        assertTrue(state.direction().y < -0.95f)

        state.dragTo(Offset(0f, 68f))
        assertTrue(state.steeringForFrame(1f / 60f).y < -0.5f)
        repeat(6) { state.steeringForFrame(1f / 60f) }
        assertTrue(state.direction().y > 0.9f)
    }

    @Test
    fun centeringOrReleasingABigDragStopsWithinAHandfulOfPixels() {
        for (endDrag in listOf(false, true)) {
            val state = TouchState()
            state.start(Offset.Zero)
            state.dragTo(Offset(68f, 0f))
            state.steeringForFrame(0.20f)

            if (endDrag) state.release(Offset.Zero) else state.dragTo(Offset.Zero)
            val dt = 1f / 60f
            val distance = (1..6).sumOf { (state.steeringForFrame(dt).x * 275f * dt).toDouble() }
            assertTrue(distance in 5.0..7.0, "Expected about 6 dp of braking, got $distance")
            assertEquals(Offset.Zero, state.steeringForFrame(dt))
            assertEquals(!endDrag, state.isDragging)
        }
    }

    @Test
    fun dragDistanceAndFlickThresholdScaleWithDisplayDensity() {
        for (density in listOf(1f, 2f, 3f)) {
            val state = TouchState(pixelsPerDp = density)
            state.start(Offset.Zero)
            state.dragTo(Offset(37f * density, 0f))
            assertEquals(0.425f, state.direction().x, absoluteTolerance = 0.0001f)
            state.release(Offset(670f * density, 0f))
            assertEquals(Offset.Zero, state.steeringForFrame(0.10f))
        }
    }

    @Test
    fun aShortFastTwitchDoesNotCreateAGlide() {
        val state = TouchState()
        state.start(Offset.Zero)
        state.dragTo(Offset(20f, 0f))
        state.release(Offset(1800f, 0f))
        assertEquals(Offset.Zero, state.steeringForFrame(0.05f))
    }

    @Test
    fun aFastFlickAddsAShortGlideAndSettles() {
        for (framesPerSecond in listOf(60f, 120f)) {
            val state = TouchState()
            state.start(Offset.Zero)
            state.dragTo(Offset(36f, 0f))
            state.release(Offset(1800f, 0f))
            assertFalse(state.isDragging)

            val dt = 1f / framesPerSecond
            val distance = (1..framesPerSecond.toInt()).sumOf {
                (state.steeringForFrame(dt).x * 275f * dt).toDouble()
            }
            assertTrue(distance in 29.0..36.0, "Expected about 33 dp of glide, got $distance")
            assertEquals(Offset.Zero, state.direction())
        }
    }

    @Test
    fun touchingDownOrCancellingClearsTheGlide() {
        val state = TouchState()
        state.start(Offset.Zero)
        state.dragTo(Offset(36f, 0f))
        state.release(Offset(1800f, 0f))
        assertTrue(state.steeringForFrame(1f / 60f).x > 0f)

        state.start(Offset(120f, 140f))
        assertEquals(Offset.Zero, state.steeringForFrame(1f / 60f))
        state.dragTo(Offset(120f, 210f))
        assertTrue(state.steeringForFrame(1f / 60f).y > 0f)

        state.clear()
        state.dragTo(Offset(120f, 245f))
        assertFalse(state.isDragging)
        assertEquals(Offset.Zero, state.steeringForFrame(1f / 60f))
    }

    @Test
    fun oneMoveEventCanFlingUnlessTheFingerWaitedBeforeRelease() {
        val tracker = FlingVelocityTracker()
        tracker.addSample(0L, Offset.Zero)
        tracker.addSample(40L, Offset(40f, 0f))

        assertEquals(Offset(1000f, 0f), tracker.velocityAtRelease(48L))
        assertEquals(Offset.Zero, tracker.velocityAtRelease(100L))
    }

    @Test
    fun aQuickFlickCanFollowAnOlderStationarySample() {
        val tracker = FlingVelocityTracker()
        tracker.addSample(0L, Offset.Zero)
        tracker.addSample(550L, Offset(40f, 0f))
        tracker.addSample(580L, Offset(70f, 0f))

        assertTrue(tracker.velocityAtRelease(585L).x >= 420f)
    }
}
