package com.stefan.floridaclassic.data.records

import com.stefan.floridaclassic.game.model.DriveDifficulty
import com.stefan.floridaclassic.game.model.RankedDrive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Checks that standings survive a reload, keep exact ties in finish order, and rank Redzone attempts
 * separately from Kickoff drives.
 *
 * @author Stefan Bayne
 * @since 2026-12-09
 */
class DrivePlacementsTest {
    private val difficulty = DriveDifficulty.Medium
    private val storage = object : DriveRecordStorage {
        private val values = mutableMapOf<String, String>()
        override fun read(key: String): String? = values[key]
        override fun write(key: String, value: String) {
            values[key] = value
        }
    }

    @Test
    fun kickoffKeepsThreeRunsAndLeavesExactTiesInFinishOrder() {
        val board = DrivePlacements(storage)
        val farthest = RankedDrive(yards = 95, attempts = 1, tenths = 150)
        val tied = RankedDrive(yards = 80, attempts = 1, tenths = 100)
        val fastest = tied.copy(tenths = 70)

        assertEquals(1, board.record(difficulty, redZone = false, tied))
        assertEquals(1, board.record(difficulty, redZone = false, farthest))
        assertEquals(2, board.record(difficulty, redZone = false, fastest))
        assertNull(board.record(difficulty, redZone = false, tied))
        assertEquals(listOf(farthest, fastest, tied), DrivePlacements(storage).read(difficulty, redZone = false))
    }

    @Test
    fun redZoneBreaksTiesByAttemptsBeforeTimeAndHasItsOwnBoard() {
        val board = DrivePlacements(storage)
        val firstAttempt = RankedDrive(yards = 25, attempts = 1, tenths = 80)
        val secondAttempt = firstAttempt.copy(attempts = 2, tenths = 30)

        assertEquals(1, board.record(difficulty, redZone = true, secondAttempt))
        assertEquals(1, board.record(difficulty, redZone = true, firstAttempt))
        assertEquals(listOf(firstAttempt, secondAttempt), board.read(difficulty, redZone = true))
        assertTrue(board.read(difficulty, redZone = false).isEmpty())
        assertTrue(board.read(DriveDifficulty.Easy, redZone = true).isEmpty())
    }
}
