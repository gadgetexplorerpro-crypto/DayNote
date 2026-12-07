package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.QuoteEntity
import com.example.data.local.entity.WritingPromptEntity
import com.example.ui.components.*

@Composable
fun PromptsAndQuotesScreen(
    prompts: List<WritingPromptEntity>,
    quotes: List<QuoteEntity>,
    onTogglePromptFavorite: (WritingPromptEntity) -> Unit,
    onAddCustomPrompt: (String, String) -> Unit,
    onToggleQuoteFavorite: (QuoteEntity) -> Unit,
    onUsePromptToWrite: (String) -> Unit,
    onNotify: (String) -> Unit,
    onNavigateBack: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var activeTab by remember { mutableStateOf("Prompts") } // Prompts, Quotes
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var showCustomPromptDialog by remember { mutableStateOf(false) }

    val promptCategories = remember(prompts) {
        listOf("All", "Favorites") + prompts.map { it.category }.distinct()
    }
    val quoteCategories = remember(quotes) {
        listOf("All", "Favorites") + quotes.map { it.category }.distinct()
    }

    val filteredPrompts = remember(prompts, searchQuery, selectedCategory) {
        prompts.filter { p ->
            val catOk = when (selectedCategory) {
                "All" -> true
                "Favorites" -> p.isFavorite
                else -> p.category == selectedCategory
            }
            val qOk = searchQuery.isBlank() || p.text.contains(searchQuery, ignoreCase = true) || p.category.contains(searchQuery, ignoreCase = true)
            catOk && qOk
        }
    }

    val filteredQuotes = remember(quotes, searchQuery, selectedCategory) {
        quotes.filter { q ->
            val catOk = when (selectedCategory) {
                "All" -> true
                "Favorites" -> q.isFavorite
                else -> q.category == selectedCategory
            }
            val qOk = searchQuery.isBlank() || q.text.contains(searchQuery, ignoreCase = true) || q.author.contains(searchQuery, ignoreCase = true)
            catOk && qOk
        }
    }

    Scaffold(
        topBar = {
            DayNoteTopBar(
                title = "Quotes & Prompts",
                subtitle = "100% offline inspiration library",
                onNavigateBack = onNavigateBack
            )
        },
        floatingActionButton = {
            if (activeTab == "Prompts") {
                FloatingActionButton(onClick = { showCustomPromptDialog = true }, modifier = Modifier.testTag("add_prompt_fab")) {
                    Icon(Icons.Outlined.Add, contentDescription = "Add custom prompt")
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    listOf("Prompts", "Quotes").forEachIndexed { idx, tab ->
                        SegmentedButton(
                            selected = activeTab == tab,
                            onClick = { activeTab = tab; selectedCategory = "All" },
                            shape = SegmentedButtonDefaults.itemShape(idx, 2)
                        ) { Text(tab) }
                    }
                }
            }
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search ${activeTab.lowercase()}…") },
                    leadingIcon = { Icon(Icons.Outlined.Search, null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    (if (activeTab == "Prompts") promptCategories else quoteCategories).forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) }
                        )
                    }
                }
            }

            if (activeTab == "Prompts") {
                items(filteredPrompts, key = { it.id }) { prompt ->
                    EditorialCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(prompt.category.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Row {
                                IconButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(prompt.text))
                                        onNotify("Prompt copied")
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy prompt", modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onTogglePromptFavorite(prompt) }, modifier = Modifier.size(32.dp)) {
                                    Icon(
                                        if (prompt.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                        contentDescription = "Favorite prompt",
                                        tint = if (prompt.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(prompt.text, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(10.dp))
                        FilledTonalButton(
                            onClick = { onUsePromptToWrite(prompt.text) },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Outlined.Edit, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Write with This Prompt")
                        }
                    }
                }
            } else {
                items(filteredQuotes, key = { it.id }) { quote ->
                    EditorialCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(quote.category.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Row {
                                IconButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString("\"${quote.text}\" — ${quote.author}"))
                                        onNotify("Quote copied")
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy quote", modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onToggleQuoteFavorite(quote) }, modifier = Modifier.size(32.dp)) {
                                    Icon(
                                        if (quote.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                        contentDescription = "Favorite quote",
                                        tint = if (quote.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text("\"${quote.text}\"", style = MaterialTheme.typography.bodyLarge, fontStyle = FontStyle.Italic)
                        Spacer(Modifier.height(6.dp))
                        Text("— ${quote.author}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }

    if (showCustomPromptDialog) {
        var text by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("Reflection") }
        AlertDialog(
            onDismissRequest = { showCustomPromptDialog = false },
            title = { Text("Add Custom Prompt") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text("Prompt Question") }, minLines = 2)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("Reflection", "Gratitude", "Personal Growth", "Memories", "Creative Writing").forEach { c ->
                            FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(enabled = text.isNotBlank(), onClick = {
                    onAddCustomPrompt(text, category)
                    showCustomPromptDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showCustomPromptDialog = false }) { Text("Cancel") } }
        )
    }
}
