package com.stefan.floridaclassic

import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.stefan.floridaclassic.resources.Res
import com.stefan.floridaclassic.resources.app_name
import org.jetbrains.compose.resources.stringResource
import javax.imageio.ImageIO

/**
 * Starts the desktop app with a resizable window containing the shared [App].
 *
 * The initial window is 960 by 640 density-independent pixels. Closing it
 * exits the Compose application. The window icon loads once from JVM resources,
 * using the same osprey artwork as the mobile launchers.
 *
 * @author Stefan Bayne
 * @since 2026-11-27
 */
fun main() = application {
    val appIcon = remember {
        val resource = requireNotNull(Thread.currentThread().contextClassLoader.getResourceAsStream("app-icon.png"))
        resource.use { BitmapPainter(ImageIO.read(it).toComposeImageBitmap()) }
    }
    Window(
        onCloseRequest = ::exitApplication,
        title = stringResource(Res.string.app_name),
        icon = appIcon,
        state = rememberWindowState(width = 960.dp, height = 640.dp),
    ) {
        App(useKeyboardHints = true, enableSoundtrack = true, enableSoundEffects = true)
    }
}
