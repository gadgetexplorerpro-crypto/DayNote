package com.example.ui.components

import android.content.Intent
import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.model.MoodOption
import com.example.legal.DayNoteLegalConfig
import com.example.legal.LegalDocument
import com.example.legal.LegalDocumentType
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object DayNoteDates {
    private val fullDateFmt = DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.getDefault())
    private val mediumDateFmt = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault())
    private val shortDateFmt = DateTimeFormatter.ofPattern("MMM d", Locale.getDefault())
    private val timeFmt = DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault())
    private val monthYearFmt = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())

    fun greetingForHour(hour: Int = LocalTime.now().hour): String = when (hour) {
        in 5..11 -> "Good Morning"
        in 12..16 -> "Good Afternoon"
        in 17..21 -> "Good Evening"
        else -> "Quiet Night"
    }

    fun formatFullDate(date: LocalDate = LocalDate.now()): String = date.format(fullDateFmt)
    fun formatMediumEpochDay(epochDay: Long): String = LocalDate.ofEpochDay(epochDay).format(mediumDateFmt)
    fun formatShortEpochDay(epochDay: Long): String = LocalDate.ofEpochDay(epochDay).format(shortDateFmt)
    fun formatTimeMillis(millis: Long): String =
        Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalTime().format(timeFmt)
    fun formatMonthYear(date: LocalDate): String = date.format(monthYearFmt)
    fun formatHourMinute(hour: Int, minute: Int): String =
        LocalTime.of(hour.coerceIn(0, 23), minute.coerceIn(0, 59)).format(timeFmt)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayNoteTopBar(
    title: String,
    subtitle: String? = null,
    onNavigateBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    TopAppBar(
        title = {
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        navigationIcon = {
            if (onNavigateBack != null) {
                IconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier.testTag("top_bar_back")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Navigate back"
                    )
                }
            }
        },
        actions = actions,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            titleContentColor = MaterialTheme.colorScheme.onBackground
        )
    )
}

@Composable
fun EditorialCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLowest,
    content: @Composable ColumnScope.() -> Unit
) {
    val cardModifier = if (onClick != null) {
        modifier.clip(MaterialTheme.shapes.medium).clickable(onClick = onClick)
    } else {
        modifier
    }
    Surface(
        modifier = cardModifier,
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        tonalElevation = 1.dp,
        shadowElevation = 0.5.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
    ) {
        Column(modifier = Modifier.padding(16.dp), content = content)
    }
}

@Composable
fun EditorialSectionHeader(
    title: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        if (actionLabel != null && onActionClick != null) {
            TextButton(onClick = onActionClick) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
fun EditorialEmptyState(
    title: String,
    subtitle: String,
    @DrawableRes illustrationRes: Int? = null,
    icon: ImageVector? = null,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    EditorialCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (illustrationRes != null) {
                Image(
                    painter = painterResource(id = illustrationRes),
                    contentDescription = title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(156.dp)
                        .clip(RoundedCornerShape(14.dp)),
                    contentScale = ContentScale.Crop
                )
                Spacer(Modifier.height(16.dp))
            } else if (icon != null) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Spacer(Modifier.height(12.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onActionClick != null) {
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = onActionClick,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
fun MoodBadge(
    moodKey: String,
    customLabel: String = "",
    modifier: Modifier = Modifier
) {
    if (moodKey.isBlank()) return
    val option = MoodOption.fromKey(moodKey)
    val label = if (moodKey == MoodOption.CUSTOM.key && customLabel.isNotBlank()) {
        customLabel
    } else {
        option?.label ?: moodKey
    }
    val dotColor = Color(option?.colorHex ?: 0xFF9C8CB9)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = dotColor.copy(alpha = 0.16f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun MoodPickerStrip(
    selectedMoodKey: String,
    onSelectMood: (MoodOption) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        MoodOption.entries.forEach { mood ->
            val selected = selectedMoodKey == mood.key
            val accent = Color(mood.colorHex)
            FilterChip(
                selected = selected,
                onClick = { onSelectMood(mood) },
                label = { Text("${mood.symbol} ${mood.label}") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = accent.copy(alpha = 0.22f),
                    selectedLabelColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    }
}

@Composable
fun PrivateHiddenPlaceholder(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Outlined.Lock,
            contentDescription = "Private entry",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = "Private entry preview hidden • Tap to open",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun ConfirmActionDialog(
    title: String,
    message: String,
    confirmLabel: String = "Delete",
    isDestructive: Boolean = true,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = { Text(message, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm()
                    onDismiss()
                },
                colors = if (isDestructive) {
                    ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                } else {
                    ButtonDefaults.buttonColors()
                }
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun LegalDocumentDialog(
    document: LegalDocument,
    onOpenGithubUrl: (String) -> Unit,
    onCopyGithubUrl: (String) -> Unit,
    onNotify: (String) -> Unit = {},
    showPlayConsoleTools: Boolean = false,
    destructiveActionLabel: String? = null,
    onDestructiveAction: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var selectedType by remember(document.type) { mutableStateOf(document.type) }
    var githubBaseUrl by remember(context) { mutableStateOf(DayNoteLegalConfig.baseUrlFromContext(context)) }
    val initialCoords = remember(githubBaseUrl) {
        DayNoteLegalConfig.parseGitHubCoordinates(githubBaseUrl)
            ?: com.example.legal.GitHubRepoCoordinates(
                DayNoteLegalConfig.DEFAULT_GITHUB_USERNAME,
                DayNoteLegalConfig.DEFAULT_GITHUB_REPO
            )
    }
    var githubUser by remember(initialCoords) { mutableStateOf(initialCoords.username) }
    var githubRepo by remember(initialCoords) { mutableStateOf(initialCoords.repoName) }
    var useRepoBlobUrl by remember { mutableStateOf(true) }
    var isEditingRepo by remember { mutableStateOf(false) }
    var showHtmlPreview by remember { mutableStateOf(true) }
    var showSetupGuide by remember { mutableStateOf(false) }

    val activeDoc = remember(selectedType, githubBaseUrl) {
        DayNoteLegalConfig.getDocument(selectedType, githubBaseUrl)
    }
    val selectedExternalUrl = if (useRepoBlobUrl) {
        activeDoc.githubRepoBlobUrl
    } else {
        activeDoc.githubPagesUrl
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(activeDoc.title, style = MaterialTheme.typography.titleLarge)
                Text(
                    text = activeDoc.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                ScrollableTabRow(
                    selectedTabIndex = selectedType.ordinal,
                    edgePadding = 0.dp
                ) {
                    LegalDocumentType.entries.forEach { tabType ->
                        Tab(
                            selected = selectedType == tabType,
                            onClick = { selectedType = tabType },
                            text = {
                                Text(
                                    when (tabType) {
                                        LegalDocumentType.PRIVACY_POLICY -> "Privacy"
                                        LegalDocumentType.TERMS_AND_CONDITIONS -> "Terms"
                                        LegalDocumentType.DELETE_ACCOUNT -> "Delete Account"
                                        LegalDocumentType.DELETE_DATA -> "Delete Data"
                                    }
                                )
                            }
                        )
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (showPlayConsoleTools) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Play Console GitHub URL:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                TextButton(
                                    onClick = { isEditingRepo = !isEditingRepo },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                                ) {
                                    Text(
                                        text = if (isEditingRepo) "Done" else "Edit Repo",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilterChip(
                                    selected = useRepoBlobUrl,
                                    onClick = { useRepoBlobUrl = true },
                                    label = { Text("GitHub Repo", style = MaterialTheme.typography.labelSmall) }
                                )
                                FilterChip(
                                    selected = !useRepoBlobUrl,
                                    onClick = { useRepoBlobUrl = false },
                                    label = { Text("GitHub Pages", style = MaterialTheme.typography.labelSmall) }
                                )
                            }

                            if (isEditingRepo) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    OutlinedTextField(
                                        value = githubUser,
                                        onValueChange = {
                                            githubUser = it
                                            DayNoteLegalConfig.setGitHubRepo(context, it, githubRepo)
                                            githubBaseUrl = DayNoteLegalConfig.baseUrlFromContext(context)
                                        },
                                        label = { Text("Username") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = githubRepo,
                                        onValueChange = {
                                            githubRepo = it
                                            DayNoteLegalConfig.setGitHubRepo(context, githubUser, it)
                                            githubBaseUrl = DayNoteLegalConfig.baseUrlFromContext(context)
                                        },
                                        label = { Text("Repo Name") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            } else {
                                Text(
                                    text = selectedExternalUrl,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = { onCopyGithubUrl(selectedExternalUrl) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.testTag("legal_dialog_copy_btn")
                                ) {
                                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Copy URL", style = MaterialTheme.typography.labelSmall)
                                }
                                OutlinedButton(
                                    onClick = { onOpenGithubUrl(selectedExternalUrl) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.testTag("legal_dialog_open_url_btn")
                                ) {
                                    Icon(Icons.Outlined.OpenInBrowser, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Open URL", style = MaterialTheme.typography.labelSmall)
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TextButton(
                                    onClick = {
                                        DayNoteLegalConfig.shareHtmlAssetFile(context, activeDoc.type, onNotify)
                                    },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Export HTML", style = MaterialTheme.typography.labelSmall)
                                }
                                TextButton(
                                    onClick = { showSetupGuide = !showSetupGuide },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Icon(Icons.Outlined.HelpOutline, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Fix 404 on GitHub", style = MaterialTheme.typography.labelSmall)
                                }
                            }

                            if (showSetupGuide) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                    shape = MaterialTheme.shapes.extraSmall,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "Why GitHub shows 404 until pushed (1-min fix):",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "1. In AI Studio, click 'Export to GitHub' and push this project to your repo ($githubUser/$githubRepo). All HTML & Markdown legal files are already bundled in / and /docs.\n" +
                                                "2. GitHub Repo URLs work immediately once pushed.\n" +
                                                "3. For GitHub Pages URLs, open Repo -> Settings -> Pages -> Branch: 'main', folder: '/ (root)' (or '/docs') -> Save.\n" +
                                                "4. Or export the HTML files above and upload them to your active $githubUser.github.io repo.",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (showHtmlPreview) {
                    Surface(
                        tonalElevation = 1.dp,
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (showPlayConsoleTools) 240.dp else 340.dp)
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                WebView(ctx).apply {
                                    settings.javaScriptEnabled = false
                                    settings.allowFileAccess = true
                                    webViewClient = object : WebViewClient() {
                                        override fun shouldOverrideUrlLoading(
                                            view: WebView?,
                                            request: WebResourceRequest?
                                        ): Boolean {
                                            val target = request?.url?.toString().orEmpty()
                                            return handleInAppLegalLink(ctx, target, onSwitchTab = { selectedType = it })
                                        }
                                    }
                                    loadUrl(activeDoc.assetUrl)
                                }
                            },
                            update = { webView ->
                                if (webView.url != activeDoc.assetUrl) {
                                    webView.loadUrl(activeDoc.assetUrl)
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                } else {
                    Text(
                        text = activeDoc.body,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = { showHtmlPreview = !showHtmlPreview },
                        modifier = Modifier.testTag("legal_dialog_toggle_page_btn")
                    ) {
                        Text(if (showHtmlPreview) "Plain Text View" else "Full HTML View")
                    }
                }

                if (destructiveActionLabel != null && onDestructiveAction != null && selectedType == document.type) {
                    OutlinedButton(
                        onClick = onDestructiveAction,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("legal_dialog_destructive_btn")
                    ) {
                        Text(destructiveActionLabel)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

private fun handleInAppLegalLink(
    context: android.content.Context,
    url: String,
    onSwitchTab: (LegalDocumentType) -> Unit
): Boolean {
    if (url.startsWith("mailto:", ignoreCase = true)) {
        runCatching {
            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
        return true
    }
    if (url.startsWith("file:///android_asset/legal/")) {
        val targetType = LegalDocumentType.fromFileNameOrNull(url)
        if (targetType != null) {
            onSwitchTab(targetType)
            return true
        }
        return false
    }
    return true
}

fun parseRichEditorialText(raw: String): AnnotatedString {
    return buildAnnotatedString {
        val lines = raw.split("\n")
        lines.forEachIndexed { lineIdx, line ->
            when {
                line.startsWith("# ") -> {
                    withStyle(SpanStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold)) {
                        appendInlineFormatted(line.removePrefix("# "))
                    }
                }
                line.startsWith("## ") -> {
                    withStyle(SpanStyle(fontSize = 17.sp, fontWeight = FontWeight.SemiBold)) {
                        appendInlineFormatted(line.removePrefix("## "))
                    }
                }
                line.startsWith("- ") || line.startsWith("• ") -> {
                    append("  •  ")
                    appendInlineFormatted(line.removePrefix("- ").removePrefix("• "))
                }
                else -> appendInlineFormatted(line)
            }
            if (lineIdx < lines.lastIndex) append("\n")
        }
    }
}

private fun AnnotatedString.Builder.appendInlineFormatted(text: String) {
    var i = 0
    while (i < text.length) {
        when {
            text.startsWith("**", i) -> {
                val end = text.indexOf("**", i + 2)
                if (end > i + 2) {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                        append(text.substring(i + 2, end))
                    }
                    i = end + 2
                } else {
                    append(text[i]); i++
                }
            }
            text.startsWith("__", i) -> {
                val end = text.indexOf("__", i + 2)
                if (end > i + 2) {
                    withStyle(SpanStyle(textDecoration = TextDecoration.Underline)) {
                        append(text.substring(i + 2, end))
                    }
                    i = end + 2
                } else {
                    append(text[i]); i++
                }
            }
            text.startsWith("*", i) && !text.startsWith("**", i) -> {
                val end = text.indexOf("*", i + 1)
                if (end > i + 1) {
                    withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                        append(text.substring(i + 1, end))
                    }
                    i = end + 1
                } else {
                    append(text[i]); i++
                }
            }
            else -> {
                append(text[i]); i++
            }
        }
    }
}
