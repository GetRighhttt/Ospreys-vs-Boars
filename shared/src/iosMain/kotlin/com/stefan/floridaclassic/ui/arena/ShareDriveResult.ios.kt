package com.stefan.floridaclassic.ui.arena

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.uikit.LocalUIViewController
import kotlinx.cinterop.ExperimentalForeignApi
import platform.UIKit.UIActivityViewController
import platform.UIKit.popoverPresentationController

/**
 * Presents the native share sheet from the game view controller. The controller view anchors the
 * popover on iPad.
 *
 * @author Stefan Bayne
 * @since 2026-12-09
 */
internal actual val resultShareUsesClipboard = false

@OptIn(ExperimentalForeignApi::class)
@Composable
internal actual fun rememberResultShare(): (String) -> Boolean {
    val controller = LocalUIViewController.current
    return remember(controller) {
        share@{ text ->
            val view = controller.view
            if (controller.presentedViewController != null) return@share false
            val sheet = UIActivityViewController(activityItems = listOf(text), applicationActivities = null)
            sheet.popoverPresentationController?.apply {
                sourceView = view
                sourceRect = view.bounds
            }
            controller.presentViewController(sheet, animated = true, completion = null)
            true
        }
    }
}
