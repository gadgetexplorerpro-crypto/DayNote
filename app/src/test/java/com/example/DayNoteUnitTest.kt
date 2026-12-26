package com.example

import com.example.data.local.DayNoteSeedLibrary
import com.example.data.local.entity.*
import com.example.data.repository.DayNoteRepository
import com.example.legal.DayNoteLegalConfig
import com.example.legal.LegalDocumentType
import androidx.compose.ui.unit.IntSize
import com.example.ui.components.applyDragDeltaToNormalized
import com.example.ui.components.computeAnchorOffsetFromNormalized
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
    fun `legal config generates single canonical github pages url for privacy terms delete account and delete data`() {
        assertEquals(
            "https://gadgetexplorerpro-crypto.github.io/DayNote/privacy-policy.html",
            DayNoteLegalConfig.PRIVACY_POLICY_URL
        )
        assertEquals(
            "https://gadgetexplorerpro-crypto.github.io/DayNote/terms.html",
            DayNoteLegalConfig.TERMS_AND_CONDITIONS_URL
        )
        assertEquals(
            "https://gadgetexplorerpro-crypto.github.io/DayNote/delete-account.html",
            DayNoteLegalConfig.DELETE_ACCOUNT_URL
        )
        assertEquals(
            "https://gadgetexplorerpro-crypto.github.io/DayNote/delete-data.html",
            DayNoteLegalConfig.DELETE_DATA_URL
        )

        val deleteAccountDoc = DayNoteLegalConfig.getDocument(LegalDocumentType.DELETE_ACCOUNT)
        assertTrue(deleteAccountDoc.body.contains("com.daynote.vkmzrq"))
        assertEquals(
            "https://gadgetexplorerpro-crypto.github.io/DayNote/delete-account.html",
            deleteAccountDoc.githubUrl
        )
        assertEquals(
            "file:///android_asset/legal/delete-account.html",
            deleteAccountDoc.assetUrl
        )
        assertEquals(
            LegalDocumentType.DELETE_DATA,
            LegalDocumentType.fromFileNameOrNull("file:///android_asset/legal/delete-data.html")
        )
        assertEquals(
            "https://gadgetexplorerpro-crypto.github.io/DayNote",
            DayNoteLegalConfig.buildBaseUrl(
                "https://github.com/gadgetexplorerpro-crypto/",
                "https://github.com/gadgetexplorerpro-crypto/DayNote.git"
            )
        )
    }

    @Test
    fun `movable add entry button clamps drag within safe screen bounds`() {
        val container = IntSize(1000, 2000)
        val fab = IntSize(200, 100)
        val margin = 20f

        // Default bottom-right (1f, 1f) sits at zero anchor offset
        val defaultOffset = computeAnchorOffsetFromNormalized(1f, 1f, container, fab, margin)
        assertEquals(0f, defaultOffset.x, 0.01f)
        assertEquals(0f, defaultOffset.y, 0.01f)

        // Moving left and up computes bounded negative anchor offsets
        val dragged = applyDragDeltaToNormalized(
            currentNormX = 1f,
            currentNormY = 1f,
            deltaX = -380f,
            deltaY = -930f,
            containerSize = container,
            fabSize = fab,
            marginPx = margin
        )
        assertEquals(0.5f, dragged.x, 0.01f)
        assertEquals(0.5f, dragged.y, 0.01f)

        // Excessive drag beyond bounds clamps strictly inside [0f, 1f]
        val clamped = applyDragDeltaToNormalized(
            currentNormX = 0.5f,
            currentNormY = 0.5f,
            deltaX = -5000f,
            deltaY = 5000f,
            containerSize = container,
            fabSize = fab,
            marginPx = margin
        )
        assertEquals(0f, clamped.x, 0.01f)
        assertEquals(1f, clamped.y, 0.01f)
    }

    @Test
    fun `checklist toggle and rich editorial parser handle unchecked and checked items`() {
        val raw = "Groceries\n- [ ] Tea leaves\n- [x] Notebook\n- [] Pen"
        val toggled = com.example.ui.components.toggleChecklistLine(raw, 1)
        assertTrue(toggled.contains("- [x] Tea leaves"))
        val untoggled = com.example.ui.components.toggleChecklistLine(toggled, 2)
        assertTrue(untoggled.contains("- [ ] Notebook"))

        val parsed = parseRichEditorialText("- [ ] Plan trip\n- [x] Book hotel")
        assertTrue(parsed.text.contains("☐  Plan trip"))
        assertTrue(parsed.text.contains("☑  Book hotel"))
    }

    @Test
    fun `weekly summary statistics and note color labels resolve cleanly`() {
        val today = LocalDate.of(2026, 12, 4)
        val entries = listOf(
            JournalEntryEntity(id = 1, title = "W1", content = "One", dateEpochDay = today.toEpochDay(), timeMillis = 100L, moodKey = "GRATEFUL", wordCount = 15),
            JournalEntryEntity(id = 2, title = "W2", content = "Two", dateEpochDay = today.minusDays(2).toEpochDay(), timeMillis = 100L, moodKey = "GRATEFUL", wordCount = 25),
            JournalEntryEntity(id = 3, title = "Old", content = "Old", dateEpochDay = today.minusDays(14).toEpochDay(), timeMillis = 100L, moodKey = "SAD", wordCount = 100)
        )
        val completions = listOf(
            HabitCompletionEntity(id = 1, habitId = 1, dateEpochDay = today.toEpochDay()),
            HabitCompletionEntity(id = 2, habitId = 1, dateEpochDay = today.minusDays(9).toEpochDay())
        )

        val stats = DayNoteRepository.calculateStats(
            entries = entries,
            memories = emptyList(),
            moods = emptyList(),
            completions = completions,
            goals = emptyList(),
            today = today
        )

        assertEquals(40, stats.wordsThisWeek)
        assertEquals(2, stats.activeDaysThisWeek)
        assertEquals(1, stats.habitsCompletedThisWeek)
        assertEquals("GRATEFUL", stats.dominantWeeklyMood)
        assertEquals(com.example.data.model.NoteColorLabel.SAGE, com.example.data.model.NoteColorLabel.fromKey("SAGE"))
        assertEquals(com.example.data.model.NoteColorLabel.DEFAULT, com.example.data.model.NoteColorLabel.fromKey("UNKNOWN"))
    }
}
