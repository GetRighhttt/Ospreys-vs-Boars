package com.stefan.floridaclassic.game.state

import com.stefan.floridaclassic.game.model.FieldVector
import com.stefan.floridaclassic.game.model.FieldSize

/**
 * Views a taller field through a screen-sized viewport.
 *
 * The offset is the world y-coordinate at the top of the viewport. Decreasing
 * it reveals the far end: screenY = worldY - offsetY. Speed is pixels per second.
 *
 * @author Stefan Bayne
 * @since 2026-11-27
 */
class FieldCamera(
    private val fieldScreens: Float = 3f,
    private val extraEndZoneYards: Float = 0f,
    private val startingYardsToGoal: Float? = null,
) {
    var viewport = FieldSize.Zero
        private set
    var offsetY = 0f
        private set
    private val baseEndZoneHeight: Float get() = viewport.height * 0.12f
    val fieldSize: FieldSize get() = FieldSize(viewport.width, viewport.height * fieldScreens + 2f * extraEndZoneHeight)
    val maxOffset: Float get() = fieldSize.height - viewport.height
    val playingHeight: Float get() = playingHeightFor(fieldScreens)
    internal fun playingHeightFor(screens: Float): Float = viewport.height * screens - 2f * baseEndZoneHeight
    private val extraEndZoneHeight: Float get() = playingHeight * extraEndZoneYards / 100f
    val endZoneHeight: Float get() = baseEndZoneHeight + extraEndZoneHeight

    /** Convert a yard line back to world y for rules such as the start of pursuit. */
    fun worldYAtYardsToGoal(yards: Float): Float = endZoneHeight + playingHeight * yards / 100f

    /**
     * Keep the same fraction of camera travel remaining after a resize.
     * For example, halfway through a 1200-pixel range becomes halfway through a
     * 1600-pixel range. The initial measurement uses the starting end.
     */
    fun resize(bounds: FieldSize) {
        val fraction = if (maxOffset > 0f) offsetY / maxOffset else null
        viewport = bounds
        offsetY = fraction?.let { maxOffset * it } ?: startingOffset
    }

    /**
     * Returns actual camera travel in pixels for this frame.
     * Near zero, the camera may have less distance left than speed * elapsedSeconds.
     * The runner uses this clamped travel so both stop advancing together.
     */
    fun advance(speed: Float, elapsedSeconds: Float): Float {
        val previous = offsetY
        offsetY = (offsetY - speed * elapsedSeconds).coerceIn(0f, maxOffset)
        return previous - offsetY
    }

    /**
     * Map a world-space leading edge to the 100 yards between the goal lines.
     * The HUD uses this distance. Defender thresholds use the same field dimensions. End zones sit
     * outside that distance. An unmeasured field reports the full 100 yards.
     */
    fun yardsToGoal(leadingEdge: Float): Float {
        if (playingHeight <= 0f) return 100f
        return ((leadingEdge - endZoneHeight) / playingHeight).coerceIn(0f, 1f) * 100f
    }

    private val startingOffset: Float
        get() = startingYardsToGoal?.let {
            (worldYAtYardsToGoal(it) - viewport.height * 0.8f).coerceIn(0f, maxOffset)
        } ?: maxOffset

    /** Reveal more turf as the runner advances without scrolling backward on a retreat. */
    internal fun follow(leadingEdge: Float) {
        offsetY = minOf(offsetY, (leadingEdge - viewport.height * 0.6f).coerceAtLeast(0f))
    }

    fun reset() {
        offsetY = startingOffset
    }

    /**
     * A world point at y = 1400 appears at screen y = 200 when offsetY is 1200.
     */
    fun worldToScreen(position: FieldVector): FieldVector = position - FieldVector(0f, offsetY)
    /**
     * Reverse the camera translation for input measured inside the visible canvas.
     */
    fun screenToWorld(position: FieldVector): FieldVector = position + FieldVector(0f, offsetY)
}
