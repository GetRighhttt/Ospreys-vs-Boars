package com.stefan.floridaclassic.ui.arena

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import java.io.File
import java.io.IOException

internal actual val resultShareUsesClipboard = false

@Composable
internal actual fun rememberResultShare(): (ImageBitmap, String) -> Boolean {
    val context = LocalContext.current
    return remember(context) { { image, caption -> shareScorecard(context, image, caption) } }
}

private fun shareScorecard(context: Context, image: ImageBitmap, caption: String): Boolean {
    var file: File? = null
    return try {
        val directory = File(context.cacheDir, "scorecards")
        directory.mkdirs()
        // Keep recent files available for recipients that read the image after the chooser closes.
        val cutoff = System.currentTimeMillis() - 24 * 60 * 60 * 1000L
        directory.listFiles()?.filter { it.lastModified() < cutoff }?.forEach { it.delete() }

        val scorecard = File.createTempFile("Ospreys-vs-Boars-", ".png", directory)
        file = scorecard
        val written = scorecard.outputStream().use { image.asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }
        if (!written) {
            scorecard.delete()
            return false
        }

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.scorecards", scorecard)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, caption)
            clipData = ClipData.newUri(context.contentResolver, "Ospreys vs Boars scorecard", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, null))
        true
    } catch (_: IOException) {
        file?.delete()
        false
    } catch (_: ActivityNotFoundException) {
        file?.delete()
        false
    }
}
