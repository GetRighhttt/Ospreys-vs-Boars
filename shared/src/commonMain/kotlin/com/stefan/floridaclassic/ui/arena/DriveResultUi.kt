package com.stefan.floridaclassic.ui.arena

/**
 * Carries the yardage, time, and local rank shown on the run result and difficulty screens.
 *
 * @author Stefan Bayne
 * @since 2026-12-09
 */
data class DriveResultUi(
    val yards: Int,
    val tenths: Int,
    val placement: Int?,
)

internal data class DrivePlacementUi(val rank: Int, val yards: Int, val tenths: Int, val attempts: Int)
