package com.stefan.floridaclassic.data.records

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/**
 * Stores Kickoff records in app-private Android preferences.
 *
 * @author Stefan Bayne
 * @since 2026-12-07
 */
@Composable
internal actual fun rememberDriveRecordStorage(): DriveRecordStorage {
    val context = LocalContext.current.applicationContext
    return remember(context) {
        AndroidDriveRecordStorage(context.getSharedPreferences("florida_klassic", Context.MODE_PRIVATE))
    }
}

private class AndroidDriveRecordStorage(private val preferences: SharedPreferences) : DriveRecordStorage {
    override fun read(key: String): String? = preferences.getString(key, null)

    override fun write(key: String, value: String) {
        preferences.edit().putString(key, value).apply()
    }
}
