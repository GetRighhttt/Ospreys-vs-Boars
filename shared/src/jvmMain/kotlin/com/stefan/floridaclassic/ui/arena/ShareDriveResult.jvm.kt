package com.stefan.floridaclassic.ui.arena

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import java.awt.HeadlessException
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection

/**
 * Copies the result to the desktop clipboard. Reports a failed copy if the clipboard is unavailable.
 *
 * @author Stefan Bayne
 * @since 2026-12-09
 */
internal actual val resultShareUsesClipboard = true

@Composable
internal actual fun rememberResultShare(): (String) -> Boolean = remember {
    { text ->
        try {
            Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null)
            true
        } catch (_: HeadlessException) {
            false
        } catch (_: IllegalStateException) {
            false
        }
    }
}
