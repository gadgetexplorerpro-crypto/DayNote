package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatAlignLeft
import androidx.compose.material.icons.automirrored.outlined.FormatAlignRight
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.data.local.entity.*
import com.example.data.media.AttachmentStorageManager
import com.example.data.model.MoodOption
import com.example.data.repository.DayNoteRepository
import com.example.ui.components.*
import kotlinx.coroutines.delay
import java.io.File
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JournalEditorScreen(
    entryId: Long?,
    initialPrompt: String?,
    initialDateEpochDay: Long?,
    initialTemplate: JournalTemplateEntity?,
    startAsDailyDiary: Boolean,
    resumeDraft: Boolean,
    existingDraft: JournalDraftEntity?,
    categories: List<JournalCategoryEntity>,
    attachmentStorage: AttachmentStorageManager,
    loadEntry: suspend (Long) -> JournalEntryEntity?,
    observeExistingAttachments: (Long) -> kotlinx.coroutines.flow.Flow<List<AttachmentEntity>>,
    onAutosaveDraft: (JournalDraftEntity) -> Unit,
    onSaveEntry: (JournalEntryEntity, List<AttachmentEntity>) -> Unit,
    onDeleteEntry: (Long) -> Unit,
    onDuplicateEntry: (JournalEntryEntity) -> Unit,
    onShareEntryText: (String, String) -> Unit,
    onExportSinglePdf: (JournalEntryEntity) -> Unit,
    onDeleteAttachment: (Long) -> Unit,
    onNotify: (String) -> Unit,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current

    var loadedEntry by remember { mutableStateOf<JournalEntryEntity?>(null) }
    var isInitialized by remember { mutableStateOf(false) }

    var title by remember { mutableStateOf("") }
    var bodyValue by remember { mutableStateOf(TextFieldValue("")) }
    var dateEpochDay by remember { mutableLongStateOf(initialDateEpochDay ?: LocalDate.now().toEpochDay()) }
    var timeMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var moodKey by remember { mutableStateOf("") }
    var customMoodLabel by remember { mutableStateOf("") }
    var weather by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Daily") }
    var tagsText by remember { mutableStateOf("") }
    var isFavorite by remember { mutableStateOf(false) }
    var isPrivate by remember { mutableStateOf(false) }
    var dayRating by remember { mutableIntStateOf(0) }
    var additionalNotes by remember { mutableStateOf("") }
    var textAlignment by remember { mutableStateOf("START") }

    // Daily diary structured sections
    var showDailySections by remember { mutableStateOf(startAsDailyDiary || (initialTemplate?.includeDailySections == true)) }
    var gratitudeText by remember { mutableStateOf("") }
    var highlightsText by remember { mutableStateOf("") }
    var challengesText by remember { mutableStateOf("") }
    var reflectionsText by remember { mutableStateOf("") }
    var accomplishmentsText by remember { mutableStateOf("") }

    // Rich preview toggle & Undo/Redo stacks
    var showPreviewMode by remember { mutableStateOf(false) }
    val undoStack = remember { mutableStateListOf<String>() }
    val redoStack = remember { mutableStateListOf<String>() }

    // Pending & saved attachments
    val pendingAttachments = remember { mutableStateListOf<AttachmentEntity>() }
    val existingAttachments by remember(entryId) {
        if (entryId != null && entryId > 0L) observeExistingAttachments(entryId)
        else kotlinx.coroutines.flow.flowOf(emptyList())
    }.collectAsState(initial = emptyList())

    var isRecordingAudio by remember { mutableStateOf(false) }
    var playingAudioPath by remember { mutableStateOf<String?>(null) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var lastAutosaveLabel by remember { mutableStateOf("") }

    // Load initial data once
    LaunchedEffect(entryId, resumeDraft) {
        if (isInitialized) return@LaunchedEffect
        if (entryId != null && entryId > 0L) {
            val found = loadEntry(entryId)
            if (found != null) {
                loadedEntry = found
                title = found.title
                bodyValue = TextFieldValue(found.content)
                dateEpochDay = found.dateEpochDay
                timeMillis = found.timeMillis
                moodKey = found.moodKey
                customMoodLabel = found.customMoodLabel
                weather = found.weather
                location = found.location
                category = found.category
                tagsText = found.tagsCsv
                isFavorite = found.isFavorite
                isPrivate = found.isPrivate
                dayRating = found.dayRating
                additionalNotes = found.additionalNotes
                gratitudeText = found.gratitudeText
                highlightsText = found.highlightsText
                challengesText = found.challengesText
                reflectionsText = found.reflectionsText
                accomplishmentsText = found.accomplishmentsText
                textAlignment = found.textAlignment
                showDailySections = found.gratitudeText.isNotBlank() ||
                    found.highlightsText.isNotBlank() ||
                    found.challengesText.isNotBlank() ||
                    found.reflectionsText.isNotBlank() ||
                    found.accomplishmentsText.isNotBlank()
            }
        } else if (resumeDraft && existingDraft != null) {
            title = existingDraft.title
            bodyValue = TextFieldValue(existingDraft.content)
            dateEpochDay = if (existingDraft.dateEpochDay > 0L) existingDraft.dateEpochDay else LocalDate.now().toEpochDay()
            timeMillis = existingDraft.timeMillis
            moodKey = existingDraft.moodKey
            customMoodLabel = existingDraft.customMoodLabel
            weather = existingDraft.weather
            location = existingDraft.location
            category = existingDraft.category
            tagsText = existingDraft.tagsCsv
            isFavorite = existingDraft.isFavorite
            isPrivate = existingDraft.isPrivate
            additionalNotes = existingDraft.additionalNotes
            gratitudeText = existingDraft.gratitudeText
            highlightsText = existingDraft.highlightsText
            challengesText = existingDraft.challengesText
            reflectionsText = existingDraft.reflectionsText
            accomplishmentsText = existingDraft.accomplishmentsText
            textAlignment = existingDraft.textAlignment
            showDailySections = existingDraft.gratitudeText.isNotBlank() || existingDraft.highlightsText.isNotBlank()
        } else {
            if (!initialPrompt.isNullOrBlank()) {
                title = initialPrompt.take(72)
                bodyValue = TextFieldValue("## Prompt\n*$initialPrompt*\n\n")
            } else if (initialTemplate != null) {
                title = initialTemplate.defaultTitle
                bodyValue = TextFieldValue(initialTemplate.bodyTemplate)
                showDailySections = initialTemplate.includeDailySections
            } else if (startAsDailyDiary) {
                title = "Daily Diary — ${DayNoteDates.formatShortEpochDay(dateEpochDay)}"
                showDailySections = true
            }
        }
        isInitialized = true
    }

    // Reliable debounced autosave so user never loses writing
    LaunchedEffect(
        title, bodyValue.text, moodKey, weather, location, category, tagsText,
        isFavorite, isPrivate, additionalNotes, gratitudeText, highlightsText,
        challengesText, reflectionsText, accomplishmentsText, textAlignment, isInitialized
    ) {
        if (!isInitialized) return@LaunchedEffect
        if (title.isBlank() && bodyValue.text.isBlank() && gratitudeText.isBlank() && highlightsText.isBlank()) return@LaunchedEffect
        delay(900)
        onAutosaveDraft(
            JournalDraftEntity(
                id = 1L,
                targetEntryId = entryId,
                title = title,
                content = bodyValue.text,
                dateEpochDay = dateEpochDay,
                timeMillis = timeMillis,
                moodKey = moodKey,
                customMoodLabel = customMoodLabel,
                weather = weather,
                location = location,
                category = category,
                tagsCsv = tagsText,
                isFavorite = isFavorite,
                isPrivate = isPrivate,
                additionalNotes = additionalNotes,
                gratitudeText = gratitudeText,
                highlightsText = highlightsText,
                challengesText = challengesText,
                reflectionsText = reflectionsText,
                accomplishmentsText = accomplishmentsText,
                textAlignment = textAlignment
            )
        )
        lastAutosaveLabel = "Draft saved"
    }

    fun handleBack() {
        if (title.isNotBlank() || bodyValue.text.isNotBlank()) {
            onAutosaveDraft(
                JournalDraftEntity(
                    id = 1L,
                    targetEntryId = entryId,
                    title = title,
                    content = bodyValue.text,
                    dateEpochDay = dateEpochDay,
                    timeMillis = timeMillis,
                    moodKey = moodKey,
                    customMoodLabel = customMoodLabel,
                    weather = weather,
                    location = location,
                    category = category,
                    tagsCsv = tagsText,
                    isFavorite = isFavorite,
                    isPrivate = isPrivate,
                    additionalNotes = additionalNotes,
                    gratitudeText = gratitudeText,
                    highlightsText = highlightsText,
                    challengesText = challengesText,
                    reflectionsText = reflectionsText,
                    accomplishmentsText = accomplishmentsText,
                    textAlignment = textAlignment
                )
            )
        }
        attachmentStorage.stopAudio()
        if (isRecordingAudio) {
            attachmentStorage.stopVoiceRecording()
            isRecordingAudio = false
        }
        onNavigateBack()
    }

    BackHandler { handleBack() }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val copied = attachmentStorage.copyPickedMediaToPrivateStorage(uri, "PHOTO")
            if (copied != null) {
                pendingAttachments.add(copied)
                onNotify("Photo attached")
            }
        }
    }

    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val copied = attachmentStorage.copyPickedMediaToPrivateStorage(uri, "VIDEO")
            if (copied != null) {
                pendingAttachments.add(copied)
                onNotify("Video attached")
            }
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            val started = attachmentStorage.startVoiceRecording()
            if (started.isSuccess) {
                isRecordingAudio = true
                onNotify("Recording voice note…")
            } else {
                onNotify("Could not start audio recorder on this device")
            }
        } else {
            onNotify("Microphone permission is needed to record voice notes")
        }
    }

    fun applyFormatting(prefix: String, suffix: String = "", linePrefix: Boolean = false) {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        val current = bodyValue.text
        undoStack.add(current)
        if (undoStack.size > 40) undoStack.removeAt(0)
        redoStack.clear()

        val sel = bodyValue.selection
        val updatedText: String
        val newCursor: Int
        if (linePrefix) {
            val lineStart = current.lastIndexOf('\n', (sel.start - 1).coerceAtLeast(0)).let { if (it == -1) 0 else it + 1 }
            updatedText = current.substring(0, lineStart) + prefix + current.substring(lineStart)
            newCursor = (sel.end + prefix.length).coerceAtMost(updatedText.length)
        } else if (sel.start != sel.end) {
            val selected = current.substring(sel.start, sel.end)
            updatedText = current.substring(0, sel.start) + prefix + selected + suffix + current.substring(sel.end)
            newCursor = (sel.end + prefix.length + suffix.length).coerceAtMost(updatedText.length)
        } else {
            val insert = "$prefix$suffix"
            updatedText = current.substring(0, sel.start) + insert + current.substring(sel.end)
            newCursor = (sel.start + prefix.length).coerceAtMost(updatedText.length)
        }
        bodyValue = TextFieldValue(updatedText, TextRange(newCursor))
    }

    fun buildCurrentEntity(): JournalEntryEntity {
        val base = loadedEntry
        return JournalEntryEntity(
            id = base?.id ?: 0L,
            title = title.trim().ifBlank { "Journal — ${DayNoteDates.formatShortEpochDay(dateEpochDay)}" },
            content = bodyValue.text,
            dateEpochDay = dateEpochDay,
            timeMillis = timeMillis,
            moodKey = moodKey,
            customMoodLabel = customMoodLabel.trim(),
            weather = weather.trim(),
            location = location.trim(),
            category = category.ifBlank { "Daily" },
            tagsCsv = tagsText.trim(),
            isFavorite = isFavorite,
            isPrivate = isPrivate,
            additionalNotes = additionalNotes.trim(),
            gratitudeText = gratitudeText.trim(),
            highlightsText = highlightsText.trim(),
            challengesText = challengesText.trim(),
            reflectionsText = reflectionsText.trim(),
            accomplishmentsText = accomplishmentsText.trim(),
            textAlignment = textAlignment,
            dayRating = dayRating,
            createdAt = base?.createdAt ?: System.currentTimeMillis()
        )
    }

    val liveWords = remember(title, bodyValue.text, gratitudeText, highlightsText, challengesText, reflectionsText, accomplishmentsText, additionalNotes) {
        DayNoteRepository.countWords("$title ${bodyValue.text} $gratitudeText $highlightsText $challengesText $reflectionsText $accomplishmentsText $additionalNotes")
    }
    val liveChars = title.length + bodyValue.text.length
    val readMins = if (liveWords == 0) 0 else maxOf(1, (liveWords + 199) / 200)

    val textAlignResolved = when (textAlignment) {
        "CENTER" -> TextAlign.Center
        "END" -> TextAlign.End
        else -> TextAlign.Start
    }

    val saveInteraction = remember { MutableInteractionSource() }
    val savePressed by saveInteraction.collectIsPressedAsState()
    val saveScale by animateFloatAsState(
        targetValue = if (savePressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "editor_save_scale"
    )

    Scaffold(
        topBar = {
            DayNoteTopBar(
                title = if (entryId != null && entryId > 0L) "Edit Entry" else if (showDailySections) "Daily Diary" else "New Entry",
                subtitle = "$liveWords words • $liveChars chars • ${readMins}m read" + if (lastAutosaveLabel.isNotBlank()) " • $lastAutosaveLabel" else "",
                onNavigateBack = { handleBack() },
                actions = {
                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            isFavorite = !isFavorite
                        },
                        modifier = Modifier.testTag("editor_favorite_btn")
                    ) {
                        Icon(
                            if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "Favorite entry",
                            tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Box {
                        IconButton(onClick = { showMoreMenu = true }, modifier = Modifier.testTag("editor_more_btn")) {
                            Icon(Icons.Outlined.MoreVert, contentDescription = "More entry actions")
                        }
                        DropdownMenu(expanded = showMoreMenu, onDismissRequest = { showMoreMenu = false }) {
                            DropdownMenuItem(
                                text = { Text(if (showPreviewMode) "Switch to Editor" else "Formatted Preview") },
                                leadingIcon = { Icon(Icons.Outlined.Visibility, null) },
                                onClick = { showPreviewMode = !showPreviewMode; showMoreMenu = false }
                            )
                            DropdownMenuItem(
                                text = { Text(if (showDailySections) "Hide Daily Sections" else "Add Daily Diary Sections") },
                                leadingIcon = { Icon(Icons.Outlined.ViewAgenda, null) },
                                onClick = { showDailySections = !showDailySections; showMoreMenu = false }
                            )
                            DropdownMenuItem(
                                text = { Text("Share Entry") },
                                leadingIcon = { Icon(Icons.Outlined.Share, null) },
                                onClick = {
                                    val current = buildCurrentEntity()
                                    onShareEntryText(current.title, "${DayNoteDates.formatMediumEpochDay(current.dateEpochDay)}\n\n${current.content}")
                                    showMoreMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Export Entry as PDF") },
                                leadingIcon = { Icon(Icons.Outlined.PictureAsPdf, null) },
                                onClick = {
                                    onExportSinglePdf(buildCurrentEntity())
                                    showMoreMenu = false
                                }
                            )
                            if (loadedEntry != null) {
                                DropdownMenuItem(
                                    text = { Text("Duplicate Entry") },
                                    leadingIcon = { Icon(Icons.Outlined.ContentCopy, null) },
                                    onClick = {
                                        onDuplicateEntry(loadedEntry!!)
                                        showMoreMenu = false
                                        onNavigateBack()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Delete Entry", color = MaterialTheme.colorScheme.error) },
                                    leadingIcon = { Icon(Icons.Outlined.DeleteOutline, null, tint = MaterialTheme.colorScheme.error) },
                                    onClick = { showDeleteConfirm = true; showMoreMenu = false }
                                )
                            }
                        }
                    }
                }
            )
        },
        bottomBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.94f),
                    tonalElevation = 3.dp,
                    shadowElevation = 6.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            enabled = undoStack.isNotEmpty(),
                            onClick = {
                                if (undoStack.isNotEmpty()) {
                                    redoStack.add(bodyValue.text)
                                    val prev = undoStack.removeAt(undoStack.lastIndex)
                                    bodyValue = TextFieldValue(prev, TextRange(prev.length))
                                }
                            },
                            modifier = Modifier.testTag("fmt_undo")
                        ) { Icon(Icons.AutoMirrored.Outlined.Undo, contentDescription = "Undo") }

                        IconButton(
                            enabled = redoStack.isNotEmpty(),
                            onClick = {
                                if (redoStack.isNotEmpty()) {
                                    undoStack.add(bodyValue.text)
                                    val next = redoStack.removeAt(redoStack.lastIndex)
                                    bodyValue = TextFieldValue(next, TextRange(next.length))
                                }
                            },
                            modifier = Modifier.testTag("fmt_redo")
                        ) { Icon(Icons.AutoMirrored.Outlined.Redo, contentDescription = "Redo") }

                        IconButton(onClick = { applyFormatting("**", "**") }, modifier = Modifier.testTag("fmt_bold")) {
                            Icon(Icons.Outlined.FormatBold, contentDescription = "Bold")
                        }
                        IconButton(onClick = { applyFormatting("*", "*") }, modifier = Modifier.testTag("fmt_italic")) {
                            Icon(Icons.Outlined.FormatItalic, contentDescription = "Italic")
                        }
                        IconButton(onClick = { applyFormatting("__", "__") }, modifier = Modifier.testTag("fmt_underline")) {
                            Icon(Icons.Outlined.FormatUnderlined, contentDescription = "Underline")
                        }
                        IconButton(onClick = { applyFormatting("# ", linePrefix = true) }, modifier = Modifier.testTag("fmt_heading")) {
                            Icon(Icons.Outlined.Title, contentDescription = "Heading")
                        }
                        IconButton(onClick = { applyFormatting("- ", linePrefix = true) }, modifier = Modifier.testTag("fmt_bullet")) {
                            Icon(Icons.AutoMirrored.Outlined.FormatListBulleted, contentDescription = "Bullet list")
                        }
                        IconButton(onClick = { applyFormatting("- [ ] ", linePrefix = true) }, modifier = Modifier.testTag("fmt_checklist")) {
                            Icon(Icons.Outlined.CheckBox, contentDescription = "Checklist item")
                        }
                        IconButton(onClick = { applyFormatting("1. ", linePrefix = true) }, modifier = Modifier.testTag("fmt_numbered")) {
                            Icon(Icons.Outlined.FormatListNumbered, contentDescription = "Numbered list")
                        }
                        IconButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                textAlignment = when (textAlignment) {
                                    "START" -> "CENTER"
                                    "CENTER" -> "END"
                                    else -> "START"
                                }
                            },
                            modifier = Modifier.testTag("fmt_align")
                        ) {
                            Icon(
                                when (textAlignment) {
                                    "CENTER" -> Icons.Outlined.FormatAlignCenter
                                    "END" -> Icons.AutoMirrored.Outlined.FormatAlignRight
                                    else -> Icons.AutoMirrored.Outlined.FormatAlignLeft
                                },
                                contentDescription = "Text alignment"
                            )
                        }
                        IconButton(
                            onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            modifier = Modifier.testTag("attach_photo_btn")
                        ) { Icon(Icons.Outlined.Image, contentDescription = "Attach photo") }

                        IconButton(
                            onClick = { videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) },
                            modifier = Modifier.testTag("attach_video_btn")
                        ) { Icon(Icons.Outlined.Videocam, contentDescription = "Attach video") }

                        IconButton(
                            onClick = {
                                if (isRecordingAudio) {
                                    val recorded = attachmentStorage.stopVoiceRecording()
                                    isRecordingAudio = false
                                    if (recorded != null) {
                                        pendingAttachments.add(recorded)
                                        onNotify("Voice note attached")
                                    }
                                } else {
                                    val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                    if (hasMic) {
                                        if (attachmentStorage.startVoiceRecording().isSuccess) {
                                            isRecordingAudio = true
                                            onNotify("Recording voice note… tap again to stop")
                                        } else {
                                            onNotify("Microphone unavailable")
                                        }
                                    } else {
                                        audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            },
                            modifier = Modifier.testTag("attach_audio_btn")
                        ) {
                            Icon(
                                if (isRecordingAudio) Icons.Outlined.StopCircle else Icons.Outlined.Mic,
                                contentDescription = if (isRecordingAudio) "Stop voice recording" else "Record voice note",
                                tint = if (isRecordingAudio) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                // Floating gradient Save / Done pill
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .heightIn(min = 50.dp)
                        .graphicsLayer {
                            scaleX = saveScale
                            scaleY = saveScale
                        }
                        .clip(RoundedCornerShape(22.dp))
                        .clickable(
                            interactionSource = saveInteraction,
                            indication = ripple(color = MaterialTheme.colorScheme.onPrimary),
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                if (isRecordingAudio) {
                                    attachmentStorage.stopVoiceRecording()?.let { pendingAttachments.add(it) }
                                    isRecordingAudio = false
                                }
                                onSaveEntry(buildCurrentEntity(), pendingAttachments.toList())
                                onNavigateBack()
                            }
                        )
                        .testTag("editor_save_btn")
                ) {
                    Box(
                        modifier = Modifier
                            .background(
                                Brush.horizontalGradient(
                                    listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary)
                                )
                            )
                            .padding(horizontal = 18.dp, vertical = 13.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Filled.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                "Save",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }
            }
        }
    ) { padding ->
        if (!isInitialized) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SkeletonBox(modifier = Modifier.fillMaxWidth(0.5f).height(34.dp), cornerRadius = 12.dp)
                SkeletonJournalCard()
                SkeletonBox(modifier = Modifier.fillMaxWidth().height(180.dp), cornerRadius = 18.dp)
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Date, Time & Private Toggle Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AssistChip(
                        onClick = { showDatePicker = true },
                        shape = RoundedCornerShape(14.dp),
                        label = { Text("${DayNoteDates.formatMediumEpochDay(dateEpochDay)} • ${DayNoteDates.formatTimeMillis(timeMillis)}") },
                        leadingIcon = { Icon(Icons.Outlined.CalendarToday, null, modifier = Modifier.size(16.dp)) }
                    )
                    FilterChip(
                        selected = isPrivate,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            isPrivate = !isPrivate
                        },
                        shape = RoundedCornerShape(14.dp),
                        label = { Text(if (isPrivate) "Private" else "Standard") },
                        leadingIcon = {
                            Icon(
                                if (isPrivate) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                }

                // Distraction-free Borderless Writing Canvas Card
                EditorialCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = 14.dp
                ) {
                    TextField(
                        value = title,
                        onValueChange = { title = it },
                        placeholder = {
                            Text(
                                "Give this day a title…",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                            )
                        },
                        textStyle = MaterialTheme.typography.headlineMedium.copy(textAlign = textAlignResolved),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("editor_title_input"),
                        singleLine = false,
                        maxLines = 3
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    )

                    if (showPreviewMode) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Formatted Preview", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.height(8.dp))
                            InteractiveRichNoteContent(
                                raw = bodyValue.text.ifBlank { "Nothing written yet." },
                                onToggleChecklist = { lineIdx ->
                                    val toggled = toggleChecklistLine(bodyValue.text, lineIdx)
                                    bodyValue = TextFieldValue(toggled, TextRange(toggled.length))
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    } else {
                        TextField(
                            value = bodyValue,
                            onValueChange = { next ->
                                if (next.text != bodyValue.text && (next.text.length - bodyValue.text.length).let { it > 4 || it < -4 }) {
                                    undoStack.add(bodyValue.text)
                                    if (undoStack.size > 40) undoStack.removeAt(0)
                                    redoStack.clear()
                                }
                                bodyValue = next
                            },
                            placeholder = {
                                Text(
                                    "Begin writing your story, thoughts, and quiet details…",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                )
                            },
                            textStyle = MaterialTheme.typography.bodyLarge.copy(textAlign = textAlignResolved),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 220.dp)
                                .testTag("editor_body_input")
                        )
                    }
                }

                // Mood & Day Rating Selector
                EditorialCard(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Mood & Day Rating", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        DayRatingSelector(
                            rating = dayRating,
                            onRatingSelected = { dayRating = it }
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    MoodPickerStrip(
                        selectedMoodKey = moodKey,
                        onSelectMood = { selected ->
                            moodKey = if (moodKey == selected.key) "" else selected.key
                        }
                    )
                    if (moodKey == MoodOption.CUSTOM.key) {
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = customMoodLabel,
                            onValueChange = { customMoodLabel = it },
                            label = { Text("Custom mood word") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Daily Diary Guided Sections
                if (showDailySections) {
                    EditorialCard(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Daily Diary Sections", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = gratitudeText,
                            onValueChange = { gratitudeText = it },
                            label = { Text("Gratitude") },
                            placeholder = { Text("Three things you appreciate today…") },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = highlightsText,
                            onValueChange = { highlightsText = it },
                            label = { Text("Today's Highlights") },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = accomplishmentsText,
                            onValueChange = { accomplishmentsText = it },
                            label = { Text("Daily Accomplishments") },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = challengesText,
                            onValueChange = { challengesText = it },
                            label = { Text("Challenges & Lessons") },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = reflectionsText,
                            onValueChange = { reflectionsText = it },
                            label = { Text("Personal Reflections") },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2
                        )
                    }
                }

                // Attachments Display (Photos, Videos, Voice Notes)
                val allAttachments = existingAttachments + pendingAttachments
                if (allAttachments.isNotEmpty()) {
                    EditorialCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Attachments (${allAttachments.size})", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            allAttachments.forEach { att ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier.width(156.dp)
                                ) {
                                    Column(modifier = Modifier.padding(8.dp)) {
                                        when (att.mediaType) {
                                            "PHOTO" -> {
                                                AsyncImage(
                                                    model = File(att.filePath),
                                                    contentDescription = att.displayName,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(88.dp)
                                                        .clip(RoundedCornerShape(10.dp)),
                                                    contentScale = ContentScale.Crop
                                                )
                                            }
                                            "VIDEO" -> {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(88.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(MaterialTheme.colorScheme.secondaryContainer),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(Icons.Outlined.PlayCircleOutline, contentDescription = "Video attachment", modifier = Modifier.size(36.dp))
                                                }
                                            }
                                            else -> {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(88.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    IconButton(onClick = {
                                                        if (playingAudioPath == att.filePath) {
                                                            attachmentStorage.stopAudio()
                                                            playingAudioPath = null
                                                        } else {
                                                            val ok = attachmentStorage.playAudio(att.filePath) { playingAudioPath = null }
                                                            if (ok) playingAudioPath = att.filePath
                                                        }
                                                    }) {
                                                        Icon(
                                                            if (playingAudioPath == att.filePath) Icons.Outlined.Stop else Icons.Outlined.PlayArrow,
                                                            contentDescription = "Play voice note",
                                                            modifier = Modifier.size(32.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(att.displayName, style = MaterialTheme.typography.labelSmall, maxLines = 1, modifier = Modifier.weight(1f))
                                            IconButton(
                                                onClick = {
                                                    if (att.id > 0L) onDeleteAttachment(att.id)
                                                    else pendingAttachments.remove(att)
                                                }
                                            ) {
                                                Icon(Icons.Outlined.Close, contentDescription = "Remove attachment", modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Metadata Card
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Details & Organization", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val catList = (categories.map { it.name } + listOf("Daily", "Reflections", "Gratitude", "Travel")).distinct()
                        catList.forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                shape = RoundedCornerShape(14.dp),
                                label = { Text(cat) }
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = tagsText,
                        onValueChange = { tagsText = it },
                        label = { Text("Tags (comma separated)") },
                        placeholder = { Text("morning, family, calm") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = weather,
                            onValueChange = { weather = it },
                            label = { Text("Weather (manual)") },
                            placeholder = { Text("Sunny, 70°F") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = location,
                            onValueChange = { location = it },
                            label = { Text("Location (optional)") },
                            placeholder = { Text("Home, Park…") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = additionalNotes,
                        onValueChange = { additionalNotes = it },
                        label = { Text("Additional Notes") },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = dateEpochDay * 86_400_000L
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        dateEpochDay = millis / 86_400_000L
                    }
                    showDatePicker = false
                }) { Text("Select") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showDeleteConfirm && loadedEntry != null) {
        ConfirmActionDialog(
            title = "Move Entry to Trash?",
            message = "This moves the entry to Trash so you can restore it anytime or permanently delete it later.",
            confirmLabel = "Move to Trash",
            onConfirm = {
                onDeleteEntry(loadedEntry!!.id)
                onNavigateBack()
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}
