package com.stefan.floridaclassic.ui.kickoff

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stefan.floridaclassic.game.input.TouchSteering
import com.stefan.floridaclassic.resources.Res
import com.stefan.floridaclassic.resources.about_the_game
import com.stefan.floridaclassic.resources.game_description
import com.stefan.floridaclassic.resources.kickoff
import com.stefan.floridaclassic.resources.kickoff_description
import com.stefan.floridaclassic.resources.leave_match
import com.stefan.floridaclassic.resources.privacy_policy
import com.stefan.floridaclassic.resources.redzone
import com.stefan.floridaclassic.resources.redzone_description
import com.stefan.floridaclassic.resources.settings
import com.stefan.floridaclassic.resources.steering_drag
import com.stefan.floridaclassic.resources.steering_floating
import com.stefan.floridaclassic.resources.steering_thumbstick
import com.stefan.floridaclassic.resources.touch_controls
import com.stefan.floridaclassic.ui.theme.GameColors
import com.stefan.floridaclassic.ui.theme.GameTypography
import org.jetbrains.compose.resources.stringResource

/**
 * Shows the steering settings, game information, and privacy link. Steering choices go
 * back to the caller to be saved.
 *
 * @author Stefan Bayne
 * @since 2026-12-09
 */
@Composable
internal fun SettingsScreen(
    steering: TouchSteering,
    showTouchSettings: Boolean,
    onSteeringChange: (TouchSteering) -> Unit,
    onLeaveMatch: (() -> Unit)? = null,
) {
    val uriHandler = LocalUriHandler.current
    Box(
        Modifier.fillMaxSize().background(GameColors.background).safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            Modifier.widthIn(max = 560.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            BasicText(
                stringResource(Res.string.settings), Modifier.semantics { heading() },
                style = TextStyle(color = GameColors.cream, fontSize = 34.sp, fontWeight = FontWeight.Black),
            )
            if (onLeaveMatch != null) {
                KickoffButton(stringResource(Res.string.leave_match), onLeaveMatch, primary = false)
            }
            if (showTouchSettings) {
                Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingsHeading(stringResource(Res.string.touch_controls))
                    for (option in TouchSteering.entries) {
                        val selected = steering == option
                        val shape = RoundedCornerShape(12.dp)
                        BasicText(
                            stringResource(when (option) {
                                TouchSteering.Thumbstick -> Res.string.steering_thumbstick
                                TouchSteering.Floating -> Res.string.steering_floating
                                TouchSteering.Standard -> Res.string.steering_drag
                            }),
                            Modifier.fillMaxWidth()
                                .border(1.dp, if (selected) GameColors.ospreyIce else GameColors.rail, shape)
                                .selectable(selected, role = Role.RadioButton, onClick = { onSteeringChange(option) })
                                .heightIn(min = 48.dp).padding(horizontal = 16.dp, vertical = 12.dp),
                            style = GameTypography.action.copy(color = if (selected) GameColors.ospreyIce else GameColors.cream),
                        )
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SettingsHeading(stringResource(Res.string.about_the_game))
                SettingsCopy(stringResource(Res.string.game_description))
                SettingsHeading(stringResource(Res.string.kickoff))
                SettingsCopy(stringResource(Res.string.kickoff_description))
                SettingsHeading(stringResource(Res.string.redzone))
                SettingsCopy(stringResource(Res.string.redzone_description))
            }
            KickoffButton(
                stringResource(Res.string.privacy_policy),
                { uriHandler.openUri("https://github.com/GetRighhttt/Famu-Kotlin-Arena-Game/blob/master/PRIVACY.md") },
                primary = false,
            )
        }
    }
}

@Composable
private fun SettingsHeading(title: String) {
    BasicText(
        title, Modifier.semantics { heading() },
        style = GameTypography.action.copy(color = GameColors.cream),
    )
}

@Composable
private fun SettingsCopy(copy: String) {
    BasicText(copy, style = TextStyle(color = GameColors.fieldLine, fontSize = 16.sp, lineHeight = 23.sp))
}
