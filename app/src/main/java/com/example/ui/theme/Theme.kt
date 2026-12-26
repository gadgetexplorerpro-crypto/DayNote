package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.model.FontSizeOption
import com.example.data.model.JournalFontOption
import com.example.data.model.JournalThemePreset
import com.example.data.model.ThemeMode

val DayNoteShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
private fun animColor(target: Color): Color {
    val animated by animateColorAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = 260),
        label = "theme_color"
    )
    return animated
}

@Composable
private fun animateColorScheme(target: ColorScheme): ColorScheme {
    return target.copy(
        primary = animColor(target.primary),
        onPrimary = animColor(target.onPrimary),
        primaryContainer = animColor(target.primaryContainer),
        onPrimaryContainer = animColor(target.onPrimaryContainer),
        secondary = animColor(target.secondary),
        onSecondary = animColor(target.onSecondary),
        secondaryContainer = animColor(target.secondaryContainer),
        onSecondaryContainer = animColor(target.onSecondaryContainer),
        tertiary = animColor(target.tertiary),
        onTertiary = animColor(target.onTertiary),
        tertiaryContainer = animColor(target.tertiaryContainer),
        onTertiaryContainer = animColor(target.onTertiaryContainer),
        background = animColor(target.background),
        onBackground = animColor(target.onBackground),
        surface = animColor(target.surface),
        onSurface = animColor(target.onSurface),
        surfaceVariant = animColor(target.surfaceVariant),
        onSurfaceVariant = animColor(target.onSurfaceVariant),
        surfaceContainerLowest = animColor(target.surfaceContainerLowest),
        surfaceContainerLow = animColor(target.surfaceContainerLow),
        surfaceContainer = animColor(target.surfaceContainer),
        surfaceContainerHigh = animColor(target.surfaceContainerHigh),
        surfaceContainerHighest = animColor(target.surfaceContainerHighest),
        outline = animColor(target.outline),
        outlineVariant = animColor(target.outlineVariant),
        error = animColor(target.error),
        onError = animColor(target.onError),
        errorContainer = animColor(target.errorContainer),
        onErrorContainer = animColor(target.onErrorContainer)
    )
}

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
    val targetScheme = resolveDayNoteColorScheme(journalTheme, isDark)
    val animatedScheme = animateColorScheme(targetScheme)
    val typography = buildDayNoteTypography(fontOption, fontSizeOption)

    MaterialTheme(
        colorScheme = animatedScheme,
        typography = typography,
        shapes = DayNoteShapes,
        content = content
    )
}
