package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.dao.*
import com.example.data.local.entity.*

@Database(
    entities = [
        JournalEntryEntity::class,
        JournalDraftEntity::class,
        MoodRecordEntity::class,
        MemoryEntity::class,
        MemoryAlbumEntity::class,
        MemoryAlbumItemEntity::class,
        NoteEntity::class,
        GratitudeEntryEntity::class,
        HabitEntity::class,
        HabitCompletionEntity::class,
        GoalEntity::class,
        GoalMilestoneEntity::class,
        ReminderEntity::class,
        WritingPromptEntity::class,
        QuoteEntity::class,
        JournalTagEntity::class,
        JournalCategoryEntity::class,
        AttachmentEntity::class,
        JournalTemplateEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class DayNoteDatabase : RoomDatabase() {
    abstract fun journalDao(): JournalDao
    abstract fun moodDao(): MoodDao
    abstract fun memoryDao(): MemoryDao
    abstract fun noteDao(): NoteDao
    abstract fun gratitudeDao(): GratitudeDao
    abstract fun habitDao(): HabitDao
    abstract fun goalDao(): GoalDao
    abstract fun reminderDao(): ReminderDao
    abstract fun libraryAndMetaDao(): LibraryAndMetaDao

    companion object {
        const val DATABASE_NAME = "daynote_local.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Forward migration hook reserved for future schema upgrades without data loss.
            }
        }

        @Volatile
        private var INSTANCE: DayNoteDatabase? = null

        fun getInstance(context: Context): DayNoteDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DayNoteDatabase::class.java,
                    DATABASE_NAME
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
