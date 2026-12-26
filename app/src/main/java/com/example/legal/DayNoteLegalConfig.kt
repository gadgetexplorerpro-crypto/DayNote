package com.example.legal

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.R

enum class LegalDocumentType(
    val htmlFileName: String,
    val title: String,
    val subtitle: String
) {
    PRIVACY_POLICY(
        htmlFileName = "privacy-policy.html",
        title = "Privacy Policy",
        subtitle = "Local-first storage, Google Sign-In & Play Billing"
    ),
    TERMS_AND_CONDITIONS(
        htmlFileName = "terms.html",
        title = "Terms & Conditions",
        subtitle = "Usage, offline backup responsibility & Pro terms"
    ),
    DELETE_ACCOUNT(
        htmlFileName = "delete-account.html",
        title = "Delete Account",
        subtitle = "How to permanently remove your DayNote account"
    ),
    DELETE_DATA(
        htmlFileName = "delete-data.html",
        title = "Delete Data",
        subtitle = "How to wipe local journal, media & tracker records"
    );

    companion object {
        fun fromFileNameOrNull(path: String): LegalDocumentType? {
            val lower = path.lowercase()
            return when {
                lower.endsWith("privacy-policy.html") -> PRIVACY_POLICY
                lower.endsWith("terms.html") -> TERMS_AND_CONDITIONS
                lower.endsWith("delete-account.html") -> DELETE_ACCOUNT
                lower.endsWith("delete-data.html") -> DELETE_DATA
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
    const val DEFAULT_GITHUB_DOCS_BASE_URL = "https://$DEFAULT_GITHUB_USERNAME.github.io/$DEFAULT_GITHUB_REPO"

    const val PRIVACY_POLICY_URL = "$DEFAULT_GITHUB_DOCS_BASE_URL/privacy-policy.html"
    const val TERMS_AND_CONDITIONS_URL = "$DEFAULT_GITHUB_DOCS_BASE_URL/terms.html"
    const val DELETE_ACCOUNT_URL = "$DEFAULT_GITHUB_DOCS_BASE_URL/delete-account.html"
    const val DELETE_DATA_URL = "$DEFAULT_GITHUB_DOCS_BASE_URL/delete-data.html"

    const val SUPPORT_EMAIL = "gadgetexplorerpro@gmail.com"

    fun sanitizeGitHubUsername(raw: String): String {
        val cleaned = raw.trim()
            .removePrefix("https://")
            .removePrefix("http://")
            .removePrefix("www.")
            .removePrefix("github.com/")
            .substringBefore(".github.io")
            .substringBefore("/")
            .trim()
        return cleaned.ifBlank { DEFAULT_GITHUB_USERNAME }
    }

    fun sanitizeGitHubRepo(raw: String): String {
        val cleaned = raw.trim()
            .removePrefix("https://")
            .removePrefix("http://")
            .removePrefix("www.")
            .removePrefix("github.com/")
            .let { value ->
                when {
                    ".github.io/" in value -> value.substringAfter(".github.io/")
                    "/" in value -> value.substringAfter("/")
                    else -> value
                }
            }
            .substringBefore("/")
            .removeSuffix(".git")
            .trim()
        return cleaned.ifBlank { DEFAULT_GITHUB_REPO }
    }

    fun buildBaseUrl(username: String, repoName: String): String {
        val user = sanitizeGitHubUsername(username)
        val repo = sanitizeGitHubRepo(repoName)
        return "https://$user.github.io/$repo"
    }

    fun getGitHubUsername(context: Context): String {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return sanitizeGitHubUsername(prefs.getString(KEY_GITHUB_USER, DEFAULT_GITHUB_USERNAME).orEmpty())
    }

    fun getGitHubRepo(context: Context): String {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return sanitizeGitHubRepo(prefs.getString(KEY_GITHUB_REPO, DEFAULT_GITHUB_REPO).orEmpty())
    }

    fun setGitHubRepo(context: Context, username: String, repoName: String) {
        val user = sanitizeGitHubUsername(username)
        val repo = sanitizeGitHubRepo(repoName)
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_GITHUB_USER, user)
            .putString(KEY_GITHUB_REPO, repo)
            .apply()
    }

    fun resetGitHubRepo(context: Context) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_GITHUB_USER)
            .remove(KEY_GITHUB_REPO)
            .apply()
    }

    fun baseUrlFromContext(context: Context): String =
        buildBaseUrl(getGitHubUsername(context), getGitHubRepo(context))

    fun buildGithubUrl(type: LegalDocumentType, baseUrl: String = DEFAULT_GITHUB_DOCS_BASE_URL): String {
        val normalizedBase = baseUrl.trim().trimEnd('/')
        if (normalizedBase.isBlank()) {
            return "$DEFAULT_GITHUB_DOCS_BASE_URL/${type.htmlFileName}"
        }
        return "$normalizedBase/${type.htmlFileName}"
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
                App Name: DayNote – Personal Journal & Diary
                Package Name: com.daynote.vkmzrq
                Developer Contact: $SUPPORT_EMAIL

                1. Private Local-First Storage
                DayNote stores your journal entries, drafts, memories, photos, videos, audio memos, moods, habits, goals, and PIN hashes exclusively on your device in app-private storage.

                2. Google Sign-In & Data Safety
                Google Sign-In (Firebase Authentication) is used solely for account sign-in and session management (name & email, encrypted in transit). DayNote never uploads private diary content or media to external servers, contains no ad/tracking SDKs, and uses no AI APIs.

                3. Google Play Billing
                Optional DayNote Pro plans are processed securely by Google Play. DayNote never accesses or stores payment card details.

                4. Children's Privacy & Deletion Rights
                DayNote is not directed to children under 13. You can export your data (PDF, TXT, JSON), wipe all personal data, or delete your account anytime inside Profile & Settings (0-day local retention).
            """.trimIndent()

            LegalDocumentType.TERMS_AND_CONDITIONS -> """
                Effective Date: December 8, 2026
                App Name: DayNote – Personal Journal & Diary
                Package Name: com.daynote.vkmzrq
                Developer Contact: $SUPPORT_EMAIL

                1. Acceptance
                By signing in with Google or using DayNote, you agree to these Terms & Conditions and the Privacy Policy.

                2. Local Storage & Backups
                All journal records remain on your device. Uninstalling the app or clearing storage removes local data unless you export a backup first.

                3. Wellness & Non-Medical Disclaimer
                Mood, gratitude, and habit tools are for personal reflection only, not medical or mental-health diagnosis or treatment.

                4. Google Play Subscriptions
                Optional DayNote Pro subscriptions auto-renew through Google Play unless canceled at least 24 hours before renewal in Google Play Store settings.
            """.trimIndent()

            LegalDocumentType.DELETE_ACCOUNT -> """
                App Name: DayNote – Personal Journal & Diary
                Package Name: com.daynote.vkmzrq
                Developer Contact: $SUPPORT_EMAIL

                How to Delete Your Account In-App (0-Day Retention):
                1. Open DayNote and go to Profile → Account & Legal → Delete Account.
                2. Confirm account deletion.

                Deleted Immediately:
                • Google Sign-In / Firebase Auth account record
                • Local profile, App PIN lock, salt & recovery data
                • All journal entries, drafts, memories, photos, videos, audio notes, moods, habits, goals, notes & reminders

                Delete Without Installing the App:
                Email $SUPPORT_EMAIL from your registered Google email with subject "Delete DayNote Account (com.daynote.vkmzrq)" (processed within 7 days). Note: Deleting your account does not cancel an active Google Play subscription; cancel in Google Play Store → Payments & subscriptions.
            """.trimIndent()

            LegalDocumentType.DELETE_DATA -> """
                App Name: DayNote – Personal Journal & Diary
                Package Name: com.daynote.vkmzrq
                Developer Contact: $SUPPORT_EMAIL

                How to Delete Personal Data (Keep Account, 0-Day Retention):
                1. Open DayNote and go to Profile → Export, Backup & Storage.
                2. Tap "Delete All Personal Data" and confirm.

                Deleted Immediately:
                • Journal entries & autosaved drafts
                • Memories, albums, photos, videos & voice memos
                • Personal notes & gratitude records
                • Mood logs, habits, completions, goals & milestones
                • Scheduled reminders & cached export files

                You can also delete individual items from any screen, clear Android app storage, or email $SUPPORT_EMAIL for assistance.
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
