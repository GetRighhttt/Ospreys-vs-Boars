package com.stefan.floridaclassic.data.records

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.stefan.floridaclassic.game.model.DriveDifficulty

/**
 * Loads Kickoff records from device storage and saves changes after a completed run.
 *
 * @author Stefan Bayne
 * @since 2026-12-07
 */
internal class PersonalBests(private val storage: DriveRecordStorage) {
    var records by mutableStateOf(
        DriveDifficulty.entries.mapNotNull { difficulty ->
            storage.read(difficulty.recordKey)?.toDriveRecord()?.let { difficulty to it }
        }.toMap(),
    )
        private set

    fun recordResult(difficulty: DriveDifficulty, farthestYards: Int, touchdown: Boolean): Boolean {
        val previous = records[difficulty] ?: DriveRecord(farthestYards = 0, touchdowns = 0)
        val yards = if (touchdown) 100 else farthestYards.coerceIn(0, 100)
        val updated = DriveRecord(
            farthestYards = maxOf(previous.farthestYards, yards),
            touchdowns = previous.touchdowns + if (touchdown) 1 else 0,
        )
        if (updated != records[difficulty]) {
            storage.write(difficulty.recordKey, "${updated.farthestYards},${updated.touchdowns}")
            records = records + (difficulty to updated)
        }
        return updated.farthestYards > previous.farthestYards
    }
}

internal data class DriveRecord(val farthestYards: Int, val touchdowns: Int)

internal interface DriveRecordStorage {
    fun read(key: String): String?
    fun write(key: String, value: String)
}

@Composable
internal fun rememberPersonalBests(): PersonalBests {
    val storage = rememberDriveRecordStorage()
    return remember(storage) { PersonalBests(storage) }
}

@Composable
internal expect fun rememberDriveRecordStorage(): DriveRecordStorage

private val DriveDifficulty.recordKey: String
    get() = "drive_record_${name.lowercase()}"

private fun String.toDriveRecord(): DriveRecord? {
    val yards = substringBefore(',').toIntOrNull() ?: return null
    val touchdowns = substringAfter(',', missingDelimiterValue = "").toIntOrNull() ?: return null
    return if (yards in 0..100 && touchdowns >= 0) DriveRecord(yards, touchdowns) else null
}
