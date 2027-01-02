package com.stefan.floridaclassic

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.LocalSystemTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.SystemTheme
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import com.stefan.floridaclassic.game.input.TouchState
import com.stefan.floridaclassic.game.state.ArenaState
import com.stefan.floridaclassic.game.model.FieldSize
import com.stefan.floridaclassic.game.model.FieldVector
import com.stefan.floridaclassic.ui.arena.toArenaUiState
import com.stefan.floridaclassic.ui.arena.Arena
import com.stefan.floridaclassic.ui.arena.ArenaUiState.PlayerUi
import com.stefan.floridaclassic.ui.theme.GameColors
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import com.stefan.floridaclassic.game.rendering.drawDefender
import com.stefan.floridaclassic.game.rendering.drawFootballField
import com.stefan.floridaclassic.game.rendering.footballFieldLettering
import java.io.File
import java.util.prefs.Preferences
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Image
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Renders desktop Compose frames to verify that the real app scrolls yard lines.
 * Saves desktop-sized field previews for inspecting numbering and end-zone art.
 *
 * @author Stefan Bayne
 * @since 2026-11-27
 */
class FieldRenderingTest {
    private val reports = File("build/reports/field-camera").apply { mkdirs() }

    private val preferences = Preferences.userRoot().node("com/stefan/floridaclassic")

    @BeforeTest
    fun resetMenuPreferences() {
        preferences.put("playbook_seen", "true")
        preferences.remove("touch_steering")
    }

    @Test
    fun opensWithLaunchArtworkThenOffersPracticeOnceAndRestoresSettings() {
        preferences.remove("playbook_seen")
        fun withLaunch(check: (ImageComposeScene, () -> Image) -> Unit) {
            val scene = ImageComposeScene(width = 390, height = 800) { App() }
            try {
                var frame = 0L
                fun renderFrame() = scene.render(frame++ * 16_666_667L)
                renderFrame().use { save(it, "portrait-launch-splash.png") }
                assertTrue(scene.nodes().none { node ->
                    node.config.getOrNull(SemanticsProperties.Text)?.any { it.text == "Start practice" } == true ||
                        node.config.getOrNull(SemanticsProperties.ContentDescription)?.contains("Settings") == true
                })
                repeat(90) { renderFrame().close() }
                check(scene, ::renderFrame)
            } finally {
                scene.close()
            }
        }

        withLaunch { scene, renderFrame ->
            renderFrame().use { save(it, "portrait-launch-intro.png") }
            scene.pressButton("Start practice")
            repeat(4) { renderFrame().close() }
            scene.pressButton("Skip intro")
            repeat(4) { renderFrame().close() }
            scene.pressButton("Settings")
            repeat(4) { renderFrame().close() }
            scene.pressButton("Fixed thumbstick")
            renderFrame().use { save(it, "portrait-settings.png") }
        }
        withLaunch { scene, renderFrame ->
            scene.pressButton("Settings")
            repeat(4) { renderFrame().close() }
            assertEquals(true, scene.findButton("Fixed thumbstick").config[SemanticsProperties.Selected])
            scene.pressButton("Close settings")
            repeat(4) { renderFrame().close() }
            scene.pressButton("How to play")
            repeat(4) { renderFrame().close() }
            scene.findButton("Close")
            scene.findButton("Start practice")
        }
    }

    @Test
    fun settingsPausesTheDriveAndTheSoundChoiceSurvivesALaunch() {
        val key = "sound_effects_enabled"
        preferences.remove(key)
        try {
            val scene = ImageComposeScene(width = 360, height = 720) {
                App(enableSoundEffects = true)
            }
            try {
                var frame = 0L
                fun renderFrames(count: Int) = repeat(count) {
                    scene.render(frame++ * 16_666_667L).close()
                }
                fun hasText(text: String) = scene.nodes().any { node ->
                    node.config.getOrNull(SemanticsProperties.Text)?.any { it.text == text } == true
                }
                renderFrames(90)
                assertEquals(ToggleableState.On, scene.findButton("Mute game audio").config[SemanticsProperties.ToggleableState])
                scene.pressButton("Mute game audio")
                renderFrames(2)
                assertEquals(ToggleableState.Off, scene.findButton("Unmute game audio").config[SemanticsProperties.ToggleableState])
                scene.pressButton("Redzone")
                renderFrames(4)
                scene.pressButton("Start challenge")
                renderFrames(8)
                scene.pressButton("Settings")
                renderFrames(240)
                assertEquals(ToggleableState.Off, scene.findButton("Unmute game audio").config[SemanticsProperties.ToggleableState])
                assertFalse(hasText("Music"))
                scene.pressButton("Close settings")
                renderFrames(8)
                assertTrue(hasText("Snap in 2s"))
                scene.pressButton("Settings")
                renderFrames(4)
                scene.pressButton("Leave match")
                renderFrames(8)
                scene.findButton("Kickoff")
                scene.findButton("Redzone")
                assertFalse(hasText("Snap in 2s"))
            } finally {
                scene.close()
            }
            val reopened = ImageComposeScene(width = 360, height = 720) { App(enableSoundEffects = true) }
            try {
                repeat(90) { frame -> reopened.render(frame * 16_666_667L).close() }
                assertEquals(ToggleableState.Off, reopened.findButton("Unmute game audio").config[SemanticsProperties.ToggleableState])
            } finally {
                reopened.close()
            }
        } finally {
            preferences.remove(key)
        }
    }

    private fun save(image: Image, name: String) {
        image.encodeToData()?.let { File(reports, name).writeBytes(it.bytes) }
    }

    private fun firstYardLine(image: Image, startY: Int = 30): Int {
        val bitmap = Bitmap.makeFromImage(image)
        return try {
            (startY until 350).first { y -> bitmap.getColor(200, y) == 0xFFCEDFD2.toInt() }
        } finally { bitmap.close() }
    }

    @OptIn(ExperimentalComposeUiApi::class)
    private fun ImageComposeScene.nodes(): Sequence<SemanticsNode> {
        fun SemanticsNode.descendants(): Sequence<SemanticsNode> = sequence {
            yield(this@descendants)
            for (child in children) yieldAll(child.descendants())
        }
        return semanticsOwners.asSequence().flatMap { it.rootSemanticsNode.descendants() }
    }

    private fun ImageComposeScene.findButton(label: String): SemanticsNode {
        val button = nodes().singleOrNull {
            val textMatches = it.config.getOrNull(SemanticsProperties.Text)?.any { text -> text.text == label } == true
            val descriptionMatches = it.config.getOrNull(SemanticsProperties.ContentDescription)?.contains(label) == true
            (textMatches || descriptionMatches) && it.config.getOrNull(SemanticsActions.OnClick) != null
        }
        assertTrue(button != null, "Expected the $label button on the current screen")
        return button
    }

    private fun ImageComposeScene.pressButton(label: String) {
        assertTrue(findButton(label).config[SemanticsActions.OnClick].action?.invoke() == true)
    }

    @Test
    fun buttonsStartNeutralAndKeepTheLastMoveHighlighted() {
        val scene = ImageComposeScene(width = 360, height = 720) { App() }
        try {
            var frame = 0
            fun renderFrame() = scene.render(frame++ * 16_666_667L)
            fun buttonFills() = renderFrame().use { image ->
                Bitmap.makeFromImage(image).use { bitmap ->
                    listOf(35, 150, 265).map { x -> bitmap.getColor(x, 629) }
                }
            }
            repeat(90) { renderFrame().close() }
            scene.pressButton("Kickoff")
            repeat(4) { renderFrame().close() }
            scene.pressButton("Start drive")
            repeat(4) { renderFrame().close() }
            renderFrame().use { save(it, "portrait-drive-start.png") }

            val neutralFills = buttonFills()
            assertEquals(1, neutralFills.distinct().size)
            val orange = GameColors.ospreyIce.toArgb()
            assertTrue(neutralFills.first() != orange)
            scene.pressButton("Juke left")
            repeat(24) { renderFrame().close() }
            assertEquals("Last used, ready", scene.findButton("Juke left").config[SemanticsProperties.StateDescription])
            assertEquals(listOf(orange, neutralFills[1], neutralFills[2]), buttonFills())

            scene.pressButton("Spin")
            repeat(10) { renderFrame().close() }
            assertEquals("Active", scene.findButton("Spin").config[SemanticsProperties.StateDescription])
            assertEquals("Available after the current move", scene.findButton("Juke left").config[SemanticsProperties.StateDescription])
            renderFrame().use { save(it, "portrait-spin.png") }

            repeat(21) { renderFrame().close() }
            val recoveredFills = buttonFills()
            assertEquals("Last used, ready", scene.findButton("Spin").config[SemanticsProperties.StateDescription])
            assertEquals("Ready", scene.findButton("Juke left").config[SemanticsProperties.StateDescription])
            assertEquals(listOf(neutralFills[0], orange, neutralFills[2]), recoveredFills)
        } finally {
            scene.close()
        }

        withKickoffDrive { scene, renderFrame ->
            scene.pressButton("Spin")
            repeat(32) { renderFrame().close() }
            scene.pressButton("Spin")
            repeat(4) { renderFrame().close() }
            assertEquals("Active", scene.findButton("Spin").config[SemanticsProperties.StateDescription])
        }
    }

    @Test
    fun moveButtonActivatesOnTouchDownWithoutRepeatingOnRelease() {
        withKickoffDrive { scene, renderFrame ->
            val center = scene.findButton("Juke left").boundsInRoot.center
            scene.sendPointerEvent(PointerEventType.Press, center, timeMillis = 1000, type = PointerType.Touch)
            repeat(4) { renderFrame().close() }
            assertEquals("Active", scene.findButton("Juke left").config[SemanticsProperties.StateDescription])

            scene.sendPointerEvent(PointerEventType.Release, center, timeMillis = 1100, type = PointerType.Touch)
            repeat(24) { renderFrame().close() }
            assertEquals("Last used, ready", scene.findButton("Juke left").config[SemanticsProperties.StateDescription])
        }
    }

    @Test
    fun aHeldDragKeepsSteeringAndAFlickGlidesBriefly() {
        fun runnerX(image: Image) = Bitmap.makeFromImage(image).use { bitmap ->
            val orangePixels = (547..579).flatMap { y ->
                (84..290).filter { x -> bitmap.getColor(x, y) == GameColors.miamiJersey.toArgb() }
            }
            assertTrue(orangePixels.isNotEmpty(), "Expected the orange runner near the start of the field")
            orangePixels.average()
        }

        withKickoffDrive { scene, renderFrame ->
            val start = renderFrame().use { runnerX(it) }
            val tap = Offset(240f, 350f)
            scene.sendPointerEvent(PointerEventType.Press, tap, timeMillis = 900, type = PointerType.Touch)
            scene.sendPointerEvent(PointerEventType.Release, tap, timeMillis = 920, type = PointerType.Touch)
            repeat(4) { renderFrame().close() }
            assertEquals(start, renderFrame().use { runnerX(it) }, absoluteTolerance = 1.0)

            scene.sendPointerEvent(PointerEventType.Press, Offset(110f, 350f), timeMillis = 1000, type = PointerType.Touch)
            scene.sendPointerEvent(PointerEventType.Move, Offset(148f, 350f), timeMillis = 1200, type = PointerType.Touch)
            val afterDrag = renderFrame().use { runnerX(it) }
            assertTrue(kotlin.math.abs(afterDrag - start) <= 8.0, "The runner should ease into movement")
            repeat(15) { renderFrame().close() }
            val afterHold = renderFrame().use { runnerX(it) }
            assertTrue(afterHold - afterDrag > 12.0, "A held drag should keep moving the runner")

            scene.sendPointerEvent(PointerEventType.Move, Offset(70f, 350f), timeMillis = 1500, type = PointerType.Touch)
            repeat(15) { renderFrame().close() }
            val afterReverse = renderFrame().use { runnerX(it) }
            assertTrue(afterHold - afterReverse > 9.0, "A held drag should steer in the new direction")
            scene.sendPointerEvent(PointerEventType.Release, Offset(70f, 350f), timeMillis = 1600, type = PointerType.Touch)
            repeat(12) { renderFrame().close() }
            val afterBrake = renderFrame().use { runnerX(it) }
            assertTrue(afterReverse - afterBrake in 0.0..7.0, "A slow release should stop promptly")
            repeat(12) { renderFrame().close() }
            assertEquals(afterBrake, renderFrame().use { runnerX(it) }, absoluteTolerance = 1.0)
        }

        // Start the flick on a fresh drive so the defense does not end the gesture check.
        withKickoffDrive { scene, renderFrame ->
            scene.sendPointerEvent(PointerEventType.Press, Offset(110f, 350f), timeMillis = 1700, type = PointerType.Touch)
            scene.sendPointerEvent(PointerEventType.Move, Offset(142f, 350f), timeMillis = 1718, type = PointerType.Touch)
            renderFrame().close()
            scene.sendPointerEvent(PointerEventType.Release, Offset(142f, 350f), timeMillis = 1720, type = PointerType.Touch)

            val atRelease = renderFrame().use { runnerX(it) }
            repeat(30) { renderFrame().close() }
            val afterGlide = renderFrame().use { runnerX(it) }
            assertTrue(afterGlide - atRelease in 19.0..39.0, "Expected a short rightward glide, got ${afterGlide - atRelease} pixels")
        }
    }

    private fun withKickoffDrive(check: (ImageComposeScene, () -> Image) -> Unit) {
        val scene = ImageComposeScene(width = 360, height = 720) { App() }
        var frame = 0
        fun renderFrame() = scene.render(frame++ * 16_666_667L)
        try {
            repeat(90) { renderFrame().close() }
            scene.pressButton("Kickoff")
            repeat(4) { renderFrame().close() }
            scene.pressButton("Start drive")
            repeat(10) { renderFrame().close() }
            check(scene, ::renderFrame)
        } finally {
            scene.close()
        }
    }

    @Test
    fun appFrameClockMovesYardLinesDownward() {
        val scene = ImageComposeScene(width = 960, height = 640) { App(useKeyboardHints = true) }
        try {
            var frame = 0
            fun renderFrame() = scene.render(frame++ * 16_666_667L)
            repeat(190) { renderFrame().close() }
            renderFrame().use { save(it, "landscape-kickoff.png") }
            scene.pressButton("Kickoff")
            repeat(4) { renderFrame().close() }
            renderFrame().use { save(it, "landscape-drive-home.png") }
            scene.pressButton("Start drive")
            repeat(18) { renderFrame().close() }
            val before = renderFrame()
            val firstLine = firstYardLine(before)
            save(before, "scroll-before.png")
            before.close()
            repeat(59) { renderFrame().close() }
            val after = renderFrame()
            // Scrolling can reveal another line above the tracked line.
            val movement = firstYardLine(after, startY = firstLine + 1) - firstLine
            save(after, "scroll-after.png")
            after.close()
            assertTrue(movement in 44..52, "Expected about 48 pixels of scrolling; got $movement")
            repeat(160) { renderFrame().close() }
            scene.findButton("Try again")
        } finally { scene.close() }
    }

    @Test
    fun portraitMatchupStaysInPlaceWhileTheFieldScrolls() {
        val scene = ImageComposeScene(width = 360, height = 720) { App() }
        try {
            var frame = 0
            fun renderFrame() = scene.render(frame++ * 16_666_667L)
            repeat(190) { renderFrame().close() }
            renderFrame().use { save(it, "portrait-kickoff.png") }
            for (button in listOf("How to play", "Home", "How to play")) {
                scene.pressButton(button)
                repeat(4) { renderFrame().close() }
            }
            renderFrame().use { intro ->
                save(intro, "portrait-playbook.png")
                repeat(60) { renderFrame().close() }
                renderFrame().use { moving ->
                    Bitmap.makeFromImage(intro).use { first ->
                        Bitmap.makeFromImage(moving).use { second ->
                            assertTrue((100..395).any { y -> (30..330).any { x -> first.getColor(x, y) != second.getColor(x, y) } })
                            assertTrue((420..700).all { y -> (20..340).all { x -> first.getColor(x, y) == second.getColor(x, y) } })
                        }
                    }
                }
            }
            scene.pressButton("Next")
            repeat(4) { renderFrame().close() }
            fun defenderPixels() = renderFrame().use { image ->
                Bitmap.makeFromImage(image).use { bitmap ->
                    (100..390).flatMap { y -> (30..330).mapNotNull { x ->
                        if (bitmap.getColor(x, y) == GameColors.daytonaHelmet.toArgb()) x to y else null
                    } }
                }
            }
            val startingDefenders = defenderPixels()
            repeat(60) { renderFrame().close() }
            val chasingDefenders = defenderPixels()
            assertTrue(startingDefenders.isNotEmpty() && chasingDefenders.isNotEmpty())
            assertTrue(chasingDefenders.map { it.second }.average() > startingDefenders.map { it.second }.average() + 15)
            renderFrame().use { save(it, "portrait-playbook-chase.png") }
            for (button in listOf("Back", "Next", "Next", "Home", "Kickoff")) {
                scene.pressButton(button)
                repeat(4) { renderFrame().close() }
            }
            assertEquals(true, scene.findButton("Easy").config[SemanticsProperties.Selected])
            renderFrame().use { home ->
                save(home, "portrait-drive-home.png")
                repeat(135) { renderFrame().close() }
                renderFrame().use { pulsing ->
                    Bitmap.makeFromImage(home).use { first ->
                        Bitmap.makeFromImage(pulsing).use { second ->
                            assertTrue((105..240).any { y -> (215..320).any { x -> first.getColor(x, y) != second.getColor(x, y) } },
                                "The Osprey should move while difficulty is idle")
                            val gold = GameColors.boarSilver.toArgb()
                            assertTrue((278..298).any { y ->
                                (195..320).any { x ->
                                    first.getColor(x, y) == gold && second.getColor(x, y) != gold
                                }
                            }, "The Easy defenders should move along the rush preview")
                            assertTrue((320..700).all { y -> (25..335).all { x -> first.getColor(x, y) == second.getColor(x, y) } },
                                "The difficulty controls should stay still while the matchup animates")
                        }
                    }
                }
            }
            val hardChoice = scene.findButton("Hard").boundsInRoot
            val column = Offset(hardChoice.center.x, hardChoice.bottom - 16f)
            scene.sendPointerEvent(PointerEventType.Press, column, timeMillis = 1000, type = PointerType.Touch)
            scene.sendPointerEvent(PointerEventType.Release, column, timeMillis = 1020, type = PointerType.Touch)
            repeat(32) { renderFrame().close() }
            renderFrame().use { hard ->
                save(hard, "portrait-drive-home-hard.png")
                Bitmap.makeFromImage(hard).use { bitmap ->
                    val gold = GameColors.boarSilver.toArgb()
                    for (lane in listOf(278..284, 292..298)) {
                        assertTrue(lane.any { y -> (195..320).any { x -> bitmap.getColor(x, y) == gold } },
                            "Hard should preview a defender in each lane")
                    }
                }
            }
            assertEquals(true, scene.findButton("Hard").config[SemanticsProperties.Selected])
            assertEquals(false, scene.findButton("Easy").config[SemanticsProperties.Selected])
            scene.pressButton("Start drive")
            repeat(18) { renderFrame().close() }
            renderFrame().use { before ->
                save(before, "portrait-drive.png")
                repeat(60) { renderFrame().close() }
                renderFrame().use { after ->
                    Bitmap.makeFromImage(before).use { first ->
                        Bitmap.makeFromImage(after).use { second ->
                            val header = 0 until 40
                            assertTrue(header.any { y -> (10..50).any { x -> first.getColor(x, y) == GameColors.ospreyIce.toArgb() } })
                            assertTrue(header.all { y -> (0 until 360).all { x -> first.getColor(x, y) == second.getColor(x, y) } })
                        }
                    }
                }
            }
        } finally { scene.close() }
    }

    @OptIn(InternalComposeUiApi::class)
    @Test
    fun difficultyFollowsSystemAppearanceAndKeepsSelection() {
        var theme by mutableStateOf(SystemTheme.Light)
        var darkSystemBarIcons: Boolean? = null
        val scene = ImageComposeScene(width = 360, height = 720) {
            CompositionLocalProvider(LocalSystemTheme provides theme) {
                App(onDarkSystemBarIcons = { darkSystemBarIcons = it })
            }
        }
        try {
            var frame = 0
            fun renderFrame() = scene.render(frame++ * 16_666_667L)
            repeat(90) { renderFrame().close() }
            assertEquals(false, darkSystemBarIcons)
            scene.pressButton("Kickoff")
            repeat(4) { renderFrame().close() }
            scene.pressButton("Hard")

            for ((appearance, background, selection) in listOf(
                Triple(SystemTheme.Light, 0xFFDEE5D8.toInt(), 0xFFCDDFC9.toInt()),
                Triple(SystemTheme.Dark, 0xFF07160D.toInt(), 0xFF183524.toInt()),
                Triple(SystemTheme.Light, 0xFFDEE5D8.toInt(), 0xFFCDDFC9.toInt()),
            )) {
                theme = appearance
                repeat(32) { renderFrame().close() }
                assertEquals(appearance == SystemTheme.Light, darkSystemBarIcons)
                val hard = scene.findButton("Hard")
                assertEquals(true, hard.config[SemanticsProperties.Selected])
                renderFrame().use { image ->
                    Bitmap.makeFromImage(image).use { bitmap ->
                        assertEquals(background, bitmap.getColor(2, 2))
                        val row = hard.boundsInRoot
                        assertEquals(selection, bitmap.getColor(row.left.toInt() + 7, row.center.y.toInt()))
                    }
                    save(image, "portrait-drive-home-${appearance.name.lowercase()}.png")
                }
            }
        } finally {
            scene.close()
        }
    }

    @Test
    fun largeTextKeepsDifficultyAndStartDriveReachable() {
        val scene = ImageComposeScene(width = 320, height = 560, density = Density(1f, fontScale = 2f)) { App() }
        try {
            var frame = 0
            fun renderFrame() = scene.render(frame++ * 16_666_667L)
            repeat(90) { renderFrame().close() }
            scene.pressButton("Kickoff")
            repeat(6) { renderFrame().close() }

            val scrollBy = scene.nodes().firstNotNullOf {
                it.config.getOrNull(SemanticsActions.ScrollBy)?.action
            }
            assertTrue(scrollBy(0f, 900f))
            repeat(45) { renderFrame().close() }

            val choice = scene.findButton("Hard")
            assertTrue(choice.boundsInRoot.height >= 48f)
            scene.pressButton("Hard")
            repeat(12) { renderFrame().close() }
            assertEquals(true, scene.findButton("Hard").config[SemanticsProperties.Selected])
            assertTrue(scrollBy(0f, 900f))
            repeat(45) { renderFrame().close() }
            assertTrue(scene.findButton("Start drive").boundsInRoot.height >= 48f)
            renderFrame().use { save(it, "portrait-drive-home-large-text.png") }
        } finally {
            scene.close()
        }
    }

    @Test
    fun eachDifficultyStartsTheSelectedDriveAndKeepsItOnRetry() {
        for (difficulty in listOf("Easy", "Medium", "Hard", "Extreme")) {
            val scene = ImageComposeScene(width = 360, height = 720) { App() }
            try {
                var frame = 0
                fun renderFrame() = scene.render(frame++ * 16_666_667L)
                fun assertDrive() {
                    val labels = scene.nodes().flatMap { node ->
                        node.config.getOrNull(SemanticsProperties.Text).orEmpty().asSequence()
                    }.map { it.text }.toSet()
                    assertTrue(difficulty in labels)
                    assertTrue(labels.none { it.endsWith(" DEFENDERS") })
                }

                repeat(90) { renderFrame().close() }
                scene.pressButton("Kickoff")
                repeat(4) { renderFrame().close() }
                scene.pressButton(difficulty)
                repeat(4) { renderFrame().close() }
                scene.pressButton("Start drive")
                repeat(4) { renderFrame().close() }
                assertDrive()

                val anchor = Offset(180f, 410f)
                val steerLeft = anchor - Offset(90f, 0f)
                val steerUpfield = anchor - Offset(0f, 80f)
                scene.sendPointerEvent(PointerEventType.Press, anchor, timeMillis = 1000, type = PointerType.Touch)
                scene.sendPointerEvent(PointerEventType.Move, steerLeft, timeMillis = 1200, type = PointerType.Touch)
                repeat(22) { renderFrame().close() }
                scene.sendPointerEvent(PointerEventType.Move, steerUpfield, timeMillis = 1550, type = PointerType.Touch)
                repeat(210) { renderFrame().close() }
                scene.sendPointerEvent(PointerEventType.Release, steerUpfield, timeMillis = 5050, type = PointerType.Touch)
                if (difficulty == "Hard") renderFrame().use { save(it, "portrait-drive-result.png") }
                scene.pressButton("Try again")
                repeat(4) { renderFrame().close() }
                assertDrive()
            } finally {
                scene.close()
            }
        }
    }

    @Test
    fun redZoneOpensTheDifficultyPickerBeforeStartingTheChallenge() {
        val scene = ImageComposeScene(width = 390, height = 800) { App() }
        try {
            var frame = 0L
            fun renderFrames(count: Int) = repeat(count) {
                scene.render(frame++ * 16_666_667L).close()
            }
            fun hasText(text: String) = scene.nodes().any { node ->
                node.config.getOrNull(SemanticsProperties.Text)?.any { it.text == text } == true
            }

            renderFrames(90)
            val kickoff = scene.findButton("Kickoff").boundsInRoot
            val redZone = scene.findButton("Redzone").boundsInRoot
            assertEquals(kickoff.top, redZone.top)
            assertTrue(kickoff.right < redZone.left)
            scene.pressButton("Redzone")
            renderFrames(5)
            scene.pressButton("Extreme")
            renderFrames(5)
            assertEquals(true, scene.findButton("Extreme").config[SemanticsProperties.Selected])
            scene.pressButton("Start challenge")
            renderFrames(10)
            assertTrue(hasText("Extreme"))
            assertTrue(hasText("Attempt 1 of 3"))
            assertTrue(hasText("Snap in 2s"))
            assertTrue(scene.nodes().none { node ->
                node.config.getOrNull(SemanticsProperties.Text)?.any { it.text.endsWith(" DEFENDERS") } == true
            })
            assertTrue(scene.nodes().any { node ->
                node.config.getOrNull(SemanticsProperties.ContentDescription)?.contains("35 yards to goal") == true
            })
            renderFrames(60)
            assertTrue(hasText("Snap in 1s"))
            renderFrames(60)
            assertTrue(!hasText("Snap in 1s"))
        } finally {
            scene.close()
        }
    }

    @Test
    fun rushingDefendersWidenAndTurnTowardTheRunnerOnlyWhilePassing() {
        val scene = ImageComposeScene(width = 200, height = 300) {
            Canvas(Modifier.fillMaxSize()) {
                drawDefender(PlayerUi(Offset(100f, 44f), 22f))
                drawDefender(PlayerUi(Offset(100f, 112f), 22f), Offset(340f, 112f), rushesDownfield = true)
                drawDefender(PlayerUi(Offset(100f, 180f), 22f), Offset(150f, 180f), rushesDownfield = true)
                drawDefender(PlayerUi(Offset(100f, 248f), 22f), Offset(150f, 168f), rushesDownfield = true)
            }
        }
        try {
            scene.render(0).use { rendered ->
                save(rendered, "defender-passing-poses.png")
                Bitmap.makeFromImage(rendered).use { bitmap ->
                    fun matchingColumns(centerY: Int, color: Int): List<Int> =
                        (centerY - 30..centerY + 30).flatMap { y ->
                            (60..140).filter { x -> bitmap.getColor(x, y) == color }
                        }

                    fun jerseyWidth(y: Int): Int {
                        val columns = matchingColumns(y, GameColors.daytonaJersey.toArgb())
                        return columns.max() - columns.min()
                    }

                    fun helmetCenter(y: Int): Double = matchingColumns(y, GameColors.daytonaHelmet.toArgb()).average()

                    assertTrue(jerseyWidth(112) > jerseyWidth(44))
                    assertTrue(helmetCenter(180) > helmetCenter(112) + 3)
                    assertEquals(helmetCenter(112), helmetCenter(248), absoluteTolerance = 0.5)
                }
            }
        } finally {
            scene.close()
        }
    }

    @Test
    fun addedDefendersRenderWhenTheyEnterTheViewport() {
        val state = ArenaState(18f)
        var frame by mutableStateOf(state.toArenaUiState())
        val touchState = TouchState()
        val scene = ImageComposeScene(width = 960, height = 640) {
            Arena(
                state = frame,
                touchState = touchState,
                onRestart = {
                    state.restart()
                    frame = state.toArenaUiState()
                },
                onArenaSizeChanged = { size ->
                    state.resize(FieldSize(size.width, size.height))
                    frame = state.toArenaUiState()
                },
            )
        }
        try {
            scene.render(0).close()
            state.update(FieldVector.Zero, 0f, 0f, 1f, scrollSpeed = state.camera.maxOffset)
            val targetY = state.camera.endZoneHeight + state.camera.playingHeight * 0.2f + 18f
            state.movePlayerTo(FieldVector(100f, targetY))
            assertEquals(6, state.defenders.size)
            repeat(10) { state.update(FieldVector.Zero, 0f, 140f, 0.05f) }
            frame = state.toArenaUiState()
            scene.render(16_666_667L).use { rendered ->
                save(rendered, "defender-pressure.png")
                Bitmap.makeFromImage(rendered).use { bitmap ->
                    state.defenders.drop(1).forEach { defender ->
                        val center = state.camera.worldToScreen(defender.position) + FieldVector(6f, 45f)
                        val left = (center.x.toInt() - 20).coerceAtLeast(0)
                        val top = (center.y.toInt() - 20).coerceAtLeast(0)
                        assertTrue((top..top + 40).any { y -> (left..left + 40).any { x ->
                            bitmap.getColor(x, y) == GameColors.daytonaHelmet.toArgb()
                        } }, "Expected a gold helmet around $center")
                    }
                }
            }
        } finally { scene.close() }
    }

    @Test
    fun skippingOffscreenHashesKeepsTheSamePixels() {
        fun renderField(cameraOffset: Float, visibleTop: Float?): ByteArray {
            val scene = ImageComposeScene(width = 420, height = 720) {
                val text = rememberTextMeasurer()
                val fieldLettering = footballFieldLettering()
                Canvas(Modifier.fillMaxSize()) {
                    translate(top = -cameraOffset) {
                        drawFootballField(Size(size.width, size.height * 3f), size.height * 0.12f, text, fieldLettering, visibleTop)
                    }
                }
            }
            return try {
                scene.render(0).use { image -> image.encodeToData()!!.use { it.bytes } }
            } finally {
                scene.close()
            }
        }

        for (cameraOffset in listOf(0f, 514.375f, 1440f)) {
            val fullField = renderField(cameraOffset, visibleTop = null)
            val visibleField = renderField(cameraOffset, visibleTop = cameraOffset)
            assertTrue(fullField.contentEquals(visibleField), "Expected identical turf at offset $cameraOffset")
        }
    }

    @Test
    fun farEndZoneRendersGoalpostsAndLettering() {
        val scene = ImageComposeScene(width = 960, height = 640) {
            val textMeasurer = rememberTextMeasurer()
            val fieldLettering = footballFieldLettering()
            Canvas(Modifier.fillMaxSize()) {
                drawFootballField(Size(size.width, size.height * 3f), size.height * 0.12f, textMeasurer, fieldLettering)
            }
        }
        try {
            val image = scene.render(0)
            save(image, "ospreys-end-zone.png")
            val bitmap = Bitmap.makeFromImage(image)
            try {
                assertTrue((5..40).any { y -> bitmap.getColor(444, y) == GameColors.boarSilver.toArgb() })
                assertTrue((45..70).any { y -> (410..550).any { x -> bitmap.getColor(x, y) == 0xFF07160D.toInt() } })
                assertEquals(0xFFFBF0D7.toInt(), bitmap.getColor(480, 77))
            } finally { bitmap.close(); image.close() }
        } finally { scene.close() }
    }
}
