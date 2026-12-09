package com.example.legal

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.R

enum class LegalDocumentType(
    val fileName: String,
    val htmlFileName: String,
    val title: String,
    val subtitle: String
) {
    PRIVACY_POLICY(
        fileName = "privacy-policy.md",
        htmlFileName = "privacy-policy.html",
        title = "Privacy Policy",
        subtitle = "Local-first storage, Google Sign-In & Play Billing"
    ),
    TERMS_AND_CONDITIONS(
        fileName = "terms-and-conditions.md",
        htmlFileName = "terms.html",
        title = "Terms & Conditions",
        subtitle = "Usage, offline backup responsibility & Pro terms"
    ),
    DELETE_ACCOUNT(
        fileName = "delete-account.md",
        htmlFileName = "delete-account.html",
        title = "Delete Account",
        subtitle = "How to permanently remove your DayNote account"
    ),
    DELETE_DATA(
        fileName = "delete-data.md",
        htmlFileName = "delete-data.html",
        title = "Delete Data",
        subtitle = "How to wipe local journal, media & tracker records"
    );

    companion object {
        fun fromFileNameOrNull(path: String): LegalDocumentType? {
            val lower = path.lowercase()
            return when {
                lower.endsWith("privacy-policy.html") || lower.endsWith("privacy-policy.md") -> PRIVACY_POLICY
                lower.endsWith("terms.html") || lower.endsWith("terms-and-conditions.md") -> TERMS_AND_CONDITIONS
                lower.endsWith("delete-account.html") || lower.endsWith("delete-account.md") -> DELETE_ACCOUNT
                lower.endsWith("delete-data.html") || lower.endsWith("delete-data.md") -> DELETE_DATA
                else -> null
            }
        }
    }
}

data class LegalDocument(
    val type: LegalDocumentType,
    val title: String,
    val subtitle: String,
    val githubUrl: String,
    val assetUrl: String,
    val body: String
)

object DayNoteLegalConfig {

    private const val PREF_NAME = "daynote_legal_urls"
    private const val KEY_GITHUB_USER = "github_username"
    private const val KEY_GITHUB_REPO = "github_repo_name"

    const val DEFAULT_GITHUB_USERNAME = "gadgetexplorerpro-crypto"
    const val DEFAULT_GITHUB_REPO = "DayNote"
    const val DEFAULT_GITHUB_DOCS_BASE_URL = "https://github.com/$DEFAULT_GITHUB_USERNAME/$DEFAULT_GITHUB_REPO/blob/main/docs"

    const val PRIVACY_POLICY_URL = "$DEFAULT_GITHUB_DOCS_BASE_URL/privacy-policy.md"
    const val TERMS_AND_CONDITIONS_URL = "$DEFAULT_GITHUB_DOCS_BASE_URL/terms-and-conditions.md"
    const val DELETE_ACCOUNT_URL = "$DEFAULT_GITHUB_DOCS_BASE_URL/delete-account.md"
    const val DELETE_DATA_URL = "$DEFAULT_GITHUB_DOCS_BASE_URL/delete-data.md"

    const val SUPPORT_EMAIL = "gadgetexplorerpro@gmail.com"

    fun getGitHubUsername(context: Context): String {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_GITHUB_USER, DEFAULT_GITHUB_USERNAME)
            ?.trim()
            ?.ifBlank { DEFAULT_GITHUB_USERNAME }
            ?: DEFAULT_GITHUB_USERNAME
    }

    fun getGitHubRepo(context: Context): String {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_GITHUB_REPO, DEFAULT_GITHUB_REPO)
            ?.trim()
            ?.ifBlank { DEFAULT_GITHUB_REPO }
            ?: DEFAULT_GITHUB_REPO
    }

    fun setGitHubRepo(context: Context, username: String, repoName: String) {
        val user = username.trim().ifBlank { DEFAULT_GITHUB_USERNAME }
        val repo = repoName.trim().ifBlank { DEFAULT_GITHUB_REPO }
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_GITHUB_USER, user)
            .putString(KEY_GITHUB_REPO, repo)
            .apply()
    }

    fun baseUrlFromContext(context: Context): String {
        val user = getGitHubUsername(context)
        val repo = getGitHubRepo(context)
        return "https://github.com/$user/$repo/blob/main/docs"
    }

    fun buildGithubUrl(type: LegalDocumentType, baseUrl: String = DEFAULT_GITHUB_DOCS_BASE_URL): String {
        val normalizedBase = baseUrl.trim().trimEnd('/')
        if (normalizedBase.isBlank()) {
            return "$DEFAULT_GITHUB_DOCS_BASE_URL/${type.fileName}"
        }
        return if (normalizedBase.contains("github.com/", ignoreCase = true) && !normalizedBase.contains("/blob/", ignoreCase = true)) {
            "$normalizedBase/blob/main/docs/${type.fileName}"
        } else {
            "$normalizedBase/${type.fileName}"
        }
    }

    fun buildAssetUrl(type: LegalDocumentType): String =
        "file:///android_asset/legal/${type.htmlFileName}"

    fun getDocument(type: LegalDocumentType, context: Context): LegalDocument {
        val user = getGitHubUsername(context)
        val repo = getGitHubRepo(context)
        val url = if (user == DEFAULT_GITHUB_USERNAME && repo == DEFAULT_GITHUB_REPO) {
            when (type) {
                LegalDocumentType.PRIVACY_POLICY -> context.getString(R.string.legal_privacy_policy_url)
                LegalDocumentType.TERMS_AND_CONDITIONS -> context.getString(R.string.legal_terms_url)
                LegalDocumentType.DELETE_ACCOUNT -> context.getString(R.string.legal_delete_account_url)
                LegalDocumentType.DELETE_DATA -> context.getString(R.string.legal_delete_data_url)
            }
        } else {
            buildGithubUrl(type, baseUrlFromContext(context))
        }
        return getDocument(type, url.substringBeforeLast('/'))
    }

    fun getDocument(type: LegalDocumentType, baseUrl: String = DEFAULT_GITHUB_DOCS_BASE_URL): LegalDocument {
        val url = buildGithubUrl(type, baseUrl)
        val assetUrl = buildAssetUrl(type)
        val body = when (type) {
            LegalDocumentType.PRIVACY_POLICY -> """
                Effective Date: December 8, 2026
                Application ID: com.daynote.vkmzrq

                1. Private Local-First Architecture
                DayNote stores your journal entries, drafts, memories, photos, videos, voice recordings, moods, habits, goals, and security PIN hashes exclusively on your device in app-private storage.

                2. Google Sign-In & Zero Cloud Upload
                Google Sign-In is used solely to authenticate your session. DayNote does not upload your private journal entries or media to external servers and never uses AI or LLM APIs on your writing.

                3. Google Play Billing
                Optional DayNote Pro plans are processed securely by Google Play. DayNote never accesses or stores payment card details.

                4. Full User Control
                You can export your data (PDF, TXT, JSON) at any time, delete all personal data, or delete your account completely inside Profile & Settings.
            """.trimIndent()

            LegalDocumentType.TERMS_AND_CONDITIONS -> """
                Effective Date: December 8, 2026
                Application ID: com.daynote.vkmzrq

                1. Acceptance
                By signing in with Google or using DayNote, you agree to these Terms & Conditions and the Privacy Policy.

                2. Local Storage & Backups
                All journal records remain on your device. Uninstalling the app or clearing storage removes local data unless you export a backup first. You are responsible for keeping your PIN, recovery answers, and exported files safe.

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

                What Is Removed Immediately (0-Day Retention):
                • Authenticated Google session & Firebase Auth account record
                • Local profile (display name, email, personal motto)
                • App PIN lock, salt, and security recovery data
                • All journal entries, drafts, memories, photos, videos, voice notes, moods, habits, goals, notes, and scheduled reminders

                Alternative Method:
                Clearing Android app storage or uninstalling DayNote also erases all local data immediately, or email $SUPPORT_EMAIL for remote account removal assistance.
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
            assetUrl = assetUrl,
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
            onMessage("No browser available to open URL.")
        }
    }

    fun copyUrlToClipboard(context: Context, label: String, url: String, onMessage: (String) -> Unit) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        if (clipboard != null) {
            clipboard.setPrimaryClip(ClipData.newPlainText(label, url))
            onMessage("$label URL copied")
        } else {
            onMessage("Clipboard unavailable on this device")
        }
    }
}
