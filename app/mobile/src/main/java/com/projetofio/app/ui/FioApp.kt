package com.projetofio.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.projetofio.app.domain.Entry
import com.projetofio.app.R
import com.projetofio.app.ui.theme.fioScreenContainerColor
import com.projetofio.app.ui.theme.FioVisualTheme
import com.projetofio.app.ui.theme.FioThemeContext
import kotlinx.coroutines.delay
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import com.projetofio.app.ui.theme.CosmicGoldBorder
import com.projetofio.app.ui.theme.CosmicGoldGlow
import com.projetofio.app.ui.theme.CosmicGoldSoft
import com.projetofio.app.ui.theme.CosmicOnSurfaceVariant
import com.projetofio.app.ui.theme.CosmicOutlineVariant

import com.projetofio.app.ui.profile.OnboardingDialog
import com.projetofio.app.ui.profile.ProfileScreen
import com.projetofio.app.ui.profile.UserProfileStore

private enum class MainSurface { HOME, ARCHIVE, PROFILE, SETTINGS }

@Composable
fun FioApp(
    viewModel: FioViewModel,
    authorizeFresh: (() -> Unit) -> Unit,
    authenticationAvailable: Boolean,
    exportMessage: String?,
    onExportMarkdown: () -> Unit,
    onExportText: () -> Unit,
    onEnableReturns: () -> Unit,
    onOpenPendingReturn: (String) -> Unit,
    onSelectImport: () -> Unit,
    visualTheme: FioVisualTheme,
    onVisualThemeSelected: (FioVisualTheme) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var surface by remember { mutableStateOf(MainSurface.HOME) }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val userProfileStore = remember { UserProfileStore(context) }
    var userProfile by remember { mutableStateOf(userProfileStore.loadProfile()) }
    var showOnboarding by remember { mutableStateOf(!userProfileStore.isConfigured()) }
    var showEditProfile by remember { mutableStateOf(false) }

    val isSaved = state.savedNotice
    LaunchedEffect(isSaved) {
        if (isSaved) {
            delay(1500)
            focusManager.clearFocus()
            keyboardController?.hide()
            viewModel.acknowledgeSaved()
        }
    }

    state.openedReturn?.let { opened ->
        ReturnScreen(
            entry = opened.entry,
            onClose = viewModel::closeReturn,
            onNeverReturn = viewModel::neverReturnOpened,
        )
        return
    }

    if (showOnboarding || showEditProfile) {
        OnboardingDialog(
            onDismiss = if (showEditProfile) { { showEditProfile = false } } else null,
            onSaveProfile = { profile ->
                userProfileStore.saveProfile(profile)
                userProfile = profile
                showOnboarding = false
                showEditProfile = false
            },
        )
    }

    Scaffold(
        containerColor = fioScreenContainerColor(),
        contentColor = MaterialTheme.colorScheme.onBackground,
        bottomBar = {
            FioPrimaryNavigation(
                selected = surface,
                onSelect = { destination ->
                    focusManager.clearFocus()
                    keyboardController?.hide()
                    surface = destination
                },
            )
        },
    ) { padding ->
        when (surface) {
            MainSurface.HOME -> HomeScreen(
                state = state,
                viewModel = viewModel,
                padding = padding,
                onOpenSettings = { surface = MainSurface.SETTINGS },
            )
            MainSurface.ARCHIVE -> ArchiveScreen(
                state = state,
                viewModel = viewModel,
                padding = padding,
                onOpenSettings = { surface = MainSurface.SETTINGS },
            )
            MainSurface.PROFILE -> ProfileScreen(
                state = state,
                profile = userProfile,
                padding = padding,
                onEditProfile = { showEditProfile = true },
            )
            MainSurface.SETTINGS -> SettingsScreen(
                state = state,
                viewModel = viewModel,
                padding = padding,
                authenticationAvailable = authenticationAvailable,
                exportMessage = exportMessage,
                authorizeFresh = authorizeFresh,
                onExportMarkdown = onExportMarkdown,
                onExportText = onExportText,
                onBack = { surface = MainSurface.HOME },
                onEnableReturns = onEnableReturns,
                onOpenPendingReturn = onOpenPendingReturn,
                onSelectImport = onSelectImport,
                visualTheme = visualTheme,
                onVisualThemeSelected = onVisualThemeSelected,
            )
        }
    }
}

@Composable
private fun FioPrimaryNavigation(
    selected: MainSurface,
    onSelect: (MainSurface) -> Unit,
) {
    val isCosmic = FioThemeContext.current.isCosmic
    val destinations = listOf(
        Triple(MainSurface.HOME, "Início", R.drawable.ic_write),
        Triple(MainSurface.ARCHIVE, "Arquivo", R.drawable.ic_archive),
        Triple(MainSurface.PROFILE, "Você", R.drawable.ic_user),
        Triple(MainSurface.SETTINGS, "Ajustes", R.drawable.ic_settings),
    )

    if (isCosmic) {
        CosmicNavigationBar(
            selected = selected,
            onSelect = onSelect,
            destinations = destinations,
        )
    } else {
        Column {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 0.dp,
            ) {
                destinations.forEach { (destination, label, icon) ->
                    NavigationBarItem(
                        selected = selected == destination,
                        onClick = { onSelect(destination) },
                        icon = {
                            Icon(
                                painter = painterResource(icon),
                                contentDescription = null,
                            )
                        },
                        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                        modifier = Modifier
                            .heightIn(min = 64.dp)
                            .semantics { contentDescription = "Abrir $label" },
                    )
                }
            }
        }
    }
}

@Composable
private fun CosmicNavigationBar(
    selected: MainSurface,
    onSelect: (MainSurface) -> Unit,
    destinations: List<Triple<MainSurface, String, Int>>,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, bottom = 14.dp, top = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = Color.Transparent,
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.verticalGradient(
                        listOf(
                            Color(0xE60D282B),
                            Color(0xF5071D20),
                        ),
                    ),
                    shape = RoundedCornerShape(32.dp),
                )
                .border(
                    BorderStroke(
                        1.dp,
                        Brush.linearGradient(
                            listOf(
                                CosmicGoldBorder.copy(alpha = 0.90f),
                                CosmicOutlineVariant.copy(alpha = 0.30f),
                                CosmicGoldBorder.copy(alpha = 0.90f),
                            ),
                        ),
                    ),
                    shape = RoundedCornerShape(32.dp),
                ),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                destinations.forEach { (destination, label, icon) ->
                    val isSelected = selected == destination
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .clickable(onClick = { onSelect(destination) })
                            .padding(horizontal = 4.dp, vertical = 3.dp)
                            .semantics(mergeDescendants = true) {
                                contentDescription = "Abrir $label"
                            },
                    ) {
                        if (isSelected) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .background(
                                        brush = Brush.radialGradient(
                                            listOf(
                                                CosmicGoldGlow.copy(alpha = 0.42f),
                                                Color(0x331C3838),
                                            ),
                                        ),
                                        shape = RoundedCornerShape(18.dp),
                                    )
                                    .border(
                                        BorderStroke(1.dp, CosmicGoldBorder.copy(alpha = 0.90f)),
                                        shape = RoundedCornerShape(18.dp),
                                    )
                                    .padding(horizontal = 14.dp, vertical = 6.dp),
                            ) {
                                Icon(
                                    painter = painterResource(icon),
                                    contentDescription = null,
                                    tint = CosmicGoldSoft,
                                    modifier = Modifier.height(20.dp).width(20.dp),
                                )
                            }
                        } else {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            ) {
                                Icon(
                                    painter = painterResource(icon),
                                    contentDescription = null,
                                    tint = CosmicOnSurfaceVariant.copy(alpha = 0.70f),
                                    modifier = Modifier.height(20.dp).width(20.dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isSelected) androidx.compose.ui.text.font.FontWeight.Medium else androidx.compose.ui.text.font.FontWeight.Normal,
                                fontSize = 11.sp,
                            ),
                            color = if (isSelected) CosmicGoldSoft else CosmicOnSurfaceVariant.copy(alpha = 0.70f),
                        )
                    }
                }
            }
        }
    }
}
