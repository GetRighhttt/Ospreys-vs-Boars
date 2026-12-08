package com.stefan.floridaclassic.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Provides the system-selected colors for menus and result cards. The stadium,
 * field paint, and uniforms use the fixed palette in [GameColors].
 *
 * @author Stefan Bayne
 * @since 2026-12-05
 */
internal data class GameColorScheme(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val outline: Color,
    val text: Color,
    val secondaryText: Color,
    val selectedSurface: Color,
    val selection: Color,
    val resultSurface: Color,
)

private val lightColors = GameColorScheme(
    isDark = false,
    background = Color(0xFFDEE5D8),
    surface = Color(0xFFEDF0E6),
    outline = Color(0xFFBFCBBB),
    text = GameColors.background,
    secondaryText = Color(0xFF505C51),
    selectedSurface = Color(0xFFCDDFC9),
    selection = Color(0xFF155A39),
    resultSurface = GameColors.cream,
)

private val darkColors = GameColorScheme(
    isDark = true,
    background = GameColors.background,
    surface = Color(0xFF102519),
    outline = GameColors.rail,
    text = GameColors.cream,
    secondaryText = Color(0xFFB6C8B9),
    selectedSurface = Color(0xFF183524),
    selection = GameColors.miamiOrange,
    resultSurface = Color(0xFF102519),
)

internal val LocalGameColors = staticCompositionLocalOf { darkColors }

internal object GameTypography {
    val wordmark = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Black, fontStyle = FontStyle.Italic)
    val action = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold)
}

@Composable
internal fun GameTheme(content: @Composable () -> Unit) {
    val colors = if (isSystemInDarkTheme()) darkColors else lightColors
    CompositionLocalProvider(LocalGameColors provides colors, content = content)
}
