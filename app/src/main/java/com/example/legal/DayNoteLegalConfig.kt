package com.example.legal

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.R

enum class LegalDocumentType(
    val fileName: String,
    val title: String,
    val subtitle: String
) {
    PRIVACY_POLICY(
        fileName = "privacy-policy.md",
        title = "Privacy Policy",
        subtitle = "Zero cloud upload, local-only storage & Play Billing"
    ),
    TERMS_AND_CONDITIONS(
        fileName = "terms-and-conditions.md",
        title = "Terms & Conditions",
        subtitle = "Usage, offline backup responsibility & Pro terms"
    ),
    DELETE_ACCOUNT(
        fileName = "delete-account.md",
        title = "Delete Account",
        subtitle = "How to permanently remove your DayNote account"
    ),
    DELETE_DATA(
        fileName = "delete-data.md",
        title = "Delete Data",
        subtitle = "How to wipe local journal, media & tracker records"
    )
}

data class LegalDocument(
    val type: LegalDocumentType,
    val title: String,
    val subtitle: String,
    val githubUrl: String,
    val body: String
)

object DayNoteLegalConfig {

    const val DEFAULT_GITHUB_DOCS_BASE_URL = "https://github.com/YOUR_GITHUB_USERNAME/DayNote/blob/main/docs"

    fun baseUrlFromContext(context: Context): String {
        return runCatching {
            context.getString(R.string.github_docs_base_url).trim().trimEnd('/')
        }.getOrDefault(DEFAULT_GITHUB_DOCS_BASE_URL)
            .ifBlank { DEFAULT_GITHUB_DOCS_BASE_URL }
    }

    fun buildGithubUrl(type: LegalDocumentType, baseUrl: String = DEFAULT_GITHUB_DOCS_BASE_URL): String {
        val normalizedBase = baseUrl.trim().trimEnd('/')
        return "$normalizedBase/${type.fileName}"
    }

    fun getDocument(type: LegalDocumentType, baseUrl: String = DEFAULT_GITHUB_DOCS_BASE_URL): LegalDocument {
        val url = buildGithubUrl(type, baseUrl)
        val body = when (type) {
            LegalDocumentType.PRIVACY_POLICY -> """
                Effective Date: December 7, 2026
                Application ID: com.daynote.vkmzrq

                1. Strictly Offline & Private
                DayNote stores your journal entries, drafts, memories, photos, videos, voice recordings, moods, habits, goals, and local account profile exclusively on your device in app-private storage.

                2. Zero Cloud Upload & No AI APIs
                DayNote does not upload private journal records to external servers and never uses AI or LLM APIs on your writing.

                3. Google Play Billing
                Optional DayNote Pro plans are processed securely by Google Play. DayNote never accesses or stores payment card details.

                4. Full User Control
                You can export your data (PDF, TXT, JSON) at any time, delete all personal data, or delete your local account completely inside Settings.
            """.trimIndent()

            LegalDocumentType.TERMS_AND_CONDITIONS -> """
                Effective Date: December 7, 2026
                Application ID: com.daynote.vkmzrq

                1. Acceptance
                By signing in, creating an account, or continuing offline in DayNote, you agree to these Terms & Conditions and the Privacy Policy.

                2. Local Storage & Backups
                All records remain on your device. Uninstalling the app or clearing storage removes local data unless you export a backup first. You are responsible for keeping your password, PIN, recovery answers, and exported files safe.

                3. Personal Reflection Companion
                Mood, gratitude, and habit tools are for personal reflection and organization only, not medical or mental-health diagnosis or treatment.

                4. Google Play Subscriptions
                Optional DayNote Pro subscriptions auto-renew through Google Play unless canceled at least 24 hours before renewal in Google Play Store settings.
            """.trimIndent()

            LegalDocumentType.DELETE_ACCOUNT -> """
                Application ID: com.daynote.vkmzrq

                How to Delete Your DayNote Account:
                1. Open DayNote and go to Profile → Account & Legal → Delete Account.
                2. Confirm account deletion.

                What Is Removed Immediately:
                • Local account profile (display name, email, bio)
                • Password hash, salt, and terms acceptance state
                • App PIN lock, salt, and security recovery data
                • All journal entries, drafts, memories, photos, videos, voice notes, moods, habits, goals, notes, and scheduled reminders

                Alternative Method:
                Clearing Android app storage or uninstalling DayNote also erases your local account and all stored data permanently.
            """.trimIndent()

            LegalDocumentType.DELETE_DATA -> """
                Application ID: com.daynote.vkmzrq

                How to Delete Personal Data (Keep Account):
                1. Open DayNote and go to Profile → Export, Backup & Storage.
                2. Tap "Delete All Personal Data" and confirm.

                What Is Removed Immediately:
                • Journal entries & autosaved drafts
                • Memories, collections, photos, videos & audio notes
                • Personal notes & gratitude records
                • Mood logs, habits, completions, goals & milestones
                • Scheduled reminders & cached export files

                You can also delete individual entries/items directly from any screen, or uninstall DayNote to erase all local device storage.
            """.trimIndent()
        }
        return LegalDocument(
            type = type,
            title = type.title,
            subtitle = type.subtitle,
            githubUrl = url,
            body = body
        )
    }

    fun openExternalUrl(context: Context, url: String, onMessage: (String) -> Unit) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.onFailure {
            onMessage("No browser available to open URL. Copied or view in-app instead.")
        }
    }

    fun copyUrlToClipboard(context: Context, label: String, url: String, onMessage: (String) -> Unit) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        if (clipboard != null) {
            clipboard.setPrimaryClip(ClipData.newPlainText(label, url))
            onMessage("$label GitHub URL copied")
        } else {
            onMessage("Clipboard unavailable on this device")
        }
    }
}
