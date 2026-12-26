package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.*
import kotlinx.coroutines.flow.Flow

@Dao
interface JournalDao {
    @Query("SELECT * FROM journal_entries WHERE isDeleted = 0 ORDER BY dateEpochDay DESC, timeMillis DESC")
    fun observeAllEntries(): Flow<List<JournalEntryEntity>>

    @Query("SELECT * FROM journal_entries WHERE isDeleted = 1 ORDER BY deletedAt DESC, updatedAt DESC")
    fun observeTrashedEntries(): Flow<List<JournalEntryEntity>>

    @Query("SELECT * FROM journal_entries WHERE isDeleted = 0 ORDER BY dateEpochDay DESC, timeMillis DESC")
    suspend fun getAllEntriesOnce(): List<JournalEntryEntity>

    @Query("SELECT * FROM journal_entries WHERE id = :id")
    suspend fun getEntryById(id: Long): JournalEntryEntity?

    @Query("SELECT * FROM journal_entries WHERE isDeleted = 0 AND dateEpochDay = :epochDay ORDER BY timeMillis DESC")
    fun observeEntriesByDate(epochDay: Long): Flow<List<JournalEntryEntity>>

    @Query("SELECT * FROM journal_entries WHERE isDeleted = 0 AND isFavorite = 1 ORDER BY dateEpochDay DESC")
    fun observeFavoriteEntries(): Flow<List<JournalEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEntry(entry: JournalEntryEntity): Long

    @Query("UPDATE journal_entries SET isDeleted = 1, deletedAt = :now, updatedAt = :now WHERE id = :id")
    suspend fun softDeleteEntryById(id: Long, now: Long = System.currentTimeMillis())

    @Query("UPDATE journal_entries SET isDeleted = 0, deletedAt = NULL, updatedAt = :now WHERE id = :id")
    suspend fun restoreEntryById(id: Long, now: Long = System.currentTimeMillis())

    @Query("DELETE FROM journal_entries WHERE id = :id")
    suspend fun deleteEntryById(id: Long)

    @Query("DELETE FROM journal_entries WHERE isDeleted = 1")
    suspend fun purgeTrashedEntries()

    @Query("UPDATE journal_entries SET isFavorite = :favorite, updatedAt = :now WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean, now: Long = System.currentTimeMillis())

    @Query("SELECT * FROM journal_drafts WHERE id = 1")
    fun observeDraft(): Flow<JournalDraftEntity?>

    @Query("SELECT * FROM journal_drafts WHERE id = 1")
    suspend fun getDraftOnce(): JournalDraftEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveDraft(draft: JournalDraftEntity)

    @Query("DELETE FROM journal_drafts")
    suspend fun clearDraft()

    @Query("SELECT * FROM journal_templates ORDER BY isBuiltIn DESC, createdAt ASC")
    fun observeTemplates(): Flow<List<JournalTemplateEntity>>

    @Query("SELECT * FROM journal_templates ORDER BY isBuiltIn DESC, createdAt ASC")
    suspend fun getTemplatesOnce(): List<JournalTemplateEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTemplate(template: JournalTemplateEntity): Long

    @Query("DELETE FROM journal_templates WHERE id = :id AND isBuiltIn = 0")
    suspend fun deleteCustomTemplate(id: Long)

    @Query("DELETE FROM journal_entries")
    suspend fun deleteAllEntries()
}

@Dao
interface MoodDao {
    @Query("SELECT * FROM mood_records ORDER BY dateEpochDay DESC, timestamp DESC")
    fun observeAllMoods(): Flow<List<MoodRecordEntity>>

    @Query("SELECT * FROM mood_records ORDER BY dateEpochDay DESC, timestamp DESC")
    suspend fun getAllMoodsOnce(): List<MoodRecordEntity>

    @Query("SELECT * FROM mood_records WHERE dateEpochDay = :epochDay ORDER BY timestamp DESC")
    fun observeMoodsByDate(epochDay: Long): Flow<List<MoodRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMood(mood: MoodRecordEntity): Long

    @Query("DELETE FROM mood_records WHERE id = :id")
    suspend fun deleteMoodById(id: Long)

    @Query("DELETE FROM mood_records")
    suspend fun deleteAllMoods()
}

@Dao
interface MemoryDao {
    @Query("SELECT * FROM memories WHERE isDeleted = 0 ORDER BY dateEpochDay DESC, createdAt DESC")
    fun observeAllMemories(): Flow<List<MemoryEntity>>

    @Query("SELECT * FROM memories WHERE isDeleted = 1 ORDER BY deletedAt DESC, updatedAt DESC")
    fun observeTrashedMemories(): Flow<List<MemoryEntity>>

    @Query("SELECT * FROM memories WHERE isDeleted = 0 ORDER BY dateEpochDay DESC, createdAt DESC")
    suspend fun getAllMemoriesOnce(): List<MemoryEntity>

    @Query("SELECT * FROM memories WHERE id = :id")
    suspend fun getMemoryById(id: Long): MemoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMemory(memory: MemoryEntity): Long

    @Query("UPDATE memories SET isDeleted = 1, deletedAt = :now, updatedAt = :now WHERE id = :id")
    suspend fun softDeleteMemoryById(id: Long, now: Long = System.currentTimeMillis())

    @Query("UPDATE memories SET isDeleted = 0, deletedAt = NULL, updatedAt = :now WHERE id = :id")
    suspend fun restoreMemoryById(id: Long, now: Long = System.currentTimeMillis())

    @Query("DELETE FROM memories WHERE id = :id")
    suspend fun deleteMemoryById(id: Long)

    @Query("DELETE FROM memories WHERE isDeleted = 1")
    suspend fun purgeTrashedMemories()

    @Query("UPDATE memories SET isFavorite = :favorite, updatedAt = :now WHERE id = :id")
    suspend fun setMemoryFavorite(id: Long, favorite: Boolean, now: Long = System.currentTimeMillis())

    @Query("SELECT * FROM memory_albums ORDER BY isDefault DESC, createdAt ASC")
    fun observeAlbums(): Flow<List<MemoryAlbumEntity>>

    @Query("SELECT * FROM memory_albums ORDER BY isDefault DESC, createdAt ASC")
    suspend fun getAlbumsOnce(): List<MemoryAlbumEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAlbum(album: MemoryAlbumEntity): Long

    @Query("DELETE FROM memory_albums WHERE id = :id")
    suspend fun deleteAlbumById(id: Long)

    @Query("SELECT * FROM memory_album_items")
    fun observeAlbumItems(): Flow<List<MemoryAlbumItemEntity>>

    @Query("SELECT * FROM memory_album_items")
    suspend fun getAlbumItemsOnce(): List<MemoryAlbumItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addMemoryToAlbum(item: MemoryAlbumItemEntity)

    @Query("DELETE FROM memory_album_items WHERE albumId = :albumId AND memoryId = :memoryId")
    suspend fun removeMemoryFromAlbum(albumId: Long, memoryId: Long)

    @Query("DELETE FROM memories")
    suspend fun deleteAllMemories()

    @Query("DELETE FROM memory_albums WHERE isDefault = 0")
    suspend fun deleteCustomAlbums()
}

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes WHERE isDeleted = 0 ORDER BY isPinned DESC, updatedAt DESC")
    fun observeAllNotes(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE isDeleted = 1 ORDER BY deletedAt DESC, updatedAt DESC")
    fun observeTrashedNotes(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE isDeleted = 0 ORDER BY isPinned DESC, updatedAt DESC")
    suspend fun getAllNotesOnce(): List<NoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNote(note: NoteEntity): Long

    @Query("UPDATE notes SET isDeleted = 1, deletedAt = :now, updatedAt = :now WHERE id = :id")
    suspend fun softDeleteNoteById(id: Long, now: Long = System.currentTimeMillis())

    @Query("UPDATE notes SET isDeleted = 0, deletedAt = NULL, updatedAt = :now WHERE id = :id")
    suspend fun restoreNoteById(id: Long, now: Long = System.currentTimeMillis())

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteNoteById(id: Long)

    @Query("DELETE FROM notes WHERE isDeleted = 1")
    suspend fun purgeTrashedNotes()

    @Query("DELETE FROM notes")
    suspend fun deleteAllNotes()
}

@Dao
interface GratitudeDao {
    @Query("SELECT * FROM gratitude_entries ORDER BY dateEpochDay DESC, createdAt DESC")
    fun observeAllGratitude(): Flow<List<GratitudeEntryEntity>>

    @Query("SELECT * FROM gratitude_entries ORDER BY dateEpochDay DESC, createdAt DESC")
    suspend fun getAllGratitudeOnce(): List<GratitudeEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGratitude(entry: GratitudeEntryEntity): Long

    @Query("DELETE FROM gratitude_entries WHERE id = :id")
    suspend fun deleteGratitudeById(id: Long)

    @Query("DELETE FROM gratitude_entries")
    suspend fun deleteAllGratitude()
}

@Dao
interface HabitDao {
    @Query("SELECT * FROM habits WHERE isArchived = 0 ORDER BY createdAt ASC")
    fun observeActiveHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits ORDER BY createdAt ASC")
    suspend fun getAllHabitsOnce(): List<HabitEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHabit(habit: HabitEntity): Long

    @Query("DELETE FROM habits WHERE id = :id")
    suspend fun deleteHabitById(id: Long)

    @Query("SELECT * FROM habit_completions ORDER BY dateEpochDay DESC")
    fun observeAllCompletions(): Flow<List<HabitCompletionEntity>>

    @Query("SELECT * FROM habit_completions ORDER BY dateEpochDay DESC")
    suspend fun getAllCompletionsOnce(): List<HabitCompletionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCompletion(completion: HabitCompletionEntity): Long

    @Query("DELETE FROM habit_completions WHERE habitId = :habitId AND dateEpochDay = :epochDay")
    suspend fun removeCompletion(habitId: Long, epochDay: Long)

    @Query("SELECT * FROM habit_completions WHERE habitId = :habitId AND dateEpochDay = :epochDay LIMIT 1")
    suspend fun findCompletion(habitId: Long, epochDay: Long): HabitCompletionEntity?

    @Query("DELETE FROM habits")
    suspend fun deleteAllHabits()
}

@Dao
interface GoalDao {
    @Query("SELECT * FROM goals ORDER BY isCompleted ASC, createdAt DESC")
    fun observeAllGoals(): Flow<List<GoalEntity>>

    @Query("SELECT * FROM goals ORDER BY isCompleted ASC, createdAt DESC")
    suspend fun getAllGoalsOnce(): List<GoalEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGoal(goal: GoalEntity): Long

    @Query("DELETE FROM goals WHERE id = :id")
    suspend fun deleteGoalById(id: Long)

    @Query("SELECT * FROM goal_milestones ORDER BY sortOrder ASC, id ASC")
    fun observeAllMilestones(): Flow<List<GoalMilestoneEntity>>

    @Query("SELECT * FROM goal_milestones ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllMilestonesOnce(): List<GoalMilestoneEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMilestone(milestone: GoalMilestoneEntity): Long

    @Query("DELETE FROM goal_milestones WHERE id = :id")
    suspend fun deleteMilestoneById(id: Long)

    @Query("DELETE FROM goals")
    suspend fun deleteAllGoals()
}

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminders ORDER BY isCompleted ASC, hour ASC, minute ASC")
    fun observeAllReminders(): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminders ORDER BY hour ASC, minute ASC")
    suspend fun getAllRemindersOnce(): List<ReminderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReminder(reminder: ReminderEntity): Long

    @Query("DELETE FROM reminders WHERE id = :id")
    suspend fun deleteReminderById(id: Long)

    @Query("DELETE FROM reminders")
    suspend fun deleteAllReminders()
}

@Dao
interface LibraryAndMetaDao {
    @Query("SELECT * FROM writing_prompts ORDER BY isFavorite DESC, id ASC")
    fun observePrompts(): Flow<List<WritingPromptEntity>>

    @Query("SELECT COUNT(*) FROM writing_prompts")
    suspend fun countPrompts(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPrompts(prompts: List<WritingPromptEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPrompt(prompt: WritingPromptEntity): Long

    @Query("UPDATE writing_prompts SET isFavorite = :favorite WHERE id = :id")
    suspend fun setPromptFavorite(id: Long, favorite: Boolean)

    @Query("SELECT * FROM quotes ORDER BY isFavorite DESC, id ASC")
    fun observeQuotes(): Flow<List<QuoteEntity>>

    @Query("SELECT COUNT(*) FROM quotes")
    suspend fun countQuotes(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuotes(quotes: List<QuoteEntity>)

    @Query("UPDATE quotes SET isFavorite = :favorite WHERE id = :id")
    suspend fun setQuoteFavorite(id: Long, favorite: Boolean)

    @Query("SELECT * FROM journal_tags ORDER BY name ASC")
    fun observeTags(): Flow<List<JournalTagEntity>>

    @Query("SELECT * FROM journal_tags ORDER BY name ASC")
    suspend fun getTagsOnce(): List<JournalTagEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTag(tag: JournalTagEntity): Long

    @Query("DELETE FROM journal_tags WHERE id = :id")
    suspend fun deleteTagById(id: Long)

    @Query("SELECT * FROM journal_categories ORDER BY name ASC")
    fun observeCategories(): Flow<List<JournalCategoryEntity>>

    @Query("SELECT * FROM journal_categories ORDER BY name ASC")
    suspend fun getCategoriesOnce(): List<JournalCategoryEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCategory(category: JournalCategoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCategories(categories: List<JournalCategoryEntity>)

    @Query("DELETE FROM journal_categories WHERE id = :id")
    suspend fun deleteCategoryById(id: Long)

    @Query("SELECT * FROM attachments ORDER BY createdAt DESC")
    fun observeAllAttachments(): Flow<List<AttachmentEntity>>

    @Query("SELECT * FROM attachments ORDER BY createdAt DESC")
    suspend fun getAllAttachmentsOnce(): List<AttachmentEntity>

    @Query("SELECT * FROM attachments WHERE ownerType = :ownerType AND ownerId = :ownerId ORDER BY createdAt ASC")
    fun observeAttachmentsFor(ownerType: String, ownerId: Long): Flow<List<AttachmentEntity>>

    @Query("SELECT * FROM attachments WHERE ownerType = :ownerType AND ownerId = :ownerId ORDER BY createdAt ASC")
    suspend fun getAttachmentsForOnce(ownerType: String, ownerId: Long): List<AttachmentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttachment(attachment: AttachmentEntity): Long

    @Query("DELETE FROM attachments WHERE id = :id")
    suspend fun deleteAttachmentById(id: Long)

    @Query("DELETE FROM attachments WHERE ownerType = :ownerType AND ownerId = :ownerId")
    suspend fun deleteAttachmentsFor(ownerType: String, ownerId: Long)

    @Query("DELETE FROM attachments")
    suspend fun deleteAllAttachments()

    @Query("DELETE FROM journal_tags")
    suspend fun deleteAllTags()
}
