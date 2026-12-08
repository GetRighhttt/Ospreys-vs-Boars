package com.stefan.floridaclassic.ui.music

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stefan.floridaclassic.resources.Res
import com.stefan.floridaclassic.resources.music
import com.stefan.floridaclassic.ui.theme.GameColors
import com.stefan.floridaclassic.ui.theme.GameTypography
import com.stefan.floridaclassic.ui.theme.LocalGameColors
import org.jetbrains.compose.resources.stringResource

/**
 * Displays the shared music preference as a switch with a visible label.
 *
 * @author Stefan Bayne
 * @since 2026-12-05
 */
@Composable
internal fun GameMusicToggle(modifier: Modifier = Modifier, darkSurface: Boolean = true) {
    val music = LocalGameMusic.current ?: return
    val colors = LocalGameColors.current
    val enabled = music.enabled
    val ink = if (darkSurface) GameColors.cream else colors.text
    val outline = if (darkSurface) GameColors.rail else colors.outline
    val track = if (enabled) {
        if (darkSurface) GameColors.miamiOrange else colors.selection
    } else {
        if (darkSurface) GameColors.rail else colors.secondaryText
    }
    val thumb = if (enabled && (darkSurface || colors.isDark)) GameColors.background else GameColors.cream
    val shape = RoundedCornerShape(10.dp)

    Row(
        modifier = modifier.heightIn(min = 48.dp).clip(shape)
            .background(if (darkSurface) GameColors.background else colors.surface)
            .border(1.dp, outline, shape)
            .toggleable(value = enabled, role = Role.Switch, onValueChange = music::setMusicEnabled)
            .padding(horizontal = 9.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(
            stringResource(Res.string.music),
            style = GameTypography.action.copy(color = ink, fontSize = 12.sp),
        )
        Canvas(Modifier.size(22.dp, 14.dp)) {
            val radius = size.height / 2f
            drawRoundRect(track, cornerRadius = CornerRadius(radius))
            val thumbX = if (enabled) size.width - radius else radius
            drawCircle(thumb, radius * 0.64f, center = Offset(thumbX, radius))
        }
    }
}
