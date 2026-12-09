package com.stefan.floridaclassic.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.stefan.floridaclassic.resources.Res
import com.stefan.floridaclassic.resources.close_settings
import com.stefan.floridaclassic.resources.mute_game_audio
import com.stefan.floridaclassic.resources.settings
import com.stefan.floridaclassic.resources.unmute_game_audio
import com.stefan.floridaclassic.ui.sound.LocalSoundEffectsControl
import org.jetbrains.compose.resources.stringResource

/**
 * Renders the same sound and settings controls in the menus and above the field. The app owns
 * the settings panel, and the sound controller saves the mute choice.
 *
 * @author Stefan Bayne
 * @since 2026-12-09
 */
@Composable
internal fun GameControls(ink: Color, modifier: Modifier = Modifier, inMatch: Boolean = false) {
    val audio = LocalSoundEffectsControl.current
    val settings = LocalGameSettings.current
    if (audio == null && settings == null) return

    Row(modifier, horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
        if (audio != null && !inMatch) {
            val label = stringResource(if (audio.enabled) Res.string.mute_game_audio else Res.string.unmute_game_audio)
            GameControl(
                label,
                Modifier.toggleable(value = audio.enabled, role = Role.Switch, onValueChange = audio::setEffectsEnabled),
            ) { drawSpeaker(ink, enabled = audio.enabled) }
        }
        if (settings != null) {
            val label = stringResource(if (settings.open) Res.string.close_settings else Res.string.settings)
            GameControl(label, Modifier.clickable(role = Role.Button, onClick = settings.toggle)) {
                when {
                    settings.open -> drawClose(ink)
                    inMatch -> drawMore(ink)
                    else -> drawSettings(ink)
                }
            }
        }
    }
}

internal data class GameSettingsAction(val open: Boolean, val toggle: () -> Unit)

internal val LocalGameSettings = staticCompositionLocalOf<GameSettingsAction?> { null }

@Composable
private fun GameControl(label: String, action: Modifier, drawIcon: DrawScope.() -> Unit) {
    Box(
        Modifier.size(48.dp).clip(RoundedCornerShape(10.dp))
            .then(action).semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(24.dp), onDraw = drawIcon)
    }
}

private fun DrawScope.drawSpeaker(color: Color, enabled: Boolean) {
    val unit = size.width / 24f
    val speaker = Path().apply {
        moveTo(3f * unit, 9f * unit)
        lineTo(7f * unit, 9f * unit)
        lineTo(12f * unit, 5f * unit)
        lineTo(12f * unit, 19f * unit)
        lineTo(7f * unit, 15f * unit)
        lineTo(3f * unit, 15f * unit)
        close()
    }
    drawPath(speaker, color)
    val stroke = 1.8f * unit
    if (enabled) {
        drawArc(color, -48f, 96f, false, Offset(7f * unit, 7.5f * unit), Size(9f * unit, 9f * unit),
            style = Stroke(stroke, cap = StrokeCap.Round))
        drawArc(color, -48f, 96f, false, Offset(3.5f * unit, 4f * unit), Size(16f * unit, 16f * unit),
            style = Stroke(stroke, cap = StrokeCap.Round))
    } else {
        drawLine(color, Offset(15f * unit, 9f * unit), Offset(21f * unit, 15f * unit), stroke, StrokeCap.Round)
        drawLine(color, Offset(21f * unit, 9f * unit), Offset(15f * unit, 15f * unit), stroke, StrokeCap.Round)
    }
}

private fun DrawScope.drawSettings(color: Color) {
    val unit = size.width / 24f
    drawCircle(color, radius = 6.4f * unit, style = Stroke(2.5f * unit))
    repeat(8) { index ->
        rotate(45f * index) {
            drawLine(color, Offset(12f * unit, 2.5f * unit), Offset(12f * unit, 5.2f * unit), 2.7f * unit, StrokeCap.Round)
        }
    }
}

private fun DrawScope.drawMore(color: Color) {
    val spacing = size.width / 4f
    for (position in -1..1) {
        drawCircle(color, radius = 2.dp.toPx(), center = center + Offset(position * spacing, 0f))
    }
}

private fun DrawScope.drawClose(color: Color) {
    val unit = size.width / 24f
    drawLine(color, Offset(6f * unit, 6f * unit), Offset(18f * unit, 18f * unit), 2f * unit, StrokeCap.Round)
    drawLine(color, Offset(18f * unit, 6f * unit), Offset(6f * unit, 18f * unit), 2f * unit, StrokeCap.Round)
}
