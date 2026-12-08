package com.stefan.floridaclassic.ui.arena

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.stefan.floridaclassic.game.input.TouchState
import com.stefan.floridaclassic.game.input.steeringBubbleControls
import com.stefan.floridaclassic.resources.Res
import com.stefan.floridaclassic.resources.steering_joystick
import com.stefan.floridaclassic.ui.theme.GameColors
import org.jetbrains.compose.resources.stringResource

/**
 * Shows the thumbstick's neutral position and tracks the thumb that steers the runner.
 *
 * @author Stefan Bayne
 * @since 2026-12-07
 */
@Composable
internal fun SteeringBubble(state: TouchState, enabled: Boolean, modifier: Modifier = Modifier) {
    val label = stringResource(Res.string.steering_joystick)
    Canvas(
        modifier.size(108.dp)
            .then(if (enabled) Modifier.steeringBubbleControls(state) else Modifier)
            .semantics { contentDescription = label },
    ) {
        val baseRadius = size.minDimension / 2f - 1.dp.toPx()
        val thumbRadius = baseRadius * 0.30f
        val thumb = center + state.bubbleDeflection() * (baseRadius - thumbRadius - 4.dp.toPx())
        val alpha = if (enabled) 1f else 0.45f
        drawCircle(GameColors.arenaSurface.copy(alpha = alpha), baseRadius)
        drawCircle(GameColors.fieldLine.copy(alpha = 0.35f * alpha), baseRadius, style = Stroke(1.dp.toPx()))
        drawCircle(GameColors.fieldLine.copy(alpha = 0.15f * alpha), baseRadius * 0.69f, style = Stroke(1.dp.toPx()))
        drawCircle(GameColors.miamiOrange.copy(alpha = alpha), thumbRadius, thumb)
        drawCircle(GameColors.cream.copy(alpha = 0.53f * alpha), thumbRadius, thumb, style = Stroke(1.dp.toPx()))
    }
}
