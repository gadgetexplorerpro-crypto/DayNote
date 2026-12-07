package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.example.data.model.FontSizeOption
import com.example.data.model.JournalFontOption
import com.example.data.model.JournalThemePreset
import com.example.data.model.ThemeMode

val DayNoteShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun DayNoteTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    journalTheme: JournalThemePreset = JournalThemePreset.WARM_PAPER,
    fontOption: JournalFontOption = JournalFontOption.LORA,
    fontSizeOption: FontSizeOption = FontSizeOption.MEDIUM,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = resolveDayNoteColorScheme(journalTheme, isDark)
    val typography = buildDayNoteTypography(fontOption, fontSizeOption)

    MaterialTheme(
        colorScheme = colorScheme,
        typography = typography,
        shapes = DayNoteShapes,
        content = content
    )
}
