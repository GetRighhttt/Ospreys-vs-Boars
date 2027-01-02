package com.stefan.floridaclassic.game.input

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalWindowInfo

/**
 * Tracks one steering finger or mouse pointer from down to up. Steering starts
 * beyond the game's dead zone, and a fast touch release can fling.
 * Mouse drags track movement through release. Focus loss and disposal clear input.
 *
 * @author Stefan Bayne
 * @since 2026-11-27
 */
@Composable
fun Modifier.touchControls(state: TouchState): Modifier = touchControls(state, fixedCenter = false, floating = false)

@Composable
internal fun Modifier.steeringBubbleControls(state: TouchState): Modifier = touchControls(state, fixedCenter = true, floating = false)

@Composable
internal fun Modifier.floatingSteeringControls(state: TouchState): Modifier =
    touchControls(state, fixedCenter = true, floating = true)

@Composable
private fun Modifier.touchControls(state: TouchState, fixedCenter: Boolean, floating: Boolean): Modifier {
    val windowFocused = LocalWindowInfo.current.isWindowFocused
    LaunchedEffect(windowFocused, state) {
        if (!windowFocused) state.clear()
    }
    DisposableEffect(state) {
        onDispose { state.clear() }
    }

    return pointerInput(state, fixedCenter, floating) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            state.stopMotion()
            val tracker = if (fixedCenter) null else FlingVelocityTracker()
            tracker?.addSample(down.uptimeMillis, down.position)
            var dragging = fixedCenter
            if (fixedCenter) {
                state.start(down.position)
                down.consume()
            }
            while (true) {
                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                if (change == null || change.isConsumed) {
                    if (dragging) state.clear()
                    break
                }
                if (tracker != null) {
                    for (sample in change.historical) tracker.addSample(sample.uptimeMillis, sample.position)
                    if (change.pressed || change.position != change.previousPosition) {
                        tracker.addSample(change.uptimeMillis, change.position)
                    }
                }
                if (!change.pressed) {
                    if (dragging) {
                        state.dragTo(change.position)
                        val velocity = if (down.type == PointerType.Touch) {
                            tracker?.velocityAtRelease(change.uptimeMillis) ?: Offset.Zero
                        } else {
                            Offset.Zero
                        }
                        if (floating) state.clear() else state.release(velocity)
                        change.consume()
                    }
                    break
                }
                if (!dragging && (change.position - down.position).getDistance() > state.deadZone) {
                    dragging = true
                    state.start(down.position)
                }
                if (dragging) {
                    change.consume()
                    state.dragTo(change.position)
                }
            }
        }
    }
}

/** Use recent touch samples for flings, including swipes reported in a single move event. */
internal class FlingVelocityTracker {
    private val tracker = VelocityTracker()
    private var previousPosition = Offset.Zero
    private var latestPosition = Offset.Zero
    private var previousTime = 0L
    private var latestTime = 0L
    private var lastMotionTime = 0L
    private var sampleCount = 0

    fun addSample(milliseconds: Long, position: Offset) {
        if (sampleCount > 0 && milliseconds <= latestTime) return
        if (sampleCount == 0 || position != latestPosition) lastMotionTime = milliseconds
        previousTime = latestTime
        previousPosition = latestPosition
        latestTime = milliseconds
        latestPosition = position
        sampleCount++
        tracker.addPosition(milliseconds, position)
    }

    fun velocityAtRelease(milliseconds: Long): Offset {
        if (sampleCount < 2 || milliseconds - lastMotionTime > 50L) return Offset.Zero
        val velocity = tracker.calculateVelocity()
        val fitted = Offset(velocity.x, velocity.y)
        val sampleInterval = latestTime - previousTime
        // A short swipe or a flick after a hold can leave the fit with two fresh samples.
        if ((sampleCount == 2 || fitted == Offset.Zero) && sampleInterval <= 40L) {
            return (latestPosition - previousPosition) * (1000f / sampleInterval)
        }
        return fitted
    }
}
