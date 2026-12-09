package com.stefan.floridaclassic.ui.arena

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/**
 * Hands the result text to the Android share chooser. The player picks the app or cancels from
 * there.
 *
 * @author Stefan Bayne
 * @since 2026-12-09
 */
internal actual val resultShareUsesClipboard = false

@Composable
internal actual fun rememberResultShare(): (String) -> Boolean {
    val context = LocalContext.current
    return remember(context) {
        { text ->
            val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
            try {
                context.startActivity(Intent.createChooser(send, null))
                true
            } catch (_: ActivityNotFoundException) {
                false
            }
        }
    }
}
