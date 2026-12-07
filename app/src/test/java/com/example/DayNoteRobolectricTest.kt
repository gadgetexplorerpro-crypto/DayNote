package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.export.ExportBackupManager
import com.example.data.local.DayNoteDatabase
import com.example.data.local.entity.*
import com.example.data.repository.DayNoteRepository
import com.example.security.PinSecurityManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DayNoteRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: DayNoteDatabase
    private lateinit var repository: DayNoteRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, DayNoteDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = DayNoteRepository(db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `seed library initializes prompts quotes categories albums and templates without fake user entries`() = runTest {
        repository.ensureSeeded()

        assertTrue(repository.prompts.first().size >= 20)
        assertTrue(repository.quotes.first().size >= 10)
        assertTrue(repository.categories.first().isNotEmpty())
        assertTrue(repository.albums.first().size >= 6)
        assertTrue(repository.templates.first().size >= 4)
        assertTrue(repository.entries.first().isEmpty())
        assertEquals(0, repository.statistics.first().totalEntries)
    }

    @Test
    fun `journal entry crud draft recovery duplicate and word count calculation`() = runTest {
        val today = LocalDate.now().toEpochDay()

        // Autosave draft & recover
        repository.saveDraft(JournalDraftEntity(title = "Morning draft", content = "Warm tea by the window", dateEpochDay = today))
        val recovered = repository.getDraftOnce()
        assertNotNull(recovered)
        assertEquals("Morning draft", recovered?.title)

        // Save full journal entry clears draft & computes real stats
        val savedId = repository.saveEntry(
            JournalEntryEntity(
                title = "Quiet Sunday",
                content = "**Bold** reflection about a peaceful walk in the park.",
                dateEpochDay = today,
                timeMillis = System.currentTimeMillis(),
                moodKey = "CALM",
                weather = "Sunny 68F",
                location = "Botanical Garden",
                category = "Daily",
                tagsCsv = "walk, calm, sunday",
                isFavorite = true
            )
        )
        assertTrue(savedId > 0L)
        assertNull(repository.getDraftOnce())

        val fetched = repository.getEntryById(savedId)
        assertNotNull(fetched)
        assertTrue(fetched!!.wordCount >= 10)
        assertEquals(1, repository.moods.first().size)

        // Duplicate entry
        val dupId = repository.duplicateEntry(fetched)
        assertTrue(dupId != savedId)
        assertEquals(2, repository.entries.first().size)

        // Delete entry
        repository.deleteEntry(dupId)
        assertEquals(1, repository.entries.first().size)
    }

    @Test
    fun `memories notes gratitude habits streaks and goals milestones persist accurately`() = runTest {
        repository.ensureSeeded()
        val today = LocalDate.now()
        val todayEpoch = today.toEpochDay()

        // Memory + Album assignment
        val albumId = repository.albums.first().first().id
        val memId = repository.saveMemory(
            MemoryEntity(title = "Autumn Cabin Trip", description = "Crisp mountain air", dateEpochDay = todayEpoch, category = "Travel memories", isFavorite = true),
            albumIds = listOf(albumId),
            newAttachments = emptyList()
        )
        assertTrue(memId > 0L)
        assertEquals(1, repository.memories.first().size)
        assertTrue(repository.albumItems.first().any { it.albumId == albumId && it.memoryId == memId })

        // Note
        repository.saveNote(NoteEntity(title = "Book List", content = "1. Stillness", noteType = "Ideas", isPinned = true))
        assertEquals(1, repository.notes.first().size)

        // Gratitude
        repository.saveGratitude(GratitudeEntryEntity(dateEpochDay = todayEpoch, itemsSerialized = "Sunlight\nCoffee\nGood health", reflection = "Peaceful day"))
        assertEquals(1, repository.gratitudeEntries.first().size)

        // Habit + 3-day streak
        val habitId = repository.saveHabit(HabitEntity(name = "Reading"))
        repository.toggleHabitCompletion(habitId, todayEpoch)
        repository.toggleHabitCompletion(habitId, today.minusDays(1).toEpochDay())
        repository.toggleHabitCompletion(habitId, today.minusDays(2).toEpochDay())
        val streak = DayNoteRepository.calculateHabitStreak(repository.habitCompletions.first(), habitId, today)
        assertEquals(3, streak)

        // Goal + Milestones
        val goalId = repository.saveGoal(GoalEntity(title = "Write 50 journal entries", category = "Personal"))
        val m1 = repository.saveMilestone(GoalMilestoneEntity(goalId = goalId, title = "First 10 entries", isCompleted = true))
        repository.saveMilestone(GoalMilestoneEntity(goalId = goalId, title = "25 entries", isCompleted = false))
        assertTrue(m1 > 0L)
        assertEquals(2, repository.goalMilestones.first().size)
    }

    @Test
    fun `pin hashing and verification and json backup export and restore`() = runTest {
        // Security PIN hash & verify
        val salt = PinSecurityManager.generateSalt()
        val hash = PinSecurityManager.hashSecret("2468", salt)
        assertTrue(PinSecurityManager.verifySecret("2468", salt, hash))
        assertFalse(PinSecurityManager.verifySecret("1234", salt, hash))

        // Export & Restore JSON backup
        val today = LocalDate.now().toEpochDay()
        repository.saveEntry(JournalEntryEntity(title = "Backup Entry", content = "Preserved locally", dateEpochDay = today, timeMillis = System.currentTimeMillis()))
        repository.saveNote(NoteEntity(title = "Saved Note", content = "Keep safe"))

        val exportManager = ExportBackupManager(context, repository)
        val jsonBackup = exportManager.buildJsonBackupString()
        assertTrue(jsonBackup.contains("Backup Entry"))
        assertTrue(jsonBackup.contains("Saved Note"))

        // Export PDF file
        val pdfFile = exportManager.exportJournalPdf(repository.getAllEntriesOnce(), "test_export.pdf")
        assertTrue(pdfFile.exists())
        assertTrue(pdfFile.length() > 100L)

        // Wipe and restore
        repository.deleteAllUserData()
        assertTrue(repository.entries.first().isEmpty())
        assertTrue(repository.notes.first().isEmpty())

        val restoredCount = exportManager.restoreFromJsonString(jsonBackup)
        assertEquals(2, restoredCount)
        assertEquals(1, repository.entries.first().size)
        assertEquals("Backup Entry", repository.entries.first().first().title)
        assertEquals(1, repository.notes.first().size)
    }
}
