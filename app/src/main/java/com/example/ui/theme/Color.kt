package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.example.data.model.JournalThemePreset

// Warm Paper (Default DayNote Flagship Palette: Plum-Indigo Primary + Warm Terracotta Accent + Deep Charcoal Dark)
val WarmPaperLight = lightColorScheme(
    primary = Color(0xFF6B5994),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFEDE6FA),
    onPrimaryContainer = Color(0xFF251A40),
    secondary = Color(0xFFC2724F),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF6E4DA),
    onSecondaryContainer = Color(0xFF3E1E10),
    tertiary = Color(0xFF597D6C),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFDCEBE3),
    onTertiaryContainer = Color(0xFF193327),
    background = Color(0xFFFAF7F2),
    onBackground = Color(0xFF211E1B),
    surface = Color(0xFFFAF7F2),
    onSurface = Color(0xFF211E1B),
    surfaceVariant = Color(0xFFF0EAE0),
    onSurfaceVariant = Color(0xFF5B534B),
    surfaceContainerLowest = Color(0xFFFFFEFB),
    surfaceContainerLow = Color(0xFFF6F1E9),
    surfaceContainer = Color(0xFFEFE9DF),
    surfaceContainerHigh = Color(0xFFE7DFD3),
    surfaceContainerHighest = Color(0xFFDFD6C8),
    outline = Color(0xFFD0C5B7),
    outlineVariant = Color(0xFFE5DDD0),
    error = Color(0xFFB54A4A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFCE4E4),
    onErrorContainer = Color(0xFF411010)
)

val WarmPaperDark = darkColorScheme(
    primary = Color(0xFFC6B7EB),
    onPrimary = Color(0xFF2C1F4A),
    primaryContainer = Color(0xFF413262),
    onPrimaryContainer = Color(0xFFEDE6FA),
    secondary = Color(0xFFE5A180),
    onSecondary = Color(0xFF3F2012),
    secondaryContainer = Color(0xFF543222),
    onSecondaryContainer = Color(0xFFFBE7DC),
    tertiary = Color(0xFFA2C7B4),
    onTertiary = Color(0xFF173325),
    tertiaryContainer = Color(0xFF284737),
    onTertiaryContainer = Color(0xFFDCEBE3),
    background = Color(0xFF161518),
    onBackground = Color(0xFFEFECE8),
    surface = Color(0xFF161518),
    onSurface = Color(0xFFEFECE8),
    surfaceVariant = Color(0xFF252329),
    onSurfaceVariant = Color(0xFFC2BCC7),
    surfaceContainerLowest = Color(0xFF1C1A1F),
    surfaceContainerLow = Color(0xFF201E24),
    surfaceContainer = Color(0xFF27242C),
    surfaceContainerHigh = Color(0xFF312D37),
    surfaceContainerHighest = Color(0xFF3B3642),
    outline = Color(0xFF4C4654),
    outlineVariant = Color(0xFF34303B),
    error = Color(0xFFE58B8B),
    onError = Color(0xFF4B1212),
    errorContainer = Color(0xFF5B2222),
    onErrorContainer = Color(0xFFFCE4E4)
)

val MinimalLight = lightColorScheme(
    primary = Color(0xFF47434F),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE9E6EE),
    onPrimaryContainer = Color(0xFF1E1C22),
    secondary = Color(0xFF9E6B52),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF4E6DF),
    onSecondaryContainer = Color(0xFF361F14),
    background = Color(0xFFFCFBFA),
    onBackground = Color(0xFF1C1B1E),
    surface = Color(0xFFFCFBFA),
    onSurface = Color(0xFF1C1B1E),
    surfaceVariant = Color(0xFFF2F0ED),
    onSurfaceVariant = Color(0xFF5C585E),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF7F6F4),
    surfaceContainer = Color(0xFFF1EFEC),
    surfaceContainerHigh = Color(0xFFEAE7E3),
    outline = Color(0xFFD4D0CC),
    outlineVariant = Color(0xFFE7E4DF)
)

val MinimalDark = darkColorScheme(
    primary = Color(0xFFDAD6E0),
    onPrimary = Color(0xFF1E1C22),
    primaryContainer = Color(0xFF34313B),
    onPrimaryContainer = Color(0xFFF2EFF6),
    secondary = Color(0xFFE0A387),
    onSecondary = Color(0xFF392115),
    background = Color(0xFF151517),
    onBackground = Color(0xFFECEAEF),
    surface = Color(0xFF151517),
    onSurface = Color(0xFFECEAEF),
    surfaceVariant = Color(0xFF222126),
    onSurfaceVariant = Color(0xFFB7B3BE),
    surfaceContainerLowest = Color(0xFF1B1A1E),
    surfaceContainerLow = Color(0xFF1F1E23),
    surfaceContainer = Color(0xFF26252B),
    surfaceContainerHigh = Color(0xFF302E36),
    outline = Color(0xFF45434C),
    outlineVariant = Color(0xFF2F2D35)
)

val LavenderLight = lightColorScheme(
    primary = Color(0xFF6B5896),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFEBE4FA),
    onPrimaryContainer = Color(0xFF24183E),
    secondary = Color(0xFFB8745B),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF6E7DF),
    onSecondaryContainer = Color(0xFF3A2016),
    background = Color(0xFFF9F7FC),
    onBackground = Color(0xFF221E2B),
    surface = Color(0xFFF9F7FC),
    onSurface = Color(0xFF221E2B),
    surfaceVariant = Color(0xFFEFEBF7),
    onSurfaceVariant = Color(0xFF5B536B),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF5F1FA),
    surfaceContainer = Color(0xFFEDE8F6),
    surfaceContainerHigh = Color(0xFFE4DDF2),
    outline = Color(0xFFD0C6E0),
    outlineVariant = Color(0xFFE4DDEE)
)

val LavenderDark = darkColorScheme(
    primary = Color(0xFFCABBEF),
    onPrimary = Color(0xFF291C42),
    primaryContainer = Color(0xFF433461),
    onPrimaryContainer = Color(0xFFEEE7FA),
    secondary = Color(0xFFE5A48B),
    onSecondary = Color(0xFF3B2016),
    background = Color(0xFF16141D),
    onBackground = Color(0xFFEDE9F4),
    surface = Color(0xFF16141D),
    onSurface = Color(0xFFEDE9F4),
    surfaceVariant = Color(0xFF23202D),
    onSurfaceVariant = Color(0xFFC0B8CE),
    surfaceContainerLowest = Color(0xFF1C1925),
    surfaceContainerLow = Color(0xFF201D2A),
    surfaceContainer = Color(0xFF272333),
    surfaceContainerHigh = Color(0xFF322D40),
    outline = Color(0xFF49425B),
    outlineVariant = Color(0xFF342E43)
)

val MidnightScheme = darkColorScheme(
    primary = Color(0xFFB7C6EC),
    onPrimary = Color(0xFF16223C),
    primaryContainer = Color(0xFF2B3B5E),
    onPrimaryContainer = Color(0xFFE4ECFC),
    secondary = Color(0xFFE0A382),
    onSecondary = Color(0xFF3B2012),
    secondaryContainer = Color(0xFF4B3227),
    onSecondaryContainer = Color(0xFFF9E5DA),
    background = Color(0xFF121620),
    onBackground = Color(0xFFE8ECF4),
    surface = Color(0xFF121620),
    onSurface = Color(0xFFE8ECF4),
    surfaceVariant = Color(0xFF1C2230),
    onSurfaceVariant = Color(0xFFB0BACC),
    surfaceContainerLowest = Color(0xFF171C28),
    surfaceContainerLow = Color(0xFF1B212F),
    surfaceContainer = Color(0xFF22293A),
    surfaceContainerHigh = Color(0xFF2B3347),
    outline = Color(0xFF3C4862),
    outlineVariant = Color(0xFF293246)
)

val NatureLight = lightColorScheme(
    primary = Color(0xFF4A6D5B),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD9E9DF),
    onPrimaryContainer = Color(0xFF162D21),
    secondary = Color(0xFFB67653),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF3E4DA),
    onSecondaryContainer = Color(0xFF382014),
    background = Color(0xFFF7F8F3),
    onBackground = Color(0xFF1F241F),
    surface = Color(0xFFF7F8F3),
    onSurface = Color(0xFF1F241F),
    surfaceVariant = Color(0xFFECEFE6),
    onSurfaceVariant = Color(0xFF535C52),
    surfaceContainerLowest = Color(0xFFFCFDF9),
    surfaceContainerLow = Color(0xFFF2F5EC),
    surfaceContainer = Color(0xFFEAEFE3),
    surfaceContainerHigh = Color(0xFFE1E8D9),
    outline = Color(0xFFC6CFC0),
    outlineVariant = Color(0xFFDDE4D8)
)

val NatureDark = darkColorScheme(
    primary = Color(0xFFA7C9B4),
    onPrimary = Color(0xFF183022),
    primaryContainer = Color(0xFF2E4A3A),
    onPrimaryContainer = Color(0xFFDAEAE0),
    secondary = Color(0xFFE2A788),
    onSecondary = Color(0xFF382115),
    background = Color(0xFF141815),
    onBackground = Color(0xFFE8EDE7),
    surface = Color(0xFF141815),
    onSurface = Color(0xFFE8EDE7),
    surfaceVariant = Color(0xFF1F2621),
    onSurfaceVariant = Color(0xFFB5C0B6),
    surfaceContainerLowest = Color(0xFF191E1A),
    surfaceContainerLow = Color(0xFF1D231E),
    surfaceContainer = Color(0xFF242B25),
    surfaceContainerHigh = Color(0xFF2D362F),
    outline = Color(0xFF424D44),
    outlineVariant = Color(0xFF2E3730)
)

val ClassicNotebookLight = lightColorScheme(
    primary = Color(0xFF6D4D38),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFEDE0D4),
    onPrimaryContainer = Color(0xFF2D1C11),
    secondary = Color(0xFF7D699E),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFECE5F6),
    onSecondaryContainer = Color(0xFF2A2040),
    background = Color(0xFFF7F0E2),
    onBackground = Color(0xFF2A2119),
    surface = Color(0xFFF7F0E2),
    onSurface = Color(0xFF2A2119),
    surfaceVariant = Color(0xFFEDE3D1),
    onSurfaceVariant = Color(0xFF625344),
    surfaceContainerLowest = Color(0xFFFDF8EE),
    surfaceContainerLow = Color(0xFFF3EAD8),
    surfaceContainer = Color(0xFFECE1CC),
    surfaceContainerHigh = Color(0xFFE4D6BD),
    outline = Color(0xFFD0C0AA),
    outlineVariant = Color(0xFFE3D7C3)
)

val ClassicNotebookDark = darkColorScheme(
    primary = Color(0xFFD8B89E),
    onPrimary = Color(0xFF332013),
    primaryContainer = Color(0xFF4E3625),
    onPrimaryContainer = Color(0xFFF4E6D9),
    secondary = Color(0xFFC4B5E3),
    onSecondary = Color(0xFF2B2042),
    background = Color(0xFF181512),
    onBackground = Color(0xFFF0E7DB),
    surface = Color(0xFF181512),
    onSurface = Color(0xFFF0E7DB),
    surfaceVariant = Color(0xFF26211B),
    onSurfaceVariant = Color(0xFFC5B8A8),
    surfaceContainerLowest = Color(0xFF1E1A16),
    surfaceContainerLow = Color(0xFF221D18),
    surfaceContainer = Color(0xFF29231D),
    surfaceContainerHigh = Color(0xFF342C25),
    outline = Color(0xFF4D4238),
    outlineVariant = Color(0xFF362E26)
)

fun resolveDayNoteColorScheme(preset: JournalThemePreset, darkTheme: Boolean): ColorScheme {
    return when (preset) {
        JournalThemePreset.MINIMAL -> if (darkTheme) MinimalDark else MinimalLight
        JournalThemePreset.WARM_PAPER -> if (darkTheme) WarmPaperDark else WarmPaperLight
        JournalThemePreset.LAVENDER -> if (darkTheme) LavenderDark else LavenderLight
        JournalThemePreset.MIDNIGHT -> MidnightScheme
        JournalThemePreset.NATURE -> if (darkTheme) NatureDark else NatureLight
        JournalThemePreset.CLASSIC_NOTEBOOK -> if (darkTheme) ClassicNotebookDark else ClassicNotebookLight
    }
}
