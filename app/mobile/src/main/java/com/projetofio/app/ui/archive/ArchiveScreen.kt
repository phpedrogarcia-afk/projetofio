package com.projetofio.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.projetofio.app.domain.Entry
import com.projetofio.app.domain.SearchHit
import com.projetofio.app.ui.theme.FioSpace
import com.projetofio.app.ui.theme.FioRadius
import com.projetofio.app.ui.theme.FioThemeContext
import com.projetofio.app.ui.theme.cosmic.CosmicOrnament
import com.projetofio.app.ui.theme.cosmic.CosmicOrnament as CosmicOrnamentType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.format.DateTimeFormatter
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.ZoneId
import java.util.Locale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import com.projetofio.app.ui.archive.UniverseView
import com.projetofio.app.ui.theme.CosmicGoldBorder
import com.projetofio.app.ui.theme.CosmicGoldSoft
import com.projetofio.app.ui.theme.SerenoAmberDim
import com.projetofio.app.ui.theme.SerenoOliveDark
import com.projetofio.app.ui.theme.SerenoOliveDarkDeep
import com.projetofio.app.ui.theme.SerenoPaperCream
import com.projetofio.app.ui.theme.SerenoPaperCreamDim
import com.projetofio.app.ui.theme.SerenoOxidizedGold
import com.projetofio.app.ui.theme.SerenoOxidizedGoldBorder
import com.projetofio.app.ui.theme.SerenoMutedSage
import com.projetofio.app.ui.theme.SerenoMutedSageDim
import com.projetofio.app.ui.theme.SerenoTobaccoBrown
import com.projetofio.app.ui.theme.SerenoTobaccoBrownDark
import com.projetofio.app.ui.theme.SerenoEspresso
import com.projetofio.app.ui.theme.SerenoEspressoDeep
import com.projetofio.app.ui.theme.SerenoSmokeGrey
import com.projetofio.app.ui.theme.Fraunces
import com.projetofio.app.ui.theme.sereno.*
import androidx.compose.ui.unit.sp

internal enum class ArchiveViewMode { LIST, UNIVERSE }

@Composable
internal fun ArchiveScreen(
    state: FioUiState,
    viewModel: FioViewModel,
    padding: PaddingValues,
    onOpenSettings: () -> Unit,
) {
    var reading by remember { mutableStateOf<Entry?>(null) }
    var editing by remember { mutableStateOf<Entry?>(null) }
    var deleting by remember { mutableStateOf<Entry?>(null) }
    var selectedFilter by remember { mutableStateOf(ArchiveFilter.ALL) }
    var viewMode by remember { mutableStateOf(ArchiveViewMode.LIST) }
    val cosmic = FioThemeContext.current.isCosmic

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
    if (editing != null) {
        EditEntryDialog(
            entry = checkNotNull(editing),
            onDismiss = { editing = null },
            onSave = { content ->
                viewModel.editEntry(checkNotNull(editing).id, content)
                editing = null
            },
        )
    }
    deleting?.let { entry ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            modifier = Modifier.testTag(archiveDeleteDialogTestTag()),
            title = {
                Text(
                    archiveDeleteDialogTitle(),
                    modifier = Modifier.semantics { heading() },
                )
            },
            text = { Text(archiveDeleteDialogExplanation()) },
            confirmButton = {
                TextButton(
                    onClick = { viewModel.deleteEntry(entry.id); deleting = null },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag(archiveDeleteConfirmTestTag())
                        .semantics { contentDescription = archiveDeleteConfirmDescription() },
                ) {
                    Text(archiveDeleteConfirmText())
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { deleting = null },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag(archiveDeleteDismissTestTag())
                        .semantics { contentDescription = archiveDeleteDismissDescription() },
                ) { Text(archiveDeleteDismissText()) }
            },
        )
    }

    ArchiveScreenContent(
        state = state,
        selectedFilter = selectedFilter,
        onFilterChanged = { selectedFilter = it },
        viewMode = viewMode,
        onViewModeChanged = { viewMode = it },
        onSearchChanged = viewModel::onSearchChanged,
        onOpenEntry = { reading = it },
        padding = padding,
    )
}

@Composable
internal fun ArchiveScreenContent(
    state: FioUiState,
    selectedFilter: ArchiveFilter,
    onFilterChanged: (ArchiveFilter) -> Unit,
    viewMode: ArchiveViewMode,
    onViewModeChanged: (ArchiveViewMode) -> Unit,
    onSearchChanged: (String) -> Unit,
    onOpenEntry: (Entry) -> Unit,
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(),
) {
    val cosmic = FioThemeContext.current.isCosmic
    val displayedEntries = filterAndSortArchiveEntries(
        entries = state.entries,
        filter = selectedFilter,
        searchTerms = state.searchTerms,
        matchingIds = if (state.searchTerms.isNotBlank() && state.searchResult != null) {
            state.searchResult.hits.map { it.entry.id }.toSet()
        } else null,
    )

    if (viewMode == ArchiveViewMode.UNIVERSE) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = FioSpace.s5, vertical = FioSpace.s5),
        ) {
            // Header with toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    archiveScreenTitle(),
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.semantics {
                        heading()
                        contentDescription = archiveScreenDescription()
                    },
                )
                // Toggle Button
                Row(
                    modifier = Modifier
                        .background(
                            color = if (cosmic) Color(0x660D282B) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(16.dp),
                        )
                        .border(
                            width = 1.dp,
                            color = if (cosmic) CosmicGoldBorder.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant,
                            shape = RoundedCornerShape(16.dp),
                        )
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(
                                onClick = { onViewModeChanged(ArchiveViewMode.LIST) },
                                onClickLabel = archiveToggleModeActionLabel(ArchiveViewMode.LIST, isSelected = false),
                                role = Role.Tab,
                            )
                            .defaultMinSize(minHeight = 48.dp)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag(archiveToggleListTestTag())
                            .semantics { selected = false },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            archiveToggleModeLabel(ArchiveViewMode.LIST),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (cosmic) Color(0xD91E4447) else MaterialTheme.colorScheme.primaryContainer)
                            .clickable(
                                onClick = {},
                                onClickLabel = archiveToggleModeActionLabel(ArchiveViewMode.UNIVERSE, isSelected = true),
                                role = Role.Tab,
                            )
                            .defaultMinSize(minHeight = 48.dp)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag(archiveToggleUniverseTestTag())
                            .semantics { selected = true },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            archiveToggleModeLabel(ArchiveViewMode.UNIVERSE),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = if (cosmic) CosmicGoldSoft else MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }

            Spacer(Modifier.height(FioSpace.s3))

            // Filters
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = FioSpace.s1),
                horizontalArrangement = Arrangement.spacedBy(FioSpace.s2),
            ) {
                ArchiveFilter.values().forEach { filter ->
                    androidx.compose.material3.FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { onFilterChanged(filter) },
                        label = { Text(filter.label, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag(archiveFilterChipTestTag(filter))
                            .semantics {
                                contentDescription = archiveFilterChipDescription(filter.label, selectedFilter == filter)
                            },
                    )
                }
            }

            Spacer(Modifier.height(FioSpace.s2))

            UniverseView(
                entries = displayedEntries,
                onSelectEntry = onOpenEntry,
                modifier = Modifier.weight(1f),
            )
        }
    } else {
        LazyColumn(
            modifier = modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(horizontal = FioSpace.s5, vertical = FioSpace.s5),
            verticalArrangement = Arrangement.spacedBy(FioSpace.s1),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        archiveScreenTitle(),
                        style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.semantics {
                            heading()
                            contentDescription = archiveScreenDescription()
                        },
                    )
                    // Toggle Button
                    Row(
                        modifier = Modifier
                            .background(
                                color = if (cosmic) Color(0x660D282B) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(16.dp),
                            )
                            .border(
                                width = 1.dp,
                                color = if (cosmic) CosmicGoldBorder.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(16.dp),
                            )
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (cosmic) Color(0xD91E4447) else MaterialTheme.colorScheme.primaryContainer)
                                .clickable(
                                    onClick = {},
                                    onClickLabel = archiveToggleModeActionLabel(ArchiveViewMode.LIST, isSelected = true),
                                    role = Role.Tab,
                                )
                                .defaultMinSize(minHeight = 48.dp)
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .testTag(archiveToggleListTestTag())
                                .semantics { selected = true },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                archiveToggleModeLabel(ArchiveViewMode.LIST),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                color = if (cosmic) CosmicGoldSoft else MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(
                                    onClick = { onViewModeChanged(ArchiveViewMode.UNIVERSE) },
                                    onClickLabel = archiveToggleModeActionLabel(ArchiveViewMode.UNIVERSE, isSelected = false),
                                    role = Role.Tab,
                                )
                                .defaultMinSize(minHeight = 48.dp)
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .testTag(archiveToggleUniverseTestTag())
                                .semantics { selected = false },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                archiveToggleModeLabel(ArchiveViewMode.UNIVERSE),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            item {
                if (!cosmic) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = FioSpace.s3)
                            .clip(RoundedCornerShape(16.dp))
                            .background(SerenoOliveDarkDeep.copy(alpha = 0.85f))
                            .border(1.dp, SerenoOxidizedGoldBorder.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                            .padding(16.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text(
                                    text = archiveUniverseBannerTitle(),
                                    fontFamily = Fraunces,
                                    fontSize = 17.sp,
                                    color = SerenoPaperCream,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = archiveUniverseFiosCount(state.entries.size),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SerenoMutedSage,
                                )
                            }
                            com.projetofio.app.ui.theme.sereno.SerenoOrbitRadar()
                        }
                    }
                }
                Column(modifier = Modifier.fillMaxWidth().padding(vertical = FioSpace.s2)) {
                    androidx.compose.material3.OutlinedTextField(
                        value = state.searchTerms,
                        onValueChange = { onSearchChanged(it) },
                        placeholder = { Text(archiveSearchPlaceholder(), style = MaterialTheme.typography.bodyMedium, color = if (cosmic) MaterialTheme.colorScheme.onSurfaceVariant else SerenoTobaccoBrown.copy(alpha = 0.6f)) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag(archiveSearchFieldTestTag()),
                        shape = RoundedCornerShape(FioRadius.md),
                        leadingIcon = if (!cosmic) {
                            { SerenoIconSearch(size = 18.dp, tint = SerenoTobaccoBrown.copy(alpha = 0.65f)) }
                        } else null,
                        colors = if (!cosmic) {
                            androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = SerenoPaperCream,
                                unfocusedContainerColor = SerenoPaperCream.copy(alpha = 0.95f),
                                focusedTextColor = SerenoTobaccoBrownDark,
                                unfocusedTextColor = SerenoTobaccoBrownDark,
                                focusedBorderColor = SerenoAmberDim,
                                unfocusedBorderColor = SerenoOxidizedGoldBorder.copy(alpha = 0.65f),
                            )
                        } else {
                            androidx.compose.material3.OutlinedTextFieldDefaults.colors()
                        },
                        singleLine = true,
                        trailingIcon = {
                            if (state.searchTerms.isNotBlank()) {
                                Text(
                                    text = "✕",
                                    modifier = Modifier
                                        .clickable(
                                            onClickLabel = archiveSearchClearDescription(),
                                            role = Role.Button,
                                        ) { onSearchChanged("") }
                                        .heightIn(min = 48.dp)
                                        .widthIn(min = 48.dp)
                                        .padding(12.dp)
                                        .testTag(archiveSearchClearTestTag())
                                        .semantics {
                                            contentDescription = archiveSearchClearDescription()
                                        },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (cosmic) MaterialTheme.colorScheme.onSurfaceVariant else SerenoTobaccoBrownDark,
                                )
                            }
                        },
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = FioSpace.s2),
                    horizontalArrangement = Arrangement.spacedBy(FioSpace.s2),
                ) {
                    ArchiveFilter.values().forEach { filter ->
                        androidx.compose.material3.FilterChip(
                            selected = selectedFilter == filter,
                            onClick = { onFilterChanged(filter) },
                            label = { Text(filter.label, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag(archiveFilterChipTestTag(filter))
                                .semantics {
                                    contentDescription = archiveFilterChipDescription(filter.label, selectedFilter == filter)
                                },
                        )
                    }
                }
            }

            if (state.loading || state.searchLoading) item { CircularProgressIndicator() }
            if (state.searchError != null) {
                item {
                    Text(
                        text = state.searchError,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(vertical = FioSpace.s2),
                    )
                }
            }
            if (state.searchTerms.isNotBlank() && !state.searchLoading && state.searchError == null && state.searchResult != null) {
                val searchRes = checkNotNull(state.searchResult)
                val visibleCount = displayedEntries.size
                item {
                    Text(
                        text = searchHitsCountSummary(visibleCount),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (cosmic) MaterialTheme.colorScheme.onSurfaceVariant else SerenoMutedSage,
                        modifier = Modifier
                            .padding(vertical = FioSpace.s1)
                            .testTag(searchResultsCountTestTag())
                            .semantics {
                                liveRegion = androidx.compose.ui.semantics.LiveRegionMode.Polite
                                contentDescription = searchResultSummaryDescription(visibleCount, searchRes.sealedCount)
                            },
                    )
                }
                if (searchRes.sealedCount > 0) {
                    item {
                        Text(
                            text = searchSealedCountSummary(searchRes.sealedCount),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (cosmic) MaterialTheme.colorScheme.onSurfaceVariant else SerenoMutedSage,
                            modifier = Modifier
                                .padding(bottom = FioSpace.s2)
                                .testTag(searchSealedNoticeTestTag()),
                        )
                    }
                }
            }
            if (state.archiveError) {
                item { Text(archiveErrorExplanation(), color = MaterialTheme.colorScheme.error) }
            } else {
                if (!state.loading && !state.searchLoading && displayedEntries.isEmpty()) {
                    item {
                        Column(modifier = Modifier.padding(vertical = FioSpace.s6), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = archiveEmptyStateMessage(state.searchTerms),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = FioSpace.s4),
                            )
                        }
                    }
                } else {
                    val grouped = displayedEntries.groupBy { groupKey(it) }
                    grouped.forEach { (label, entries) ->
                        item {
                            Column(modifier = Modifier.padding(top = FioSpace.s4, bottom = FioSpace.s2)) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (FioThemeContext.current.isCosmic) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                        items(entries, key = { it.id }) { entry ->
                            val hit = state.searchResult?.hits?.find { it.entry.id == entry.id }
                            ArchiveRow(
                                entry = entry,
                                searchHit = hit,
                                onOpen = { onOpenEntry(entry) },
                            )
                            if (!FioThemeContext.current.isCosmic) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(FioSpace.s5)) }
        }
    }
}

enum class ArchiveFilter(val label: String) {
    ALL("Todas"),
    PINNED("📌 Fixadas"),
    FAVORITES("★ Favoritas"),
    RETURNED("Retornadas"),
}

internal fun groupKey(entry: Entry): String {
    val zone = runCatching { ZoneId.of(entry.originalTimeZone ?: "UTC") }.getOrDefault(ZoneId.of("UTC"))
    val local = entry.originalCreatedAt.atZone(zone).toLocalDate()
    val monthLabel = DateTimeFormatter.ofPattern("MMMM 'de' yyyy", Locale.forLanguageTag("pt-BR"))
        .format(local)
    return monthLabel.replaceFirstChar { it.uppercase(Locale.forLanguageTag("pt-BR")) }
}

internal fun temporalDistance(entry: Entry, referenceDate: LocalDate? = null): String {
    val zone = runCatching { ZoneId.of(entry.originalTimeZone ?: "UTC") }.getOrDefault(ZoneId.of("UTC"))
    val then = entry.originalCreatedAt.atZone(zone).toLocalDate()
    val now = referenceDate ?: LocalDate.now(zone)
    val days = ChronoUnit.DAYS.between(then, now)
    return when {
        days <= 0 -> "Hoje"
        days == 1L -> "Ontem"
        days < 30 -> "há $days dias"
        days < 365 -> {
            val months = (days / 30).toInt().coerceAtLeast(1)
            "há $months " + if (months == 1) "mês" else "meses"
        }
        else -> {
            val years = (days / 365).toInt().coerceAtLeast(1)
            "há $years " + if (years == 1) "ano" else "anos"
        }
    }
}

@Composable
internal fun ArchiveRow(
    entry: Entry,
    searchHit: SearchHit? = null,
    onOpen: () -> Unit,
) {
    val cosmic = FioThemeContext.current.isCosmic
    val matchedText = searchHit?.matchedSnippet ?: entry.content
    if (!cosmic) {
        val snippet = if (entry.isLocked()) {
            archiveLockedSnippetSereno(entry.lockedUntil, entry.originalTimeZone)
        } else {
            matchedText
        }
        val dateText = archiveSerenoDateSubtitle(temporalDistance(entry), searchHit?.returnedCount ?: 0)
        SerenoFileCard(
            title = displayDay(entry),
            snippet = snippet,
            dateText = dateText,
            isLocked = entry.isLocked(),
            isFavorite = entry.isFavorite,
            isPinned = entry.isPinned,
            onClick = onOpen,
            modifier = Modifier
                .testTag(archiveEntryRowTestTag(entry.id))
                .padding(vertical = 4.dp),
        )
        return
    }
    val shape = RoundedCornerShape(FioRadius.md)
    val rowModifier = Modifier
        .testTag(archiveEntryRowTestTag(entry.id))
        .fillMaxWidth()
        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.70f), shape)
        .border(0.6.dp, MaterialTheme.colorScheme.outlineVariant, shape)
        .clickable(
            onClick = onOpen,
            onClickLabel = archiveRowOpenLabel(),
            role = Role.Button,
        )
        .padding(
            horizontal = FioSpace.s3,
            vertical = FioSpace.s3,
        )
        .semantics(mergeDescendants = true) {
            contentDescription = archiveEntryCardDescription(
                title = displayDay(entry),
                snippet = matchedText,
                isLocked = entry.isLocked(),
                isPinned = entry.isPinned,
                isFavorite = entry.isFavorite,
                returnedCount = searchHit?.returnedCount ?: 0,
            )
        }
    SelectionContainer {
        Row(
            modifier = rowModifier,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (entry.isPinned) {
                        Text(
                            "📌",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(end = FioSpace.s1),
                        )
                    }
                    if (entry.isFavorite) {
                        Text(
                            "★",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(end = FioSpace.s1),
                        )
                    }
                    Text(
                        displayDay(entry),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(FioSpace.s2))
                    Text(
                        temporalDistance(entry),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                    if (searchHit != null && searchHit.returnedCount > 0) {
                        Spacer(Modifier.width(FioSpace.s2))
                        Text(
                            text = "Já voltou ${searchHit.returnedCount} vez(es)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary,
                        )
                    }
                }

                if (entry.isLocked()) {
                    Row(
                        modifier = Modifier.padding(top = FioSpace.s1),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = archiveLockedSnippetCosmic(entry.lockedUntil, entry.originalTimeZone),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                        )
                    }
                } else {
                    Text(
                        text = matchedText,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(top = FioSpace.s1),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Text(
                "✦",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.70f),
                modifier = Modifier.padding(start = FioSpace.s2),
            )
        }
    }
}

internal fun formatArchiveShortDate(instant: java.time.Instant?, zoneName: String?): String {
    if (instant == null) return ""
    val zone = runCatching { ZoneId.of(zoneName ?: "UTC") }.getOrDefault(ZoneId.of("UTC"))
    val formatter = DateTimeFormatter.ofPattern("d 'de' MMM", Locale.forLanguageTag("pt-BR"))
    return formatter.format(instant.atZone(zone).toLocalDate())
}

internal fun archiveLockedSnippetSereno(lockedUntil: java.time.Instant?, zoneName: String?): String =
    "Lembrança lacrada · Abre em ${formatArchiveShortDate(lockedUntil, zoneName)}"

internal fun archiveLockedSnippetCosmic(lockedUntil: java.time.Instant?, zoneName: String?): String =
    "🔒 Lembrança lacrada · Abre em ${formatArchiveShortDate(lockedUntil, zoneName)}"

internal fun archiveSerenoDateSubtitle(temporalDist: String, returnedCount: Int): String =
    if (returnedCount > 0) {
        "$temporalDist · Já voltou ${returnedCount}x"
    } else {
        temporalDist
    }

internal fun filterAndSortArchiveEntries(
    entries: List<Entry>,
    filter: ArchiveFilter,
    searchTerms: String,
    matchingIds: Set<String>?,
): List<Entry> {
    val categoryFiltered = when (filter) {
        ArchiveFilter.ALL -> entries
        ArchiveFilter.PINNED -> entries.filter { it.isPinned }
        ArchiveFilter.FAVORITES -> entries.filter { it.isFavorite }
        ArchiveFilter.RETURNED -> entries.filter { it.returnCount > 0 || it.lastReturnedAt != null }
    }
    val finalFiltered = if (searchTerms.isNotBlank() && matchingIds != null) {
        categoryFiltered.filter { it.id in matchingIds }
    } else {
        categoryFiltered
    }
    return finalFiltered.sortedWith(
        compareByDescending<Entry> { it.isPinned }
            .thenByDescending { it.originalCreatedAt }
    )
}

internal fun archiveEntryCardDescription(
    title: String,
    snippet: String,
    isLocked: Boolean,
    isPinned: Boolean,
    isFavorite: Boolean,
    returnedCount: Int = 0,
): String = if (isLocked) {
    "Lembrança lacrada de $title"
} else {
    buildString {
        append("Abrir lembrança de ")
        append(title)
        append(" para ler ou editar. ")
        if (isPinned) append("Fixada no topo. ")
        if (isFavorite) append("Marcada como favorita. ")
        append(snippet)
        if (returnedCount > 0) {
            append(". Já voltou $returnedCount vez(es)")
        }
    }
}

internal fun archiveScreenTitle(): String = "Arquivo"

internal fun archiveScreenDescription(): String = "Tela Arquivo"

internal fun archiveToggleModeLabel(mode: ArchiveViewMode): String = when (mode) {
    ArchiveViewMode.LIST -> "Lista"
    ArchiveViewMode.UNIVERSE -> "Universo"
}

internal fun archiveToggleModeActionLabel(mode: ArchiveViewMode, isSelected: Boolean): String =
    if (isSelected) {
        when (mode) {
            ArchiveViewMode.LIST -> "Modo Lista selecionado"
            ArchiveViewMode.UNIVERSE -> "Modo Universo selecionado"
        }
    } else {
        when (mode) {
            ArchiveViewMode.LIST -> "Alternar para modo Lista"
            ArchiveViewMode.UNIVERSE -> "Alternar para modo Universo"
        }
    }

internal fun archiveUniverseBannerTitle(): String = "Seu universo"

internal fun archiveUniverseFiosCount(count: Int): String = "$count fios guardados"

internal fun archiveSearchPlaceholder(): String = "Buscar nas suas palavras..."

internal fun archiveSearchClearDescription(): String = "Limpar busca"

internal fun archiveErrorExplanation(): String =
    "O Arquivo não pôde ser aberto com segurança. Nada foi apagado."

internal fun archiveEmptyStateMessage(searchTerms: String): String =
    if (searchTerms.isNotBlank()) "Nenhuma lembrança encontrada para esta busca." else "Nenhuma lembrança nesta seção."

internal fun archiveRowOpenLabel(): String = "Abrir lembrança"

fun archiveDeleteDialogTestTag(): String = "fio-archive-delete-dialog"
fun archiveDeleteConfirmTestTag(): String = "fio-archive-delete-confirm"
fun archiveDeleteDismissTestTag(): String = "fio-archive-delete-dismiss"
fun archiveToggleListTestTag(): String = "fio-archive-toggle-list"
fun archiveToggleUniverseTestTag(): String = "fio-archive-toggle-universe"
fun archiveFilterChipTestTag(filter: ArchiveFilter): String = "fio-archive-filter-${filter.name.lowercase()}"
fun archiveFilterChipTestTag(filterName: String): String = "fio-archive-filter-${filterName.lowercase()}"
fun archiveSearchFieldTestTag(): String = "fio-archive-search-field"
fun archiveSearchClearTestTag(): String = "fio-archive-search-clear"
fun archiveEntryRowTestTag(entryId: String): String = "fio-archive-entry-$entryId"

// ===========================================================================
// NOTE — reading an entry is a letter, not a row. Serif date, calm body.
// ===========================================================================
