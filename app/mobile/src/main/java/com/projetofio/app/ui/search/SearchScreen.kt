package com.projetofio.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.projetofio.app.R
import com.projetofio.app.domain.Entry
import com.projetofio.app.ui.theme.FioRadius
import com.projetofio.app.ui.theme.FioSpace
import com.projetofio.app.ui.theme.FioThemeContext
import com.projetofio.app.ui.theme.cosmic.CosmicOrnament
import com.projetofio.app.ui.theme.cosmic.CosmicOrnament as CosmicOrnamentType

@Composable
internal fun SearchScreen(
    state: FioUiState,
    viewModel: FioViewModel,
    padding: PaddingValues,
    onOpenSettings: () -> Unit,
) {
    var reading by remember { mutableStateOf<Entry?>(null) }
    var editing by remember { mutableStateOf<Entry?>(null) }
    var deleting by remember { mutableStateOf<Entry?>(null) }

    reading?.let { entry ->
        val currentEntry = state.entries.find { it.id == entry.id } ?: entry
        val observations by viewModel.observeObservations(currentEntry.id).collectAsStateWithLifecycle(emptyList())

        NoteScreen(
            entry = currentEntry,
            onBack = { reading = null },
            onReedit = { text -> viewModel.onDraftChanged(text) },
            contentPadding = padding,
            onEdit = {
                reading = null
                editing = currentEntry
            },
            onDelete = {
                reading = null
                deleting = currentEntry
            },
            onToggleFavorite = { viewModel.toggleFavorite(currentEntry.id, currentEntry.isFavorite) },
            onTogglePinned = { viewModel.togglePinned(currentEntry.id, currentEntry.isPinned) },
            onLock = { instant -> viewModel.lockEntry(currentEntry.id, instant) },
            observations = observations,
            onAddObservation = { text -> viewModel.addObservation(currentEntry.id, text) },
        )
        return
    }
    editing?.let { entry ->
        EditEntryDialog(
            entry = entry,
            onDismiss = { editing = null },
            onSave = { content ->
                viewModel.editEntry(entry.id, content)
                editing = null
            },
        )
    }
    deleting?.let { entry ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            modifier = Modifier.testTag("fio-search-delete-dialog"),
            title = {
                Text(
                    "Mover para Excluídos recentemente?",
                    modifier = Modifier.semantics { heading() },
                )
            },
            text = { Text("Você poderá recuperar esta entrada por 30 dias.") },
            confirmButton = {
                TextButton(
                    onClick = { viewModel.deleteEntry(entry.id); deleting = null },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("fio-search-delete-confirm")
                        .semantics {
                            contentDescription = archiveDeleteConfirmDescription()
                        },
                ) {
                    Text("Mover")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { deleting = null },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("fio-search-delete-dismiss")
                        .semantics {
                            contentDescription = archiveDeleteDismissDescription()
                        },
                ) { Text("Cancelar") }
            },
        )
    }

    SearchScreenContent(
        state = state,
        onSearchChanged = viewModel::onSearchChanged,
        onOpenSettings = onOpenSettings,
        onOpenHit = { reading = it },
        padding = padding,
    )
}

@Composable
internal fun SearchScreenContent(
    state: FioUiState,
    onSearchChanged: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenHit: (Entry) -> Unit,
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(),
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(padding)
            .testTag("fio-search-screen"),
        contentPadding = PaddingValues(horizontal = FioSpace.s4, vertical = FioSpace.s5),
        verticalArrangement = Arrangement.spacedBy(FioSpace.s1),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Encontrar",
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier
                        .testTag("fio-search-title")
                        .semantics {
                            heading()
                            contentDescription = searchScreenTitleDescription()
                        },
                )
                Spacer(Modifier.weight(1f))
                TextButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("fio-search-settings-button")
                        .semantics {
                            contentDescription = searchSettingsButtonDescription()
                        },
                ) {
                    Text(
                        "Ajustes",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        item {
            Text(
                "Procure uma palavra ou frase que você escreveu.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = FioSpace.s3),
            )
        }
        item { ArchiveSearchField(terms = state.searchTerms, onChanged = onSearchChanged) }

        if (state.searchTerms.isBlank()) {
            item {
                if (FioThemeContext.current.isCosmic) {
                    Column(modifier = Modifier.fillMaxWidth().padding(top = FioSpace.s3)) {
                        Text(
                            "Sugestões de busca",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(bottom = FioSpace.s2),
                        )
                        val suggestions = listOf("sonhos", "gratidão", "planos", "medos", "memórias", "ideias")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(FioSpace.s2),
                        ) {
                            suggestions.take(3).forEach { tag ->
                                SuggestionChip(tag = tag, onClick = { onSearchChanged(tag) })
                            }
                        }
                        Spacer(Modifier.height(FioSpace.s2))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(FioSpace.s2),
                        ) {
                            suggestions.drop(3).forEach { tag ->
                                SuggestionChip(tag = tag, onClick = { onSearchChanged(tag) })
                            }
                        }
                        Spacer(Modifier.height(FioSpace.s5))
                        Box(modifier = Modifier.fillMaxWidth().height(140.dp)) {
                            CosmicOrnament(CosmicOrnamentType.ORBIT, opacity = .16f)
                            Text(
                                "O Fio encontra suas palavras como foram guardadas.\nEle não responde por você nem interpreta o que viveu.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.align(Alignment.Center),
                            )
                        }
                    }
                } else {
                    Column(modifier = Modifier.padding(top = FioSpace.s4)) {
                        Text(
                            "O Fio encontra suas palavras como foram guardadas.\nEle não responde por você nem interpreta o que viveu.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(FioSpace.s5))
                        BotanicalMotif(firstEntryAt = state.entries.lastOrNull()?.originalCreatedAt)
                    }
                }
            }
        } else {
            when {
                state.searchLoading -> item {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .padding(vertical = FioSpace.s5)
                            .testTag("fio-search-loading"),
                    )
                }
                state.searchError != null -> item {
                    Text(
                        state.searchError,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier
                            .padding(vertical = FioSpace.s3)
                            .testTag("fio-search-error"),
                    )
                }
                state.searchResult == null -> Unit
                else -> {
                    val result = checkNotNull(state.searchResult)
                    item {
                        Text(
                            text = searchHitsCountSummary(result.hits.size),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .padding(vertical = FioSpace.s2)
                                .testTag("fio-search-results-count")
                                .semantics {
                                    liveRegion = LiveRegionMode.Polite
                                    contentDescription = searchHitsCountSummary(result.hits.size)
                                },
                        )
                    }
                    if (result.sealedCount > 0) {
                        item {
                            Text(
                                text = searchSealedCountSummary(result.sealedCount),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .padding(bottom = FioSpace.s2)
                                    .testTag("fio-search-sealed-notice"),
                            )
                        }
                    }
                    if (result.hits.isEmpty()) {
                        item {
                            Text(
                                text = searchEmptyStateText(),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .padding(vertical = FioSpace.s3)
                                    .testTag("fio-search-empty-notice"),
                            )
                        }
                    }
                    items(result.hits, key = { it.entry.id }) { hit ->
                        ArchiveSearchHitRow(hit = hit, onOpen = { onOpenHit(hit.entry) })
                        if (!FioThemeContext.current.isCosmic) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant,
                                thickness = 0.5.dp,
                            )
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(FioSpace.s5)) }
    }
}

@Composable
internal fun SuggestionChip(tag: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(FioRadius.full)
    Box(
        modifier = Modifier
            .testTag("fio-search-suggestion-$tag")
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.60f), shape)
            .border(0.6.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            .clickable(
                onClick = onClick,
                onClickLabel = searchSuggestionClickLabel(tag),
                role = Role.Button,
            )
            .defaultMinSize(minHeight = 48.dp)
            .padding(horizontal = FioSpace.s3, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = tag,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
internal fun ArchiveSearchField(terms: String, onChanged: (String) -> Unit) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    OutlinedTextField(
        value = terms,
        onValueChange = onChanged,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("fio-search-field")
            .semantics(mergeDescendants = true) {},
        placeholder = { Text("Buscar nos seus pensamentos…", style = MaterialTheme.typography.bodyLarge) },
        leadingIcon = {
            Icon(
                painter = painterResource(R.drawable.ic_find),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        },
        shape = RoundedCornerShape(FioRadius.md),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
            focusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
            unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
        ),
        singleLine = true,
        trailingIcon = {
            if (terms.isNotBlank()) {
                TextButton(
                    onClick = {
                        onChanged("")
                        focusManager.clearFocus()
                        keyboardController?.hide()
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("fio-search-clear-button")
                        .semantics { contentDescription = searchFieldClearButtonDescription() },
                ) { Text("✕", fontSize = 13.sp) }
            }
        },
    )
    Spacer(Modifier.height(FioSpace.s2))
}

@Composable
internal fun ArchiveSearchHitRow(hit: com.projetofio.app.domain.SearchHit, onOpen: () -> Unit) {
    val cosmic = FioThemeContext.current.isCosmic
    val shape = RoundedCornerShape(FioRadius.md)
    val day = displayDay(hit.entry)
    SelectionContainer {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .testTag("fio-search-hit-row-${hit.entry.id}")
                .then(
                    if (cosmic) {
                        Modifier
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.70f), shape)
                            .border(0.6.dp, MaterialTheme.colorScheme.outlineVariant, shape)
                    } else {
                        Modifier
                    },
                )
                .clickable(
                    onClick = onOpen,
                    onClickLabel = "Abrir lembrança",
                    role = Role.Button,
                )
                .padding(
                    horizontal = if (cosmic) FioSpace.s3 else 0.dp,
                    vertical = FioSpace.s3,
                )
                .semantics(mergeDescendants = true) {
                    contentDescription = searchHitRowDescription(
                        day = day,
                        snippet = hit.matchedSnippet,
                        returnedCount = hit.returnedCount,
                    )
                },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        day,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (hit.returnedCount > 0) {
                        Spacer(Modifier.width(FioSpace.s2))
                        Text(
                            text = searchReturnedCountLabel(hit.returnedCount),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.tertiary,
                        )
                    }
                }
                Text(
                    text = hit.matchedSnippet,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(top = FioSpace.s1),
                )
            }
            if (cosmic) {
                Text(
                    text = "✦",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.75f),
                    modifier = Modifier.padding(start = FioSpace.s2),
                )
            }
        }
    }
}
