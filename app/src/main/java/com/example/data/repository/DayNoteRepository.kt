package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.DayNoteDatabase
import com.example.data.local.DayNoteSeedLibrary
import com.example.data.local.entity.*
import com.example.data.model.DayNoteStats
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

class DayNoteRepository(private val db: DayNoteDatabase) {

    private val journalDao = db.journalDao()
    private val moodDao = db.moodDao()
    private val memoryDao = db.memoryDao()
    private val noteDao = db.noteDao()
    private val gratitudeDao = db.gratitudeDao()
    private val habitDao = db.habitDao()
    private val goalDao = db.goalDao()
    private val reminderDao = db.reminderDao()
    private val metaDao = db.libraryAndMetaDao()

    val entries: Flow<List<JournalEntryEntity>> = journalDao.observeAllEntries()
    val trashedEntries: Flow<List<JournalEntryEntity>> = journalDao.observeTrashedEntries()
    val draft: Flow<JournalDraftEntity?> = journalDao.observeDraft()
    val templates: Flow<List<JournalTemplateEntity>> = journalDao.observeTemplates()
    val moods: Flow<List<MoodRecordEntity>> = moodDao.observeAllMoods()
    val memories: Flow<List<MemoryEntity>> = memoryDao.observeAllMemories()
    val trashedMemories: Flow<List<MemoryEntity>> = memoryDao.observeTrashedMemories()
    val albums: Flow<List<MemoryAlbumEntity>> = memoryDao.observeAlbums()
    val albumItems: Flow<List<MemoryAlbumItemEntity>> = memoryDao.observeAlbumItems()
    val notes: Flow<List<NoteEntity>> = noteDao.observeAllNotes()
    val trashedNotes: Flow<List<NoteEntity>> = noteDao.observeTrashedNotes()
    val gratitudeEntries: Flow<List<GratitudeEntryEntity>> = gratitudeDao.observeAllGratitude()
    val habits: Flow<List<HabitEntity>> = habitDao.observeActiveHabits()
    val habitCompletions: Flow<List<HabitCompletionEntity>> = habitDao.observeAllCompletions()
    val goals: Flow<List<GoalEntity>> = goalDao.observeAllGoals()
    val goalMilestones: Flow<List<GoalMilestoneEntity>> = goalDao.observeAllMilestones()
    val reminders: Flow<List<ReminderEntity>> = reminderDao.observeAllReminders()
    val prompts: Flow<List<WritingPromptEntity>> = metaDao.observePrompts()
    val quotes: Flow<List<QuoteEntity>> = metaDao.observeQuotes()
    val tags: Flow<List<JournalTagEntity>> = metaDao.observeTags()
    val categories: Flow<List<JournalCategoryEntity>> = metaDao.observeCategories()
    val attachments: Flow<List<AttachmentEntity>> = metaDao.observeAllAttachments()

    suspend fun ensureSeeded() {
        db.withTransaction {
            if (metaDao.countPrompts() == 0) {
                metaDao.insertPrompts(DayNoteSeedLibrary.defaultPrompts)
            }
            if (metaDao.countQuotes() == 0) {
                metaDao.insertQuotes(DayNoteSeedLibrary.defaultQuotes)
            }
            if (metaDao.getCategoriesOnce().isEmpty()) {
                metaDao.insertCategories(DayNoteSeedLibrary.defaultCategories)
            }
            if (memoryDao.getAlbumsOnce().isEmpty()) {
                DayNoteSeedLibrary.defaultAlbums.forEach { memoryDao.upsertAlbum(it) }
            }
            if (journalDao.getTemplatesOnce().isEmpty()) {
                DayNoteSeedLibrary.defaultTemplates.forEach { journalDao.upsertTemplate(it) }
            }
        }
    }

    // --- Journal & Draft ---
    suspend fun getEntryById(id: Long): JournalEntryEntity? = journalDao.getEntryById(id)

    suspend fun saveEntry(entry: JournalEntryEntity, pendingAttachments: List<AttachmentEntity> = emptyList()): Long {
        val cleanedWords = computeWordCount(entry)
        val cleanedChars = entry.content.length + entry.title.length
        val readMinutes = if (cleanedWords == 0) 0 else maxOf(1, (cleanedWords + 199) / 200)
        val enriched = entry.copy(
            wordCount = cleanedWords,
            charCount = cleanedChars,
            readingTimeMinutes = readMinutes,
            updatedAt = System.currentTimeMillis()
        )
        return db.withTransaction {
            val savedId = journalDao.upsertEntry(enriched)
            val resolvedId = if (entry.id != 0L) entry.id else savedId
            // Register tags automatically
            entry.tagsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.forEach { tag ->
                metaDao.insertTag(JournalTagEntity(name = tag))
            }
            if (entry.category.isNotBlank()) {
                metaDao.insertCategory(JournalCategoryEntity(name = entry.category.trim(), isPrivateCategory = entry.isPrivate))
            }
            // Persist any new attachments linked to this entry
            pendingAttachments.forEach { att ->
                metaDao.insertAttachment(att.copy(ownerType = "JOURNAL", ownerId = resolvedId, isPrivate = entry.isPrivate))
            }
            // Also sync mood record if a mood was chosen and this is a new entry
            if (entry.moodKey.isNotBlank() && entry.id == 0L) {
                moodDao.insertMood(
                    MoodRecordEntity(
                        dateEpochDay = entry.dateEpochDay,
                        timestamp = entry.timeMillis,
                        moodKey = entry.moodKey,
                        customLabel = entry.customMoodLabel,
                        note = entry.title.ifBlank { "Journal reflection" },
                        entryId = resolvedId
                    )
                )
            }
            journalDao.clearDraft()
            resolvedId
        }
    }

    suspend fun duplicateEntry(entry: JournalEntryEntity): Long {
        val now = System.currentTimeMillis()
        return saveEntry(
            entry.copy(
                id = 0,
                title = if (entry.title.isBlank()) "Copy of Entry" else "${entry.title} (Copy)",
                createdAt = now,
                updatedAt = now
            )
        )
    }

    suspend fun deleteEntry(id: Long) {
        journalDao.softDeleteEntryById(id)
    }

    suspend fun restoreEntry(id: Long) {
        journalDao.restoreEntryById(id)
    }

    suspend fun permanentlyDeleteEntry(id: Long) {
        db.withTransaction {
            metaDao.deleteAttachmentsFor("JOURNAL", id)
            journalDao.deleteEntryById(id)
        }
    }

    suspend fun toggleEntryFavorite(id: Long, favorite: Boolean) = journalDao.setFavorite(id, favorite)

    suspend fun saveDraft(draft: JournalDraftEntity) = journalDao.saveDraft(draft.copy(id = 1L, updatedAt = System.currentTimeMillis()))
    suspend fun getDraftOnce(): JournalDraftEntity? = journalDao.getDraftOnce()
    suspend fun clearDraft() = journalDao.clearDraft()

    suspend fun saveTemplate(template: JournalTemplateEntity): Long = journalDao.upsertTemplate(template)
    suspend fun deleteCustomTemplate(id: Long) = journalDao.deleteCustomTemplate(id)

    // --- Moods ---
    suspend fun addMoodRecord(mood: MoodRecordEntity): Long = moodDao.insertMood(mood)
    suspend fun deleteMoodRecord(id: Long) = moodDao.deleteMoodById(id)

    // --- Memories & Albums ---
    suspend fun saveMemory(memory: MemoryEntity, albumIds: List<Long>, newAttachments: List<AttachmentEntity>): Long {
        return db.withTransaction {
            val savedId = memoryDao.upsertMemory(memory.copy(updatedAt = System.currentTimeMillis()))
            val resolvedId = if (memory.id != 0L) memory.id else savedId
            memory.tagsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.forEach {
                metaDao.insertTag(JournalTagEntity(name = it))
            }
            albumIds.forEach { albumId ->
                memoryDao.addMemoryToAlbum(MemoryAlbumItemEntity(albumId = albumId, memoryId = resolvedId))
            }
            newAttachments.forEach { att ->
                metaDao.insertAttachment(att.copy(ownerType = "MEMORY", ownerId = resolvedId))
            }
            resolvedId
        }
    }

    suspend fun deleteMemory(id: Long) {
        memoryDao.softDeleteMemoryById(id)
    }

    suspend fun restoreMemory(id: Long) {
        memoryDao.restoreMemoryById(id)
    }

    suspend fun permanentlyDeleteMemory(id: Long) {
        db.withTransaction {
            metaDao.deleteAttachmentsFor("MEMORY", id)
            memoryDao.deleteMemoryById(id)
        }
    }

    suspend fun toggleMemoryFavorite(id: Long, favorite: Boolean) = memoryDao.setMemoryFavorite(id, favorite)
    suspend fun createAlbum(name: String, description: String): Long =
        memoryDao.upsertAlbum(MemoryAlbumEntity(name = name.trim(), description = description.trim()))
    suspend fun deleteAlbum(id: Long) = memoryDao.deleteAlbumById(id)
    suspend fun toggleMemoryInAlbum(albumId: Long, memoryId: Long, currentlyIn: Boolean) {
        if (currentlyIn) memoryDao.removeMemoryFromAlbum(albumId, memoryId)
        else memoryDao.addMemoryToAlbum(MemoryAlbumItemEntity(albumId, memoryId))
    }

    // --- Notes ---
    suspend fun saveNote(note: NoteEntity, newAttachments: List<AttachmentEntity> = emptyList()): Long {
        return db.withTransaction {
            val savedId = noteDao.upsertNote(note.copy(updatedAt = System.currentTimeMillis()))
            val resolvedId = if (note.id != 0L) note.id else savedId
            note.tagsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.forEach {
                metaDao.insertTag(JournalTagEntity(name = it))
            }
            newAttachments.forEach { att ->
                metaDao.insertAttachment(att.copy(ownerType = "NOTE", ownerId = resolvedId))
            }
            resolvedId
        }
    }

    suspend fun deleteNote(id: Long) {
        noteDao.softDeleteNoteById(id)
    }

    suspend fun restoreNote(id: Long) {
        noteDao.restoreNoteById(id)
    }

    suspend fun permanentlyDeleteNote(id: Long) {
        db.withTransaction {
            metaDao.deleteAttachmentsFor("NOTE", id)
            noteDao.deleteNoteById(id)
        }
    }

    suspend fun emptyTrash() {
        db.withTransaction {
            journalDao.purgeTrashedEntries()
            noteDao.purgeTrashedNotes()
            memoryDao.purgeTrashedMemories()
        }
    }

    // --- Gratitude ---
    suspend fun saveGratitude(entry: GratitudeEntryEntity): Long =
        gratitudeDao.upsertGratitude(entry.copy(updatedAt = System.currentTimeMillis()))
    suspend fun deleteGratitude(id: Long) = gratitudeDao.deleteGratitudeById(id)

    // --- Habits ---
    suspend fun saveHabit(habit: HabitEntity): Long = habitDao.upsertHabit(habit)
    suspend fun deleteHabit(id: Long) = habitDao.deleteHabitById(id)
    suspend fun toggleHabitCompletion(habitId: Long, epochDay: Long): Boolean {
        return db.withTransaction {
            val existing = habitDao.findCompletion(habitId, epochDay)
            if (existing != null) {
                habitDao.removeCompletion(habitId, epochDay)
                false
            } else {
                habitDao.insertCompletion(HabitCompletionEntity(habitId = habitId, dateEpochDay = epochDay))
                true
            }
        }
    }

    // --- Goals ---
    suspend fun saveGoal(goal: GoalEntity): Long =
        goalDao.upsertGoal(goal.copy(updatedAt = System.currentTimeMillis()))
    suspend fun deleteGoal(id: Long) = goalDao.deleteGoalById(id)
    suspend fun saveMilestone(milestone: GoalMilestoneEntity): Long = goalDao.upsertMilestone(milestone)
    suspend fun deleteMilestone(id: Long) = goalDao.deleteMilestoneById(id)

    // --- Reminders ---
    suspend fun saveReminder(reminder: ReminderEntity): Long = reminderDao.upsertReminder(reminder)
    suspend fun deleteReminder(id: Long) = reminderDao.deleteReminderById(id)

    // --- Prompts, Quotes, Tags, Categories, Attachments ---
    suspend fun togglePromptFavorite(id: Long, favorite: Boolean) = metaDao.setPromptFavorite(id, favorite)
    suspend fun addCustomPrompt(text: String, category: String) =
        metaDao.upsertPrompt(WritingPromptEntity(text = text.trim(), category = category, isCustom = true))
    suspend fun toggleQuoteFavorite(id: Long, favorite: Boolean) = metaDao.setQuoteFavorite(id, favorite)
    suspend fun addTag(name: String) = metaDao.insertTag(JournalTagEntity(name = name.trim()))
    suspend fun deleteTag(id: Long) = metaDao.deleteTagById(id)
    suspend fun addCategory(name: String, isPrivate: Boolean) =
        metaDao.insertCategory(JournalCategoryEntity(name = name.trim(), isPrivateCategory = isPrivate))
    suspend fun deleteCategory(id: Long) = metaDao.deleteCategoryById(id)
    suspend fun deleteAttachment(id: Long) = metaDao.deleteAttachmentById(id)
    fun observeAttachmentsFor(ownerType: String, ownerId: Long): Flow<List<AttachmentEntity>> =
        metaDao.observeAttachmentsFor(ownerType, ownerId)

    // --- Real Calculated Statistics ---
    val statistics: Flow<DayNoteStats> = combine(
        entries,
        memories,
        moods,
        habitCompletions,
        goals
    ) { entryList, memoryList, moodList, completionList, goalList ->
        calculateStats(entryList, memoryList, moodList, completionList, goalList)
    }

    // --- Snapshot & Restore & Wipe ---
    suspend fun getAllEntriesOnce() = journalDao.getAllEntriesOnce()
    suspend fun getAllMemoriesOnce() = memoryDao.getAllMemoriesOnce()
    suspend fun getAllAlbumsOnce() = memoryDao.getAlbumsOnce()
    suspend fun getAllAlbumItemsOnce() = memoryDao.getAlbumItemsOnce()
    suspend fun getAllNotesOnce() = noteDao.getAllNotesOnce()
    suspend fun getAllMoodsOnce() = moodDao.getAllMoodsOnce()
    suspend fun getAllGratitudeOnce() = gratitudeDao.getAllGratitudeOnce()
    suspend fun getAllHabitsOnce() = habitDao.getAllHabitsOnce()
    suspend fun getAllHabitCompletionsOnce() = habitDao.getAllCompletionsOnce()
    suspend fun getAllGoalsOnce() = goalDao.getAllGoalsOnce()
    suspend fun getAllGoalMilestonesOnce() = goalDao.getAllMilestonesOnce()
    suspend fun getAllRemindersOnce() = reminderDao.getAllRemindersOnce()
    suspend fun getAllTagsOnce() = metaDao.getTagsOnce()
    suspend fun getAllCategoriesOnce() = metaDao.getCategoriesOnce()
    suspend fun getAllAttachmentsOnce() = metaDao.getAllAttachmentsOnce()

    suspend fun deleteAllUserData() {
        db.withTransaction {
            journalDao.deleteAllEntries()
            journalDao.clearDraft()
            moodDao.deleteAllMoods()
            memoryDao.deleteAllMemories()
            memoryDao.deleteCustomAlbums()
            noteDao.deleteAllNotes()
            gratitudeDao.deleteAllGratitude()
            habitDao.deleteAllHabits()
            goalDao.deleteAllGoals()
            reminderDao.deleteAllReminders()
            metaDao.deleteAllAttachments()
            metaDao.deleteAllTags()
        }
    }

    suspend fun restoreFromBackupData(
        entriesList: List<JournalEntryEntity>,
        moodsList: List<MoodRecordEntity>,
        memoriesList: List<MemoryEntity>,
        notesList: List<NoteEntity>,
        gratitudeList: List<GratitudeEntryEntity>,
        habitsList: List<HabitEntity>,
        completionsList: List<HabitCompletionEntity>,
        goalsList: List<GoalEntity>,
        milestonesList: List<GoalMilestoneEntity>,
        remindersList: List<ReminderEntity>
    ) {
        db.withTransaction {
            deleteAllUserData()
            entriesList.forEach { journalDao.upsertEntry(it) }
            moodsList.forEach { moodDao.insertMood(it) }
            memoriesList.forEach { memoryDao.upsertMemory(it) }
            notesList.forEach { noteDao.upsertNote(it) }
            gratitudeList.forEach { gratitudeDao.upsertGratitude(it) }
            habitsList.forEach { habitDao.upsertHabit(it) }
            completionsList.forEach { habitDao.insertCompletion(it) }
            goalsList.forEach { goalDao.upsertGoal(it) }
            milestonesList.forEach { goalDao.upsertMilestone(it) }
            remindersList.forEach { reminderDao.upsertReminder(it) }
        }
    }

    companion object {
        fun computeWordCount(entry: JournalEntryEntity): Int {
            val combined = listOf(
                entry.title,
                entry.content,
                entry.gratitudeText,
                entry.highlightsText,
                entry.challengesText,
                entry.reflectionsText,
                entry.accomplishmentsText,
                entry.additionalNotes
            ).joinToString(" ")
            return countWords(combined)
        }

        fun countWords(text: String): Int {
            val trimmed = text.trim()
            if (trimmed.isEmpty()) return 0
            return trimmed.split(Regex("\\s+")).count { it.isNotBlank() }
        }

        fun calculateHabitStreak(completions: List<HabitCompletionEntity>, habitId: Long, today: LocalDate = LocalDate.now()): Int {
            val days = completions.filter { it.habitId == habitId }.map { it.dateEpochDay }.toSet()
            if (days.isEmpty()) return 0
            var cursor = today.toEpochDay()
            if (cursor !in days) {
                cursor -= 1
                if (cursor !in days) return 0
            }
            var streak = 0
            while (cursor in days) {
                streak++
                cursor--
            }
            return streak
        }

        fun calculateStats(
            entries: List<JournalEntryEntity>,
            memories: List<MemoryEntity>,
            moods: List<MoodRecordEntity>,
            completions: List<HabitCompletionEntity>,
            goals: List<GoalEntity>,
            today: LocalDate = LocalDate.now()
        ): DayNoteStats {
            val totalEntries = entries.size
            val totalWords = entries.sumOf { it.wordCount }
            val averageWords = if (totalEntries > 0) totalWords / totalEntries else 0
            val todayEpoch = today.toEpochDay()
            val weekAgoEpoch = today.minusDays(6).toEpochDay()
            val monthStartEpoch = today.withDayOfMonth(1).toEpochDay()

            val uniqueDays = entries.map { it.dateEpochDay }.distinct().sorted()
            var longestStreak = 0
            var running = 0
            var prevDay: Long? = null
            for (d in uniqueDays) {
                if (prevDay != null && d == prevDay + 1L) {
                    running++
                } else {
                    running = 1
                }
                if (running > longestStreak) longestStreak = running
                prevDay = d
            }

            val daySet = uniqueDays.toSet()
            var currentStreak = 0
            var cursor = todayEpoch
            if (cursor !in daySet) cursor -= 1L
            while (cursor in daySet) {
                currentStreak++
                cursor--
            }

            val moodCounts = mutableMapOf<String, Int>()
            moods.forEach { m ->
                val label = if (m.moodKey == "CUSTOM" && m.customLabel.isNotBlank()) m.customLabel else m.moodKey
                if (label.isNotBlank()) {
                    moodCounts[label] = (moodCounts[label] ?: 0) + 1
                }
            }
            // If moods table is empty but entries have moods, don't double-count entries that already spawned mood records
            if (moods.isEmpty()) {
                entries.forEach { e ->
                    if (e.moodKey.isNotBlank()) {
                        moodCounts[e.moodKey] = (moodCounts[e.moodKey] ?: 0) + 1
                    }
                }
            }

            val tagFreq = mutableMapOf<String, Int>()
            entries.forEach { e ->
                e.tagsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.forEach { tag ->
                    tagFreq[tag] = (tagFreq[tag] ?: 0) + 1
                }
            }
            memories.forEach { m ->
                m.tagsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.forEach { tag ->
                    tagFreq[tag] = (tagFreq[tag] ?: 0) + 1
                }
            }

            val last7 = (6 downTo 0).map { offset ->
                val day = today.minusDays(offset.toLong()).toEpochDay()
                day to entries.count { it.dateEpochDay == day }
            }

            val monthFormatter = DateTimeFormatter.ofPattern("MMM", Locale.getDefault())
            val last6Months = (5 downTo 0).map { offset ->
                val targetMonth = today.minusMonths(offset.toLong())
                val start = targetMonth.withDayOfMonth(1).toEpochDay()
                val end = targetMonth.withDayOfMonth(targetMonth.lengthOfMonth()).toEpochDay()
                targetMonth.format(monthFormatter) to entries.count { it.dateEpochDay in start..end }
            }

            val weeklyEntries = entries.filter { it.dateEpochDay in weekAgoEpoch..todayEpoch }
            val wordsThisWeek = weeklyEntries.sumOf { it.wordCount }
            val activeDaysThisWeek = weeklyEntries.map { it.dateEpochDay }.distinct().size
            val habitsCompletedThisWeek = completions.count { it.dateEpochDay in weekAgoEpoch..todayEpoch }
            val weeklyMoodMap = mutableMapOf<String, Int>()
            moods.filter { it.dateEpochDay in weekAgoEpoch..todayEpoch }.forEach { m ->
                if (m.moodKey.isNotBlank()) weeklyMoodMap[m.moodKey] = (weeklyMoodMap[m.moodKey] ?: 0) + 1
            }
            if (weeklyMoodMap.isEmpty()) {
                weeklyEntries.forEach { e ->
                    if (e.moodKey.isNotBlank()) weeklyMoodMap[e.moodKey] = (weeklyMoodMap[e.moodKey] ?: 0) + 1
                }
            }
            val dominantWeeklyMood = weeklyMoodMap.maxByOrNull { it.value }?.key ?: ""

            val goalPercent = if (goals.isEmpty()) 0 else (goals.count { it.isCompleted } * 100) / goals.size

            return DayNoteStats(
                totalEntries = totalEntries,
                totalWords = totalWords,
                totalMemories = memories.size,
                currentWritingStreak = currentStreak,
                longestWritingStreak = longestStreak,
                averageWordsPerEntry = averageWords,
                entriesThisMonth = entries.count { it.dateEpochDay >= monthStartEpoch },
                entriesThisWeek = weeklyEntries.size,
                wordsThisWeek = wordsThisWeek,
                activeDaysThisWeek = activeDaysThisWeek,
                habitsCompletedThisWeek = habitsCompletedThisWeek,
                dominantWeeklyMood = dominantWeeklyMood,
                favoriteEntriesCount = entries.count { it.isFavorite },
                totalHabitsCompleted = completions.size,
                goalCompletionPercent = goalPercent,
                moodCounts = moodCounts,
                topTags = tagFreq.entries.sortedByDescending { it.value }.take(8).map { it.key to it.value },
                last7DaysActivity = last7,
                last6MonthsActivity = last6Months
            )
        }
    }
}
