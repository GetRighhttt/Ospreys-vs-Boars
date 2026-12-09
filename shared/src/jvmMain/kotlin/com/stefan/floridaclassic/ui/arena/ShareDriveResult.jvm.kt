package com.stefan.floridaclassic.ui.arena

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import java.awt.HeadlessException
import java.awt.Toolkit
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.Transferable
import java.awt.datatransfer.UnsupportedFlavorException
import java.awt.image.BufferedImage

internal actual val resultShareUsesClipboard = true

@Composable
internal actual fun rememberResultShare(): (ImageBitmap, String) -> Boolean = remember {
    { image, caption ->
        try {
            val pixels = IntArray(image.width * image.height)
            image.readPixels(pixels)
            val bitmap = BufferedImage(image.width, image.height, BufferedImage.TYPE_INT_ARGB)
            bitmap.setRGB(0, 0, image.width, image.height, pixels, 0, image.width)
            Toolkit.getDefaultToolkit().systemClipboard.setContents(ScorecardClipboard(bitmap, caption), null)
            true
        } catch (_: HeadlessException) {
            false
        } catch (_: IllegalStateException) {
            false
        }
    }
}

/** Image-aware apps paste the scorecard. Text fields can still paste the caption. */
private class ScorecardClipboard(
    private val image: BufferedImage,
    private val caption: String,
) : Transferable {
    override fun getTransferDataFlavors(): Array<DataFlavor> = arrayOf(DataFlavor.imageFlavor, DataFlavor.stringFlavor)

    override fun isDataFlavorSupported(flavor: DataFlavor): Boolean =
        flavor == DataFlavor.imageFlavor || flavor == DataFlavor.stringFlavor

    override fun getTransferData(flavor: DataFlavor): Any = when (flavor) {
        DataFlavor.imageFlavor -> image
        DataFlavor.stringFlavor -> caption
        else -> throw UnsupportedFlavorException(flavor)
    }
}
