package com.stefan.floridaclassic.ui.arena

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.uikit.LocalUIViewController
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import org.jetbrains.skia.impl.use
import platform.Foundation.NSData
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSUUID
import platform.Foundation.create
import platform.UIKit.UIActivityViewController
import platform.UIKit.popoverPresentationController

internal actual val resultShareUsesClipboard = false

/** Keeps the PNG available until the share activity finishes. */
@OptIn(ExperimentalForeignApi::class)
@Composable
internal actual fun rememberResultShare(): (ImageBitmap, String) -> Boolean {
    val controller = LocalUIViewController.current
    return remember(controller) {
        share@{ image, caption ->
            if (controller.presentedViewController != null) return@share false
            val png = Image.makeFromBitmap(image.asSkiaBitmap()).use { skiaImage ->
                skiaImage.encodeToData(EncodedImageFormat.PNG)?.use { it.bytes }
            } ?: return@share false
            val data = png.usePinned { NSData.create(bytes = it.addressOf(0), length = png.size.toULong()) }
            val file = NSTemporaryDirectory() + "Ospreys-vs-Boars-${NSUUID().UUIDString}.png"
            if (!NSFileManager.defaultManager.createFileAtPath(file, contents = data, attributes = null)) return@share false

            val sheet = UIActivityViewController(
                activityItems = listOf(NSURL.fileURLWithPath(file), caption),
                applicationActivities = null,
            )
            sheet.completionWithItemsHandler = { _, _, _, _ ->
                NSFileManager.defaultManager.removeItemAtPath(file, error = null)
            }
            sheet.popoverPresentationController?.apply {
                sourceView = controller.view
                sourceRect = controller.view.bounds
            }
            controller.presentViewController(sheet, animated = true, completion = null)
            true
        }
    }
}
