package com.stefan.floridaclassic.data.records

import com.stefan.floridaclassic.game.model.DriveDifficulty
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Checks that each difficulty saves its farthest Kickoff drive and counts touchdowns even when the
 * yardage record is tied.
 *
 * @author Stefan Bayne
 * @since 2026-12-08
 */
class PersonalBestsTest {
    @Test
    fun keepsTheFarthestDriveForEachDifficultyAcrossReloads() {
        val storage = TestStorage()
        val bests = PersonalBests(storage)

        assertTrue(bests.recordResult(DriveDifficulty.Easy, farthestYards = 72, touchdown = false))
        assertFalse(bests.recordResult(DriveDifficulty.Easy, farthestYards = 65, touchdown = false))
        assertTrue(bests.recordResult(DriveDifficulty.Hard, farthestYards = 40, touchdown = false))

        assertEquals(
            mapOf(
                DriveDifficulty.Easy to DriveRecord(72, 0),
                DriveDifficulty.Hard to DriveRecord(40, 0),
            ),
            PersonalBests(storage).records,
        )
    }

    @Test
    fun countsTouchdownsWhenTheYardageRecordIsTied() {
        val storage = TestStorage()
        val bests = PersonalBests(storage)

        assertTrue(bests.recordResult(DriveDifficulty.Medium, farthestYards = 99, touchdown = true))
        assertFalse(bests.recordResult(DriveDifficulty.Medium, farthestYards = 100, touchdown = true))
        assertFalse(bests.recordResult(DriveDifficulty.Medium, farthestYards = 98, touchdown = false))

        assertEquals(DriveRecord(100, 2), PersonalBests(storage).records[DriveDifficulty.Medium])
    }

    private class TestStorage : DriveRecordStorage {
        private val values = mutableMapOf<String, String>()

        override fun read(key: String): String? = values[key]

        override fun write(key: String, value: String) {
            values[key] = value
        }
    }
}
