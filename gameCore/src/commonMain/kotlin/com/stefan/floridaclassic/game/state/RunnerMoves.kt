package com.stefan.floridaclassic.game.state

import com.stefan.floridaclassic.game.model.ActiveRunnerMove
import com.stefan.floridaclassic.game.model.FieldVector
import com.stefan.floridaclassic.game.model.RunnerMove

/**
 * Tracks a runner move and one queued follow-up. The follow-up starts after
 * the first move's contact window and a short recovery. A second move completes
 * its recovery before another chain can begin.
 *
 * @author Stefan Bayne
 * @since 2026-12-05
 */
internal class RunnerMoves {
    private var now = 0.0
    private var move: RunnerMove? = null
    private var startedAt = 0.0
    private var heading = FieldVector.Zero
    private var pending: RunnerMove? = null
    private var chainCount = 0

    val chainedSpin: Boolean get() = chainCount == 2 && move == RunnerMove.Spin && firstMoveWasJuke

    private var firstMoveWasJuke = false

    val isActive: Boolean get() = move != null

    val active: ActiveRunnerMove?
        get() = move?.let { ActiveRunnerMove(it, ((now - startedAt) / it.duration).toFloat().coerceIn(0f, 1f)) }

    val strike: RunnerMove?
        get() = move?.takeIf { now + epsilon >= startedAt + it.windupSeconds && now + epsilon < startedAt + it.strikeEnd }

    fun tryStart(request: RunnerMove, facing: FieldVector): Boolean {
        val current = move
        if (current == null) {
            chainCount = 1
            firstMoveWasJuke = request != RunnerMove.Spin
            start(request, facing)
            return true
        }
        val transition = current.strikeEnd + chainRecovery
        val elapsed = now - startedAt
        if (chainCount >= 2 || pending != null || elapsed + epsilon < transition - bufferWindow) return false
        if (elapsed + epsilon >= transition) {
            chainCount = 2
            start(request, facing)
        } else {
            pending = request
        }
        return true
    }

    private fun start(request: RunnerMove, facing: FieldVector) {
        move = request
        startedAt = now
        heading = request.heading(facing)
    }

    fun clearPending() {
        pending = null
    }

    /**
     * Subtract the distance already traveled from the distance at the end of
     * this step. Summing these differences gives the same burst at any frame rate.
     */
    fun displacement(steering: FieldVector, speed: Float, seconds: Double, pixelsPerDp: Float): FieldVector {
        val current = strike ?: return steering * (speed * seconds.toFloat())
        val elapsed = now - startedAt - current.windupSeconds
        val from = (elapsed / current.strikeSeconds).coerceIn(0.0, 1.0)
        val to = ((elapsed + seconds) / current.strikeSeconds).coerceIn(0.0, 1.0)
        val fraction = ((1.0 - from) * (1.0 - from) - (1.0 - to) * (1.0 - to)).toFloat()
        val along = steering.x * heading.x + steering.y * heading.y
        val across = steering - heading * along
        val acrossLength = across.getDistance()
        val correction = if (acrossLength > 1f) across / acrossLength else across
        val steeringCarry = if (current == RunnerMove.Spin) 0.2f else 0.5f
        return heading * (fraction * current.travelDp * pixelsPerDp) +
            correction * (steeringCarry * speed * seconds.toFloat())
    }

    /** A long frame still checks the start and end of the contact window. */
    fun untilBoundary(): Double {
        val current = move ?: return Double.POSITIVE_INFINITY
        val elapsed = now - startedAt
        val boundary = when {
            elapsed + epsilon < current.windupSeconds -> current.windupSeconds
            elapsed + epsilon < current.strikeEnd -> current.strikeEnd
            pending != null && elapsed + epsilon < current.strikeEnd + chainRecovery -> current.strikeEnd + chainRecovery
            else -> current.duration
        }
        return (boundary - elapsed).coerceAtLeast(epsilon)
    }

    fun advance(seconds: Double, facing: FieldVector) {
        now += seconds
        val current = move ?: return
        val queued = pending
        if (queued != null && now + epsilon >= startedAt + current.strikeEnd + chainRecovery) {
            pending = null
            chainCount = 2
            start(queued, facing)
        } else if (now + epsilon >= startedAt + current.duration) {
            move = null
            chainCount = 0
        }
    }

    fun reset() {
        now = 0.0
        move = null
        heading = FieldVector.Zero
        pending = null
        chainCount = 0
    }

    private companion object {
        const val epsilon = 0.000001
        const val chainRecovery = 0.04
        const val bufferWindow = 0.10
    }
}
