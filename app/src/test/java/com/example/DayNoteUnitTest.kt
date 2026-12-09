package com.example

import com.example.data.local.DayNoteSeedLibrary
import com.example.data.local.entity.*
import com.example.data.repository.DayNoteRepository
import com.example.legal.DayNoteLegalConfig
import com.example.legal.LegalDocumentType
import com.example.ui.components.parseRichEditorialText
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class DayNoteUnitTest {

    @Test
    fun `seed library provides rich offline prompts quotes templates categories and albums`() {
        assertTrue(DayNoteSeedLibrary.defaultPrompts.size >= 20)
        assertTrue(DayNoteSeedLibrary.defaultQuotes.size >= 10)
        assertTrue(DayNoteSeedLibrary.defaultCategories.size >= 5)
        assertTrue(DayNoteSeedLibrary.defaultAlbums.size >= 6)
        assertTrue(DayNoteSeedLibrary.defaultTemplates.size >= 4)
    }

    @Test
    fun `statistics calculate streaks average words moods tags and goal completion accurately`() {
        val today = LocalDate.of(2026, 12, 4)
        val entries = listOf(
            JournalEntryEntity(id = 1, title = "Day 1", content = "One two three four", dateEpochDay = today.toEpochDay(), timeMillis = 1000L, moodKey = "CALM", tagsCsv = "morning, tea", isFavorite = true, wordCount = 10),
            JournalEntryEntity(id = 2, title = "Day 2", content = "Peaceful walk", dateEpochDay = today.minusDays(1).toEpochDay(), timeMillis = 1000L, moodKey = "GRATEFUL", tagsCsv = "morning, walk", isFavorite = false, wordCount = 20),
            JournalEntryEntity(id = 3, title = "Day 3", content = "Quiet evening", dateEpochDay = today.minusDays(2).toEpochDay(), timeMillis = 1000L, moodKey = "CALM", tagsCsv = "evening", isFavorite = true, wordCount = 30),
            JournalEntryEntity(id = 4, title = "Older", content = "Past entry", dateEpochDay = today.minusDays(10).toEpochDay(), timeMillis = 1000L, moodKey = "HAPPY", tagsCsv = "morning", isFavorite = false, wordCount = 40)
        )
        val moods = listOf(
            MoodRecordEntity(id = 1, dateEpochDay = today.toEpochDay(), moodKey = "CALM"),
            MoodRecordEntity(id = 2, dateEpochDay = today.minusDays(1).toEpochDay(), moodKey = "CALM"),
            MoodRecordEntity(id = 3, dateEpochDay = today.minusDays(2).toEpochDay(), moodKey = "GRATEFUL")
        )
        val goals = listOf(
            GoalEntity(id = 1, title = "Read 12 books", isCompleted = true),
            GoalEntity(id = 2, title = "Run 5K", isCompleted = false)
        )
        val completions = listOf(
            HabitCompletionEntity(id = 1, habitId = 1, dateEpochDay = today.toEpochDay()),
            HabitCompletionEntity(id = 2, habitId = 1, dateEpochDay = today.minusDays(1).toEpochDay())
        )

        val stats = DayNoteRepository.calculateStats(
            entries = entries,
            memories = emptyList(),
            moods = moods,
            completions = completions,
            goals = goals,
            today = today
        )

        assertEquals(4, stats.totalEntries)
        assertEquals(100, stats.totalWords)
        assertEquals(25, stats.averageWordsPerEntry)
        assertEquals(3, stats.currentWritingStreak)
        assertEquals(3, stats.longestWritingStreak)
        assertEquals(2, stats.favoriteEntriesCount)
        assertEquals(2, stats.totalHabitsCompleted)
        assertEquals(50, stats.goalCompletionPercent)
        assertEquals(2, stats.moodCounts["CALM"])
        assertEquals("morning", stats.topTags.first().first)
        assertEquals(3, stats.topTags.first().second)
    }

    @Test
    fun `empty database produces clean zero statistics`() {
        val stats = DayNoteRepository.calculateStats(
            entries = emptyList(),
            memories = emptyList(),
            moods = emptyList(),
            completions = emptyList(),
            goals = emptyList()
        )
        assertEquals(0, stats.totalEntries)
        assertEquals(0, stats.totalWords)
        assertEquals(0, stats.currentWritingStreak)
        assertEquals(0, stats.longestWritingStreak)
        assertEquals(0, stats.averageWordsPerEntry)
        assertEquals(0, stats.goalCompletionPercent)
    }

    @Test
    fun `habit streak counts consecutive days accurately`() {
        val today = LocalDate.of(2026, 12, 4)
        val completions = listOf(
            HabitCompletionEntity(habitId = 7, dateEpochDay = today.toEpochDay()),
            HabitCompletionEntity(habitId = 7, dateEpochDay = today.minusDays(1).toEpochDay()),
            HabitCompletionEntity(habitId = 7, dateEpochDay = today.minusDays(2).toEpochDay()),
            HabitCompletionEntity(habitId = 7, dateEpochDay = today.minusDays(5).toEpochDay())
        )
        assertEquals(3, DayNoteRepository.calculateHabitStreak(completions, 7L, today))
    }

    @Test
    fun `rich editorial parser renders headings bullets bold italic and underline`() {
        val annotated = parseRichEditorialText("# Morning\n- **Warm** *tea* and __calm__")
        assertTrue(annotated.text.contains("Morning"))
        assertTrue(annotated.text.contains("Warm"))
        assertTrue(annotated.text.contains("tea"))
        assertTrue(annotated.text.contains("calm"))
        assertTrue(annotated.spanStyles.size >= 4)
    }

    @Test
    fun `legal config generates github urls for privacy terms delete account and delete data`() {
        val base = "https://github.com/myorg/daynote/blob/main/docs/"
        assertEquals(
            "https://github.com/myorg/daynote/blob/main/docs/privacy-policy.md",
            DayNoteLegalConfig.buildGithubUrl(LegalDocumentType.PRIVACY_POLICY, base)
        )
        assertEquals(
            "https://github.com/myorg/daynote/blob/main/docs/terms-and-conditions.md",
            DayNoteLegalConfig.buildGithubUrl(LegalDocumentType.TERMS_AND_CONDITIONS, base)
        )
        assertEquals(
            "https://github.com/myorg/daynote/blob/main/docs/delete-account.md",
            DayNoteLegalConfig.buildGithubUrl(LegalDocumentType.DELETE_ACCOUNT, base)
        )
        assertEquals(
            "https://github.com/myorg/daynote/blob/main/docs/delete-data.md",
            DayNoteLegalConfig.buildGithubUrl(LegalDocumentType.DELETE_DATA, base)
        )

        val pagesBase = DayNoteLegalConfig.DEFAULT_GITHUB_PAGES_BASE_URL
        assertEquals(
            "https://gadgetexplorerpro-crypto.github.io/DayNote/privacy-policy.html",
            DayNoteLegalConfig.buildGithubPagesUrl(LegalDocumentType.PRIVACY_POLICY, pagesBase)
        )
        assertEquals(
            "https://gadgetexplorerpro-crypto.github.io/DayNote/terms.html",
            DayNoteLegalConfig.buildGithubPagesUrl(LegalDocumentType.TERMS_AND_CONDITIONS, pagesBase)
        )
        assertEquals(
            "https://gadgetexplorerpro-crypto.github.io/DayNote/delete-account.html",
            DayNoteLegalConfig.buildGithubPagesUrl(LegalDocumentType.DELETE_ACCOUNT, pagesBase)
        )
        assertEquals(
            "https://gadgetexplorerpro-crypto.github.io/DayNote/delete-data.html",
            DayNoteLegalConfig.buildGithubPagesUrl(LegalDocumentType.DELETE_DATA, pagesBase)
        )

        val deleteAccountDoc = DayNoteLegalConfig.getDocument(LegalDocumentType.DELETE_ACCOUNT, base)
        assertTrue(deleteAccountDoc.body.contains("com.daynote.vkmzrq"))
        assertEquals(
            "https://github.com/myorg/daynote/blob/main/docs/delete-account.md",
            deleteAccountDoc.githubUrl
        )
        assertEquals(
            "file:///android_asset/legal/delete-account.html",
            deleteAccountDoc.assetUrl
        )

        // Ensure plain GitHub repo URLs never produce malformed 404 paths
        val repoUrl = "https://github.com/gadgetexplorerpro-crypto/DayNote"
        assertEquals(
            "https://github.com/gadgetexplorerpro-crypto/DayNote/blob/main/docs/privacy-policy.md",
            DayNoteLegalConfig.buildGithubUrl(LegalDocumentType.PRIVACY_POLICY, repoUrl)
        )
        assertEquals(
            "https://gadgetexplorerpro-crypto.github.io/DayNote/terms.html",
            DayNoteLegalConfig.buildGithubPagesUrl(LegalDocumentType.TERMS_AND_CONDITIONS, repoUrl)
        )
        assertEquals(
            LegalDocumentType.DELETE_DATA,
            LegalDocumentType.fromFileNameOrNull("file:///android_asset/legal/delete-data.html")
        )
    }
}
