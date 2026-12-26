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
@Config(sdk = [34])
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

        // Export Text file (PdfDocument relies on native Skia PDF unavailable in JVM Robolectric)
        val textFile = exportManager.exportFullTextJournal()
        assertTrue(textFile.exists())
        assertTrue(textFile.readText().contains("Backup Entry"))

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

    @Test
    fun `soft delete moves items to trash and restore recovers them completely`() = runTest {
        val today = LocalDate.now().toEpochDay()
        val entryId = repository.saveEntry(
            JournalEntryEntity(
                title = "Trashable Page",
                content = "Keep safe in trash",
                dateEpochDay = today,
                timeMillis = System.currentTimeMillis(),
                dayRating = 4
            )
        )
        val noteId = repository.saveNote(
            NoteEntity(
                title = "Color Checklist",
                content = "- [ ] Item A",
                colorLabel = "LAVENDER",
                isPinned = true
            )
        )
        val memId = repository.saveMemory(
            MemoryEntity(
                title = "Lake Sunset",
                description = "Golden reflection",
                dateEpochDay = today
            ),
            albumIds = emptyList(),
            newAttachments = emptyList()
        )

        repository.deleteEntry(entryId)
        repository.deleteNote(noteId)
        repository.deleteMemory(memId)

        assertTrue(repository.entries.first().isEmpty())
        assertTrue(repository.notes.first().isEmpty())
        assertTrue(repository.memories.first().isEmpty())
        assertEquals(1, repository.trashedEntries.first().size)
        assertEquals(1, repository.trashedNotes.first().size)
        assertEquals(1, repository.trashedMemories.first().size)

        repository.restoreEntry(entryId)
        repository.restoreNote(noteId)
        repository.restoreMemory(memId)

        assertEquals(1, repository.entries.first().size)
        assertEquals(4, repository.entries.first().first().dayRating)
        assertEquals(1, repository.notes.first().size)
        assertEquals("LAVENDER", repository.notes.first().first().colorLabel)
        assertEquals(1, repository.memories.first().size)
        assertTrue(repository.trashedEntries.first().isEmpty())

        repository.deleteEntry(entryId)
        repository.emptyTrash()
        assertTrue(repository.trashedEntries.first().isEmpty())
        assertTrue(repository.entries.first().isEmpty())
    }

    @Test
    fun `database migration 1 to 2 preserves existing v1 journal entries notes and memories`() = runTest {
        val dbName = "migration_test_v1_to_v2.db"
        context.deleteDatabase(dbName)

        // Create authentic v1 schema database via framework SQLite
        val rawDb = context.openOrCreateDatabase(dbName, Context.MODE_PRIVATE, null)
        rawDb.execSQL(
            """
            CREATE TABLE IF NOT EXISTS journal_entries (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                title TEXT NOT NULL,
                content TEXT NOT NULL,
                dateEpochDay INTEGER NOT NULL,
                timeMillis INTEGER NOT NULL,
                moodKey TEXT NOT NULL,
                customMoodLabel TEXT NOT NULL,
                weather TEXT NOT NULL,
                location TEXT NOT NULL,
                category TEXT NOT NULL,
                tagsCsv TEXT NOT NULL,
                isFavorite INTEGER NOT NULL,
                isPrivate INTEGER NOT NULL,
                additionalNotes TEXT NOT NULL,
                gratitudeText TEXT NOT NULL,
                highlightsText TEXT NOT NULL,
                challengesText TEXT NOT NULL,
                reflectionsText TEXT NOT NULL,
                accomplishmentsText TEXT NOT NULL,
                customSectionsJson TEXT NOT NULL,
                textAlignment TEXT NOT NULL,
                wordCount INTEGER NOT NULL,
                charCount INTEGER NOT NULL,
                readingTimeMinutes INTEGER NOT NULL,
                templateId INTEGER,
                createdAt INTEGER NOT NULL,
                updatedAt INTEGER NOT NULL
            )
            """.trimIndent()
        )
        rawDb.execSQL(
            """
            CREATE TABLE IF NOT EXISTS notes (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                title TEXT NOT NULL,
                content TEXT NOT NULL,
                noteType TEXT NOT NULL,
                category TEXT NOT NULL,
                tagsCsv TEXT NOT NULL,
                isPinned INTEGER NOT NULL,
                isFavorite INTEGER NOT NULL,
                isArchived INTEGER NOT NULL,
                createdAt INTEGER NOT NULL,
                updatedAt INTEGER NOT NULL
            )
            """.trimIndent()
        )
        rawDb.execSQL(
            """
            CREATE TABLE IF NOT EXISTS memories (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                title TEXT NOT NULL,
                description TEXT NOT NULL,
                dateEpochDay INTEGER NOT NULL,
                category TEXT NOT NULL,
                tagsCsv TEXT NOT NULL,
                isFavorite INTEGER NOT NULL,
                notes TEXT NOT NULL,
                coverAttachmentPath TEXT NOT NULL,
                createdAt INTEGER NOT NULL,
                updatedAt INTEGER NOT NULL
            )
            """.trimIndent()
        )
        rawDb.execSQL(
            "INSERT INTO journal_entries (id, title, content, dateEpochDay, timeMillis, moodKey, customMoodLabel, weather, location, category, tagsCsv, isFavorite, isPrivate, additionalNotes, gratitudeText, highlightsText, challengesText, reflectionsText, accomplishmentsText, customSectionsJson, textAlignment, wordCount, charCount, readingTimeMinutes, templateId, createdAt, updatedAt) VALUES (1, 'Legacy Entry', 'Saved before update', 20000, 1000, 'CALM', '', '', '', 'Daily', '', 1, 0, '', '', '', '', '', '', '', 'START', 3, 19, 1, NULL, 1000, 1000)"
        )
        rawDb.execSQL(
            "INSERT INTO notes (id, title, content, noteType, category, tagsCsv, isPinned, isFavorite, isArchived, createdAt, updatedAt) VALUES (1, 'Legacy Note', 'Old note body', 'Quick notes', 'Personal', '', 1, 0, 0, 1000, 1000)"
        )
        rawDb.execSQL(
            "INSERT INTO memories (id, title, description, dateEpochDay, category, tagsCsv, isFavorite, notes, coverAttachmentPath, createdAt, updatedAt) VALUES (1, 'Legacy Memory', 'Old photo caption', 20000, 'Special moments', '', 0, '', '', 1000, 1000)"
        )
        rawDb.version = 1
        rawDb.close()

        // Run DayNoteDatabase.MIGRATION_1_2 directly via FrameworkSQLiteOpenHelperFactory
        val migratedDb = androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory().create(
            androidx.sqlite.db.SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : androidx.sqlite.db.SupportSQLiteOpenHelper.Callback(2) {
                    override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) {}
                    override fun onUpgrade(db: androidx.sqlite.db.SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
                        if (oldVersion == 1 && newVersion == 2) {
                            DayNoteDatabase.MIGRATION_1_2.migrate(db)
                        }
                    }
                })
                .build()
        )
        val sqlite = migratedDb.writableDatabase
        sqlite.query("SELECT title, dayRating, isDeleted FROM journal_entries WHERE id = 1").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("Legacy Entry", c.getString(0))
            assertEquals(0, c.getInt(1))
            assertEquals(0, c.getInt(2))
        }
        sqlite.query("SELECT title, colorLabel, isDeleted FROM notes WHERE id = 1").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("Legacy Note", c.getString(0))
            assertEquals("", c.getString(1))
            assertEquals(0, c.getInt(2))
        }
        sqlite.query("SELECT title, isDeleted FROM memories WHERE id = 1").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("Legacy Memory", c.getString(0))
            assertEquals(0, c.getInt(1))
        }
        migratedDb.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun `json backup preserves dayRating and colorLabel and loads legacy v1 backups cleanly`() = runTest {
        val today = LocalDate.now().toEpochDay()
        repository.saveEntry(
            JournalEntryEntity(
                title = "Rated Entry",
                content = "Great evening",
                dateEpochDay = today,
                timeMillis = 1000L,
                dayRating = 5
            )
        )
        repository.saveNote(
            NoteEntity(
                title = "Sky Note",
                content = "- [ ] Check flight",
                colorLabel = "SKY"
            )
        )

        val exportManager = ExportBackupManager(context, repository)
        val v2Json = exportManager.buildJsonBackupString()
        repository.deleteAllUserData()
        val restored = exportManager.restoreFromJsonString(v2Json)
        assertEquals(2, restored)
        assertEquals(5, repository.entries.first().first().dayRating)
        assertEquals("SKY", repository.notes.first().first().colorLabel)

        // Legacy JSON backup without dayRating/colorLabel fields
        repository.deleteAllUserData()
        val v1Json = """
            {
              "format": "daynote_backup_v1",
              "version": 1,
              "entries": [{"title":"Old JSON Entry","content":"Legacy body","dateEpochDay":$today,"timeMillis":1000}],
              "notes": [{"title":"Old JSON Note","content":"Legacy note"}]
            }
        """.trimIndent()
        val v1Count = exportManager.restoreFromJsonString(v1Json)
        assertEquals(2, v1Count)
        assertEquals(0, repository.entries.first().first().dayRating)
        assertEquals("", repository.notes.first().first().colorLabel)
    }
}
