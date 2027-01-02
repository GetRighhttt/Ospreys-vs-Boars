package com.stefan.floridaclassic.game.input

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import kotlin.math.exp

/**
 * Turns a held drag into a steerable speed. The pointer's distance from the
 * start sets the target and the frame clock controls how quickly the runner
 * changes direction or comes to a stop.
 *
 * @author Stefan Bayne
 * @since 2026-11-27
 */
class TouchState internal constructor(pixelsPerDp: Float, private val steeringResponse: TouchSteering) {
    constructor(pixelsPerDp: Float = 1f) : this(pixelsPerDp, TouchSteering.Standard)

    internal val deadZone = steeringResponse.deadZoneDp * pixelsPerDp
    private val fullSpeedRadius = steeringResponse.fullSpeedRadiusDp * pixelsPerDp
    private val flickRadius = 24f * pixelsPerDp
    private val minFlickSpeed = 680f * pixelsPerDp
    private val maxFlickSpeed = 1600f * pixelsPerDp
    var origin by mutableStateOf(Offset.Zero)
        private set
    private var displacement by mutableStateOf(Offset.Zero)
    private var steering = Offset.Zero
    private var glide = Offset.Zero
    private var glideSeconds = 0f

    var isDragging by mutableStateOf(false)
        private set

    fun start(position: Offset) {
        stopMotion()
        origin = position
        displacement = Offset.Zero
        isDragging = true
    }

    fun dragTo(position: Offset) {
        if (isDragging) displacement = position - origin
    }

    fun release(velocity: Offset) {
        if (!isDragging) return
        isDragging = false
        val distance = displacement.getDistance()
        displacement = Offset.Zero
        val speed = velocity.getDistance()
        if (distance < flickRadius || !speed.isFinite() || speed < minFlickSpeed) return

        val fraction = ((speed - minFlickSpeed) / (maxFlickSpeed - minFlickSpeed)).coerceAtMost(1f)
        glide = velocity / speed * (0.50f + 0.55f * fraction)
        glideSeconds = glideDuration
    }

    fun clear() {
        isDragging = false
        displacement = Offset.Zero
        stopMotion()
    }

    fun stopMotion() {
        steering = Offset.Zero
        glide = Offset.Zero
        glideSeconds = 0f
    }

    /** Reads the current motion without advancing the steering clock. */
    fun direction(): Offset = when {
        steering != Offset.Zero -> steering
        isDragging -> dragTarget()
        glideSeconds > 0f -> glide * (glideSeconds / glideDuration)
        else -> Offset.Zero
    }

    internal fun moveDirection(): Offset = if (isDragging) dragTarget() else direction()

    internal fun bubbleDeflection(): Offset = displacement / maxOf(fullSpeedRadius, displacement.getDistance())

    fun steeringForFrame(elapsedSeconds: Float): Offset {
        if (elapsedSeconds <= 0f || !elapsedSeconds.isFinite()) return Offset.Zero

        val target = if (isDragging) dragTarget() else glideTarget(elapsedSeconds)
        if (steering == Offset.Zero && target == Offset.Zero) return Offset.Zero

        val timeConstant = if (target == Offset.Zero) brakeTime else steeringResponse.turnSeconds
        val before = steering
        val decay = exp(-elapsedSeconds / timeConstant)
        steering = target + (before - target) * decay
        // Integrate the easing curve so shorter frames cover the same distance.
        val average = target + (before - target) * ((1f - decay) * timeConstant / elapsedSeconds)
        if (target == Offset.Zero && steering.getDistanceSquared() < stoppedSpeed * stoppedSpeed) {
            steering = Offset.Zero
        }
        return average
    }

    private fun dragTarget(): Offset {
        val distance = displacement.getDistance()
        if (!distance.isFinite() || distance <= deadZone) return Offset.Zero
        val reach = ((distance - deadZone) / (fullSpeedRadius - deadZone)).coerceAtMost(1f)
        val strength = if (steeringResponse != TouchSteering.Standard) {
            reach * (0.88f + 0.12f * reach)
        } else {
            reach * (0.70f + 0.30f * reach)
        }
        return displacement / distance * strength
    }

    private fun glideTarget(elapsedSeconds: Float): Offset {
        if (glideSeconds <= 0f) return Offset.Zero
        val used = minOf(elapsedSeconds, glideSeconds)
        val after = glideSeconds - used
        val strength = (glideSeconds + after) / (2f * glideDuration) * (used / elapsedSeconds)
        glideSeconds = after
        return glide * strength
    }

    private companion object {
        const val brakeTime = 0.022f
        const val stoppedSpeed = 0.02f
        const val glideDuration = 0.23f
    }
}
