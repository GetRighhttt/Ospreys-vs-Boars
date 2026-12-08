package com.stefan.floridaclassic.data.records

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.Foundation.NSUserDefaults

/**
 * Stores Kickoff records in the iOS app's user defaults.
 *
 * @author Stefan Bayne
 * @since 2026-12-07
 */
@Composable
internal actual fun rememberDriveRecordStorage(): DriveRecordStorage = remember { IosDriveRecordStorage() }

private class IosDriveRecordStorage : DriveRecordStorage {
    private val preferences = NSUserDefaults.standardUserDefaults

    override fun read(key: String): String? = preferences.stringForKey(key)

    override fun write(key: String, value: String) {
        preferences.setObject(value, forKey = key)
    }
}
