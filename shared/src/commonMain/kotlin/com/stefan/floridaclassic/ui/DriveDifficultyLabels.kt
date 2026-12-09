package com.stefan.floridaclassic.ui

import com.stefan.floridaclassic.game.model.DriveDifficulty
import com.stefan.floridaclassic.resources.Res
import com.stefan.floridaclassic.resources.difficulty_easy
import com.stefan.floridaclassic.resources.difficulty_extreme
import com.stefan.floridaclassic.resources.difficulty_hard
import com.stefan.floridaclassic.resources.difficulty_medium
import org.jetbrains.compose.resources.StringResource

/**
 * Maps difficulty rules to the labels used by the picker and scoreboard.
 *
 * @author Stefan Bayne
 * @since 2026-12-05
 */
internal val DriveDifficulty.difficultyLabelResource: StringResource
    get() = when (this) {
        DriveDifficulty.Easy -> Res.string.difficulty_easy
        DriveDifficulty.Medium -> Res.string.difficulty_medium
        DriveDifficulty.Hard -> Res.string.difficulty_hard
        DriveDifficulty.Extreme -> Res.string.difficulty_extreme
    }
