package com.example

import android.app.Application
import com.example.billing.DayNoteBillingManager
import com.example.data.export.ExportBackupManager
import com.example.data.local.DayNoteDatabase
import com.example.data.media.AttachmentStorageManager
import com.example.data.preferences.PreferencesRepository
import com.example.data.repository.DayNoteRepository
import com.example.notifications.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class DayNoteApplication : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var database: DayNoteDatabase
        private set
    lateinit var repository: DayNoteRepository
        private set
    lateinit var preferencesRepository: PreferencesRepository
        private set
    lateinit var attachmentStorage: AttachmentStorageManager
        private set
    lateinit var exportBackupManager: ExportBackupManager
        private set
    lateinit var billingManager: DayNoteBillingManager
        private set

    override fun onCreate() {
        super.onCreate()
        database = DayNoteDatabase.getInstance(this)
        repository = DayNoteRepository(database)
        preferencesRepository = PreferencesRepository(this)
        attachmentStorage = AttachmentStorageManager(this)
        exportBackupManager = ExportBackupManager(this, repository)
        billingManager = DayNoteBillingManager(this, preferencesRepository)

        ReminderScheduler.ensureChannel(this)
        appScope.launch {
            repository.ensureSeeded()
        }
    }
}
