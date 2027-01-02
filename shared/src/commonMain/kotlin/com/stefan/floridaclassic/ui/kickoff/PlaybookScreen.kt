package com.stefan.floridaclassic.ui.kickoff

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stefan.floridaclassic.ui.arena.ArenaUiState.PlayerUi
import com.stefan.floridaclassic.game.rendering.drawDefender
import com.stefan.floridaclassic.game.rendering.drawPlayer
import com.stefan.floridaclassic.game.input.LocalTouchSteering
import com.stefan.floridaclassic.game.input.TouchSteering
import com.stefan.floridaclassic.ui.theme.GameColors
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.sin
import com.stefan.floridaclassic.resources.Res
import com.stefan.floridaclassic.resources.back
import com.stefan.floridaclassic.resources.close
import com.stefan.floridaclassic.resources.next
import com.stefan.floridaclassic.resources.playbook_defense
import com.stefan.floridaclassic.resources.playbook_defense_instructions
import com.stefan.floridaclassic.resources.playbook_goal
import com.stefan.floridaclassic.resources.playbook_goal_instructions
import com.stefan.floridaclassic.resources.playbook_progress
import com.stefan.floridaclassic.resources.playbook_runner
import com.stefan.floridaclassic.resources.playbook_runner_keyboard
import com.stefan.floridaclassic.resources.playbook_runner_joystick
import com.stefan.floridaclassic.resources.playbook_runner_touch
import com.stefan.floridaclassic.resources.playbook_runner_floating
import com.stefan.floridaclassic.resources.skip_intro
import com.stefan.floridaclassic.resources.start_practice
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Shows the movement, defense, and scoring lessons. Back returns to the previous lesson or exits to
 * the screen that opened the playbook.
 *
 * @author Stefan Bayne
 * @since 2026-12-05
 */
private enum class PlaybookPage(val title: StringResource) {
    Runner(Res.string.playbook_runner),
    Defense(Res.string.playbook_defense),
    Goal(Res.string.playbook_goal),
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun PlaybookScreen(
    useKeyboardHints: Boolean,
    firstLaunch: Boolean,
    returnLabel: StringResource,
    onExit: () -> Unit,
    onPractice: () -> Unit,
) {
    var index by rememberSaveable { mutableIntStateOf(0) }
    val pages = PlaybookPage.entries
    val page = pages[index]
    val goBack: () -> Unit = { if (index > 0) index-- else onExit() }
    BackHandler(onBack = goBack)

    BoxWithConstraints(
        Modifier.fillMaxSize().background(GameColors.background).safeDrawingPadding(),
    ) {
        val landscape = maxWidth > maxHeight && maxWidth >= 520.dp
        val diagramHeight = maxHeight * 0.47f
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText(
                    stringResource(Res.string.playbook_progress, index + 1, pages.size),
                    style = TextStyle(color = GameColors.cream, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
                )
                KickoffButton(stringResource(if (firstLaunch) Res.string.skip_intro else Res.string.close), onExit, primary = false)
            }
            Row(Modifier.fillMaxWidth().height(4.dp).background(GameColors.rail)) {
                repeat(pages.size) { step ->
                    Spacer(Modifier.weight(1f).fillMaxHeight().background(
                        if (step <= index) GameColors.ospreyIce else GameColors.rail,
                    ))
                    if (step < pages.lastIndex) Spacer(Modifier.width(3.dp).fillMaxHeight().background(GameColors.background))
                }
            }
            if (landscape) {
                Row(Modifier.fillMaxWidth().weight(1f)) {
                    PlayDiagram(page, Modifier.weight(1.3f).fillMaxHeight())
                    PageInstructions(page, useKeyboardHints, Modifier.weight(1f).fillMaxHeight())
                }
            } else {
                PlayDiagram(page, Modifier.fillMaxWidth().height(diagramHeight))
                PageInstructions(page, useKeyboardHints, Modifier.fillMaxWidth().weight(1f))
            }
            if (index == 0) {
                KickoffButton(
                    stringResource(Res.string.start_practice),
                    onPractice,
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                )
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (index > 0 || !firstLaunch) {
                    KickoffButton(stringResource(if (index == 0) returnLabel else Res.string.back), goBack, primary = false)
                }
                val nextLabel = if (page == PlaybookPage.Goal) returnLabel else Res.string.next
                KickoffButton(
                    stringResource(nextLabel),
                    { if (page == PlaybookPage.Goal) onExit() else index++ },
                    Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun PageInstructions(page: PlaybookPage, useKeyboardHints: Boolean, modifier: Modifier) {
    val instruction = when (page) {
        PlaybookPage.Runner -> when {
            useKeyboardHints -> Res.string.playbook_runner_keyboard
            LocalTouchSteering.current == TouchSteering.Thumbstick -> Res.string.playbook_runner_joystick
            LocalTouchSteering.current == TouchSteering.Floating -> Res.string.playbook_runner_floating
            else -> Res.string.playbook_runner_touch
        }
        PlaybookPage.Defense -> Res.string.playbook_defense_instructions
        PlaybookPage.Goal -> Res.string.playbook_goal_instructions
    }
    key(page) {
        Column(
            modifier.verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 20.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BasicText(
                stringResource(page.title), modifier = Modifier.semantics { heading() },
                style = TextStyle(color = GameColors.cream, fontSize = 32.sp, fontWeight = FontWeight.Black, fontStyle = FontStyle.Italic),
            )
            BasicText(stringResource(instruction), style = TextStyle(color = GameColors.fieldLine, fontSize = 18.sp, lineHeight = 25.sp))
        }
    }
}

/**
 * Places the uniforms and route in fractions of the diagram's size. The same play
 * fits above the instructions in portrait and beside them in landscape.
 */
@Composable
private fun PlayDiagram(page: PlaybookPage, modifier: Modifier) {
    val progress = remember(page) { Animatable(0f) }
    LaunchedEffect(progress) {
        progress.playDiagramReveal()
    }
    Canvas(modifier.background(GameColors.arenaSurface).clipToBounds()) {
        val band = size.height / 4f
        val chalk = GameColors.fieldLine.copy(alpha = 0.4f)
        for (row in 0 until 4) {
            val y = row * band
            if (row % 2 == 0) drawRect(GameColors.turfBand, Offset(0f, y), Size(size.width, band))
            drawLine(chalk, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
            for (lane in listOf(0.19f, 0.81f)) {
                val mark = Offset(size.width * lane, y + band * 0.5f)
                drawLine(chalk, mark, mark + Offset(8.dp.toPx(), 0f), 1.dp.toPx())
            }
        }

        val goal = page == PlaybookPage.Goal
        val start = Offset(size.width * 0.40f, size.height * 0.77f)
        val finish = Offset(size.width * (if (goal) 0.52f else 0.63f), size.height * (if (goal) 0.15f else 0.2f))
        if (goal) {
            drawRect(GameColors.ospreyNavy, size = Size(size.width, band))
            drawLine(GameColors.ospreyIce, Offset(0f, band), Offset(size.width, band), 3.dp.toPx())
            val x = size.width * 0.72f
            val post = minOf(18.dp.toPx(), band * 0.32f)
            val y = band * 0.65f
            val gold = GameColors.boarSilver
            drawLine(gold, Offset(x - post, y), Offset(x + post, y), 3.dp.toPx())
            for (upright in listOf(x - post, x + post)) {
                drawLine(gold, Offset(upright, y), Offset(upright, y - post), 3.dp.toPx())
            }
            drawLine(gold, Offset(x, y), Offset(x, band), 3.dp.toPx())
        }

        val route = Path().apply {
            moveTo(start.x, start.y)
            cubicTo(start.x, size.height * 0.48f, finish.x, size.height * 0.52f, finish.x, finish.y)
        }
        drawPath(route, GameColors.cream, style = Stroke(
            width = 3.dp.toPx(), cap = StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 7.dp.toPx())),
        ))
        val tip = 7.dp.toPx()
        drawLine(GameColors.cream, finish, finish + Offset(-tip, tip), 3.dp.toPx(), StrokeCap.Round)
        drawLine(GameColors.cream, finish, finish + Offset(tip, tip), 3.dp.toPx(), StrokeCap.Round)
        val radius = minOf(48.dp.toPx(), size.minDimension * 0.16f)
        val measure = PathMeasure().apply { setPath(route, forceClosed = false) }
        val fraction = progress.value
        val distance = measure.length * fraction
        val runner = measure.getPosition(distance)
        val tangent = measure.getTangent(distance)
        val heading = (atan2(tangent.x, -tangent.y) * 180.0 / PI).toFloat()
        val stride = sin(fraction * 14f * PI.toFloat())
        drawCircle(GameColors.ospreyIce, radius * 1.13f, runner, style = Stroke(width = 2.dp.toPx()))
        drawPlayer(PlayerUi(runner, radius), facingDegrees = heading, stride = stride)
        if (page == PlaybookPage.Defense) {
            for ((index, lane) in listOf(0.24f, 0.79f).withIndex()) {
                val approach = lerp(
                    Offset(size.width * lane, size.height * 0.32f),
                    Offset(size.width * lane, size.height * (if (index == 0) 0.61f else 0.44f)),
                    fraction,
                )
                drawDefender(PlayerUi(approach, radius), stride = if (index == 0) stride else -stride)
            }
        }
    }
}
