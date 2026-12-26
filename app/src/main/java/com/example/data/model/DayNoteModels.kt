package com.example.data.model

enum class ThemeMode(val label: String) {
    SYSTEM("System Default"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class JournalThemePreset(val label: String, val subtitle: String, val isPro: Boolean) {
    MINIMAL("Minimal", "Crisp editorial ivory & charcoal ink", false),
    WARM_PAPER("Warm Paper", "Soft linen parchment & muted lavender", false),
    LAVENDER("Lavender", "Quiet botanical lilac & warm sand", false),
    MIDNIGHT("Midnight", "Deep slate ink & moonlit silver", true),
    NATURE("Nature", "Sage leaf, clay, and sunlit stone", true),
    CLASSIC_NOTEBOOK("Classic Notebook", "Aged cream pages & fountain sepia", true)
}

enum class JournalFontOption(val label: String, val description: String) {
    LORA("Lora", "Warm literary serif"),
    PLAYFAIR("Playfair Display", "Editorial classic serif"),
    PLUS_JAKARTA("Plus Jakarta Sans", "Clean modern sans"),
    NUNITO("Nunito", "Soft rounded sans")
}

enum class FontSizeOption(val label: String, val scale: Float) {
    SMALL("Compact", 0.90f),
    MEDIUM("Comfortable", 1.0f),
    LARGE("Large", 1.14f)
}

enum class MoodOption(
    val key: String,
    val label: String,
    val symbol: String,
    val colorHex: Long
) {
    HAPPY("HAPPY", "Happy", "☀", 0xFFE6A84C),
    EXCITED("EXCITED", "Excited", "✦", 0xFFE07A5F),
    CALM("CALM", "Calm", "☁", 0xFF7FA99B),
    GRATEFUL("GRATEFUL", "Grateful", "❀", 0xFF9C8CB9),
    RELAXED("RELAXED", "Relaxed", "◌", 0xFF81A4CD),
    NEUTRAL("NEUTRAL", "Neutral", "—", 0xFFA59E95),
    TIRED("TIRED", "Tired", "☾", 0xFF8D8A9E),
    SAD("SAD", "Sad", "☂", 0xFF6E86A8),
    STRESSED("STRESSED", "Stressed", "⚡", 0xFFC97B63),
    ANGRY("ANGRY", "Angry", "▲", 0xFFB85C5C),
    ANXIOUS("ANXIOUS", "Anxious", "〰", 0xFFA67FA8),
    CUSTOM("CUSTOM", "Custom", "✎", 0xFF8C7A6B);

    companion object {
        fun fromKey(key: String): MoodOption? = entries.find { it.key == key }
    }
}

enum class NoteColorLabel(
    val key: String,
    val label: String,
    val swatchHex: Long
) {
    DEFAULT("", "Default", 0xFF9E968D),
    LAVENDER("lavender", "Lavender", 0xFF8C78B8),
    SAGE("sage", "Sage", 0xFF5D8A72),
    AMBER("amber", "Amber", 0xFFD9943B),
    ROSE("rose", "Rose", 0xFFC76D7E),
    SKY("sky", "Sky", 0xFF5C89B5),
    SAND("sand", "Sand", 0xFFA68B6B);

    companion object {
        fun fromKey(key: String): NoteColorLabel =
            entries.find { it.key.equals(key, ignoreCase = true) } ?: DEFAULT
    }
}

data class UserPreferences(
    val profileName: String = "Journaler",
    val profileBio: String = "Capturing quiet moments and everyday stories.",
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val journalTheme: JournalThemePreset = JournalThemePreset.WARM_PAPER,
    val fontOption: JournalFontOption = JournalFontOption.LORA,
    val fontSizeOption: FontSizeOption = FontSizeOption.MEDIUM,
    val defaultTemplateId: Long = 1L,
    val languageCode: String = "English",
    val appLockEnabled: Boolean = false,
    val pinHash: String = "",
    val pinSalt: String = "",
    val recoveryQuestion: String = "",
    val recoveryAnswerHash: String = "",
    val biometricEnabled: Boolean = false,
    val autoLockMinutes: Int = 1,
    val hidePrivatePreviews: Boolean = true,
    val localDataProtectionEnabled: Boolean = true,
    val remindersEnabled: Boolean = true,
    val dailyPromptOffset: Int = 0,
    val isProEntitled: Boolean = false,
    val activeSubscriptionSku: String = "",
    val accountEmail: String = "",
    val acceptedPrivacyAndTerms: Boolean = false,
    val termsAcceptedAtMillis: Long = 0L,
    val hasCompletedOnboarding: Boolean = false,
    val noteDraftTitle: String = "",
    val noteDraftContent: String = "",
    val noteDraftType: String = "Quick notes",
    val noteDraftTags: String = "",
    val noteDraftColor: String = ""
)

data class DayNoteStats(
    val totalEntries: Int = 0,
    val totalWords: Int = 0,
    val totalMemories: Int = 0,
    val currentWritingStreak: Int = 0,
    val longestWritingStreak: Int = 0,
    val averageWordsPerEntry: Int = 0,
    val entriesThisMonth: Int = 0,
    val entriesThisWeek: Int = 0,
    val wordsThisWeek: Int = 0,
    val activeDaysThisWeek: Int = 0,
    val habitsCompletedThisWeek: Int = 0,
    val dominantWeeklyMood: String = "",
    val favoriteEntriesCount: Int = 0,
    val totalHabitsCompleted: Int = 0,
    val goalCompletionPercent: Int = 0,
    val moodCounts: Map<String, Int> = emptyMap(),
    val topTags: List<Pair<String, Int>> = emptyList(),
    val last7DaysActivity: List<Pair<Long, Int>> = emptyList(),
    val last6MonthsActivity: List<Pair<String, Int>> = emptyList()
)
