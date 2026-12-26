package com.example.ui

import android.net.Uri
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.example.data.local.entity.NoteEntity
import com.example.ui.components.FloatingBottomNavBar
import com.example.ui.components.FloatingNavItem
import com.example.ui.components.MovableAddEntryFabOverlay
import com.example.ui.components.toggleChecklistLine
import com.example.ui.screens.*
import com.example.ui.theme.DayNoteTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

private val MAIN_TABS = listOf(
    FloatingNavItem("tab_home", "Home", Icons.Filled.Home, Icons.Outlined.Home),
    FloatingNavItem("tab_journal", "Journal", Icons.Filled.MenuBook, Icons.Outlined.MenuBook),
    FloatingNavItem("tab_calendar", "Calendar", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
    FloatingNavItem("tab_memories", "Memories", Icons.Filled.PhotoLibrary, Icons.Outlined.PhotoLibrary),
    FloatingNavItem("tab_profile", "Profile", Icons.Filled.Person, Icons.Outlined.Person)
)

@Composable
fun DayNoteApp(viewModel: DayNoteViewModel) {
    val context = LocalContext.current
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val isLocked by viewModel.isLocked.collectAsStateWithLifecycle()
    val entries by viewModel.entries.collectAsStateWithLifecycle()
    val trashedEntries by viewModel.trashedEntries.collectAsStateWithLifecycle()
    val draft by viewModel.draft.collectAsStateWithLifecycle()
    val templates by viewModel.templates.collectAsStateWithLifecycle()
    val moods by viewModel.moods.collectAsStateWithLifecycle()
    val memories by viewModel.memories.collectAsStateWithLifecycle()
    val trashedMemories by viewModel.trashedMemories.collectAsStateWithLifecycle()
    val albums by viewModel.albums.collectAsStateWithLifecycle()
    val albumItems by viewModel.albumItems.collectAsStateWithLifecycle()
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val trashedNotes by viewModel.trashedNotes.collectAsStateWithLifecycle()
    val gratitudeEntries by viewModel.gratitudeEntries.collectAsStateWithLifecycle()
    val habits by viewModel.habits.collectAsStateWithLifecycle()
    val habitCompletions by viewModel.habitCompletions.collectAsStateWithLifecycle()
    val goals by viewModel.goals.collectAsStateWithLifecycle()
    val goalMilestones by viewModel.goalMilestones.collectAsStateWithLifecycle()
    val reminders by viewModel.reminders.collectAsStateWithLifecycle()
    val prompts by viewModel.prompts.collectAsStateWithLifecycle()
    val quotes by viewModel.quotes.collectAsStateWithLifecycle()
    val tags by viewModel.tags.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val attachments by viewModel.attachments.collectAsStateWithLifecycle()
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val billingState by viewModel.billingState.collectAsStateWithLifecycle()
    val trashedCount = trashedEntries.size + trashedMemories.size + trashedNotes.size

    val snackbarHostState = remember { SnackbarHostState() }
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessage.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    DayNoteTheme(
        themeMode = preferences.themeMode,
        journalTheme = preferences.journalTheme,
        fontOption = preferences.fontOption,
        fontSizeOption = preferences.fontSizeOption
    ) {
        val signedInUser = currentUser
        if (signedInUser == null) {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets(0.dp)
            ) { inner ->
                Box(modifier = Modifier.fillMaxSize().padding(inner)) {
                    LoginScreen(
                        preferences = preferences,
                        onGoogleAuthSuccess = { user, acceptedTerms ->
                            viewModel.onGoogleSignedIn(
                                displayName = user.displayName,
                                email = user.email,
                                acceptedTerms = acceptedTerms
                            )
                        },
                        onNotify = viewModel::emitMessage
                    )
                }
            }
            return@DayNoteTheme
        }

        key(signedInUser.uid) {
            LaunchedEffect(signedInUser.uid) {
                viewModel.onGoogleSignedIn(
                    displayName = signedInUser.displayName,
                    email = signedInUser.email,
                    acceptedTerms = preferences.acceptedPrivacyAndTerms
                )
            }

            var showOnboardingOverride by remember { mutableStateOf(false) }
            val hasExistingData = entries.isNotEmpty() || notes.isNotEmpty() || memories.isNotEmpty()
            LaunchedEffect(preferences.hasCompletedOnboarding, hasExistingData) {
                if (!preferences.hasCompletedOnboarding && hasExistingData) {
                    viewModel.completeOnboarding()
                }
            }

            if (isLocked) {
                AppLockScreen(
                    preferences = preferences,
                    onVerifyPin = viewModel::verifyPinAndUnlock,
                    onBiometricSuccess = viewModel::unlockViaBiometric,
                    onVerifyRecovery = viewModel::verifyRecoveryAndResetPin
                )
            } else if (showOnboardingOverride || (!preferences.hasCompletedOnboarding && !hasExistingData)) {
                OnboardingScreen(
                    userName = preferences.profileName,
                    onFinish = {
                        showOnboardingOverride = false
                        viewModel.completeOnboarding()
                    }
                )
            } else {

        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route ?: "tab_home"
        val isMainTab = MAIN_TABS.any { it.route == currentRoute }

        fun openEditor(
            entryId: Long = -1L,
            prompt: String? = null,
            dateEpoch: Long = -1L,
            templateId: Long = -1L,
            dailyDiary: Boolean = false,
            resume: Boolean = false
        ) {
            val encodedPrompt = Uri.encode(prompt.orEmpty())
            navController.navigate(
                "editor?entryId=$entryId&prompt=$encodedPrompt&dateEpoch=$dateEpoch&templateId=$templateId&daily=$dailyDiary&resume=$resume"
            )
        }

        fun navigateTab(route: String) {
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (useRail && isMainTab) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Spacer(Modifier.height(12.dp))
                        MAIN_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTab(tab.route) },
                                icon = {
                                    Icon(
                                        if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("nav_${tab.route}")
                            )
                        }
                    }
                }

                Scaffold(
                    modifier = Modifier.weight(1f),
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    contentWindowInsets = WindowInsets.safeDrawing,
                    bottomBar = {
                        if (isMainTab && !useRail) {
                            FloatingBottomNavBar(
                                items = MAIN_TABS,
                                currentRoute = currentRoute,
                                onSelect = { navigateTab(it) }
                            )
                        }
                    }
                ) { innerPadding ->
                    Box(modifier = Modifier.fillMaxSize()) {
                        NavHost(
                            navController = navController,
                            startDestination = "tab_home",
                            enterTransition = {
                                fadeIn(tween(220)) + slideInHorizontally(tween(220)) { it / 18 }
                            },
                            exitTransition = {
                                fadeOut(tween(180))
                            },
                            popEnterTransition = {
                                fadeIn(tween(200))
                            },
                            popExitTransition = {
                                fadeOut(tween(180)) + slideOutHorizontally(tween(180)) { it / 18 }
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(if (isMainTab) innerPadding else PaddingValues(0.dp))
                        ) {
                        composable("tab_home") {
                            HomeScreen(
                                preferences = preferences,
                                stats = stats,
                                entries = entries,
                                notes = notes,
                                draft = draft,
                                memories = memories,
                                moods = moods,
                                reminders = reminders,
                                prompts = prompts,
                                quotes = quotes,
                                onQuickWrite = { promptText -> openEditor(prompt = promptText) },
                                onQuickAddNote = { title, content, colorLabel ->
                                    viewModel.saveNote(
                                        NoteEntity(
                                            title = title,
                                            content = content,
                                            colorLabel = colorLabel
                                        )
                                    )
                                },
                                onToggleNoteChecklist = { note, lineIdx ->
                                    val updated = toggleChecklistLine(note.content, lineIdx)
                                    viewModel.saveNote(note.copy(content = updated), silent = true)
                                },
                                onResumeDraft = { openEditor(resume = true) },
                                onOpenEntry = { id -> openEditor(entryId = id) },
                                onOpenDailyDiary = { openEditor(dailyDiary = true) },
                                onRefreshPrompt = viewModel::refreshDailyPrompt,
                                onLogQuickMood = { mood -> viewModel.logMood(mood.key) },
                                onNavigateToRoute = { route ->
                                    if (route.startsWith("tab_")) navigateTab(route)
                                    else navController.navigate(route)
                                }
                            )
                        }

                        composable("tab_journal") {
                            JournalListScreen(
                                entries = entries,
                                categories = categories,
                                templates = templates,
                                preferences = preferences,
                                onCreateFromTemplate = { tpl -> openEditor(templateId = tpl?.id ?: -1L) },
                                onOpenEntry = { id -> openEditor(entryId = id) },
                                onToggleFavorite = viewModel::toggleEntryFavorite,
                                onOpenDailyDiary = { openEditor(dailyDiary = true) },
                                onOpenSearch = { navController.navigate("search") },
                                trashedCount = trashedCount,
                                onOpenTrash = { navController.navigate("trash") },
                                onSaveCustomTemplate = viewModel::saveCustomTemplate,
                                onDeleteCustomTemplate = viewModel::deleteCustomTemplate
                            )
                        }

                        composable("tab_calendar") {
                            CalendarScreen(
                                entries = entries,
                                moods = moods,
                                memories = memories,
                                reminders = reminders,
                                habits = habits,
                                habitCompletions = habitCompletions,
                                preferences = preferences,
                                onCreateEntryForDate = { epoch -> openEditor(dateEpoch = epoch) },
                                onOpenEntry = { id -> openEditor(entryId = id) },
                                onOpenMemories = { navigateTab("tab_memories") },
                                notes = notes,
                                onOpenNotes = { navController.navigate("notes") }
                            )
                        }

                        composable("tab_memories") {
                            MemoriesScreen(
                                memories = memories,
                                albums = albums,
                                albumItems = albumItems,
                                attachments = attachments,
                                attachmentStorage = viewModel.attachmentStorage,
                                onSaveMemory = { m, albumIds, newAtts -> viewModel.saveMemory(m, albumIds, newAtts) },
                                onDeleteMemory = viewModel::deleteMemory,
                                onToggleFavorite = viewModel::toggleMemoryFavorite,
                                onCreateAlbum = viewModel::createAlbum,
                                onDeleteAlbum = viewModel::deleteAlbum,
                                onShareMemoryCard = { subject, body ->
                                    context.startActivity(viewModel.exportBackupManager.createShareTextIntent(subject, body))
                                },
                                onNotify = viewModel::emitMessage
                            )
                        }

                        composable("tab_profile") {
                            ProfileAndSettingsScreen(
                                preferences = preferences,
                                stats = stats,
                                templates = templates,
                                attachmentStorage = viewModel.attachmentStorage,
                                onUpdateProfile = viewModel::updateProfile,
                                onSetThemeMode = viewModel::setThemeMode,
                                onSetJournalTheme = viewModel::setJournalTheme,
                                onSetFontOption = viewModel::setFontOption,
                                onSetFontSize = viewModel::setFontSize,
                                onSetDefaultTemplate = viewModel::setDefaultTemplate,
                                onSetLanguage = viewModel::setLanguage,
                                onSetupPinLock = viewModel::setupPinLock,
                                onDisablePinLock = viewModel::disablePinLock,
                                onSetBiometricEnabled = viewModel::setBiometricEnabled,
                                onSetAutoLockMinutes = viewModel::setAutoLockMinutes,
                                onSetHidePrivatePreviews = viewModel::setHidePrivatePreviews,
                                onSetLocalProtection = viewModel::setLocalProtection,
                                onSetRemindersEnabled = viewModel::setRemindersEnabled,
                                onLockNow = viewModel::lockNow,
                                onExportPdf = {
                                    viewModel.exportJournalPdf(entries) { file ->
                                        context.startActivity(
                                            viewModel.exportBackupManager.createShareFileIntent(file, "application/pdf", "Share DayNote PDF Journal")
                                        )
                                    }
                                },
                                onExportText = {
                                    viewModel.exportFullText { file ->
                                        context.startActivity(
                                            viewModel.exportBackupManager.createShareFileIntent(file, "text/plain", "Share DayNote Text Export")
                                        )
                                    }
                                },
                                onShareJsonBackup = {
                                    viewModel.exportJsonBackup { file ->
                                        context.startActivity(
                                            viewModel.exportBackupManager.createShareFileIntent(file, "application/json", "Share DayNote Backup")
                                        )
                                    }
                                },
                                onSaveBackupUri = viewModel::saveBackupToUri,
                                onRestoreBackupUri = viewModel::restoreBackupFromUri,
                                onClearCache = viewModel::clearCache,
                                onDeleteAllData = viewModel::deleteAllPersonalData,
                                onSignOut = { viewModel.signOut(credentialManager) },
                                onDeleteAccount = { viewModel.deleteAccount(credentialManager) },
                                onRestorePurchases = viewModel::restorePurchases,
                                onNotify = viewModel::emitMessage,
                                onNavigateToRoute = { route -> navController.navigate(route) },
                                trashedCount = trashedCount,
                                onReplayOnboarding = { showOnboardingOverride = true }
                            )
                        }

                        composable(
                            route = "editor?entryId={entryId}&prompt={prompt}&dateEpoch={dateEpoch}&templateId={templateId}&daily={daily}&resume={resume}",
                            arguments = listOf(
                                navArgument("entryId") { type = NavType.LongType; defaultValue = -1L },
                                navArgument("prompt") { type = NavType.StringType; defaultValue = "" },
                                navArgument("dateEpoch") { type = NavType.LongType; defaultValue = -1L },
                                navArgument("templateId") { type = NavType.LongType; defaultValue = -1L },
                                navArgument("daily") { type = NavType.BoolType; defaultValue = false },
                                navArgument("resume") { type = NavType.BoolType; defaultValue = false }
                            )
                        ) { entry ->
                            val eId = entry.arguments?.getLong("entryId")?.takeIf { it > 0L }
                            val promptArg = entry.arguments?.getString("prompt")?.takeIf { it.isNotBlank() }
                            val dateArg = entry.arguments?.getLong("dateEpoch")?.takeIf { it > 0L }
                            val tplId = entry.arguments?.getLong("templateId") ?: -1L
                            val dailyArg = entry.arguments?.getBoolean("daily") ?: false
                            val resumeArg = entry.arguments?.getBoolean("resume") ?: false
                            val chosenTemplate = templates.firstOrNull { it.id == tplId }

                            JournalEditorScreen(
                                entryId = eId,
                                initialPrompt = promptArg,
                                initialDateEpochDay = dateArg,
                                initialTemplate = chosenTemplate,
                                startAsDailyDiary = dailyArg,
                                resumeDraft = resumeArg,
                                existingDraft = draft,
                                categories = categories,
                                attachmentStorage = viewModel.attachmentStorage,
                                loadEntry = { id -> viewModel.repository.getEntryById(id) },
                                observeExistingAttachments = { id -> viewModel.repository.observeAttachmentsFor("JOURNAL", id) },
                                onAutosaveDraft = viewModel::saveDraft,
                                onSaveEntry = { item, newAtts -> viewModel.saveJournalEntry(item, newAtts) },
                                onDeleteEntry = viewModel::deleteJournalEntry,
                                onDuplicateEntry = viewModel::duplicateJournalEntry,
                                onShareEntryText = { subject, body ->
                                    context.startActivity(viewModel.exportBackupManager.createShareTextIntent(subject, body))
                                },
                                onExportSinglePdf = { item ->
                                    viewModel.exportJournalPdf(listOf(item)) { file ->
                                        context.startActivity(
                                            viewModel.exportBackupManager.createShareFileIntent(file, "application/pdf", "Export Entry PDF")
                                        )
                                    }
                                },
                                onDeleteAttachment = viewModel::deleteAttachment,
                                onNotify = viewModel::emitMessage,
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }

                        composable("mood_tracker") {
                            MoodTrackerScreen(
                                moods = moods,
                                entries = entries,
                                onLogMood = { k, custom, note -> viewModel.logMood(k, custom, note) },
                                onDeleteMood = viewModel::deleteMood,
                                onOpenEntry = { id -> openEditor(entryId = id) },
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }

                        composable("notes") {
                            NotesScreen(
                                notes = notes,
                                attachments = attachments,
                                preferences = preferences,
                                trashedCount = trashedCount,
                                attachmentStorage = viewModel.attachmentStorage,
                                onSaveNote = { note, atts, silent -> viewModel.saveNote(note, atts, silent) },
                                onSaveNoteDraft = viewModel::saveNoteDraft,
                                onClearNoteDraft = viewModel::clearNoteDraft,
                                onDeleteNote = viewModel::deleteNote,
                                onOpenTrash = { navController.navigate("trash") },
                                onNotify = viewModel::emitMessage,
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }

                        composable("trash") {
                            TrashScreen(
                                trashedEntries = trashedEntries,
                                trashedNotes = trashedNotes,
                                trashedMemories = trashedMemories,
                                onRestoreEntry = viewModel::restoreJournalEntry,
                                onDeleteEntryForever = viewModel::permanentlyDeleteJournalEntry,
                                onRestoreNote = viewModel::restoreNote,
                                onDeleteNoteForever = viewModel::permanentlyDeleteNote,
                                onRestoreMemory = viewModel::restoreMemory,
                                onDeleteMemoryForever = viewModel::permanentlyDeleteMemory,
                                onEmptyTrash = viewModel::emptyTrash,
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }

                        composable("gratitude") {
                            GratitudeScreen(
                                gratitudeEntries = gratitudeEntries,
                                prompts = prompts,
                                onSaveGratitude = viewModel::saveGratitude,
                                onDeleteGratitude = viewModel::deleteGratitude,
                                onOpenReminders = { navController.navigate("reminders") },
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }

                        composable("habits") {
                            HabitsScreen(
                                habits = habits,
                                completions = habitCompletions,
                                onSaveHabit = viewModel::saveHabit,
                                onDeleteHabit = viewModel::deleteHabit,
                                onToggleCompletion = viewModel::toggleHabitCompletion,
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }

                        composable("goals") {
                            GoalsScreen(
                                goals = goals,
                                milestones = goalMilestones,
                                onSaveGoal = viewModel::saveGoal,
                                onDeleteGoal = viewModel::deleteGoal,
                                onToggleGoalCompleted = viewModel::toggleGoalCompleted,
                                onAddMilestone = viewModel::addMilestone,
                                onToggleMilestone = viewModel::toggleMilestone,
                                onDeleteMilestone = viewModel::deleteMilestone,
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }

                        composable("prompts") {
                            PromptsAndQuotesScreen(
                                prompts = prompts,
                                quotes = quotes,
                                onTogglePromptFavorite = viewModel::togglePromptFavorite,
                                onAddCustomPrompt = viewModel::addCustomPrompt,
                                onToggleQuoteFavorite = viewModel::toggleQuoteFavorite,
                                onUsePromptToWrite = { text -> openEditor(prompt = text) },
                                onNotify = viewModel::emitMessage,
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }

                        composable("reminders") {
                            RemindersScreen(
                                reminders = reminders,
                                onSaveReminder = viewModel::saveReminder,
                                onDeleteReminder = viewModel::deleteReminder,
                                onNotify = viewModel::emitMessage,
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }

                        composable("search") {
                            SearchScreen(
                                entries = entries,
                                memories = memories,
                                notes = notes,
                                quotes = quotes,
                                tags = tags,
                                categories = categories,
                                preferences = preferences,
                                onOpenEntry = { id -> openEditor(entryId = id) },
                                onOpenMemories = { navigateTab("tab_memories") },
                                onOpenNotes = { navController.navigate("notes") },
                                onAddCategory = viewModel::addCategory,
                                onDeleteCategory = viewModel::deleteCategory,
                                onAddTag = viewModel::addTag,
                                onDeleteTag = viewModel::deleteTag,
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }

                        composable("statistics") {
                            StatisticsScreen(
                                stats = stats,
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }

                        composable("pro") {
                            DayNoteProScreen(
                                billingState = billingState,
                                onConnectBilling = viewModel::connectBilling,
                                onPurchasePlan = viewModel::purchasePlan,
                                onRestorePurchases = viewModel::restorePurchases,
                                onManageSubscription = { viewModel.openManageSubscriptions(context) },
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }
                        }

                        if (isMainTab) {
                            MovableAddEntryFabOverlay(
                                onClick = { openEditor(templateId = preferences.defaultTemplateId) },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                            )
                        }
                    }
                }
            }
        }
            }
        }
    }
}
