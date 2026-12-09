package com.stefan.floridaclassic.data.records

import com.stefan.floridaclassic.game.model.DriveDifficulty
import com.stefan.floridaclassic.game.model.RankedDrive

/**
 * Stores the three best runs for each mode and difficulty in device preferences. It uses the game
 * core ranking rules and keeps exact ties in finish order.
 *
 * @author Stefan Bayne
 * @since 2026-12-09
 */
internal class DrivePlacements(private val storage: DriveRecordStorage) {
    fun read(difficulty: DriveDifficulty, redZone: Boolean): List<RankedDrive> =
        storage.read(key(difficulty, redZone)).orEmpty().split(';')
            .mapNotNull { entry ->
                val values = entry.split(',').mapNotNull(String::toIntOrNull)
                val (yards, attempts, tenths) = values.takeIf { it.size == 3 } ?: return@mapNotNull null
                if (yards in 1..100 && attempts in 1..3 && tenths > 0) {
                    RankedDrive(yards, attempts, tenths)
                } else null
            }
            .sortedWith(RankedDrive.bestFirst)
            .take(LIMIT)

    /** Returns the one-based place, or null if the run falls outside the top three. */
    fun record(difficulty: DriveDifficulty, redZone: Boolean, drive: RankedDrive): Int? {
        val previous = read(difficulty, redZone)
        val index = previous.indexOfFirst { RankedDrive.bestFirst.compare(drive, it) < 0 }
            .takeIf { it >= 0 } ?: previous.size
        if (index >= LIMIT) return null

        val updated = (previous.take(index) + drive + previous.drop(index)).take(LIMIT)
        storage.write(key(difficulty, redZone), updated.joinToString(";") {
            "${it.yards},${it.attempts},${it.tenths}"
        })
        return index + 1
    }

    private fun key(difficulty: DriveDifficulty, redZone: Boolean): String {
        val mode = if (redZone) "red_zone" else "kickoff"
        return "drive_placements_${mode}_${difficulty.name.lowercase()}"
    }

    private companion object {
        const val LIMIT = 3
    }
}
