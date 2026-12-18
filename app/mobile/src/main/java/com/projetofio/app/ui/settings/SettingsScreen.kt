package com.projetofio.app.ui

import com.projetofio.app.ui.settings.exportLastCopyStatusTestTag
import com.projetofio.app.ui.settings.exportLastCopyStatusText
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.annotation.DrawableRes
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.projetofio.app.application.ExportFormat
import com.projetofio.app.domain.AppLockMode
import com.projetofio.app.domain.Entry
import com.projetofio.app.domain.ImportBatch
import com.projetofio.app.domain.ImportIssueCode
import com.projetofio.app.domain.NotificationPermissionObserved
import com.projetofio.app.domain.ReturnConsentState
import com.projetofio.app.R
import com.projetofio.app.ui.theme.FioRadius
import com.projetofio.app.ui.theme.FioSpace
import com.projetofio.app.ui.theme.FioVisualTheme
import com.projetofio.app.ui.theme.FioThemeContext
import com.projetofio.app.ui.theme.cosmic.CosmicOrnament
import com.projetofio.app.ui.theme.cosmic.CosmicOrnament as CosmicOrnamentType
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.time.ZoneId
import java.util.Locale

internal enum class SettingsPage { OVERVIEW, PRIVACY, RETURNS, IMPORT, EXPORT, DELETED }

@Composable
internal fun SettingsScreen(
    state: FioUiState,
    viewModel: FioViewModel,
    padding: PaddingValues,
    authenticationAvailable: Boolean,
    exportMessage: String?,
    authorizeFresh: (() -> Unit) -> Unit,
    onExportMarkdown: () -> Unit,
    onExportText: () -> Unit,
    onBack: () -> Unit,
    onEnableReturns: () -> Unit,
    onOpenPendingReturn: (String) -> Unit,
    onSelectImport: () -> Unit,
    visualTheme: FioVisualTheme,
    onVisualThemeSelected: (FioVisualTheme) -> Unit,
    lastExportedAtMillis: Long? = null,
) {
    SettingsScreenContent(
        state = state,
        padding = padding,
        authenticationAvailable = authenticationAvailable,
        exportMessage = exportMessage,
        authorizeFresh = authorizeFresh,
        onExportMarkdown = onExportMarkdown,
        onExportText = onExportText,
        onBack = onBack,
        onEnableReturns = onEnableReturns,
        onPauseReturns = viewModel::pauseReturns,
        onResumeReturns = viewModel::resumeReturns,
        onSetQuietHours = viewModel::setQuietHours,
        onOpenPendingReturn = onOpenPendingReturn,
        onSelectImport = onSelectImport,
        onCommitImport = viewModel::commitImport,
        onCancelImportPreview = viewModel::cancelImportPreview,
        onRollbackImport = viewModel::rollbackImport,
        onSetAppLockMode = viewModel::setAppLockMode,
        onRecoverEntry = viewModel::recoverEntry,
        onPermanentDelete = viewModel::permanentlyDelete,
        visualTheme = visualTheme,
        onVisualThemeSelected = onVisualThemeSelected,
        lastExportedAtMillis = lastExportedAtMillis,
    )
}

@Composable
internal fun SettingsScreenContent(
    state: FioUiState,
    padding: PaddingValues,
    authenticationAvailable: Boolean,
    exportMessage: String?,
    authorizeFresh: (() -> Unit) -> Unit,
    onExportMarkdown: () -> Unit,
    onExportText: () -> Unit,
    onBack: () -> Unit,
    onEnableReturns: () -> Unit,
    onPauseReturns: () -> Unit = {},
    onResumeReturns: () -> Unit = {},
    onSetQuietHours: (Int, Int) -> Unit = { _, _ -> },
    onOpenPendingReturn: (String) -> Unit = {},
    onSelectImport: () -> Unit = {},
    onCommitImport: () -> Unit = {},
    onCancelImportPreview: () -> Unit = {},
    onRollbackImport: (String) -> Unit = {},
    onSetAppLockMode: (AppLockMode) -> Unit = {},
    onRecoverEntry: (String) -> Unit = {},
    onPermanentDelete: (String) -> Unit = {},
    visualTheme: FioVisualTheme = FioVisualTheme.SERENO,
    onVisualThemeSelected: (FioVisualTheme) -> Unit = {},
    initialPage: SettingsPage = SettingsPage.OVERVIEW,
    enableBackHandler: Boolean = true,
    lastExportedAtMillis: Long? = null,
) {
    var page by remember { mutableStateOf(initialPage) }
    if (enableBackHandler) {
        BackHandler {
            if (page == SettingsPage.OVERVIEW) onBack() else page = SettingsPage.OVERVIEW
        }
    }
    var permanentDelete by remember { mutableStateOf<Entry?>(null) }
    var confirmReturnConsent by remember { mutableStateOf(false) }
    var rollbackBatch by remember { mutableStateOf<ImportBatch?>(null) }
    if (confirmReturnConsent) {
        ReturnsConsentDialog(
            onConfirm = {
                confirmReturnConsent = false
                onEnableReturns()
            },
            onDismiss = { confirmReturnConsent = false },
        )
    }
    permanentDelete?.let { entry ->
        PermanentDeleteDialog(
            onConfirm = {
                authorizeFresh { onPermanentDelete(entry.id) }
                permanentDelete = null
            },
            onDismiss = { permanentDelete = null },
        )
    }

    rollbackBatch?.let { batch ->
        RollbackImportDialog(
            isImporting = state.importing,
            onConfirm = {
                onRollbackImport(batch.id)
                rollbackBatch = null
            },
            onDismiss = { rollbackBatch = null },
        )
    }

    when (page) {
        SettingsPage.OVERVIEW -> SettingsOverview(
            state = state,
            padding = padding,
            onBack = onBack,
            onOpen = { page = it },
            visualTheme = visualTheme,
            onVisualThemeSelected = onVisualThemeSelected,
        )
        SettingsPage.PRIVACY -> PrivacySettingsPage(
            state = state,
            padding = padding,
            authenticationAvailable = authenticationAvailable,
            authorizeFresh = authorizeFresh,
            onChoose = onSetAppLockMode,
            onBack = { page = SettingsPage.OVERVIEW },
        )
        SettingsPage.RETURNS -> ReturnsSettingsPage(
            state = state,
            padding = padding,
            onAskEnable = { confirmReturnConsent = true },
            onPause = onPauseReturns,
            onResume = onResumeReturns,
            onQuietHours = onSetQuietHours,
            onOpenPendingReturn = onOpenPendingReturn,
            onBack = { page = SettingsPage.OVERVIEW },
        )
        SettingsPage.IMPORT -> ImportSettingsPage(
            state = state,
            padding = padding,
            onSelectImport = onSelectImport,
            onCommitImport = onCommitImport,
            onCancelImportPreview = onCancelImportPreview,
            onRollback = { rollbackBatch = it },
            onBack = { page = SettingsPage.OVERVIEW },
        )
        SettingsPage.EXPORT -> ExportSettingsPage(
            padding = padding,
            exportMessage = exportMessage,
            lastExportedAtMillis = lastExportedAtMillis,
            onExportMarkdown = onExportMarkdown,
            onExportText = onExportText,
            onBack = { page = SettingsPage.OVERVIEW },
        )
        SettingsPage.DELETED -> DeletedSettingsPage(
            entries = state.deletedEntries,
            padding = padding,
            onRecover = onRecoverEntry,
            onPurge = { permanentDelete = it },
            onBack = { page = SettingsPage.OVERVIEW },
        )
    }
}

@Composable
internal fun SettingsOverview(
    state: FioUiState,
    padding: PaddingValues,
    onBack: () -> Unit,
    onOpen: (SettingsPage) -> Unit,
    visualTheme: FioVisualTheme,
    onVisualThemeSelected: (FioVisualTheme) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(horizontal = FioSpace.s4, vertical = FioSpace.s5),
        verticalArrangement = Arrangement.spacedBy(FioSpace.s2),
    ) {
        item { SettingsHeader("Ajustes", onBack, "Voltar") }
        item {
            Text(
                "Escolha o que você quer controlar. Cada item explica o efeito antes de mudar alguma coisa.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = FioSpace.s3),
            )
        }
        if (state.m2EngineeringEnabled) {
            item { SectionTitle("Lembranças") }
            item {
                SettingsNavigationRow(
                    title = "Lembranças que voltam",
                    summary = returnsSummary(state.settings.returnConsentState),
                    icon = R.drawable.ic_time_return,
                    onClick = { onOpen(SettingsPage.RETURNS) },
                    testTag = "fio-settings-nav-returns",
                )
            }
        }
        item { SectionTitle("Privacidade") }
        item {
            SettingsNavigationRow(
                title = "Proteção ao abrir",
                summary = appLockSummary(state.settings.appLockMode),
                icon = R.drawable.ic_privacy,
                onClick = { onOpen(SettingsPage.PRIVACY) },
                testTag = "fio-settings-nav-privacy",
            )
        }
        item { SectionTitle("Aparência") }
        item {
            AppearanceThemeSelector(
                selectedTheme = visualTheme,
                onSelect = onVisualThemeSelected,
            )
        }
        item { SectionTitle("Seus dados") }
        if (state.m3EngineeringEnabled) {
            item {
                SettingsNavigationRow(
                    title = "Importar notas",
                    summary = "Trazer textos e datas de um arquivo TXT ou Markdown.",
                    icon = R.drawable.ic_import,
                    onClick = { onOpen(SettingsPage.IMPORT) },
                    testTag = "fio-settings-nav-import",
                )
            }
        }
        item {
            SettingsNavigationRow(
                title = "Exportar uma cópia",
                summary = "Guardar todas as suas notas em um arquivo legível.",
                icon = R.drawable.ic_export,
                onClick = { onOpen(SettingsPage.EXPORT) },
                testTag = "fio-settings-nav-export",
            )
        }
        item {
            SettingsNavigationRow(
                title = "Excluídos recentemente",
                summary = deletedEntriesSummary(state.deletedEntries.size),
                icon = R.drawable.ic_deleted,
                onClick = { onOpen(SettingsPage.DELETED) },
                testTag = "fio-settings-nav-deleted",
            )
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = FioSpace.s5),
                verticalAlignment = Alignment.Bottom,
            ) {
                Text(
                    settingsPrivacyFooterNotice(state.m2EngineeringEnabled, state.m3EngineeringEnabled),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(FioSpace.s4))
                if (FioThemeContext.current.isCosmic) {
                    CosmicOrnament(
                        ornament = CosmicOrnamentType.ASTROLABE,
                        modifier = Modifier.width(74.dp).height(74.dp),
                        opacity = .34f,
                    )
                } else {
                    BotanicalMotif(firstEntryAt = state.entries.lastOrNull()?.originalCreatedAt)
                }
            }
        }
    }
}

@Composable
internal fun AppearanceThemeSelector(
    selectedTheme: FioVisualTheme,
    onSelect: (FioVisualTheme) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(FioSpace.s2)) {
        Text("Tema", style = MaterialTheme.typography.titleSmall)
        AppearanceThemeOption(
            theme = FioVisualTheme.SERENO,
            title = "Sereno",
            summary = "Visual claro, orgânico e discreto.",
            selectedTheme = selectedTheme,
            onSelect = onSelect,
        )
        AppearanceThemeOption(
            theme = FioVisualTheme.CEU_NOTURNO,
            title = "Céu Noturno",
            summary = "Atmosfera cósmica, vidro e símbolos do tempo.",
            selectedTheme = selectedTheme,
            onSelect = onSelect,
        )
    }
}

@Composable
private fun AppearanceThemeOption(
    theme: FioVisualTheme,
    title: String,
    summary: String,
    selectedTheme: FioVisualTheme,
    onSelect: (FioVisualTheme) -> Unit,
) {
    val selected = theme == selectedTheme
    val state = if (selected) "Selecionado." else "Não selecionado."
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(if (theme == FioVisualTheme.SERENO) "fio-theme-sereno" else "fio-theme-ceu-noturno")
            .clickable(
                enabled = !selected,
                role = Role.RadioButton,
                onClickLabel = "Selecionar tema $title",
            ) { onSelect(theme) }
            .heightIn(min = 72.dp)
            .border(
                width = if (selected) 1.dp else 0.5.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(FioRadius.md),
            )
            .semantics(mergeDescendants = true) {
                this.selected = selected
                contentDescription = "Tema $title. $summary $state"
            },
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(FioRadius.md),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = FioSpace.s3, vertical = FioSpace.s3),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(
                    summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = FioSpace.s1),
                )
            }
            if (selected) {
                Spacer(Modifier.width(FioSpace.s2))
                Icon(
                    painter = painterResource(R.drawable.ic_check),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.width(22.dp),
                )
            }
        }
    }
}

@Composable
internal fun PrivacySettingsPage(
    state: FioUiState,
    padding: PaddingValues,
    authenticationAvailable: Boolean,
    authorizeFresh: (() -> Unit) -> Unit,
    onChoose: (AppLockMode) -> Unit,
    onBack: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(horizontal = FioSpace.s4, vertical = FioSpace.s5),
        verticalArrangement = Arrangement.spacedBy(FioSpace.s3),
    ) {
        item { SettingsHeader(privacySettingsTitle(), onBack, "Voltar aos Ajustes") }
        item {
            Text(
                privacySettingsSubtitle(),
                style = MaterialTheme.typography.bodyLarge,
            )
        }
        item {
            Text(
                privacySettingsExplanation(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (!authenticationAvailable) {
            item {
                Text(
                    privacySettingsNoAuthNotice(),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
        item {
            AppLockChoices(
                selected = state.settings.appLockMode,
                enabled = authenticationAvailable,
                onChoose = { mode -> authorizeFresh { onChoose(mode) } },
            )
        }
    }
}

@Composable
internal fun ReturnsSettingsPage(
    state: FioUiState,
    padding: PaddingValues,
    onAskEnable: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onQuietHours: (Int, Int) -> Unit,
    onOpenPendingReturn: (String) -> Unit,
    onBack: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(horizontal = FioSpace.s4, vertical = FioSpace.s5),
        verticalArrangement = Arrangement.spacedBy(FioSpace.s3),
    ) {
        item { SettingsHeader(returnsSettingsPageTitle(), onBack, "Voltar aos Ajustes") }
        item {
            Text(
                returnsSettingsPageExplanation(),
                style = MaterialTheme.typography.bodyLarge,
            )
        }
        item {
            Text(
                returnsSettingsCurrentStatus(state.settings.returnConsentState),
                fontWeight = FontWeight.SemiBold,
            )
        }
        when (state.settings.returnConsentState) {
            ReturnConsentState.NOT_CONFIGURED -> item {
                Button(
                    onClick = onAskEnable,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("fio-returns-enable-button")
                        .semantics { contentDescription = returnsEnableButtonDescription() },
                ) { Text(returnsEnableButtonText()) }
            }
            ReturnConsentState.ENABLED -> {
                item {
                    OutlinedButton(
                        onClick = onPause,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("fio-returns-pause-button")
                            .semantics { contentDescription = returnsPauseButtonDescription() },
                    ) { Text(returnsPauseButtonText()) }
                }
                item { SectionTitle(quietHoursSectionTitle()) }
                item {
                    Text(
                        quietHoursCurrentStatus(state.settings.quietHoursStartMinute, state.settings.quietHoursEndMinute),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(FioSpace.s2)) {
                        OutlinedButton(
                            onClick = { onQuietHours(21 * 60, 8 * 60) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("fio-quiet-hours-21-8")
                                .semantics { contentDescription = quietHoursOption21to8Description() },
                        ) { Text(quietHoursOption21to8Text()) }
                        OutlinedButton(
                            onClick = { onQuietHours(22 * 60, 9 * 60) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("fio-quiet-hours-22-9")
                                .semantics { contentDescription = quietHoursOption22to9Description() },
                        ) { Text(quietHoursOption22to9Text()) }
                    }
                }
            }
            ReturnConsentState.PAUSED -> item {
                Button(
                    onClick = onResume,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("fio-returns-resume-button")
                        .semantics { contentDescription = returnsResumeButtonDescription() },
                ) { Text(returnsResumeButtonText()) }
            }
        }
        if (state.settings.notificationPermissionObserved == NotificationPermissionObserved.DENIED) {
            item {
                Text(
                    returnsNotificationPermissionDeniedNotice(),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
        state.pendingReturnId?.let { id ->
            item {
                OutlinedButton(
                    onClick = { onOpenPendingReturn(id) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("fio-open-pending-return-button")
                        .semantics {
                            contentDescription = openPendingReturnButtonDescription()
                        },
                ) { Text(returnsOpenPendingButtonText()) }
            }
        }
        state.returnError?.let { error -> item { Text(error, color = MaterialTheme.colorScheme.error) } }
    }
}

@Composable
internal fun ImportSettingsPage(
    state: FioUiState,
    padding: PaddingValues,
    onSelectImport: () -> Unit,
    onCommitImport: () -> Unit,
    onCancelImportPreview: () -> Unit,
    onRollback: (ImportBatch) -> Unit,
    onBack: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(horizontal = FioSpace.s4, vertical = FioSpace.s5),
        verticalArrangement = Arrangement.spacedBy(FioSpace.s3),
    ) {
        item { SettingsHeader(importSettingsPageTitle(), onBack, "Voltar aos Ajustes") }
        item {
            Text(
                "Traga notas de um arquivo TXT ou Markdown. O Fio mostra uma prévia antes de guardar qualquer coisa.",
                style = MaterialTheme.typography.bodyLarge,
            )
        }
        item {
            Text(
                importSettingsPageExplanation(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        item {
            Button(
                onClick = onSelectImport,
                enabled = !state.importing,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag(importSelectFileButtonTestTag())
                    .semantics {
                        contentDescription = importSelectFileButtonDescription(state.importing)
                    },
            ) { Text(importSelectFileButtonText(state.importing)) }
        }
        state.importPreview?.let { preview ->
            item {
                Text(
                    importPreviewSummaryText(preview.importableCount, preview.duplicateCount, preview.issues.size),
                    fontWeight = FontWeight.SemiBold,
                )
            }
            items(preview.items, key = { "preview-${preview.id}-${it.candidate.sourceIndex}" }) { item ->
                val dateStr = displayImportDate(item.candidate.originalCreatedAt, item.candidate.originalTimeZone)
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics(mergeDescendants = true) {
                            contentDescription = importPreviewItemDescription(dateStr, item.candidate.content.take(80), item.duplicate)
                        },
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(dateStr)
                        Text(item.candidate.content, maxLines = 4, overflow = TextOverflow.Ellipsis)
                        if (item.duplicate) Text("Repetida — não será importada.", color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            items(preview.issues, key = { "issue-${preview.id}-${it.sourceIndex}-${it.code}" }) { issue ->
                Text(importIssueLabel(issue.code), color = MaterialTheme.colorScheme.error)
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onCommitImport,
                        enabled = preview.canCommit && !state.importing,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag(importCommitButtonTestTag())
                            .semantics {
                                contentDescription = importCommitButtonDescription(preview.importableCount)
                            },
                    ) { Text(importCommitButtonText(preview.importableCount)) }
                    TextButton(
                        onClick = onCancelImportPreview,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag(importCancelButtonTestTag())
                            .semantics {
                                contentDescription = importCancelButtonDescription()
                            },
                    ) { Text("Cancelar") }
                }
            }
        }
        state.importMessage?.let { message ->
            item { Text(message, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) }
        }
        if (state.importBatches.any { it.status.name == "COMMITTED" }) {
            item { SectionTitle("Importações anteriores") }
        }
        items(state.importBatches, key = { "batch-${it.id}" }) { batch ->
            if (batch.status.name == "COMMITTED") {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(importBatchCardTestTag(batch.id)),
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Column(
                            modifier = Modifier.semantics(mergeDescendants = true) {
                                contentDescription = importBatchCardDescription(batch.importedCount, batch.sourceFileName)
                            },
                        ) {
                            Text(importBatchCountSummary(batch.importedCount), fontWeight = FontWeight.SemiBold)
                            Text(batch.sourceFileName ?: "O nome do arquivo não foi guardado")
                        }
                        TextButton(
                            onClick = { onRollback(batch) },
                            enabled = !state.importing,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag(importRollbackButtonTestTag(batch.id))
                                .semantics {
                                    contentDescription = importRollbackButtonDescription(batch.importedCount)
                                },
                        ) { Text(importRollbackButtonText(state.importing)) }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ExportSettingsPage(
    padding: PaddingValues,
    exportMessage: String?,
    onExportMarkdown: () -> Unit,
    onExportText: () -> Unit,
    onBack: () -> Unit,
    lastExportedAtMillis: Long? = null,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(horizontal = FioSpace.s4, vertical = FioSpace.s5),
        verticalArrangement = Arrangement.spacedBy(FioSpace.s3),
    ) {
        item { SettingsHeader(exportSettingsPageTitle(), onBack, "Voltar aos Ajustes") }
        item {
            Text(
                exportSettingsPageExplanation(),
                style = MaterialTheme.typography.bodyLarge,
            )
        }
        item {
            Text(
                exportSettingsPageSecurityWarning(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        item {
            Text(
                exportSettingsPageRecommendation(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        item {
            Text(
                text = exportLastCopyStatusText(lastExportedAtMillis),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag(exportLastCopyStatusTestTag()),
            )
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(FioSpace.s2)) {
                OutlinedButton(
                    onClick = onExportText,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 72.dp)
                        .testTag(exportTxtButtonTestTag())
                        .semantics(mergeDescendants = true) {
                            contentDescription = exportButtonDescription(ExportFormat.PLAIN_TEXT)
                        },
                ) {
                    Column(Modifier.fillMaxWidth()) {
                        Text(exportFormatOptionTitle(ExportFormat.PLAIN_TEXT), style = MaterialTheme.typography.titleSmall)
                        Text(
                            exportFormatOptionSubtitle(ExportFormat.PLAIN_TEXT),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                OutlinedButton(
                    onClick = onExportMarkdown,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 72.dp)
                        .testTag(exportMdButtonTestTag())
                        .semantics(mergeDescendants = true) {
                            contentDescription = exportButtonDescription(ExportFormat.MARKDOWN)
                        },
                ) {
                    Column(Modifier.fillMaxWidth()) {
                        Text(exportFormatOptionTitle(ExportFormat.MARKDOWN), style = MaterialTheme.typography.titleSmall)
                        Text(
                            exportFormatOptionSubtitle(ExportFormat.MARKDOWN),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        exportMessage?.let { message ->
            item { Text(message, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) }
        }
    }
}

internal fun exportButtonDescription(format: ExportFormat): String = when (format) {
    ExportFormat.PLAIN_TEXT -> "Exportar todas as notas em formato Texto simples .txt. Mais simples, abre em qualquer lugar."
    ExportFormat.MARKDOWN -> "Exportar todas as notas em formato Markdown .md. Preserva estrutura para aplicativos compatíveis."
}

internal fun importPreviewItemDescription(dateStr: String, snippet: String, isDuplicate: Boolean): String =
    "Nota de $dateStr: $snippet${if (isDuplicate) ". Nota repetida, não será importada." else ""}"

internal fun importBatchCardDescription(importedCount: Int, fileName: String?): String =
    "Lote com $importedCount notas importadas de ${fileName ?: "arquivo sem nome registrado"}"

internal fun deletedRowDescription(dateStr: String, countdown: String, contentSnippet: String): String {
    val countdownPart = if (countdown.isNotBlank()) "$countdown. " else ""
    return "Nota excluída de $dateStr. ${countdownPart}Conteúdo: ${contentSnippet.take(80)}"
}

internal fun deletedRowRecoverButtonDescription(): String = "Recuperar esta nota para o Arquivo"

internal fun deletedRowRecoverButtonText(): String = "Recuperar"

internal fun deletedRowPurgeButtonDescription(): String = "Excluir esta nota para sempre agora"

internal fun deletedRowPurgeButtonText(): String = "Excluir para sempre"

internal fun deletedSettingsPageTitle(): String = "Excluídos recentemente"

internal fun deletedSettingsPageSubtitle(): String =
    "Notas excluídas podem ser recuperadas por 30 dias. Depois desse prazo, são removidas automaticamente."

internal fun deletedSettingsPageEmptyText(): String = "Nenhuma nota excluída."

@Composable
internal fun DeletedSettingsPage(
    entries: List<Entry>,
    padding: PaddingValues,
    onRecover: (String) -> Unit,
    onPurge: (Entry) -> Unit,
    onBack: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(horizontal = FioSpace.s4, vertical = FioSpace.s5),
        verticalArrangement = Arrangement.spacedBy(FioSpace.s2),
    ) {
        item { SettingsHeader(deletedSettingsPageTitle(), onBack, "Voltar aos Ajustes") }
        item {
            Text(
                deletedSettingsPageSubtitle(),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(bottom = FioSpace.s3),
            )
        }
        if (entries.isEmpty()) {
            item { Text(deletedSettingsPageEmptyText(), color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        items(entries, key = { "deleted-${it.id}" }) { entry ->
            DeletedRow(
                entry = entry,
                onRecover = { onRecover(entry.id) },
                onPurge = { onPurge(entry) },
            )
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                thickness = 0.5.dp,
            )
        }
    }
}

@Composable
private fun SettingsHeader(title: String, onBack: () -> Unit, backDescription: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "← ",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .clickable(onClick = onBack)
                .heightIn(min = 48.dp)
                .widthIn(min = 48.dp)
                .padding(12.dp)
                .testTag("fio-settings-back-button")
                .semantics { contentDescription = backDescription },
        )
        Text(
            title,
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.semantics {
                heading()
                contentDescription = "Tela $title"
            },
        )
    }
}

@Composable
private fun SettingsNavigationRow(
    title: String,
    summary: String,
    @DrawableRes icon: Int,
    onClick: () -> Unit,
    testTag: String? = null,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clickable(
                role = Role.Button,
                onClickLabel = "Abrir $title",
                onClick = onClick,
            )
            .heightIn(min = 72.dp)
            .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(FioRadius.md))
            .semantics(mergeDescendants = true) { contentDescription = "$title. $summary" },
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(FioRadius.md),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = FioSpace.s3, vertical = FioSpace.s3),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.width(22.dp),
            )
            Spacer(Modifier.width(FioSpace.s3))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(
                    summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = FioSpace.s1),
                )
            }
            Spacer(Modifier.width(FioSpace.s2))
            Text("›", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        }
    }
}

internal fun appLockSummary(mode: AppLockMode): String = when (mode) {
    AppLockMode.OFF -> "O Fio não pede desbloqueio ao abrir."
    AppLockMode.IMMEDIATE -> "O Fio pede desbloqueio sempre que é aberto."
    AppLockMode.ONE_MINUTE -> "O Fio pede após 1 minuto fora do app."
    AppLockMode.FIVE_MINUTES -> "O Fio pede após 5 minutos fora do app."
}

private fun returnsSummary(state: ReturnConsentState): String = returnConsentSummary(state)

@Composable
private fun DeletedRow(entry: Entry, onRecover: () -> Unit, onPurge: () -> Unit) {
    val countdown = formatPurgeCountdown(entry)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("fio-deleted-row-${entry.id}")
            .padding(vertical = FioSpace.s3),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {
                    contentDescription = deletedRowDescription(displayDate(entry), countdown, entry.content)
                },
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    displayDate(entry),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (countdown.isNotEmpty()) {
                    Text(
                        text = countdown,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                    )
                }
            }
            Text(
                entry.content,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = FioSpace.s1),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(FioSpace.s2)) {
            TextButton(
                onClick = onRecover,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("fio-deleted-recover-${entry.id}")
                    .semantics { contentDescription = deletedRowRecoverButtonDescription() },
            ) { Text(deletedRowRecoverButtonText(), fontSize = 13.sp) }
            TextButton(
                onClick = onPurge,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("fio-deleted-purge-${entry.id}")
                    .semantics { contentDescription = deletedRowPurgeButtonDescription() },
            ) {
                Text(deletedRowPurgeButtonText(), fontSize = 13.sp, color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

internal fun formatPurgeCountdown(entry: Entry, now: Instant = Instant.now()): String {
    val purgeAfter = entry.purgeAfter ?: return ""
    val days = ChronoUnit.DAYS.between(now, purgeAfter).coerceAtLeast(0)
    val retentionText = when {
        days <= 0L -> "Exclusão definitiva hoje"
        days == 1L -> "Exclusão definitiva em 1 dia"
        else -> "Exclusão definitiva em $days dias"
    }
    return if (entry.expiresAt != null && entry.isExpired(now)) {
        "Nota efêmera expirada · $retentionText"
    } else {
        retentionText
    }
}


private fun quietHoursSentence(startMinute: Int, endMinute: Int): String =
    formatQuietHoursSentence(startMinute, endMinute)

internal fun displayImportDate(instant: java.time.Instant, zone: String): String {
    val zoneId = runCatching { ZoneId.of(zone) }.getOrDefault(ZoneId.of("UTC"))
    return DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM)
        .withLocale(Locale.forLanguageTag("pt-BR"))
        .format(instant.atZone(zoneId))
}

internal fun importIssueLabel(code: ImportIssueCode): String = when (code) {
    ImportIssueCode.FILE_TOO_LARGE -> "O arquivo ultrapassa 5 MiB."
    ImportIssueCode.TOO_MANY_LINES -> "O arquivo ultrapassa 20.000 linhas."
    ImportIssueCode.TOO_MANY_ENTRIES -> "O arquivo ultrapassa 2.000 entradas."
    ImportIssueCode.ENTRY_TOO_LARGE -> "Uma entrada ultrapassa 256 KiB."
    ImportIssueCode.MALFORMED_UTF8 -> "O arquivo não é UTF-8 válido."
    ImportIssueCode.UNSUPPORTED_CONTAINER -> "Arquivos compactados não são aceitos."
    ImportIssueCode.ACTIVE_CONTENT -> "Conteúdo HTML ou executável não é aceito."
    ImportIssueCode.CONTROL_CONTENT -> "O arquivo contém controles não suportados."
    ImportIssueCode.UNSUPPORTED_STRUCTURE -> "A estrutura de entradas não foi reconhecida."
    ImportIssueCode.MISSING_DATE -> "Uma entrada não possui data original explícita."
    ImportIssueCode.INVALID_DATE -> "Uma data original é inválida."
    ImportIssueCode.INVALID_SIZE -> "O tamanho declarado de uma entrada é inválido."
    ImportIssueCode.TIME_LIMIT -> "A leitura ultrapassou o limite de segurança."
}



// Returns screen — the engine's delivery contract (codex PR #1), adapted to the
// Verde-Sálvia design: Fraunces display date, quiet wording, primary close.
@Composable
private fun AppLockChoices(selected: AppLockMode, enabled: Boolean, onChoose: (AppLockMode) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(FioSpace.s1), modifier = Modifier.padding(top = FioSpace.s2)) {
        listOf(
            AppLockMode.OFF to appLockChoiceLabel(AppLockMode.OFF),
            AppLockMode.IMMEDIATE to appLockChoiceLabel(AppLockMode.IMMEDIATE),
            AppLockMode.ONE_MINUTE to appLockChoiceLabel(AppLockMode.ONE_MINUTE),
            AppLockMode.FIVE_MINUTES to appLockChoiceLabel(AppLockMode.FIVE_MINUTES),
        ).forEach { (mode, label) ->
            val isSelected = mode == selected
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("fio-app-lock-${mode.name.lowercase()}")
                    .clickable(
                        enabled = enabled && !isSelected,
                        role = Role.RadioButton,
                        onClickLabel = "Selecionar $label",
                    ) { onChoose(mode) }
                    .semantics(mergeDescendants = true) {
                        this.selected = isSelected
                        contentDescription = appLockChoiceContentDescription(label, isSelected)
                    }
                    .heightIn(min = 48.dp),
                shape = RoundedCornerShape(FioRadius.md),
                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surface,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = FioSpace.s3, vertical = FioSpace.s2),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(label, style = MaterialTheme.typography.bodyLarge)
                    if (isSelected) {
                        Spacer(Modifier.width(FioSpace.s2))
                        Text(
                            "— atual",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}

internal fun appLockChoiceContentDescription(label: String, isSelected: Boolean): String =
    "$label. ${if (isSelected) "Selecionado atualmente." else "Não selecionado."}"

internal fun appLockChoiceLabel(mode: AppLockMode): String = when (mode) {
    AppLockMode.OFF -> "Não pedir desbloqueio"
    AppLockMode.IMMEDIATE -> "Pedir sempre que abrir"
    AppLockMode.ONE_MINUTE -> "Pedir após 1 minuto fora"
    AppLockMode.FIVE_MINUTES -> "Pedir após 5 minutos fora"
}

internal fun deletedEntriesSummary(count: Int): String = when (count) {
    0 -> "Nenhuma nota esperando exclusão definitiva."
    1 -> "1 nota pode ser recuperada por até 30 dias."
    else -> "$count notas podem ser recuperadas por até 30 dias."
}

internal fun settingsPrivacyFooterNotice(m2Enabled: Boolean, m3Enabled: Boolean): String =
    buildString {
        append("Suas notas ficam neste aparelho. Não há conta, sincronização ou análise das suas palavras.")
        if (!m2Enabled || !m3Enabled) {
            append(" Nesta instalação, alguns recursos ainda não estão disponíveis.")
        }
    }

internal fun privacySettingsTitle(): String = "Proteção ao abrir"

internal fun privacySettingsSubtitle(): String =
    "Escolha quando o Fio deve pedir a impressão digital, o rosto ou o código configurado no seu Android."

internal fun privacySettingsExplanation(): String =
    "O conteúdo também fica oculto na tela de aplicativos recentes. Isso não substitui o bloqueio do próprio aparelho."

internal fun privacySettingsNoAuthNotice(): String =
    "Para ativar esta proteção, primeiro configure um bloqueio de tela no Android."

internal fun exportSettingsPageTitle(): String = "Exportar uma cópia"

internal fun exportSettingsPageExplanation(): String =
    "Crie um único arquivo com todas as suas notas, em ordem de data. Você poderá abrir esse arquivo sem o Fio."

internal fun exportSettingsPageSecurityWarning(): String =
    "A cópia ficará no local que você escolher e não terá a proteção do Fio. O conteúdo não é enviado para nós."

internal fun exportSettingsPageRecommendation(): String =
    "Se estiver em dúvida, escolha Texto (.txt)."

internal fun exportFormatOptionTitle(format: ExportFormat): String = when (format) {
    ExportFormat.PLAIN_TEXT -> "Texto (.txt)"
    ExportFormat.MARKDOWN -> "Markdown (.md)"
}

internal fun exportFormatOptionSubtitle(format: ExportFormat): String = when (format) {
    ExportFormat.PLAIN_TEXT -> "Mais simples. Abre em praticamente qualquer lugar."
    ExportFormat.MARKDOWN -> "Preserva melhor a estrutura para aplicativos compatíveis."
}

fun exportTxtButtonTestTag(): String = "fio-export-txt"
fun exportMdButtonTestTag(): String = "fio-export-md"
fun importSelectFileButtonTestTag(): String = "fio-import-select-file-button"
fun importCommitButtonTestTag(): String = "fio-import-commit-button"
fun importCancelButtonTestTag(): String = "fio-import-cancel-button"
fun importBatchCardTestTag(batchId: String): String = "fio-import-batch-$batchId"
fun importRollbackButtonTestTag(batchId: String): String = "fio-import-rollback-$batchId"

fun importSettingsPageTitle(): String = "Importar notas"
fun importSettingsPageExplanation(): String =
    "O arquivo precisa ter datas explícitas. Notas repetidas são identificadas e não são importadas novamente."
fun importSelectFileButtonText(isImporting: Boolean): String =
    if (isImporting) "Preparando prévia…" else "Escolher arquivo"
fun importSelectFileButtonDescription(isImporting: Boolean): String =
    if (isImporting) "Preparando prévia da importação…" else "Escolher arquivo TXT ou Markdown para importar"
fun importCommitButtonText(importableCount: Int): String = "Importar $importableCount"
fun importCommitButtonDescription(importableCount: Int): String = "Confirmar importação de $importableCount novas notas"
fun importCancelButtonDescription(): String = "Cancelar prévia da importação"
fun importPreviewSummaryText(importableCount: Int, duplicateCount: Int, issueCount: Int): String =
    "Prévia: $importableCount novas, $duplicateCount repetidas, $issueCount com problema."
fun importBatchCountSummary(importedCount: Int): String = "$importedCount notas importadas"
fun importRollbackButtonText(isImporting: Boolean): String =
    if (isImporting) "Desfazendo…" else "Desfazer esta importação"
fun importRollbackButtonDescription(importedCount: Int): String =
    "Desfazer importação de $importedCount notas"


@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = FioSpace.s2).semantics { heading() })
}

@Composable
internal fun ReturnsConsentDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        modifier = Modifier.testTag("fio-confirm-returns-dialog"),
        onDismissRequest = onDismiss,
        title = {
            Text(
                returnsConsentDialogTitle(),
                modifier = Modifier.semantics { heading() },
            )
        },
        text = {
            Text(returnsConsentDialogExplanation())
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("fio-confirm-returns-confirm")
                    .semantics { contentDescription = returnsConsentConfirmDescription() },
            ) { Text("Ativar") }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("fio-confirm-returns-dismiss")
                    .semantics { contentDescription = returnsConsentDismissDescription() },
            ) { Text("Agora não") }
        },
    )
}

@Composable
internal fun PermanentDeleteDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        modifier = Modifier.testTag("fio-permanent-delete-dialog"),
        onDismissRequest = onDismiss,
        title = {
            Text(
                permanentDeleteDialogTitle(),
                modifier = Modifier.semantics { heading() },
            )
        },
        text = {
            Text(permanentDeleteDialogExplanation())
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("fio-permanent-delete-confirm")
                    .semantics { contentDescription = permanentDeleteConfirmDescription() },
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) { Text("Excluir permanentemente") }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("fio-permanent-delete-dismiss")
                    .semantics { contentDescription = permanentDeleteDismissDescription() },
            ) { Text("Cancelar") }
        },
    )
}

@Composable
internal fun RollbackImportDialog(
    isImporting: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        modifier = Modifier.testTag("fio-rollback-dialog"),
        onDismissRequest = { if (!isImporting) onDismiss() },
        title = {
            Text(
                rollbackImportDialogTitle(),
                modifier = Modifier.semantics { heading() },
            )
        },
        text = { Text(rollbackImportDialogExplanation()) },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                enabled = !isImporting,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("fio-rollback-confirm")
                    .semantics { contentDescription = rollbackBatchConfirmDescription(isImporting) },
            ) { Text(if (isImporting) "Desfazendo…" else "Desfazer importação") }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isImporting,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("fio-rollback-dismiss")
                    .semantics { contentDescription = rollbackBatchDismissDescription() },
            ) { Text("Cancelar") }
        },
    )
}

