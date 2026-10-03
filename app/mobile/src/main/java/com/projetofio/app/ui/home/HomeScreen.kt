package com.projetofio.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Image
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api

import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.annotation.DrawableRes
import com.projetofio.app.domain.ReturnConsentState
import com.projetofio.app.domain.ReturnPolicy
import com.projetofio.app.R
import com.projetofio.app.ui.theme.FioRadius
import com.projetofio.app.ui.theme.FioSpace
import com.projetofio.app.ui.theme.FioThemeContext
import com.projetofio.app.ui.theme.cosmic.CosmicOrnament
import com.projetofio.app.ui.theme.cosmic.CosmicOrnament as CosmicOrnamentType
import androidx.compose.foundation.layout.offset
import com.projetofio.app.ui.theme.CosmicGoldBorder
import com.projetofio.app.ui.theme.CosmicGoldGlow
import com.projetofio.app.ui.theme.CosmicGoldSoft
import com.projetofio.app.ui.theme.CosmicOnBackground
import com.projetofio.app.ui.theme.CosmicOnSurfaceVariant
import com.projetofio.app.ui.theme.CosmicOutlineVariant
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
import com.projetofio.app.ui.theme.sereno.*
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

// ReturnPolicy lives in com.projetofio.app.domain.ReturnPolicy (FIO-P19 A1).
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HomeScreen(
    state: FioUiState,
    viewModel: FioViewModel,
    padding: PaddingValues,
    onOpenSettings: () -> Unit,
) {
    HomeScreenContent(
        state = state,
        padding = padding,
        onDraftChanged = viewModel::onDraftChanged,
        onSaveEntry = { policy, lockedUntil, expiresAt ->
            viewModel.saveEntry(policy, lockedUntil, expiresAt)
        },
        onOpenSettings = onOpenSettings,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HomeScreenContent(
    state: FioUiState,
    padding: PaddingValues,
    onDraftChanged: (String) -> Unit,
    onSaveEntry: (policy: ReturnPolicy, lockedUntil: Instant?, expiresAt: Instant?) -> Unit,
    onOpenSettings: () -> Unit = {},
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val largeText = LocalDensity.current.fontScale >= 1.2f
    var timeSheet by remember { mutableStateOf(false) }
    var dateSheet by remember { mutableStateOf(false) }
    var policy by remember { mutableStateOf<ReturnPolicy>(ReturnPolicy.Someday) }
    val cosmic = FioThemeContext.current.isCosmic

    // First-capsule copy (ADR-044): the single extended confirmation appears
    // only for the very first save of the life of this installation.
    val saveCopy = resolveSaveConfirmationCopy(
        returnConsentState = state.settings.returnConsentState,
        entryCount = state.entries.size,
        savedNotice = state.savedNotice,
    )

    val screenModifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .padding(horizontal = FioSpace.s5, vertical = FioSpace.s5)
            .let { base ->
                if (largeText) base.verticalScroll(rememberScrollState()) else base
            }
    Box(modifier = Modifier.fillMaxSize()) {
        if (cosmic) {
            Image(
                painter = painterResource(R.drawable.cosmic_home_nebula),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(.25f),
            )
            Image(
                painter = painterResource(R.drawable.cosmic_home_constellations),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 6.dp, end = 2.dp)
                    .width(220.dp)
                    .height(180.dp)
                    .alpha(.18f),
            )
            CosmicOrnament(
                ornament = CosmicOrnamentType.ASTROLABE,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = (-28).dp, y = 140.dp)
                    .width(135.dp)
                    .height(135.dp),
                opacity = .18f,
            )
            CosmicOrnament(
                ornament = CosmicOrnamentType.OBSERVATORY,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(bottom = 50.dp)
                    .offset(x = (-18).dp)
                    .width(130.dp)
                    .height(130.dp),
                opacity = .20f,
            )
            CosmicOrnament(
                ornament = CosmicOrnamentType.PYRAMID,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 50.dp)
                    .offset(x = 22.dp)
                    .width(150.dp)
                    .height(150.dp),
                opacity = .22f,
            )
        }
        Column(modifier = screenModifier) {
        // Top row: writing keeps the strongest brand treatment
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                if (!cosmic) {
                    com.projetofio.app.ui.theme.sereno.SerenoCompassAstrolabe(
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                }
                Text(
                    text = "Fio",
                    style = MaterialTheme.typography.displayLarge,
                    color = if (cosmic) MaterialTheme.colorScheme.primary else SerenoPaperCream,
                    modifier = Modifier.semantics {
                        heading()
                        contentDescription = "Tela Início"
                    },
                )
                if (cosmic) {
                    Text(
                        text = "SEUS PENSAMENTOS. GUARDADOS NO TEMPO.",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 1.6.sp,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Medium,
                        ),
                        color = CosmicGoldSoft.copy(alpha = 0.88f),
                        modifier = Modifier.padding(top = 2.dp),
                    )
                } else {
                    Text(
                        text = "Escreva agora. Guarde no tempo.\nSuas palavras, no momento certo.",
                        style = MaterialTheme.typography.labelSmall.copy(
                            lineHeight = 16.sp,
                        ),
                        color = SerenoMutedSage,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
        }

        Spacer(Modifier.height(FioSpace.s5))


        // The prompt — small, calm, in the body scale.
        Text(
            text = "O que está passando pela sua cabeça hoje?",
            style = MaterialTheme.typography.titleSmall,
            color = if (cosmic) CosmicOnSurfaceVariant else SerenoPaperCreamDim,
        )
        Spacer(Modifier.height(FioSpace.s4))

        // Paper within paper: smoked mirrored glass in cosmic mode, fibrated paper in sereno
        val interactionSource = remember { MutableInteractionSource() }
        val editorModifier = if (largeText) {
            Modifier.fillMaxWidth().heightIn(min = 280.dp)
        } else {
            Modifier.fillMaxWidth().weight(1f)
        }
        Surface(
            modifier = editorModifier
                .border(
                    BorderStroke(
                        1.dp,
                        if (cosmic) {
                            Brush.linearGradient(
                                listOf(
                                    CosmicGoldBorder.copy(alpha = 0.90f),
                                    CosmicOutlineVariant.copy(alpha = 0.35f),
                                    CosmicGoldBorder.copy(alpha = 0.70f),
                                ),
                            )
                        } else {
                            SolidColor(SerenoOxidizedGoldBorder.copy(alpha = 0.75f))
                        },
                    ),
                    RoundedCornerShape(16.dp),
                ),
            color = if (cosmic) Color.Transparent else SerenoPaperCream,
            shape = RoundedCornerShape(16.dp),
            shadowElevation = if (cosmic) 4.dp else 3.dp,
        ) {
            Box(
                modifier = if (cosmic) {
                    Modifier
                        .fillMaxSize()
                        .background(
                            brush = Brush.verticalGradient(
                                listOf(
                                    Color(0x800D282B),
                                    Color(0xB3071D20),
                                ),
                            ),
                        )
                } else {
                    Modifier
                        .fillMaxSize()
                        .serenoPaperBackground(shapeRadius = 16.dp, showLines = true)
                },
            ) {
                BasicTextField(
                    value = state.draftText,
                    onValueChange = onDraftChanged,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = if (cosmic) MaterialTheme.colorScheme.onBackground else SerenoTobaccoBrownDark,
                    ),
                    cursorBrush = SolidColor(if (cosmic) MaterialTheme.colorScheme.primary else SerenoAmberDim),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(FioSpace.s4)
                        .testTag("fio-home-input")
                        .semantics(mergeDescendants = true) {
                            contentDescription = "Área de escrita"
                        },
                    decorationBox = { inner ->
                        Box {
                            if (state.draftText.isEmpty()) {
                                Text(
                                    if (cosmic) "Escreva quando quiser." else "Escreva sua mensagem...\nO que você deseja guardar para o futuro?",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (cosmic) CosmicOnSurfaceVariant.copy(alpha = 0.55f) else SerenoTobaccoBrown.copy(alpha = 0.50f),
                                )
                            }
                            inner()
                        }
                    },
                )
            }
        }

        val policyLabel = formatReturnPolicyLabel(policy)
        var lockedUntil by remember { mutableStateOf<Instant?>(null) }
        var expiresAt by remember { mutableStateOf<Instant?>(null) }
        var showLockSheet by remember { mutableStateOf(false) }
        var showEphemeralSheet by remember { mutableStateOf(false) }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = FioSpace.s3)
                .heightIn(min = 48.dp)
                .clickable(
                    onClick = { timeSheet = true },
                    onClickLabel = "Escolher quando esta lembrança pode voltar",
                    role = Role.Button,
                )
                .background(
                    if (cosmic) {
                        Brush.horizontalGradient(
                            listOf(
                                Color(0x8C0D282B),
                                Color(0x990A2225),
                            ),
                        )
                    } else {
                        SolidColor(SerenoOliveDarkDeep.copy(alpha = 0.88f))
                    },
                    RoundedCornerShape(14.dp),
                )
                .border(
                    BorderStroke(
                        1.dp,
                        if (cosmic) {
                            Brush.horizontalGradient(
                                listOf(
                                    CosmicGoldBorder.copy(alpha = 0.85f),
                                    CosmicOutlineVariant.copy(alpha = 0.35f),
                                    CosmicGoldBorder.copy(alpha = 0.75f),
                                ),
                            )
                        } else {
                            SolidColor(SerenoOxidizedGoldBorder.copy(alpha = 0.55f))
                        },
                    ),
                    RoundedCornerShape(14.dp),
                )
                .testTag("fio-return-policy")
                .semantics {
                    role = Role.Button
                    contentDescription = "Quando pode voltar: $policyLabel. Toque para alterar."
                }
                .padding(horizontal = FioSpace.s3, vertical = FioSpace.s2),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (cosmic) {
                Icon(
                    painter = painterResource(R.drawable.ic_time_return),
                    contentDescription = null,
                    tint = CosmicGoldSoft,
                    modifier = Modifier.height(18.dp).width(18.dp),
                )
            } else {
                com.projetofio.app.ui.theme.sereno.SerenoIconTime(
                    size = 18.dp,
                    tint = SerenoOxidizedGold,
                )
            }
            Spacer(Modifier.width(FioSpace.s2))
            Text(
                text = "Pode voltar · $policyLabel",
                style = MaterialTheme.typography.labelLarge,
                color = if (cosmic) CosmicOnBackground else SerenoPaperCream,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "›",
                style = MaterialTheme.typography.titleMedium,
                color = if (cosmic) CosmicGoldSoft else SerenoOxidizedGold,
            )
        }

        // Secondary controls: Lock and Ephemeral
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = FioSpace.s2),
            horizontalArrangement = Arrangement.spacedBy(FioSpace.s2),
        ) {
            // Pill Chip for Lock
            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clickable(
                        onClick = { showLockSheet = true },
                        onClickLabel = "Lacrar nota no tempo",
                        role = Role.Button,
                    )
                    .background(
                        if (cosmic) {
                            Brush.verticalGradient(
                                listOf(
                                    if (lockedUntil != null) Color(0xB31C3838) else Color(0x800D282B),
                                    if (lockedUntil != null) Color(0xCC0E2528) else Color(0x99071D20),
                                ),
                            )
                        } else {
                            SolidColor(if (lockedUntil != null) SerenoAmberDim.copy(alpha = 0.25f) else SerenoOliveDarkDeep.copy(alpha = 0.88f))
                        },
                        shape = RoundedCornerShape(14.dp),
                    )
                    .border(
                        BorderStroke(
                            1.dp,
                            if (cosmic) {
                                if (lockedUntil != null) CosmicGoldSoft else CosmicGoldBorder.copy(alpha = 0.65f)
                            } else {
                                if (lockedUntil != null) SerenoAmberDim else SerenoOxidizedGoldBorder.copy(alpha = 0.50f)
                            },
                        ),
                        shape = RoundedCornerShape(14.dp),
                    )
                    .testTag("fio-lock-trigger")
                    .semantics {
                        role = Role.Button
                        contentDescription = if (lockedUntil != null) "Nota lacrada no tempo. Toque para alterar ou remover." else "Lacrar nota no tempo"
                    }
                    .padding(horizontal = FioSpace.s3, vertical = FioSpace.s2),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Text(
                    if (lockedUntil != null) "🔒 Lacrada no tempo" else "🔒 Lacrar...",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (cosmic) CosmicOnBackground else SerenoPaperCream,
                )
            }

            // Pill Chip for Ephemeral
            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clickable(
                        onClick = { showEphemeralSheet = true },
                        onClickLabel = "Definir tempo de validade da nota",
                        role = Role.Button,
                    )
                    .background(
                        if (cosmic) {
                            Brush.verticalGradient(
                                listOf(
                                    if (expiresAt != null) Color(0xB31C3838) else Color(0x800D282B),
                                    if (expiresAt != null) Color(0xCC0E2528) else Color(0x99071D20),
                                ),
                            )
                        } else {
                            SolidColor(if (expiresAt != null) SerenoAmberDim.copy(alpha = 0.25f) else SerenoOliveDarkDeep.copy(alpha = 0.88f))
                        },
                        shape = RoundedCornerShape(14.dp),
                    )
                    .border(
                        BorderStroke(
                            1.dp,
                            if (cosmic) {
                                if (expiresAt != null) CosmicGoldSoft else CosmicGoldBorder.copy(alpha = 0.65f)
                            } else {
                                if (expiresAt != null) SerenoAmberDim else SerenoOxidizedGoldBorder.copy(alpha = 0.50f)
                            },
                        ),
                        shape = RoundedCornerShape(14.dp),
                    )
                    .testTag("fio-ephemeral-trigger")
                    .semantics {
                        role = Role.Button
                        contentDescription = if (expiresAt != null) "Nota efêmera ativa. Toque para alterar ou tornar permanente." else "Definir validade efêmera da nota"
                    }
                    .padding(horizontal = FioSpace.s3, vertical = FioSpace.s2),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Text(
                    if (expiresAt != null) "⏳ Nota efêmera" else "⏳ Validade...",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (cosmic) CosmicOnBackground else SerenoPaperCream,
                )
            }
        }

        // Error pill (terracotta, discreet, with icon) — replaces the
        // full-width red text block for recoverable errors.
        state.recoverableError?.let {
            Row(
                modifier = Modifier
                    .background(
                        MaterialTheme.colorScheme.errorContainer,
                        RoundedCornerShape(FioRadius.md),
                    )
                    .padding(horizontal = FioSpace.s3, vertical = FioSpace.s2)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_error),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.height(16.dp).width(16.dp),
                )
                Spacer(Modifier.width(FioSpace.s2))
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
            }
            Spacer(Modifier.height(FioSpace.s3))
        }

        // Primary action — the tallest, warmest touch target in the app.
        val pressed by interactionSource.collectIsPressedAsState()
        val isEnabled = state.draftText.isNotBlank() && !state.saving
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = FioSpace.s4),
            contentAlignment = Alignment.Center,
        ) {
            Button(
                onClick = {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                    onSaveEntry(policy, lockedUntil, expiresAt)
                    lockedUntil = null
                    expiresAt = null
                },
                enabled = isEnabled,
                interactionSource = interactionSource,
                shape = RoundedCornerShape(32.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (cosmic) {
                        if (isEnabled) Color(0xD91E4447) else Color(0x660B2023)
                    } else {
                        if (isEnabled) SerenoAmberDim else SerenoOliveDarkDeep.copy(alpha = 0.6f)
                    },
                    contentColor = if (cosmic) {
                        if (isEnabled) CosmicGoldSoft else CosmicOnSurfaceVariant.copy(alpha = 0.50f)
                    } else {
                        if (isEnabled) SerenoEspressoDeep else SerenoSmokeGrey
                    },
                    disabledContainerColor = if (cosmic) Color(0x660B2023) else SerenoOliveDarkDeep.copy(alpha = 0.5f),
                    disabledContentColor = if (cosmic) CosmicOnSurfaceVariant.copy(alpha = 0.50f) else SerenoSmokeGrey.copy(alpha = 0.60f),
                ),
                border = if (cosmic) {
                    if (isEnabled) {
                        BorderStroke(
                            1.2.dp,
                            Brush.horizontalGradient(
                                listOf(
                                    CosmicGoldBorder,
                                    CosmicGoldSoft,
                                    CosmicGoldBorder,
                                ),
                            ),
                        )
                    } else {
                        BorderStroke(1.dp, CosmicGoldBorder.copy(alpha = 0.38f))
                    }
                } else {
                    if (isEnabled) {
                        BorderStroke(1.2.dp, SerenoOxidizedGoldBorder)
                    } else {
                        BorderStroke(1.dp, SerenoOliveDarkDeep)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("fio-home-save-button")
                    .semantics { contentDescription = "Guardar lembrança" },
            ) {
                Text(
                    if (state.saving) "Guardando…" else "Guardar",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                        letterSpacing = 1.2.sp,
                    ),
                    color = if (cosmic) {
                        if (isEnabled) CosmicGoldSoft else CosmicOnSurfaceVariant.copy(alpha = 0.50f)
                    } else {
                        if (isEnabled) SerenoEspressoDeep else SerenoSmokeGrey
                    },
                )
            }
        }


        if (showLockSheet) {
            HomeLockDialog(
                current = lockedUntil,
                expiresAt = expiresAt,
                onDismiss = { showLockSheet = false },
                onSelect = { instant ->
                    lockedUntil = instant
                    showLockSheet = false
                },
            )
        }

        if (showEphemeralSheet) {
            HomeEphemeralDialog(
                current = expiresAt,
                lockedUntil = lockedUntil,
                onDismiss = { showEphemeralSheet = false },
                onSelect = { instant ->
                    expiresAt = instant
                    showEphemeralSheet = false
                },
            )
        }

        }
    }

    // Floating "Guardado." feedback (ADR-014: immediate, restrained, gone in 1.5s)
    AnimatedVisibility(
        visible = state.savedNotice,
        enter = fadeIn(),
        exit = fadeOut(),
    ) {
        if (cosmic) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.65f))
                    .padding(FioSpace.s5)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                            RoundedCornerShape(FioRadius.lg),
                        )
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(FioRadius.lg))
                        .padding(horizontal = FioSpace.s5, vertical = FioSpace.s6),
                ) {
                    Box(modifier = Modifier.height(130.dp).width(130.dp)) {
                        CosmicOrnament(CosmicOrnamentType.MANDALA, opacity = 0.70f)
                    }
                    Spacer(Modifier.height(FioSpace.s4))
                    Text(
                        "Guardado",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.height(FioSpace.s2))
                    Text(
                        "Seu pensamento foi guardado no tempo com cuidado.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 88.dp)
                    .background(
                        MaterialTheme.colorScheme.surface,
                        RoundedCornerShape(FioRadius.full),
                    )
                    .padding(horizontal = FioSpace.s4, vertical = FioSpace.s2)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                contentAlignment = Alignment.Center,
            ) {
                Text(saveCopy, style = MaterialTheme.typography.labelMedium)
            }
        }
    }


    // Temporal picker sheet (ADR-043)
    if (timeSheet) {
        ModalBottomSheet(
            modifier = Modifier.testTag("fio-time-sheet"),
            onDismissRequest = { timeSheet = false },
            shape = RoundedCornerShape(topStart = FioRadius.lg, topEnd = FioRadius.lg),
            containerColor = if (cosmic) Color.Transparent else MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ) {
            HomeTimeSheetContent(
                policy = policy,
                onSelectPolicy = { selectedPolicy ->
                    policy = selectedPolicy
                    timeSheet = false
                },
                onOpenDatePicker = {
                    timeSheet = false
                    dateSheet = true
                },
            )
        }
    }

    // Date picker dialog (anchored request)
    if (dateSheet) {
        HomeDatePickerDialog(
            initialDate = (policy as? ReturnPolicy.OnDate)?.date ?: LocalDate.now(),
            onDismiss = { dateSheet = false },
            onConfirm = { chosenDate ->
                policy = ReturnPolicy.OnDate(chosenDate)
                dateSheet = false
            },
        )
    }
}

@Composable
internal fun HomeTimeSheetContent(
    policy: ReturnPolicy,
    onSelectPolicy: (ReturnPolicy) -> Unit,
    onOpenDatePicker: () -> Unit,
) {
    val cosmic = FioThemeContext.current.isCosmic
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (cosmic) Brush.verticalGradient(listOf(
                    MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = .94f),
                    MaterialTheme.colorScheme.surface.copy(alpha = .90f),
                )) else Brush.verticalGradient(listOf(MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.surface)),
                RoundedCornerShape(topStart = FioRadius.lg, topEnd = FioRadius.lg),
            )
            .border(1.dp, if (cosmic) MaterialTheme.colorScheme.outline else Color.Transparent, RoundedCornerShape(topStart = FioRadius.lg, topEnd = FioRadius.lg)),
    ) {
        CosmicOrnament(
            ornament = CosmicOrnamentType.ASTROLABE,
            modifier = Modifier.align(Alignment.TopEnd).padding(top = 4.dp, end = 10.dp).width(126.dp).height(126.dp),
            opacity = .10f,
        )
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = FioSpace.s4, vertical = FioSpace.s5).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(FioSpace.s2),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .semantics { heading() }
                    .testTag("fio-time-sheet-title"),
            ) {
                Icon(painterResource(R.drawable.ic_time_return), null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.height(20.dp).width(20.dp))
                Spacer(Modifier.width(FioSpace.s2))
                Text("Quando isso pode voltar?", style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(FioSpace.s2))
            TimeOption(
                label = "Algum dia",
                icon = R.drawable.ic_infinity,
                selected = policy is ReturnPolicy.Someday,
                testTag = "fio-time-option-someday",
            ) {
                onSelectPolicy(ReturnPolicy.Someday)
            }
            // FIO-P19 A1: labels changed from "Daqui a" to "A partir de" to reflect the
            // 7-day window semantics (opportunity, not exact delivery).
            TimeOption(
                label = "A partir de 1 semana",
                sublabel = timeOptionWindowExplanation(),
                icon = R.drawable.ic_calendar_span,
                selected = (policy as? ReturnPolicy.InPeriod)?.days == 7,
                testTag = "fio-time-option-7d",
            ) { onSelectPolicy(ReturnPolicy.InPeriod(7)) }
            TimeOption(
                label = "A partir de 1 mês",
                sublabel = timeOptionWindowExplanation(),
                icon = R.drawable.ic_calendar_span,
                selected = (policy as? ReturnPolicy.InPeriod)?.days == 30,
                testTag = "fio-time-option-30d",
            ) { onSelectPolicy(ReturnPolicy.InPeriod(30)) }
            TimeOption(
                label = "A partir de 3 meses",
                sublabel = timeOptionWindowExplanation(),
                icon = R.drawable.ic_calendar_span,
                selected = (policy as? ReturnPolicy.InPeriod)?.days == 90,
                testTag = "fio-time-option-90d",
            ) { onSelectPolicy(ReturnPolicy.InPeriod(90)) }
            TimeOption(
                label = "A partir de 1 ano",
                sublabel = timeOptionWindowExplanation(),
                icon = R.drawable.ic_calendar_span,
                selected = (policy as? ReturnPolicy.InPeriod)?.days == 365,
                testTag = "fio-time-option-365d",
            ) { onSelectPolicy(ReturnPolicy.InPeriod(365)) }
            TimeOption(
                label = "Escolher uma data",
                sublabel = timeOptionDateWindowExplanation(),
                icon = R.drawable.ic_calendar_date,
                selected = policy is ReturnPolicy.OnDate,
                testTag = "fio-time-option-custom-date",
            ) { onOpenDatePicker() }
            TimeOption(
                label = "Nunca",
                icon = R.drawable.ic_never,
                selected = policy is ReturnPolicy.Never,
                testTag = "fio-time-option-never",
            ) {
                onSelectPolicy(ReturnPolicy.Never)
            }
            Spacer(Modifier.height(FioSpace.s2))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HomeDatePickerDialog(
    initialDate: LocalDate,
    onDismiss: () -> Unit,
    onConfirm: (LocalDate) -> Unit,
) {
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = datePickerMillis(initialDate),
    )
    DatePickerDialog(
        modifier = Modifier.testTag("fio-date-picker-dialog"),
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        onConfirm(datePickerDate(millis))
                    }
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("fio-date-picker-confirm")
                    .semantics { contentDescription = timePickerConfirmButtonDescription() },
            ) { Text("Escolher") }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("fio-date-picker-cancel")
                    .semantics { contentDescription = timePickerCancelButtonDescription() },
            ) { Text("Cancelar") }
        },
    ) {
        Column {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(horizontal = FioSpace.s5, vertical = FioSpace.s4),
            ) {
                Text(
                    "Escolher uma data",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.semantics { heading() },
                )
                val selected = datePickerState.selectedDateMillis?.let { millis ->
                    datePickerDate(millis)
                }
                Text(
                    selected?.format(Formatter.ptDate) ?: "Escolha um dia",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .padding(top = FioSpace.s1)
                        .testTag("fio-date-picker-headline"),
                )
            }
            DatePicker(
                state = datePickerState,
                showModeToggle = false,
                title = null,
                headline = null,
                colors = DatePickerDefaults.colors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    titleContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    headlineContentColor = MaterialTheme.colorScheme.onSurface,
                    selectedDayContainerColor = MaterialTheme.colorScheme.primary,
                    selectedDayContentColor = MaterialTheme.colorScheme.onPrimary,
                    todayContentColor = MaterialTheme.colorScheme.primary,
                    todayDateBorderColor = MaterialTheme.colorScheme.primary,
                ),
            )
        }
    }
}


@Composable
internal fun TimeOption(
    label: String,
    @DrawableRes icon: Int,
    selected: Boolean,
    sublabel: String? = null,
    testTag: String? = null,
    onClick: () -> Unit,
) {
    val cosmic = FioThemeContext.current.isCosmic
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .heightIn(min = 54.dp)
            .semantics {
                role = Role.RadioButton
                this.selected = selected
                contentDescription = timeOptionDescription(label, sublabel, selected)
            }
            .clickable(
                role = Role.RadioButton,
                onClickLabel = timeOptionClickLabel(label),
                onClick = onClick,
            ),
        shape = RoundedCornerShape(FioRadius.md),
        color = when {
            cosmic && selected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = .50f)
            cosmic -> MaterialTheme.colorScheme.surface.copy(alpha = .42f)
            selected -> MaterialTheme.colorScheme.primaryContainer
            else -> MaterialTheme.colorScheme.surface
        },
        border = if (cosmic) BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.outlineVariant) else null,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = FioSpace.s3, vertical = FioSpace.s2),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.height(20.dp).width(20.dp),
            )
            Spacer(Modifier.width(FioSpace.s3))
            Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.bodyLarge)
                // FIO-P19 A1: window explanation shown only for scheduled options.
                if (sublabel != null) {
                    Text(
                        sublabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                    )
                }
            }
            if (selected) {
                Icon(
                    painter = painterResource(R.drawable.ic_check),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.height(18.dp).width(18.dp),
                )
            }
        }
    }
}

internal fun timeOptionDescription(label: String, sublabel: String?, selected: Boolean): String {
    val base = if (sublabel.isNullOrBlank()) {
        "Definir retorno: $label"
    } else {
        "Definir retorno: $label. $sublabel"
    }
    return if (selected) "$base. Selecionado" else base
}

internal fun timeOptionWindowExplanation(): String = "Durante os 7 dias seguintes, esta nota pode voltar."

internal fun timeOptionDateWindowExplanation(): String = "Durante os 7 dias a partir da data, esta nota pode voltar."

internal fun timeOptionClickLabel(label: String): String = "Definir retorno para $label"

internal fun timePickerConfirmButtonDescription(): String = "Confirmar data escolhida"

internal fun timePickerCancelButtonDescription(): String = "Cancelar escolha de data"


// FIO-P19 A1: labels reflect delivery-window semantics ("A partir de") instead of exact dates.
internal fun returnPolicyLabel(days: Int): String = when (days) {
    7 -> "A partir de 1 semana"
    30 -> "A partir de 1 mês"
    90 -> "A partir de 3 meses"
    365 -> "A partir de 1 ano"
    else -> "A partir de $days dias"
}

internal fun formatReturnPolicyLabel(
    policy: ReturnPolicy,
    dateFormatter: java.time.format.DateTimeFormatter = Formatter.ptDate,
): String = when (policy) {
    ReturnPolicy.Someday -> "Algum dia"
    is ReturnPolicy.InPeriod -> returnPolicyLabel(policy.days)
    is ReturnPolicy.OnDate -> policy.date.format(dateFormatter)
    ReturnPolicy.Never -> "Nunca"
}

/**
 * Material DatePicker represents calendar dates as midnight UTC. Keeping the
 * conversion in that calendar domain prevents the header, selected cell and
 * confirmed value from drifting with the device time zone.
 */
internal fun datePickerMillis(date: LocalDate): Long =
    date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

internal fun datePickerDate(millis: Long): LocalDate =
    Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()

@Composable
internal fun HomeLockDialog(
    current: Instant?,
    expiresAt: Instant? = null,
    onDismiss: () -> Unit,
    onSelect: (Instant?) -> Unit,
) {
    TemporalLockDialog(
        current = current,
        expiresAt = expiresAt,
        onDismiss = onDismiss,
        onSelect = onSelect,
    )
}


@Composable
internal fun HomeEphemeralDialog(
    current: Instant?,
    lockedUntil: Instant? = null,
    onDismiss: () -> Unit,
    onSelect: (Instant?) -> Unit,
    zoneId: java.time.ZoneId = java.time.ZoneId.systemDefault(),
    today: LocalDate = LocalDate.now(zoneId),
) {
    var daysAhead by remember { mutableStateOf(7L) }
    val chosenDate = today.plusDays(daysAhead)
    val formatter = java.time.format.DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", java.util.Locale.forLanguageTag("pt-BR"))
    val instant = calculateEphemeralExpirationInstant(today, daysAhead, zoneId)
    val isAfterLock = validateEphemeralAgainstTemporalLock(instant, lockedUntil)

    AlertDialog(
        modifier = Modifier.testTag("fio-ephemeral-dialog"),
        onDismissRequest = onDismiss,
        title = {
            Text(
                "Nota efêmera",
                modifier = Modifier.semantics { heading() },
            )
        },
        text = {
            Column {
                Text(
                    text = "Notas efêmeras são pensamentos com prazo. Após expirarem, são movidas com segurança para os Excluídos recentemente (onde ficam por 30 dias para recuperação).",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(FioSpace.s4))
                Text(
                    text = "Tempo de permanência:",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.height(FioSpace.s2))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    listOf(
                        Triple(2L, "2 dias", ephemeralPresetDescription("2 dias")),
                        Triple(7L, "1 sem", ephemeralPresetDescription("1 semana")),
                        Triple(30L, "1 mês", ephemeralPresetDescription("1 mês")),
                    ).forEach { (days, label, description) ->
                        androidx.compose.material3.FilterChip(
                            selected = daysAhead == days,
                            onClick = { daysAhead = days },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("fio-ephemeral-chip-$days")
                                .semantics {
                                    contentDescription = description
                                },
                        )
                    }
                }
                Spacer(Modifier.height(FioSpace.s3))
                Text(
                    text = "Expira em: ${chosenDate.format(formatter)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier
                        .testTag("fio-ephemeral-summary-text")
                        .semantics {
                            contentDescription = "Nota expirará em: ${chosenDate.format(formatter)}"
                        },
                )
                if (!isAfterLock) {
                    Spacer(Modifier.height(FioSpace.s2))
                    Text(
                        text = "A validade da nota deve ser posterior ao término do lacre temporal.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.testTag("fio-ephemeral-error-notice"),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSelect(instant)
                },
                enabled = isAfterLock,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("fio-ephemeral-confirm-button")
                    .semantics {
                        contentDescription = ephemeralConfirmDescription(chosenDate.format(formatter))
                    },
            ) {
                Text("Confirmar validade")
            }
        },
        dismissButton = {
            Row {
                if (current != null) {
                    TextButton(
                        onClick = { onSelect(null) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("fio-ephemeral-remove-button")
                            .semantics { contentDescription = ephemeralRemoveDescription() },
                    ) { Text("Tornar permanente") }
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("fio-ephemeral-cancel-button")
                        .semantics { contentDescription = ephemeralCancelDescription() },
                ) { Text("Cancelar") }
            }
        },
    )
}

internal fun calculateEphemeralExpirationInstant(
    today: LocalDate,
    daysAhead: Long,
    zoneId: java.time.ZoneId = java.time.ZoneId.systemDefault(),
): Instant = today.plusDays(daysAhead).atStartOfDay(zoneId).toInstant()

/**
 * Validates cross-constraint: ephemeral expiration must occur AFTER the temporal unlock instant.
 */
internal fun validateEphemeralAgainstTemporalLock(expirationInstant: Instant, lockedUntil: Instant?): Boolean =
    lockedUntil == null || expirationInstant.isAfter(lockedUntil)



// ===========================================================================
// FIND — deliberate retrieval has its own quiet surface. It never shares the
// chronological Archive list and never affects Returns.
// ===========================================================================

/**
 * Resolves save confirmation copy per ADR-044 (First Capsule onboarding):
 * The very first save of the installation's life confirms with "Guardado. O tempo cuida do resto."
 * Subsequent saves confirm only with the restrained "Guardado." (ADR-014).
 */
internal fun resolveSaveConfirmationCopy(
    returnConsentState: ReturnConsentState,
    entryCount: Int,
    savedNotice: Boolean,
): String {
    val isFirstSave = returnConsentState == ReturnConsentState.NOT_CONFIGURED &&
        entryCount <= 1 && savedNotice
    return if (isFirstSave) "Guardado. O tempo cuida do resto." else "Guardado."
}
