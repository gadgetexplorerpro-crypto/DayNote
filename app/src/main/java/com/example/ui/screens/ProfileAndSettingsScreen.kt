package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.local.entity.JournalTemplateEntity
import com.example.data.media.AttachmentStorageManager
import com.example.data.model.*
import com.example.legal.DayNoteLegalConfig
import com.example.legal.LegalDocumentType
import com.example.security.PinSecurityManager
import com.example.ui.components.*

@Composable
fun ProfileAndSettingsScreen(
    preferences: UserPreferences,
    stats: DayNoteStats,
    templates: List<JournalTemplateEntity>,
    attachmentStorage: AttachmentStorageManager,
    onUpdateProfile: (String, String) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetJournalTheme: (JournalThemePreset) -> Unit,
    onSetFontOption: (JournalFontOption) -> Unit,
    onSetFontSize: (FontSizeOption) -> Unit,
    onSetDefaultTemplate: (Long) -> Unit,
    onSetLanguage: (String) -> Unit,
    onSetupPinLock: (String, String, String) -> Unit,
    onDisablePinLock: () -> Unit,
    onSetBiometricEnabled: (Boolean) -> Unit,
    onSetAutoLockMinutes: (Int) -> Unit,
    onSetHidePrivatePreviews: (Boolean) -> Unit,
    onSetLocalProtection: (Boolean) -> Unit,
    onSetRemindersEnabled: (Boolean) -> Unit,
    onLockNow: () -> Unit,
    onExportPdf: () -> Unit,
    onExportText: () -> Unit,
    onShareJsonBackup: () -> Unit,
    onSaveBackupUri: (android.net.Uri) -> Unit,
    onRestoreBackupUri: (android.net.Uri) -> Unit,
    onClearCache: () -> Unit,
    onDeleteAllData: () -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit,
    onRestorePurchases: () -> Unit,
    onNotify: (String) -> Unit,
    onNavigateToRoute: (String) -> Unit,
    trashedCount: Int = 0,
    onReplayOnboarding: () -> Unit = {}
) {
    val context = LocalContext.current
    val biometricSupported = remember(context) { PinSecurityManager.isBiometricAvailable(context) }
    var storageSummary by remember { mutableStateOf("") }

    LaunchedEffect(stats.totalEntries, stats.totalMemories) {
        val attKb = attachmentStorage.calculateAttachmentsSizeBytes() / 1024
        val cacheKb = attachmentStorage.calculateCacheSizeBytes() / 1024
        storageSummary = "Attachments: ${attKb} KB • Cache: ${cacheKb} KB"
    }

    val createBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> if (uri != null) onSaveBackupUri(uri) }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) onRestoreBackupUri(uri) }

    var showProfileDialog by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }
    var showDeleteAllConfirm by remember { mutableStateOf(false) }
    var showDeleteAccountConfirm by remember { mutableStateOf(false) }
    var activeLegalDocType by remember { mutableStateOf<LegalDocumentType?>(null) }
    var infoDialogTitle by remember { mutableStateOf<String?>(null) }
    var infoDialogBody by remember { mutableStateOf("") }
    val docsBaseUrl = remember(context) { DayNoteLegalConfig.baseUrlFromContext(context) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Profile Header Card
        item {
            EditorialCard(
                onClick = { showProfileDialog = true },
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp).testTag("profile_header_card")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = preferences.profileName.firstOrNull()?.uppercase() ?: "D",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(preferences.profileName, style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = preferences.accountEmail.ifBlank { "Signed in with Google" },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(preferences.profileBio, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "${stats.totalEntries} entries • ${stats.totalWords} words • ${stats.currentWritingStreak}d streak",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Icon(Icons.Outlined.Edit, contentDescription = "Edit profile", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // DayNote Pro Banner
        item {
            EditorialCard(
                onClick = { onNavigateToRoute("pro") },
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth().testTag("settings_pro_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Outlined.WorkspacePremium, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                        Column {
                            Text(
                                if (preferences.isProEntitled) "DayNote Pro Active" else "Upgrade to DayNote Pro",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                if (preferences.isProEntitled) "Thank you for supporting DayNote"
                                else "Themes, PDF export, advanced habits & templates",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null)
                }
            }
        }

        // Personal Spaces Quick Links
        item {
            EditorialSectionHeader(title = "Your Journal Tools")
            Spacer(Modifier.height(6.dp))
            EditorialCard(modifier = Modifier.fillMaxWidth()) {
                SettingsRowItem(Icons.Outlined.BarChart, "Statistics & Insights", "${stats.totalEntries} entries • ${stats.totalWords} words") { onNavigateToRoute("statistics") }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                SettingsRowItem(Icons.Outlined.Mood, "Mood Tracker", "View weekly & monthly emotional patterns") { onNavigateToRoute("mood_tracker") }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                SettingsRowItem(Icons.Outlined.Description, "Personal Notes", "Quick notes, ideas, lists & archive") { onNavigateToRoute("notes") }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                SettingsRowItem(Icons.Outlined.Spa, "Gratitude Journal", "Daily gratitude lists & reflections") { onNavigateToRoute("gratitude") }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                SettingsRowItem(Icons.Outlined.CheckCircle, "Habit Tracker", "Daily rituals & real streaks") { onNavigateToRoute("habits") }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                SettingsRowItem(Icons.Outlined.Flag, "Personal Goals", "Milestones & progress tracking") { onNavigateToRoute("goals") }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                SettingsRowItem(Icons.Outlined.FormatQuote, "Quotes & Writing Prompts", "Offline inspiration library") { onNavigateToRoute("prompts") }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                SettingsRowItem(Icons.Outlined.Notifications, "Reminders & Schedules", "Journaling, gratitude & habit alerts") { onNavigateToRoute("reminders") }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                SettingsRowItem(Icons.Outlined.Search, "Global Search & Tags", "Search entries, memories, notes & categories") { onNavigateToRoute("search") }
            }
        }

        // Appearance & Typography Settings
        item {
            EditorialSectionHeader(title = "Appearance & Writing")
            Spacer(Modifier.height(6.dp))
            EditorialCard(modifier = Modifier.fillMaxWidth()) {
                Text("Display Mode", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(8.dp))
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    ThemeMode.entries.forEachIndexed { idx, mode ->
                        SegmentedButton(
                            selected = preferences.themeMode == mode,
                            onClick = { onSetThemeMode(mode) },
                            shape = SegmentedButtonDefaults.itemShape(idx, ThemeMode.entries.size)
                        ) { Text(mode.label.replace(" Default", "")) }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Text("Journal Theme", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    JournalThemePreset.entries.forEach { preset ->
                        FilterChip(
                            selected = preferences.journalTheme == preset,
                            onClick = { onSetJournalTheme(preset) },
                            label = { Text(preset.label) }
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                Text("Editorial Font", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    JournalFontOption.entries.forEach { font ->
                        FilterChip(
                            selected = preferences.fontOption == font,
                            onClick = { onSetFontOption(font) },
                            label = { Text(font.label) }
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                Text("Font Size", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(8.dp))
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    FontSizeOption.entries.forEachIndexed { idx, sz ->
                        SegmentedButton(
                            selected = preferences.fontSizeOption == sz,
                            onClick = { onSetFontSize(sz) },
                            shape = SegmentedButtonDefaults.itemShape(idx, FontSizeOption.entries.size)
                        ) { Text(sz.label) }
                    }
                }

                if (templates.isNotEmpty()) {
                    Spacer(Modifier.height(14.dp))
                    Text("Default Journal Template", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        templates.forEach { tpl ->
                            FilterChip(
                                selected = preferences.defaultTemplateId == tpl.id,
                                onClick = { onSetDefaultTemplate(tpl.id) },
                                label = { Text(tpl.name) }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Text("Language Preference", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("English", "Español", "Français", "Deutsch", "日本語").forEach { lang ->
                        FilterChip(
                            selected = preferences.languageCode == lang,
                            onClick = { onSetLanguage(lang) },
                            label = { Text(lang) }
                        )
                    }
                }
            }
        }

        // Privacy & App Lock
        item {
            EditorialSectionHeader(title = "Privacy & App Lock")
            Spacer(Modifier.height(6.dp))
            EditorialCard(modifier = Modifier.fillMaxWidth()) {
                SettingsRowItem(
                    icon = Icons.Outlined.Lock,
                    title = if (preferences.appLockEnabled) "App PIN Lock (Enabled)" else "Enable App PIN Lock",
                    subtitle = if (preferences.appLockEnabled) "Tap to change PIN or disable lock" else "Protect your diary with a 4-digit PIN & recovery question"
                ) { showPinDialog = true }

                if (preferences.appLockEnabled) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Biometric Unlock", style = MaterialTheme.typography.titleSmall)
                            Text(
                                if (biometricSupported) "Use fingerprint or face recognition" else "No biometric hardware enrolled on this device",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = preferences.biometricEnabled,
                            enabled = biometricSupported,
                            onCheckedChange = onSetBiometricEnabled
                        )
                    }

                    Text("Auto-lock After Inactivity", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0 to "Now", 1 to "1 min", 5 to "5 min", 15 to "15 min").forEach { (mins, lbl) ->
                            FilterChip(
                                selected = preferences.autoLockMinutes == mins,
                                onClick = { onSetAutoLockMinutes(mins) },
                                label = { Text(lbl) }
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = onLockNow, modifier = Modifier.fillMaxWidth().testTag("lock_now_btn")) {
                        Icon(Icons.Outlined.LockClock, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Lock DayNote Now")
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                SettingsToggleRow(
                    title = "Hide Private Entry Previews",
                    subtitle = "Mask body snippets of entries marked Private in lists",
                    checked = preferences.hidePrivatePreviews,
                    onCheckedChange = onSetHidePrivatePreviews
                )
                SettingsToggleRow(
                    title = "Local Privacy Protection",
                    subtitle = "Store all journal records strictly offline in app-private storage",
                    checked = preferences.localDataProtectionEnabled,
                    onCheckedChange = onSetLocalProtection
                )
                SettingsToggleRow(
                    title = "Reminder Notifications",
                    subtitle = "Never show private journal content inside alerts",
                    checked = preferences.remindersEnabled,
                    onCheckedChange = onSetRemindersEnabled
                )
            }
        }

        // Export, Backup & Storage
        item {
            EditorialSectionHeader(title = "Export, Backup & Storage")
            Spacer(Modifier.height(6.dp))
            EditorialCard(modifier = Modifier.fillMaxWidth()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.backup_warning),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                Spacer(Modifier.height(10.dp))
                SettingsRowItem(Icons.Outlined.PictureAsPdf, "Export PDF Journal", "Formatted printable book of your entries") { onExportPdf() }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                SettingsRowItem(Icons.Outlined.TextSnippet, "Export Text File (.txt)", "Plain-text archive of entries") { onExportText() }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                SettingsRowItem(Icons.Outlined.SaveAlt, "Save Full JSON Backup", "Choose a folder on your device to save backup") {
                    createBackupLauncher.launch("DayNote_Backup.json")
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                SettingsRowItem(Icons.Outlined.Share, "Share JSON Backup", "Export & send backup via Share Sheet") { onShareJsonBackup() }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                SettingsRowItem(Icons.Outlined.Restore, "Restore from JSON Backup", "Import entries, memories, notes, habits & goals") {
                    restoreBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                SettingsRowItem(Icons.Outlined.CleaningServices, "Storage & Clear Cache", storageSummary.ifBlank { "Manage local storage" }) {
                    onClearCache()
                    val attKb = attachmentStorage.calculateAttachmentsSizeBytes() / 1024
                    val cacheKb = attachmentStorage.calculateCacheSizeBytes() / 1024
                    storageSummary = "Attachments: ${attKb} KB • Cache: ${cacheKb} KB"
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                SettingsRowItem(
                    icon = Icons.Outlined.DeleteSweep,
                    title = "Trash & Recovery",
                    subtitle = "$trashedCount recoverable deleted item(s)"
                ) {
                    onNavigateToRoute("trash")
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                SettingsRowItem(Icons.Outlined.DeleteForever, "Delete All Personal Data", "Permanently wipe local entries, memories & notes", isDestructive = true) {
                    showDeleteAllConfirm = true
                }
            }
        }

        // Account & Legal
        item {
            EditorialSectionHeader(title = "Account & Legal")
            Spacer(Modifier.height(6.dp))
            EditorialCard(modifier = Modifier.fillMaxWidth()) {
                SettingsRowItem(
                    icon = Icons.Outlined.Logout,
                    title = "Sign Out",
                    subtitle = if (preferences.accountEmail.isNotBlank()) {
                        "Signed in with Google as ${preferences.accountEmail}"
                    } else {
                        "Sign out of your Google session"
                    }
                ) {
                    onSignOut()
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                SettingsRowItem(
                    icon = Icons.Outlined.PersonRemove,
                    title = "Delete Account",
                    subtitle = "Permanently remove local account, PIN & all data",
                    isDestructive = true
                ) {
                    showDeleteAccountConfirm = true
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                SettingsRowItem(Icons.Outlined.Restore, "Restore DayNote Pro Purchases", "Verify active entitlements with Google Play") {
                    onRestorePurchases()
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                SettingsRowItem(
                    icon = Icons.Outlined.WavingHand,
                    title = "Welcome Tour",
                    subtitle = "Replay the DayNote onboarding guide"
                ) {
                    onReplayOnboarding()
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                SettingsRowItem(Icons.Outlined.HelpOutline, "Help & Support", "Offline journaling tips & backup FAQ") {
                    infoDialogTitle = "Help & Support"
                    infoDialogBody = "DayNote works 100% offline.\n\n• Autosave & Drafts: Your writing is automatically backed up to a local draft while you type.\n• Backups: Use 'Save Full JSON Backup' regularly to keep a safe copy before switching devices or uninstalling.\n• Privacy: Enable PIN Lock and Biometric Unlock in Settings for private daily writing."
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                SettingsRowItem(
                    icon = Icons.Outlined.Policy,
                    title = "Privacy Policy",
                    subtitle = "Zero cloud upload, private offline storage"
                ) {
                    activeLegalDocType = LegalDocumentType.PRIVACY_POLICY
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                SettingsRowItem(
                    icon = Icons.Outlined.Gavel,
                    title = "Terms & Conditions",
                    subtitle = "Usage & Google Play subscription terms"
                ) {
                    activeLegalDocType = LegalDocumentType.TERMS_AND_CONDITIONS
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                SettingsRowItem(
                    icon = Icons.Outlined.ManageAccounts,
                    title = "Delete Account Policy & URL",
                    subtitle = "Account removal instructions & Play Console URL"
                ) {
                    activeLegalDocType = LegalDocumentType.DELETE_ACCOUNT
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                SettingsRowItem(
                    icon = Icons.Outlined.CleaningServices,
                    title = "Delete Data Policy & URL",
                    subtitle = "Personal data removal instructions & Play Console URL"
                ) {
                    activeLegalDocType = LegalDocumentType.DELETE_DATA
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                SettingsRowItem(Icons.Outlined.Info, "About DayNote", "Version ${BuildConfig.VERSION_NAME} • Your Days. Your Stories. Your Memories.") {
                    infoDialogTitle = "About DayNote"
                    infoDialogBody = "DayNote — Personal Journal & Diary\nVersion ${BuildConfig.VERSION_NAME}\n\nYour Days. Your Stories. Your Memories.\nBuilt for calm, private, offline lifelong journaling."
                }
            }
        }
    }

    // Edit Profile Dialog
    if (showProfileDialog) {
        var name by remember { mutableStateOf(preferences.profileName) }
        var bio by remember { mutableStateOf(preferences.profileBio) }
        AlertDialog(
            onDismissRequest = { showProfileDialog = false },
            title = { Text("Edit Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Display Name") }, singleLine = true)
                    OutlinedTextField(value = bio, onValueChange = { bio = it }, label = { Text("Personal Journal Motto") }, minLines = 2)
                }
            },
            confirmButton = {
                Button(onClick = { onUpdateProfile(name, bio); showProfileDialog = false }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showProfileDialog = false }) { Text("Cancel") } }
        )
    }

    // PIN Setup / Manage Dialog
    if (showPinDialog) {
        var newPin by remember { mutableStateOf("") }
        var confirmPin by remember { mutableStateOf("") }
        var question by remember { mutableStateOf(preferences.recoveryQuestion.ifBlank { "What is the name of your favorite quiet place?" }) }
        var answer by remember { mutableStateOf("") }
        var error by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text(if (preferences.appLockEnabled) "Manage App PIN Lock" else "Set Up 4-Digit PIN") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newPin,
                        onValueChange = { if (it.length <= 4 && it.all { c -> c.isDigit() }) { newPin = it; error = null } },
                        label = { Text("New 4-digit PIN") },
                        singleLine = true,
                        modifier = Modifier.testTag("setup_pin_input")
                    )
                    OutlinedTextField(
                        value = confirmPin,
                        onValueChange = { if (it.length <= 4 && it.all { c -> c.isDigit() }) { confirmPin = it; error = null } },
                        label = { Text("Confirm 4-digit PIN") },
                        singleLine = true,
                        modifier = Modifier.testTag("setup_pin_confirm")
                    )
                    OutlinedTextField(
                        value = question,
                        onValueChange = { question = it },
                        label = { Text("Recovery Question") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = answer,
                        onValueChange = { answer = it; error = null },
                        label = { Text("Recovery Answer") },
                        singleLine = true,
                        modifier = Modifier.testTag("setup_recovery_answer")
                    )
                    if (error != null) {
                        Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                    if (preferences.appLockEnabled) {
                        TextButton(onClick = { onDisablePinLock(); showPinDialog = false }) {
                            Text("Disable App Lock", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    when {
                        newPin.length != 4 -> error = "PIN must be exactly 4 digits."
                        newPin != confirmPin -> error = "PIN entries do not match."
                        answer.isBlank() -> error = "Enter a recovery answer in case you forget your PIN."
                        else -> {
                            onSetupPinLock(newPin, question, answer)
                            showPinDialog = false
                        }
                    }
                }) { Text("Save PIN") }
            },
            dismissButton = { TextButton(onClick = { showPinDialog = false }) { Text("Cancel") } }
        )
    }

    if (showDeleteAllConfirm) {
        ConfirmActionDialog(
            title = "Delete All Personal Data?",
            message = "This permanently removes all journal entries, memories, notes, moods, habits, goals, reminders, and local attachments from this device. Export a JSON backup first if you want to keep a copy.",
            confirmLabel = "Delete Everything",
            onConfirm = onDeleteAllData,
            onDismiss = { showDeleteAllConfirm = false }
        )
    }

    if (showDeleteAccountConfirm) {
        ConfirmActionDialog(
            title = "Delete DayNote Account?",
            message = "This permanently deletes your local DayNote account credentials, PIN lock, and all journal entries, memories, notes, moods, habits, goals, reminders, and attachments from this device.",
            confirmLabel = "Delete Account",
            onConfirm = onDeleteAccount,
            onDismiss = { showDeleteAccountConfirm = false }
        )
    }

    activeLegalDocType?.let { docType ->
        val doc = remember(docType, docsBaseUrl) { DayNoteLegalConfig.getDocument(docType, docsBaseUrl) }
        LegalDocumentDialog(
            document = doc,
            onOpenGithubUrl = { url -> DayNoteLegalConfig.openExternalUrl(context, url, onNotify) },
            onCopyGithubUrl = { url -> DayNoteLegalConfig.copyUrlToClipboard(context, doc.title, url, onNotify) },
            onNotify = onNotify,
            showPlayConsoleTools = true,
            destructiveActionLabel = when (docType) {
                LegalDocumentType.DELETE_ACCOUNT -> "Delete Account Now"
                LegalDocumentType.DELETE_DATA -> "Delete All Personal Data Now"
                else -> null
            },
            onDestructiveAction = when (docType) {
                LegalDocumentType.DELETE_ACCOUNT -> {
                    {
                        activeLegalDocType = null
                        showDeleteAccountConfirm = true
                    }
                }
                LegalDocumentType.DELETE_DATA -> {
                    {
                        activeLegalDocType = null
                        showDeleteAllConfirm = true
                    }
                }
                else -> null
            },
            onDismiss = { activeLegalDocType = null }
        )
    }

    if (infoDialogTitle != null) {
        AlertDialog(
            onDismissRequest = { infoDialogTitle = null },
            title = { Text(infoDialogTitle!!) },
            text = { Text(infoDialogBody, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = { TextButton(onClick = { infoDialogTitle = null }) { Text("Close") } }
        )
    }
}

@Composable
private fun SettingsRowItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isDestructive: Boolean = false,
    onClick: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    if (isDestructive) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
                    else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                color = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
            )
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(
            Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(!checked)
            }
            .padding(vertical = 6.dp, horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(it)
            }
        )
    }
}
