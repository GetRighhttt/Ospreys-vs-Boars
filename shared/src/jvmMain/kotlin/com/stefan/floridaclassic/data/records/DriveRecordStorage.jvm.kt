package com.stefan.floridaclassic.data.records

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import java.util.prefs.Preferences

/**
 * Stores Kickoff records in the desktop app's preferences for the current user.
 *
 * @author Stefan Bayne
 * @since 2026-12-07
 */
@Composable
internal actual fun rememberDriveRecordStorage(): DriveRecordStorage = remember { DesktopDriveRecordStorage() }

private class DesktopDriveRecordStorage : DriveRecordStorage {
    private val preferences = Preferences.userRoot().node("com/stefan/floridaclassic")

    override fun read(key: String): String? = preferences.get(key, null)

    override fun write(key: String, value: String) {
        preferences.put(key, value)
    }
}
