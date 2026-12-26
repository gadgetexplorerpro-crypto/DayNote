package com.example.ui

import android.app.Activity
import android.content.Context
import android.net.Uri
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.DayNoteApplication
import com.example.auth.GoogleAuthManager
import com.example.billing.BillingPlanOffer
import com.example.billing.BillingUiState
import com.example.billing.DayNoteBillingManager
import com.example.data.export.ExportBackupManager
import com.example.data.local.entity.*
import com.example.data.media.AttachmentStorageManager
import com.example.data.model.*
import com.example.data.preferences.PreferencesRepository
import com.example.data.repository.DayNoteRepository
import com.example.notifications.ReminderScheduler
import com.example.security.PinSecurityManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate

class DayNoteViewModel(
    private val appContext: Context,
    val repository: DayNoteRepository,
    val preferencesRepository: PreferencesRepository,
    val attachmentStorage: AttachmentStorageManager,
    val exportBackupManager: ExportBackupManager,
    val billingManager: DayNoteBillingManager
) : ViewModel() {

    val entries: StateFlow<List<JournalEntryEntity>> = repository.entries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val trashedEntries: StateFlow<List<JournalEntryEntity>> = repository.trashedEntries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val draft: StateFlow<JournalDraftEntity?> = repository.draft
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val templates: StateFlow<List<JournalTemplateEntity>> = repository.templates
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val moods: StateFlow<List<MoodRecordEntity>> = repository.moods
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val memories: StateFlow<List<MemoryEntity>> = repository.memories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val trashedMemories: StateFlow<List<MemoryEntity>> = repository.trashedMemories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val albums: StateFlow<List<MemoryAlbumEntity>> = repository.albums
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val albumItems: StateFlow<List<MemoryAlbumItemEntity>> = repository.albumItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val notes: StateFlow<List<NoteEntity>> = repository.notes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val trashedNotes: StateFlow<List<NoteEntity>> = repository.trashedNotes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val gratitudeEntries: StateFlow<List<GratitudeEntryEntity>> = repository.gratitudeEntries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val habits: StateFlow<List<HabitEntity>> = repository.habits
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val habitCompletions: StateFlow<List<HabitCompletionEntity>> = repository.habitCompletions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val goals: StateFlow<List<GoalEntity>> = repository.goals
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val goalMilestones: StateFlow<List<GoalMilestoneEntity>> = repository.goalMilestones
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val reminders: StateFlow<List<ReminderEntity>> = repository.reminders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val prompts: StateFlow<List<WritingPromptEntity>> = repository.prompts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val quotes: StateFlow<List<QuoteEntity>> = repository.quotes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val tags: StateFlow<List<JournalTagEntity>> = repository.tags
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val categories: StateFlow<List<JournalCategoryEntity>> = repository.categories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val attachments: StateFlow<List<AttachmentEntity>> = repository.attachments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val stats: StateFlow<DayNoteStats> = repository.statistics
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DayNoteStats())
    val preferences: StateFlow<UserPreferences> = preferencesRepository.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserPreferences())
    val billingState: StateFlow<BillingUiState> = billingManager.state

    private val _isLocked = MutableStateFlow(false)
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    private val _snackbarMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarMessage: SharedFlow<String> = _snackbarMessage.asSharedFlow()

    private var lastBackgroundedAt: Long = 0L
    private var initialLockEvaluated = false

    init {
        viewModelScope.launch {
            preferences.collect { prefs ->
                if (!initialLockEvaluated) {
                    if (prefs.appLockEnabled && prefs.pinHash.isNotBlank()) {
                        _isLocked.value = true
                    }
                    initialLockEvaluated = true
                }
            }
        }
    }

    fun emitMessage(msg: String) {
        _snackbarMessage.tryEmit(msg)
    }

    // --- Security & Lock Lifecycle ---
    fun onAppBackgrounded() {
        lastBackgroundedAt = System.currentTimeMillis()
    }

    fun onAppForegrounded() {
        val prefs = preferences.value
        if (!prefs.appLockEnabled || prefs.pinHash.isBlank()) return
        if (lastBackgroundedAt == 0L) return
        val elapsedMinutes = (System.currentTimeMillis() - lastBackgroundedAt) / 60_000L
        val timeout = prefs.autoLockMinutes
        if (timeout == 0 || elapsedMinutes >= timeout) {
            _isLocked.value = true
        }
    }

    fun lockNow() {
        if (preferences.value.appLockEnabled && preferences.value.pinHash.isNotBlank()) {
            _isLocked.value = true
        }
    }

    fun verifyPinAndUnlock(pin: String): Boolean {
        val prefs = preferences.value
        val valid = PinSecurityManager.verifySecret(pin, prefs.pinSalt, prefs.pinHash)
        if (valid) _isLocked.value = false
        return valid
    }

    fun unlockViaBiometric() {
        _isLocked.value = false
    }

    fun setupPinLock(pin: String, recoveryQuestion: String, recoveryAnswer: String) {
        viewModelScope.launch {
            val salt = PinSecurityManager.generateSalt()
            val pinHash = PinSecurityManager.hashSecret(pin, salt)
            val answerHash = PinSecurityManager.hashSecret(recoveryAnswer, salt)
            preferencesRepository.configurePinLock(
                enabled = true,
                pinHash = pinHash,
                pinSalt = salt,
                recoveryQuestion = recoveryQuestion.trim(),
                recoveryAnswerHash = answerHash
            )
            emitMessage("App PIN lock enabled")
        }
    }

    fun disablePinLock() {
        viewModelScope.launch {
            preferencesRepository.disablePinLock()
            _isLocked.value = false
            emitMessage("App lock disabled")
        }
    }

    fun verifyRecoveryAndResetPin(answer: String, newPin: String?): Boolean {
        val prefs = preferences.value
        val ok = PinSecurityManager.verifySecret(answer, prefs.pinSalt, prefs.recoveryAnswerHash)
        if (ok) {
            viewModelScope.launch {
                if (newPin.isNullOrBlank()) {
                    preferencesRepository.disablePinLock()
                    emitMessage("PIN lock cleared via recovery")
                } else {
                    val salt = PinSecurityManager.generateSalt()
                    val pinHash = PinSecurityManager.hashSecret(newPin, salt)
                    val newAnswerHash = PinSecurityManager.hashSecret(answer, salt)
                    preferencesRepository.configurePinLock(
                        enabled = true,
                        pinHash = pinHash,
                        pinSalt = salt,
                        recoveryQuestion = prefs.recoveryQuestion,
                        recoveryAnswerHash = newAnswerHash
                    )
                    emitMessage("PIN updated successfully")
                }
                _isLocked.value = false
            }
        }
        return ok
    }

    // --- Journal Actions ---
    fun saveJournalEntry(entry: JournalEntryEntity, newAttachments: List<AttachmentEntity> = emptyList(), onSaved: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = repository.saveEntry(entry, newAttachments)
            emitMessage("Journal entry saved")
            onSaved(id)
        }
    }

    fun saveDraft(draft: JournalDraftEntity) {
        viewModelScope.launch {
            repository.saveDraft(draft)
        }
    }

    fun clearDraft() {
        viewModelScope.launch { repository.clearDraft() }
    }

    fun deleteJournalEntry(id: Long) {
        viewModelScope.launch {
            repository.deleteEntry(id)
            emitMessage("Entry moved to Trash")
        }
    }

    fun restoreJournalEntry(id: Long) {
        viewModelScope.launch {
            repository.restoreEntry(id)
            emitMessage("Entry restored")
        }
    }

    fun permanentlyDeleteJournalEntry(id: Long) {
        viewModelScope.launch {
            repository.permanentlyDeleteEntry(id)
            emitMessage("Entry permanently deleted")
        }
    }

    fun duplicateJournalEntry(entry: JournalEntryEntity) {
        viewModelScope.launch {
            repository.duplicateEntry(entry)
            emitMessage("Entry duplicated")
        }
    }

    fun toggleEntryFavorite(entry: JournalEntryEntity) {
        viewModelScope.launch { repository.toggleEntryFavorite(entry.id, !entry.isFavorite) }
    }

    fun saveCustomTemplate(name: String, description: String, defaultTitle: String, bodyTemplate: String, includeDailySections: Boolean) {
        viewModelScope.launch {
            repository.saveTemplate(
                JournalTemplateEntity(
                    name = name.trim(),
                    description = description.trim(),
                    defaultTitle = defaultTitle.trim(),
                    bodyTemplate = bodyTemplate,
                    includeDailySections = includeDailySections,
                    isBuiltIn = false
                )
            )
            emitMessage("Template saved")
        }
    }

    fun deleteCustomTemplate(id: Long) {
        viewModelScope.launch {
            repository.deleteCustomTemplate(id)
            emitMessage("Template removed")
        }
    }

    // --- Mood Actions ---
    fun logMood(moodKey: String, customLabel: String = "", note: String = "", epochDay: Long = LocalDate.now().toEpochDay()) {
        viewModelScope.launch {
            repository.addMoodRecord(
                MoodRecordEntity(
                    dateEpochDay = epochDay,
                    moodKey = moodKey,
                    customLabel = customLabel.trim(),
                    note = note.trim()
                )
            )
            emitMessage("Mood recorded")
        }
    }

    fun deleteMood(id: Long) {
        viewModelScope.launch { repository.deleteMoodRecord(id) }
    }

    // --- Memories & Albums ---
    fun saveMemory(memory: MemoryEntity, albumIds: List<Long>, newAttachments: List<AttachmentEntity> = emptyList(), onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            val cover = memory.coverAttachmentPath.ifBlank {
                newAttachments.firstOrNull { it.mediaType == "PHOTO" || it.mediaType == "VIDEO" }?.filePath ?: ""
            }
            repository.saveMemory(memory.copy(coverAttachmentPath = cover), albumIds, newAttachments)
            emitMessage("Memory saved")
            onSaved()
        }
    }

    fun deleteMemory(id: Long) {
        viewModelScope.launch {
            repository.deleteMemory(id)
            emitMessage("Memory moved to Trash")
        }
    }

    fun restoreMemory(id: Long) {
        viewModelScope.launch {
            repository.restoreMemory(id)
            emitMessage("Memory restored")
        }
    }

    fun permanentlyDeleteMemory(id: Long) {
        viewModelScope.launch {
            repository.permanentlyDeleteMemory(id)
            emitMessage("Memory permanently deleted")
        }
    }

    fun toggleMemoryFavorite(memory: MemoryEntity) {
        viewModelScope.launch { repository.toggleMemoryFavorite(memory.id, !memory.isFavorite) }
    }

    fun createAlbum(name: String, description: String) {
        viewModelScope.launch {
            repository.createAlbum(name, description)
            emitMessage("Collection created")
        }
    }

    fun deleteAlbum(id: Long) {
        viewModelScope.launch {
            repository.deleteAlbum(id)
            emitMessage("Collection removed")
        }
    }

    // --- Notes ---
    fun saveNote(note: NoteEntity, newAttachments: List<AttachmentEntity> = emptyList(), silent: Boolean = false) {
        viewModelScope.launch {
            repository.saveNote(note, newAttachments)
            if (!silent) {
                emitMessage("Note saved")
            }
        }
    }

    fun deleteNote(id: Long) {
        viewModelScope.launch {
            repository.deleteNote(id)
            emitMessage("Note moved to Trash")
        }
    }

    fun restoreNote(id: Long) {
        viewModelScope.launch {
            repository.restoreNote(id)
            emitMessage("Note restored")
        }
    }

    fun permanentlyDeleteNote(id: Long) {
        viewModelScope.launch {
            repository.permanentlyDeleteNote(id)
            emitMessage("Note permanently deleted")
        }
    }

    fun emptyTrash() {
        viewModelScope.launch {
            repository.emptyTrash()
            emitMessage("Trash emptied")
        }
    }

    fun saveNoteDraft(title: String, content: String, noteType: String, tags: String, colorLabel: String) {
        viewModelScope.launch {
            preferencesRepository.saveNoteDraft(title, content, noteType, tags, colorLabel)
        }
    }

    fun clearNoteDraft() {
        viewModelScope.launch { preferencesRepository.clearNoteDraft() }
    }

    // --- Gratitude ---
    fun saveGratitude(entry: GratitudeEntryEntity) {
        viewModelScope.launch {
            repository.saveGratitude(entry)
            emitMessage("Gratitude entry saved")
        }
    }

    fun deleteGratitude(id: Long) {
        viewModelScope.launch {
            repository.deleteGratitude(id)
            emitMessage("Gratitude record deleted")
        }
    }

    // --- Habits ---
    fun saveHabit(habit: HabitEntity) {
        viewModelScope.launch {
            val id = repository.saveHabit(habit)
            if (habit.reminderHour != null && habit.reminderMinute != null) {
                val reminder = ReminderEntity(
                    title = "Habit: ${habit.name}",
                    description = habit.description,
                    category = "Habit tracking",
                    hour = habit.reminderHour,
                    minute = habit.reminderMinute,
                    recurrence = if (habit.scheduleType == "WEEKLY") "WEEKLY" else "DAILY",
                    isEnabled = true
                )
                val rId = repository.saveReminder(reminder)
                if (preferences.value.remindersEnabled) {
                    ReminderScheduler.scheduleReminder(appContext, reminder.copy(id = rId))
                }
            }
            emitMessage("Habit saved")
        }
    }

    fun deleteHabit(id: Long) {
        viewModelScope.launch {
            repository.deleteHabit(id)
            emitMessage("Habit deleted")
        }
    }

    fun toggleHabitCompletion(habitId: Long, epochDay: Long = LocalDate.now().toEpochDay()) {
        viewModelScope.launch {
            repository.toggleHabitCompletion(habitId, epochDay)
        }
    }

    // --- Goals ---
    fun saveGoal(goal: GoalEntity, initialMilestones: List<String> = emptyList()) {
        viewModelScope.launch {
            val savedId = repository.saveGoal(goal)
            val resolvedId = if (goal.id != 0L) goal.id else savedId
            initialMilestones.filter { it.isNotBlank() }.forEachIndexed { idx, title ->
                repository.saveMilestone(GoalMilestoneEntity(goalId = resolvedId, title = title.trim(), sortOrder = idx))
            }
            emitMessage("Goal saved")
        }
    }

    fun deleteGoal(id: Long) {
        viewModelScope.launch {
            repository.deleteGoal(id)
            emitMessage("Goal deleted")
        }
    }

    fun toggleGoalCompleted(goal: GoalEntity) {
        viewModelScope.launch {
            val next = !goal.isCompleted
            repository.saveGoal(goal.copy(isCompleted = next, completedAt = if (next) System.currentTimeMillis() else null))
        }
    }

    fun addMilestone(goalId: Long, title: String) {
        viewModelScope.launch {
            repository.saveMilestone(GoalMilestoneEntity(goalId = goalId, title = title.trim()))
        }
    }

    fun toggleMilestone(milestone: GoalMilestoneEntity) {
        viewModelScope.launch {
            repository.saveMilestone(milestone.copy(isCompleted = !milestone.isCompleted))
        }
    }

    fun deleteMilestone(id: Long) {
        viewModelScope.launch { repository.deleteMilestone(id) }
    }

    // --- Reminders ---
    fun saveReminder(reminder: ReminderEntity) {
        viewModelScope.launch {
            val savedId = repository.saveReminder(reminder)
            val resolved = reminder.copy(id = if (reminder.id != 0L) reminder.id else savedId)
            if (preferences.value.remindersEnabled && resolved.isEnabled && !resolved.isCompleted) {
                ReminderScheduler.scheduleReminder(appContext, resolved)
            } else {
                ReminderScheduler.cancelReminder(appContext, resolved.id)
            }
            emitMessage("Reminder saved")
        }
    }

    fun deleteReminder(id: Long) {
        viewModelScope.launch {
            ReminderScheduler.cancelReminder(appContext, id)
            repository.deleteReminder(id)
            emitMessage("Reminder deleted")
        }
    }

    // --- Prompts, Quotes, Tags, Categories ---
    fun refreshDailyPrompt() {
        viewModelScope.launch { preferencesRepository.incrementPromptOffset() }
    }

    fun togglePromptFavorite(prompt: WritingPromptEntity) {
        viewModelScope.launch { repository.togglePromptFavorite(prompt.id, !prompt.isFavorite) }
    }

    fun addCustomPrompt(text: String, category: String) {
        viewModelScope.launch {
            repository.addCustomPrompt(text, category)
            emitMessage("Custom prompt added")
        }
    }

    fun toggleQuoteFavorite(quote: QuoteEntity) {
        viewModelScope.launch { repository.toggleQuoteFavorite(quote.id, !quote.isFavorite) }
    }

    fun addCategory(name: String, isPrivate: Boolean) {
        viewModelScope.launch {
            repository.addCategory(name, isPrivate)
            emitMessage("Category added")
        }
    }

    fun deleteCategory(id: Long) {
        viewModelScope.launch { repository.deleteCategory(id) }
    }

    fun addTag(name: String) {
        viewModelScope.launch { repository.addTag(name) }
    }

    fun deleteTag(id: Long) {
        viewModelScope.launch { repository.deleteTag(id) }
    }

    fun deleteAttachment(id: Long) {
        viewModelScope.launch { repository.deleteAttachment(id) }
    }

    // --- Preferences ---
    fun updateProfile(name: String, bio: String) = viewModelScope.launch {
        preferencesRepository.updateProfile(name, bio)
        emitMessage("Profile updated")
    }

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    fun setJournalTheme(preset: JournalThemePreset) = viewModelScope.launch { preferencesRepository.setJournalTheme(preset) }
    fun setFontOption(font: JournalFontOption) = viewModelScope.launch { preferencesRepository.setFontOption(font) }
    fun setFontSize(size: FontSizeOption) = viewModelScope.launch { preferencesRepository.setFontSize(size) }
    fun setDefaultTemplate(id: Long) = viewModelScope.launch { preferencesRepository.setDefaultTemplateId(id) }
    fun setLanguage(lang: String) = viewModelScope.launch { preferencesRepository.setLanguage(lang) }
    fun setBiometricEnabled(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setBiometricEnabled(enabled) }
    fun setAutoLockMinutes(min: Int) = viewModelScope.launch { preferencesRepository.setAutoLockMinutes(min) }
    fun setHidePrivatePreviews(hide: Boolean) = viewModelScope.launch { preferencesRepository.setHidePrivatePreviews(hide) }
    fun setLocalProtection(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setLocalDataProtection(enabled) }
    fun setRemindersEnabled(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.setRemindersEnabled(enabled)
        if (!enabled) {
            ReminderScheduler.cancelAll(appContext)
        } else {
            repository.getAllRemindersOnce().filter { it.isEnabled && !it.isCompleted }.forEach {
                ReminderScheduler.scheduleReminder(appContext, it)
            }
        }
    }

    fun completeOnboarding() = viewModelScope.launch {
        preferencesRepository.setOnboardingCompleted(true)
    }

    fun replayOnboarding() = viewModelScope.launch {
        preferencesRepository.setOnboardingCompleted(false)
    }

    // --- Export, Backup, Storage ---
    fun exportJournalPdf(entriesList: List<JournalEntryEntity>, onFileReady: (File) -> Unit) {
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                exportBackupManager.exportJournalPdf(entriesList)
            }
            onFileReady(file)
        }
    }

    fun exportFullText(onFileReady: (File) -> Unit) {
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                exportBackupManager.exportFullTextJournal()
            }
            onFileReady(file)
        }
    }

    fun exportJsonBackup(onFileReady: (File) -> Unit) {
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                exportBackupManager.exportJsonBackupFile()
            }
            onFileReady(file)
        }
    }

    fun saveBackupToUri(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                exportBackupManager.writeJsonBackupToUri(uri)
            }
            if (result.isSuccess) emitMessage("Backup saved successfully")
            else emitMessage("Backup failed: ${result.exceptionOrNull()?.message ?: "unknown error"}")
        }
    }

    fun restoreBackupFromUri(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                exportBackupManager.restoreFromJsonUri(uri)
            }
            if (result.isSuccess) emitMessage("Restored ${result.getOrDefault(0)} records from backup")
            else emitMessage("Restore failed: ${result.exceptionOrNull()?.message ?: "invalid file"}")
        }
    }

    fun clearCache() {
        viewModelScope.launch(Dispatchers.IO) {
            val freed = attachmentStorage.clearCache()
            emitMessage("Cache cleared (${freed / 1024} KB freed)")
        }
    }

    fun deleteAllPersonalData() {
        viewModelScope.launch(Dispatchers.IO) {
            ReminderScheduler.cancelAll(appContext)
            repository.deleteAllUserData()
            attachmentStorage.deleteAllAttachmentFiles()
            emitMessage("All personal data removed from this device")
        }
    }

    // --- Google Account & Legal Lifecycle ---
    fun onGoogleSignedIn(displayName: String?, email: String?, acceptedTerms: Boolean) {
        viewModelScope.launch {
            preferencesRepository.syncGoogleAccountSession(
                displayName = displayName,
                email = email,
                acceptedTerms = acceptedTerms
            )
        }
    }

    fun signOut(credentialManager: CredentialManager) {
        viewModelScope.launch {
            GoogleAuthManager.signOut(credentialManager)
            _isLocked.value = false
            emitMessage("Signed out")
        }
    }

    fun deleteAccount(credentialManager: CredentialManager) {
        viewModelScope.launch(Dispatchers.IO) {
            ReminderScheduler.cancelAll(appContext)
            repository.deleteAllUserData()
            attachmentStorage.deleteAllAttachmentFiles()
            preferencesRepository.clearAccountAndSecurityOnDelete()
            GoogleAuthManager.deleteAccount(credentialManager)
            _isLocked.value = false
            emitMessage("Account and all personal data permanently deleted")
        }
    }

    // --- Billing ---
    fun connectBilling() = billingManager.startConnection()
    fun purchasePlan(activity: Activity, offer: BillingPlanOffer) = billingManager.launchPurchase(activity, offer)
    fun restorePurchases() = billingManager.restorePurchases(userInitiated = true)
    fun openManageSubscriptions(context: Context) = billingManager.openPlayStoreSubscriptionManagement(context)

    class Factory(private val application: DayNoteApplication) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return DayNoteViewModel(
                appContext = application.applicationContext,
                repository = application.repository,
                preferencesRepository = application.preferencesRepository,
                attachmentStorage = application.attachmentStorage,
                exportBackupManager = application.exportBackupManager,
                billingManager = application.billingManager
            ) as T
        }
    }
}
