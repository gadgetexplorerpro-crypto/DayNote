package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.dayNoteDataStore: DataStore<Preferences> by preferencesDataStore(name = "daynote_user_prefs")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val PROFILE_NAME = stringPreferencesKey("profile_name")
        val PROFILE_BIO = stringPreferencesKey("profile_bio")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val JOURNAL_THEME = stringPreferencesKey("journal_theme")
        val FONT_OPTION = stringPreferencesKey("font_option")
        val FONT_SIZE = stringPreferencesKey("font_size")
        val DEFAULT_TEMPLATE_ID = longPreferencesKey("default_template_id")
        val LANGUAGE = stringPreferencesKey("language")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        val RECOVERY_QUESTION = stringPreferencesKey("recovery_question")
        val RECOVERY_ANSWER_HASH = stringPreferencesKey("recovery_answer_hash")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val AUTO_LOCK_MINUTES = intPreferencesKey("auto_lock_minutes")
        val HIDE_PRIVATE_PREVIEWS = booleanPreferencesKey("hide_private_previews")
        val LOCAL_DATA_PROTECTION = booleanPreferencesKey("local_data_protection")
        val REMINDERS_ENABLED = booleanPreferencesKey("reminders_enabled")
        val DAILY_PROMPT_OFFSET = intPreferencesKey("daily_prompt_offset")
        val IS_PRO_ENTITLED = booleanPreferencesKey("is_pro_entitled")
        val ACTIVE_SKU = stringPreferencesKey("active_sku")
        val ACCOUNT_EMAIL = stringPreferencesKey("account_email")
        val ACCEPTED_PRIVACY_TERMS = booleanPreferencesKey("accepted_privacy_terms")
        val TERMS_ACCEPTED_AT = longPreferencesKey("terms_accepted_at")
        val HAS_COMPLETED_ONBOARDING = booleanPreferencesKey("has_completed_onboarding")
        val NOTE_DRAFT_TITLE = stringPreferencesKey("note_draft_title")
        val NOTE_DRAFT_CONTENT = stringPreferencesKey("note_draft_content")
        val NOTE_DRAFT_TYPE = stringPreferencesKey("note_draft_type")
        val NOTE_DRAFT_TAGS = stringPreferencesKey("note_draft_tags")
        val NOTE_DRAFT_COLOR = stringPreferencesKey("note_draft_color")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dayNoteDataStore.data
        .catch { e ->
            if (e is IOException) emit(emptyPreferences()) else throw e
        }
        .map { prefs ->
            UserPreferences(
                profileName = prefs[Keys.PROFILE_NAME] ?: "Journaler",
                profileBio = prefs[Keys.PROFILE_BIO] ?: "Capturing quiet moments and everyday stories.",
                themeMode = runCatching { ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name) }
                    .getOrDefault(ThemeMode.SYSTEM),
                journalTheme = runCatching { JournalThemePreset.valueOf(prefs[Keys.JOURNAL_THEME] ?: JournalThemePreset.WARM_PAPER.name) }
                    .getOrDefault(JournalThemePreset.WARM_PAPER),
                fontOption = runCatching { JournalFontOption.valueOf(prefs[Keys.FONT_OPTION] ?: JournalFontOption.LORA.name) }
                    .getOrDefault(JournalFontOption.LORA),
                fontSizeOption = runCatching { FontSizeOption.valueOf(prefs[Keys.FONT_SIZE] ?: FontSizeOption.MEDIUM.name) }
                    .getOrDefault(FontSizeOption.MEDIUM),
                defaultTemplateId = prefs[Keys.DEFAULT_TEMPLATE_ID] ?: 1L,
                languageCode = prefs[Keys.LANGUAGE] ?: "English",
                appLockEnabled = prefs[Keys.APP_LOCK_ENABLED] ?: false,
                pinHash = prefs[Keys.PIN_HASH] ?: "",
                pinSalt = prefs[Keys.PIN_SALT] ?: "",
                recoveryQuestion = prefs[Keys.RECOVERY_QUESTION] ?: "",
                recoveryAnswerHash = prefs[Keys.RECOVERY_ANSWER_HASH] ?: "",
                biometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: false,
                autoLockMinutes = prefs[Keys.AUTO_LOCK_MINUTES] ?: 1,
                hidePrivatePreviews = prefs[Keys.HIDE_PRIVATE_PREVIEWS] ?: true,
                localDataProtectionEnabled = prefs[Keys.LOCAL_DATA_PROTECTION] ?: true,
                remindersEnabled = prefs[Keys.REMINDERS_ENABLED] ?: true,
                dailyPromptOffset = prefs[Keys.DAILY_PROMPT_OFFSET] ?: 0,
                isProEntitled = prefs[Keys.IS_PRO_ENTITLED] ?: false,
                activeSubscriptionSku = prefs[Keys.ACTIVE_SKU] ?: "",
                accountEmail = prefs[Keys.ACCOUNT_EMAIL] ?: "",
                acceptedPrivacyAndTerms = prefs[Keys.ACCEPTED_PRIVACY_TERMS] ?: false,
                termsAcceptedAtMillis = prefs[Keys.TERMS_ACCEPTED_AT] ?: 0L,
                hasCompletedOnboarding = prefs[Keys.HAS_COMPLETED_ONBOARDING] ?: false,
                noteDraftTitle = prefs[Keys.NOTE_DRAFT_TITLE] ?: "",
                noteDraftContent = prefs[Keys.NOTE_DRAFT_CONTENT] ?: "",
                noteDraftType = prefs[Keys.NOTE_DRAFT_TYPE] ?: "Quick notes",
                noteDraftTags = prefs[Keys.NOTE_DRAFT_TAGS] ?: "",
                noteDraftColor = prefs[Keys.NOTE_DRAFT_COLOR] ?: ""
            )
        }

    suspend fun updateProfile(name: String, bio: String) {
        context.dayNoteDataStore.edit {
            it[Keys.PROFILE_NAME] = name.trim().ifBlank { "Journaler" }
            it[Keys.PROFILE_BIO] = bio.trim()
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dayNoteDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setJournalTheme(preset: JournalThemePreset) {
        context.dayNoteDataStore.edit { it[Keys.JOURNAL_THEME] = preset.name }
    }

    suspend fun setFontOption(font: JournalFontOption) {
        context.dayNoteDataStore.edit { it[Keys.FONT_OPTION] = font.name }
    }

    suspend fun setFontSize(size: FontSizeOption) {
        context.dayNoteDataStore.edit { it[Keys.FONT_SIZE] = size.name }
    }

    suspend fun setDefaultTemplateId(templateId: Long) {
        context.dayNoteDataStore.edit { it[Keys.DEFAULT_TEMPLATE_ID] = templateId }
    }

    suspend fun setLanguage(language: String) {
        context.dayNoteDataStore.edit { it[Keys.LANGUAGE] = language }
    }

    suspend fun configurePinLock(
        enabled: Boolean,
        pinHash: String,
        pinSalt: String,
        recoveryQuestion: String,
        recoveryAnswerHash: String
    ) {
        context.dayNoteDataStore.edit {
            it[Keys.APP_LOCK_ENABLED] = enabled
            it[Keys.PIN_HASH] = pinHash
            it[Keys.PIN_SALT] = pinSalt
            it[Keys.RECOVERY_QUESTION] = recoveryQuestion
            it[Keys.RECOVERY_ANSWER_HASH] = recoveryAnswerHash
            if (!enabled) {
                it[Keys.BIOMETRIC_ENABLED] = false
            }
        }
    }

    suspend fun disablePinLock() {
        context.dayNoteDataStore.edit {
            it[Keys.APP_LOCK_ENABLED] = false
            it[Keys.PIN_HASH] = ""
            it[Keys.PIN_SALT] = ""
            it[Keys.RECOVERY_QUESTION] = ""
            it[Keys.RECOVERY_ANSWER_HASH] = ""
            it[Keys.BIOMETRIC_ENABLED] = false
        }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.dayNoteDataStore.edit { it[Keys.BIOMETRIC_ENABLED] = enabled }
    }

    suspend fun setAutoLockMinutes(minutes: Int) {
        context.dayNoteDataStore.edit { it[Keys.AUTO_LOCK_MINUTES] = minutes }
    }

    suspend fun setHidePrivatePreviews(hide: Boolean) {
        context.dayNoteDataStore.edit { it[Keys.HIDE_PRIVATE_PREVIEWS] = hide }
    }

    suspend fun setLocalDataProtection(enabled: Boolean) {
        context.dayNoteDataStore.edit { it[Keys.LOCAL_DATA_PROTECTION] = enabled }
    }

    suspend fun setRemindersEnabled(enabled: Boolean) {
        context.dayNoteDataStore.edit { it[Keys.REMINDERS_ENABLED] = enabled }
    }

    suspend fun incrementPromptOffset() {
        context.dayNoteDataStore.edit {
            it[Keys.DAILY_PROMPT_OFFSET] = (it[Keys.DAILY_PROMPT_OFFSET] ?: 0) + 1
        }
    }

    suspend fun updateProEntitlement(isPro: Boolean, sku: String) {
        context.dayNoteDataStore.edit {
            it[Keys.IS_PRO_ENTITLED] = isPro
            it[Keys.ACTIVE_SKU] = if (isPro) sku else ""
        }
    }

    suspend fun syncGoogleAccountSession(
        displayName: String?,
        email: String?,
        acceptedTerms: Boolean
    ) {
        context.dayNoteDataStore.edit {
            val cleanName = displayName?.trim().orEmpty()
            if (cleanName.isNotEmpty() && (it[Keys.PROFILE_NAME].isNullOrBlank() || it[Keys.PROFILE_NAME] == "Journaler")) {
                it[Keys.PROFILE_NAME] = cleanName
            }
            if (!email.isNullOrBlank()) {
                it[Keys.ACCOUNT_EMAIL] = email.trim()
            }
            if (acceptedTerms) {
                it[Keys.ACCEPTED_PRIVACY_TERMS] = true
                if ((it[Keys.TERMS_ACCEPTED_AT] ?: 0L) == 0L) {
                    it[Keys.TERMS_ACCEPTED_AT] = System.currentTimeMillis()
                }
            }
        }
    }

    suspend fun clearAccountAndSecurityOnDelete() {
        context.dayNoteDataStore.edit {
            it[Keys.PROFILE_NAME] = "Journaler"
            it[Keys.PROFILE_BIO] = "Capturing quiet moments and everyday stories."
            it[Keys.ACCOUNT_EMAIL] = ""
            it[Keys.ACCEPTED_PRIVACY_TERMS] = false
            it[Keys.TERMS_ACCEPTED_AT] = 0L
            it[Keys.APP_LOCK_ENABLED] = false
            it[Keys.PIN_HASH] = ""
            it[Keys.PIN_SALT] = ""
            it[Keys.RECOVERY_QUESTION] = ""
            it[Keys.RECOVERY_ANSWER_HASH] = ""
            it[Keys.BIOMETRIC_ENABLED] = false
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dayNoteDataStore.edit { it[Keys.HAS_COMPLETED_ONBOARDING] = completed }
    }

    suspend fun saveNoteDraft(
        title: String,
        content: String,
        noteType: String,
        tags: String,
        colorLabel: String
    ) {
        context.dayNoteDataStore.edit {
            it[Keys.NOTE_DRAFT_TITLE] = title
            it[Keys.NOTE_DRAFT_CONTENT] = content
            it[Keys.NOTE_DRAFT_TYPE] = noteType
            it[Keys.NOTE_DRAFT_TAGS] = tags
            it[Keys.NOTE_DRAFT_COLOR] = colorLabel
        }
    }

    suspend fun clearNoteDraft() {
        context.dayNoteDataStore.edit {
            it[Keys.NOTE_DRAFT_TITLE] = ""
            it[Keys.NOTE_DRAFT_CONTENT] = ""
            it[Keys.NOTE_DRAFT_TYPE] = "Quick notes"
            it[Keys.NOTE_DRAFT_TAGS] = ""
            it[Keys.NOTE_DRAFT_COLOR] = ""
        }
    }
}
