package com.example.legal

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.R
import java.io.File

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
                lower.endsWith("terms.html") || lower.endsWith("terms-and-conditions.html") || lower.endsWith("terms-and-conditions.md") -> TERMS_AND_CONDITIONS
                lower.endsWith("delete-account.html") || lower.endsWith("delete-account.md") -> DELETE_ACCOUNT
                lower.endsWith("delete-data.html") || lower.endsWith("delete-data.md") -> DELETE_DATA
                else -> null
            }
        }
    }
}

data class GitHubRepoCoordinates(
    val username: String,
    val repoName: String
)

data class LegalDocument(
    val type: LegalDocumentType,
    val title: String,
    val subtitle: String,
    val githubUrl: String,
    val githubPagesUrl: String,
    val githubRepoBlobUrl: String,
    val assetUrl: String,
    val body: String
)

object DayNoteLegalConfig {

    private const val PREF_NAME = "daynote_legal_urls"
    private const val KEY_GITHUB_BASE = "github_base_url"

    const val DEFAULT_GITHUB_USERNAME = "gadgetexplorerpro-crypto"
    const val DEFAULT_GITHUB_REPO = "DayNote"
    const val DEFAULT_GITHUB_PAGES_BASE_URL = "https://$DEFAULT_GITHUB_USERNAME.github.io/$DEFAULT_GITHUB_REPO"
    const val DEFAULT_GITHUB_DOCS_BASE_URL = "https://github.com/$DEFAULT_GITHUB_USERNAME/$DEFAULT_GITHUB_REPO/blob/main/docs"
    const val SUPPORT_EMAIL = "gadgetexplorerpro@gmail.com"

    fun baseUrlFromContext(context: Context): String {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val saved = prefs.getString(KEY_GITHUB_BASE, null)?.trim()?.trimEnd('/')
        if (!saved.isNullOrBlank() && !saved.contains("YOUR_GITHUB_USERNAME")) {
            return saved
        }
        return runCatching {
            context.getString(R.string.github_docs_base_url).trim().trimEnd('/')
        }.getOrDefault(DEFAULT_GITHUB_PAGES_BASE_URL)
            .ifBlank { DEFAULT_GITHUB_PAGES_BASE_URL }
    }

    fun setGitHubBaseUrl(context: Context, url: String) {
        val cleaned = url.trim().trimEnd('/').ifBlank { DEFAULT_GITHUB_PAGES_BASE_URL }
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_GITHUB_BASE, cleaned)
            .apply()
    }

    fun setGitHubRepo(context: Context, username: String, repoName: String) {
        val user = username.trim().ifBlank { DEFAULT_GITHUB_USERNAME }
        val repo = repoName.trim().ifBlank { DEFAULT_GITHUB_REPO }
        setGitHubBaseUrl(context, "https://$user.github.io/$repo")
    }

    /**
     * Extracts GitHub (username, repoName) from any common GitHub URL format:
     * - https://github.com/user/repo
     * - https://github.com/user/repo/blob/main/docs
     * - https://user.github.io/repo
     * - user/repo
     */
    fun parseGitHubCoordinates(input: String): GitHubRepoCoordinates? {
        val raw = input.trim().trimEnd('/')
        if (raw.isBlank()) return null

        val withoutScheme = raw
            .removePrefix("https://")
            .removePrefix("http://")

        // Format: <user>.github.io/<repo>
        val pagesRegex = Regex("^([A-Za-z0-9-]+)\\.github\\.io/([A-Za-z0-9._-]+)(/.*)?$", RegexOption.IGNORE_CASE)
        pagesRegex.matchEntire(withoutScheme)?.let { match ->
            return GitHubRepoCoordinates(
                username = match.groupValues[1],
                repoName = match.groupValues[2]
            )
        }

        // Format: github.com/<user>/<repo>(/...)
        val repoRegex = Regex("^(?:www\\.)?github\\.com/([A-Za-z0-9-]+)/([A-Za-z0-9._-]+)(/.*)?$", RegexOption.IGNORE_CASE)
        repoRegex.matchEntire(withoutScheme)?.let { match ->
            return GitHubRepoCoordinates(
                username = match.groupValues[1],
                repoName = match.groupValues[2].removeSuffix(".git")
            )
        }

        // Format: <user>/<repo>
        val shortRegex = Regex("^([A-Za-z0-9-]+)/([A-Za-z0-9._-]+)$")
        shortRegex.matchEntire(withoutScheme)?.let { match ->
            return GitHubRepoCoordinates(
                username = match.groupValues[1],
                repoName = match.groupValues[2].removeSuffix(".git")
            )
        }

        return null
    }

    /**
     * Builds a valid GitHub URL without ever producing malformed github.com/user/repo/<file> 404 paths.
     */
    fun buildGithubUrl(type: LegalDocumentType, baseUrl: String = DEFAULT_GITHUB_DOCS_BASE_URL): String {
        val normalizedBase = baseUrl.trim().trimEnd('/')
        if (normalizedBase.isBlank()) {
            return "$DEFAULT_GITHUB_DOCS_BASE_URL/${type.fileName}"
        }
        val lower = normalizedBase.lowercase()
        return when {
            lower.contains(".github.io") -> "$normalizedBase/${type.htmlFileName}"
            lower.contains("github.com/") && lower.contains("/blob/") -> "$normalizedBase/${type.fileName}"
            else -> {
                val coords = parseGitHubCoordinates(normalizedBase)
                if (coords != null) {
                    "https://github.com/${coords.username}/${coords.repoName}/blob/main/docs/${type.fileName}"
                } else {
                    "$normalizedBase/${type.htmlFileName}"
                }
            }
        }
    }

    fun buildGithubPagesUrl(type: LegalDocumentType, baseUrl: String = DEFAULT_GITHUB_PAGES_BASE_URL): String {
        val normalizedBase = baseUrl.trim().trimEnd('/')
        val coords = parseGitHubCoordinates(normalizedBase)
        return when {
            coords != null -> "https://${coords.username}.github.io/${coords.repoName}/${type.htmlFileName}"
            normalizedBase.isNotBlank() && !normalizedBase.contains("github.com/", ignoreCase = true) ->
                "$normalizedBase/${type.htmlFileName}"
            else -> "$DEFAULT_GITHUB_PAGES_BASE_URL/${type.htmlFileName}"
        }
    }

    fun buildGithubRepoBlobUrl(type: LegalDocumentType, baseUrl: String = DEFAULT_GITHUB_DOCS_BASE_URL): String {
        val normalizedBase = baseUrl.trim().trimEnd('/')
        if (normalizedBase.contains("github.com/", ignoreCase = true) && normalizedBase.contains("/blob/", ignoreCase = true)) {
            return "$normalizedBase/${type.fileName}"
        }
        val coords = parseGitHubCoordinates(normalizedBase)
        return if (coords != null) {
            "https://github.com/${coords.username}/${coords.repoName}/blob/main/docs/${type.fileName}"
        } else {
            "$DEFAULT_GITHUB_DOCS_BASE_URL/${type.fileName}"
        }
    }

    fun buildAssetUrl(type: LegalDocumentType): String =
        "file:///android_asset/legal/${type.htmlFileName}"

    fun getDocument(type: LegalDocumentType, baseUrl: String = DEFAULT_GITHUB_PAGES_BASE_URL): LegalDocument {
        val primaryUrl = buildGithubUrl(type, baseUrl)
        val pagesUrl = buildGithubPagesUrl(type, baseUrl)
        val blobUrl = buildGithubRepoBlobUrl(type, baseUrl)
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
            githubUrl = primaryUrl,
            githubPagesUrl = pagesUrl,
            githubRepoBlobUrl = blobUrl,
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
            onMessage("No browser available to open URL. Copied or view in-app instead.")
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

    fun shareHtmlAssetFile(context: Context, type: LegalDocumentType, onMessage: (String) -> Unit) {
        runCatching {
            val outDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val outFile = File(outDir, type.htmlFileName)
            context.assets.open("legal/${type.htmlFileName}").use { input ->
                outFile.outputStream().use { output -> input.copyTo(output) }
            }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                this.type = "text/html"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "DayNote – ${type.title}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(
                Intent.createChooser(intent, "Export ${type.htmlFileName}")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }.onFailure {
            onMessage("Unable to export HTML file: ${it.message}")
        }
    }
}
