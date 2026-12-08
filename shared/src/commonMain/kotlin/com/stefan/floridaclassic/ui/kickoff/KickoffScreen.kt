package com.stefan.floridaclassic.ui.kickoff

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stefan.floridaclassic.resources.Res
import com.stefan.floridaclassic.resources.stadium_tunnel
import com.stefan.floridaclassic.ui.music.GameMusicToggle
import com.stefan.floridaclassic.ui.theme.GameColors
import com.stefan.floridaclassic.ui.theme.GameTypography
import org.jetbrains.compose.resources.painterResource
import com.stefan.floridaclassic.resources.how_to_play
import com.stefan.floridaclassic.resources.kickoff
import com.stefan.floridaclassic.resources.privacy_policy
import com.stefan.floridaclassic.resources.redzone
import com.stefan.floridaclassic.resources.team_daytona
import com.stefan.floridaclassic.resources.team_miami
import com.stefan.floridaclassic.resources.versus_compact
import org.jetbrains.compose.resources.stringResource
import com.stefan.floridaclassic.resources.title_wordmark

/**
 * Gives the player a place to choose a mode or open the playbook.
 * The artwork pulls back to its fitted size on a graphics layer while the
 * title and buttons stay in place.
 */
@Composable
internal fun KickoffScreen(onKickoff: () -> Unit, onRedZone: () -> Unit, onPlaybook: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    val tunnelScale = remember { Animatable(1.16f) }
    LaunchedEffect(Unit) {
        tunnelScale.playTunnelEntrance()
    }
    val shadow = GameColors.background
    val wordmark = stringResource(Res.string.title_wordmark)
    val accentStart = wordmark.indexOf('\n') + 1

    BoxWithConstraints(Modifier.fillMaxSize().background(shadow).clipToBounds()) {
        val wide = maxWidth >= 600.dp && maxWidth > maxHeight
        val shortLandscape = wide && maxHeight < 500.dp
        val titleSize = when {
            wide && maxWidth >= 900.dp -> 68.sp
            wide -> 60.sp
            maxWidth < 350.dp -> 46.sp
            else -> 54.sp
        }
        Image(
            painter = painterResource(Res.drawable.stadium_tunnel),
            contentDescription = null,
            modifier = Modifier.align(Alignment.TopEnd)
                .fillMaxWidth(when {
                    shortLandscape -> 0.48f
                    wide -> 0.68f
                    else -> 1f
                }).fillMaxHeight()
                .clipToBounds().graphicsLayer {
                    scaleX = tunnelScale.value
                    scaleY = tunnelScale.value
                    transformOrigin = TransformOrigin(if (wide) 1f else 0.5f, 0f)
                },
            contentScale = if (shortLandscape) ContentScale.Crop else ContentScale.Fit,
            alignment = if (wide) Alignment.CenterEnd else Alignment.TopCenter,
        )
        Box(Modifier.matchParentSize().background(
            if (shortLandscape) Brush.horizontalGradient(
                0.52f to shadow, 0.59f to shadow.copy(alpha = 0.56f), 0.71f to Color.Transparent,
            ) else if (wide) Brush.horizontalGradient(
                0.24f to shadow, 0.49f to shadow.copy(alpha = 0.74f),
                0.70f to Color.Transparent,
            ) else Brush.verticalGradient(
                0.35f to Color.Transparent, 0.61f to shadow.copy(alpha = 0.88f),
                0.78f to shadow,
            ),
        ))
        Column(
            modifier = Modifier.align(if (wide) Alignment.CenterStart else Alignment.BottomStart)
                .safeDrawingPadding().widthIn(max = 460.dp).fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = if (wide) 38.dp else 24.dp, vertical = if (wide) 18.dp else 26.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText(stringResource(Res.string.team_miami), Modifier.background(GameColors.arenaSurface).padding(horizontal = 8.dp, vertical = 4.dp),
                    style = TextStyle(color = GameColors.cream, fontWeight = FontWeight.Black, fontSize = 13.sp))
                BasicText(stringResource(Res.string.versus_compact), style = TextStyle(color = GameColors.cream, fontWeight = FontWeight.Bold, fontSize = 12.sp))
                BasicText(stringResource(Res.string.team_daytona), Modifier.background(GameColors.daytonaMaroon).padding(horizontal = 8.dp, vertical = 4.dp),
                    style = TextStyle(color = GameColors.cream, fontWeight = FontWeight.Black, fontSize = 13.sp))
                GameMusicToggle()
            }
            BasicText(
                buildAnnotatedString {
                    append(wordmark)
                    if (accentStart > 0 && accentStart < wordmark.length) {
                        addStyle(SpanStyle(color = GameColors.miamiOrange), accentStart, wordmark.length)
                    }
                },
                modifier = Modifier.semantics { heading() },
                style = TextStyle(
                    color = GameColors.cream, fontSize = titleSize, lineHeight = titleSize * 0.81f,
                    fontWeight = FontWeight.Black, fontStyle = FontStyle.Italic, letterSpacing = (-2).sp,
                ),
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    KickoffButton(stringResource(Res.string.kickoff), onKickoff, Modifier.weight(1f))
                    KickoffButton(stringResource(Res.string.redzone), onRedZone, Modifier.weight(1f), primary = false)
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    HomeLink(stringResource(Res.string.how_to_play), onPlaybook)
                    HomeLink(stringResource(Res.string.privacy_policy)) {
                        uriHandler.openUri("https://github.com/GetRighhttt/Famu-Kotlin-Arena-Game/blob/master/PRIVACY.md")
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeLink(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier.heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            label,
            style = TextStyle(color = GameColors.cream, fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
        )
    }
}

/** Keeps the title and playbook actions the same height for touch and keyboard use. */
@Composable
internal fun KickoffButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, primary: Boolean = true) {
    val shape = RoundedCornerShape(12.dp)
    val surface = if (primary) GameColors.miamiOrange else GameColors.background
    val ink = if (primary) GameColors.background else GameColors.cream
    Box(
        modifier = modifier.clip(shape).background(surface)
            .then(if (primary) Modifier else Modifier.border(1.dp, GameColors.rail, shape))
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 52.dp).padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(label, style = GameTypography.action.copy(color = ink))
    }
}
