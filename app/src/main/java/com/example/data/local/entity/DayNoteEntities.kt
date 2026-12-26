package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "journal_entries",
    indices = [Index("dateEpochDay"), Index("moodKey"), Index("category"), Index("isFavorite")]
)
data class JournalEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val content: String,
    val dateEpochDay: Long,
    val timeMillis: Long,
    val moodKey: String = "",
    val customMoodLabel: String = "",
    val weather: String = "",
    val location: String = "",
    val category: String = "Daily",
    val tagsCsv: String = "",
    val isFavorite: Boolean = false,
    val isPrivate: Boolean = false,
    val additionalNotes: String = "",
    val gratitudeText: String = "",
    val highlightsText: String = "",
    val challengesText: String = "",
    val reflectionsText: String = "",
    val accomplishmentsText: String = "",
    val customSectionsJson: String = "",
    val textAlignment: String = "START",
    val wordCount: Int = 0,
    val charCount: Int = 0,
    val readingTimeMinutes: Int = 1,
    val templateId: Long? = null,
    val dayRating: Int = 0,
    val isDeleted: Boolean = false,
    val deletedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "journal_drafts")
data class JournalDraftEntity(
    @PrimaryKey val id: Long = 1L,
    val targetEntryId: Long? = null,
    val title: String = "",
    val content: String = "",
    val dateEpochDay: Long = 0L,
    val timeMillis: Long = System.currentTimeMillis(),
    val moodKey: String = "",
    val customMoodLabel: String = "",
    val weather: String = "",
    val location: String = "",
    val category: String = "Daily",
    val tagsCsv: String = "",
    val isFavorite: Boolean = false,
    val isPrivate: Boolean = false,
    val additionalNotes: String = "",
    val gratitudeText: String = "",
    val highlightsText: String = "",
    val challengesText: String = "",
    val reflectionsText: String = "",
    val accomplishmentsText: String = "",
    val textAlignment: String = "START",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "mood_records",
    indices = [Index("dateEpochDay"), Index("moodKey")]
)
data class MoodRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateEpochDay: Long,
    val timestamp: Long = System.currentTimeMillis(),
    val moodKey: String,
    val customLabel: String = "",
    val note: String = "",
    val entryId: Long? = null
)

@Entity(
    tableName = "memories",
    indices = [Index("dateEpochDay"), Index("category"), Index("isFavorite")]
)
data class MemoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String,
    val dateEpochDay: Long,
    val category: String = "Special moments",
    val tagsCsv: String = "",
    val isFavorite: Boolean = false,
    val notes: String = "",
    val coverAttachmentPath: String = "",
    val isDeleted: Boolean = false,
    val deletedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "memory_albums")
data class MemoryAlbumEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    val coverPath: String = "",
    val isDefault: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "memory_album_items",
    primaryKeys = ["albumId", "memoryId"],
    foreignKeys = [
        ForeignKey(
            entity = MemoryAlbumEntity::class,
            parentColumns = ["id"],
            childColumns = ["albumId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = MemoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["memoryId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("albumId"), Index("memoryId")]
)
data class MemoryAlbumItemEntity(
    val albumId: Long,
    val memoryId: Long,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "notes",
    indices = [Index("isPinned"), Index("isArchived"), Index("updatedAt")]
)
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val content: String,
    val noteType: String = "Quick notes",
    val category: String = "Personal",
    val tagsCsv: String = "",
    val isPinned: Boolean = false,
    val isFavorite: Boolean = false,
    val isArchived: Boolean = false,
    val colorLabel: String = "",
    val isDeleted: Boolean = false,
    val deletedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "gratitude_entries",
    indices = [Index("dateEpochDay")]
)
data class GratitudeEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateEpochDay: Long,
    val itemsSerialized: String,
    val reflection: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    val category: String = "Wellness",
    val scheduleType: String = "DAILY",
    val customDaysCsv: String = "1,2,3,4,5,6,7",
    val targetPerWeek: Int = 7,
    val reminderHour: Int? = null,
    val reminderMinute: Int? = null,
    val colorToken: String = "lavender",
    val isArchived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "habit_completions",
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("habitId"), Index(value = ["habitId", "dateEpochDay"], unique = true)]
)
data class HabitCompletionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val habitId: Long,
    val dateEpochDay: Long,
    val completedAt: Long = System.currentTimeMillis(),
    val note: String = ""
)

@Entity(tableName = "goals")
data class GoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val category: String = "Personal",
    val targetDateEpochDay: Long? = null,
    val notes: String = "",
    val isCompleted: Boolean = false,
    val completedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "goal_milestones",
    foreignKeys = [
        ForeignKey(
            entity = GoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["goalId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("goalId")]
)
data class GoalMilestoneEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val goalId: Long,
    val title: String,
    val isCompleted: Boolean = false,
    val sortOrder: Int = 0
)

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val category: String = "Daily journaling",
    val hour: Int = 20,
    val minute: Int = 0,
    val recurrence: String = "DAILY",
    val daysOfWeekCsv: String = "1,2,3,4,5,6,7",
    val triggerDateEpochDay: Long? = null,
    val isEnabled: Boolean = true,
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "writing_prompts")
data class WritingPromptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val category: String,
    val isFavorite: Boolean = false,
    val isCustom: Boolean = false
)

@Entity(tableName = "quotes")
data class QuoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val author: String,
    val category: String,
    val isFavorite: Boolean = false
)

@Entity(
    tableName = "journal_tags",
    indices = [Index(value = ["name"], unique = true)]
)
data class JournalTagEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "journal_categories",
    indices = [Index(value = ["name"], unique = true)]
)
data class JournalCategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val isPrivateCategory: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "attachments",
    indices = [Index(value = ["ownerType", "ownerId"])]
)
data class AttachmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ownerType: String, // JOURNAL, MEMORY, NOTE
    val ownerId: Long,
    val mediaType: String, // PHOTO, VIDEO, AUDIO
    val filePath: String,
    val displayName: String = "",
    val sizeBytes: Long = 0L,
    val durationMs: Long = 0L,
    val isPrivate: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "journal_templates")
data class JournalTemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    val defaultTitle: String = "",
    val bodyTemplate: String = "",
    val includeDailySections: Boolean = false,
    val isBuiltIn: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
