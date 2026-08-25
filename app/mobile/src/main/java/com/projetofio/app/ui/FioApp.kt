package com.projetofio.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.projetofio.app.R
import com.projetofio.app.ui.profile.OnboardingDialog
import com.projetofio.app.ui.profile.ProfileScreen
import com.projetofio.app.ui.profile.UserProfileStore
import com.projetofio.app.ui.theme.CosmicGoldBorder
import com.projetofio.app.ui.theme.CosmicGoldGlow
import com.projetofio.app.ui.theme.CosmicGoldSoft
import com.projetofio.app.ui.theme.CosmicOnSurfaceVariant
import com.projetofio.app.ui.theme.CosmicOutlineVariant
import com.projetofio.app.ui.theme.FioThemeContext
import com.projetofio.app.ui.theme.FioVisualTheme
import com.projetofio.app.ui.theme.fioScreenContainerColor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 4 })
    val coroutineScope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val userProfileStore = remember { UserProfileStore(context) }
    var userProfile by remember { mutableStateOf(userProfileStore.loadProfile()) }
    var showProfileDialog by remember { mutableStateOf(false) }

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

    if (showProfileDialog) {
        OnboardingDialog(
            initialProfile = userProfile,
            onDismiss = {
                userProfileStore.setOnboardingSeen()
                showProfileDialog = false
            },
            onSaveProfile = { profile ->
                userProfileStore.saveProfile(profile)
                userProfileStore.setOnboardingSeen()
                userProfile = profile
                showProfileDialog = false
            },
        )
    }

    Scaffold(
        containerColor = fioScreenContainerColor(),
        contentColor = MaterialTheme.colorScheme.onBackground,
        bottomBar = {
            FioFloatingNavigationBar(
                selectedPage = pagerState.currentPage,
                onSelectPage = { pageIndex ->
                    focusManager.clearFocus()
                    keyboardController?.hide()
                    coroutineScope.launch {
                        pagerState.animateScrollToPage(pageIndex)
                    }
                },
            )
        },
    ) { padding ->
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            when (page) {
                0 -> HomeScreen(
                    state = state,
                    viewModel = viewModel,
                    padding = padding,
                    onOpenSettings = {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                        coroutineScope.launch { pagerState.animateScrollToPage(3) }
                    },
                )
                1 -> ArchiveScreen(
                    state = state,
                    viewModel = viewModel,
                    padding = padding,
                    onOpenSettings = {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                        coroutineScope.launch { pagerState.animateScrollToPage(3) }
                    },
                )
                2 -> ProfileScreen(
                    state = state,
                    profile = userProfile,
                    padding = padding,
                    onEditProfile = { showProfileDialog = true },
                )
                3 -> SettingsScreen(
                    state = state,
                    viewModel = viewModel,
                    padding = padding,
                    authenticationAvailable = authenticationAvailable,
                    exportMessage = exportMessage,
                    authorizeFresh = authorizeFresh,
                    onExportMarkdown = onExportMarkdown,
                    onExportText = onExportText,
                    onBack = {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                        coroutineScope.launch { pagerState.animateScrollToPage(0) }
                    },
                    onEnableReturns = onEnableReturns,
                    onOpenPendingReturn = onOpenPendingReturn,
                    onSelectImport = onSelectImport,
                    visualTheme = visualTheme,
                    onVisualThemeSelected = onVisualThemeSelected,
                )
            }
        }
    }
}

@Composable
private fun FioFloatingNavigationBar(
    selectedPage: Int,
    onSelectPage: (Int) -> Unit,
) {
    val isCosmic = FioThemeContext.current.isCosmic
    val destinations = listOf(
        Triple(0, "Início", R.drawable.ic_write),
        Triple(1, "Arquivo", R.drawable.ic_archive),
        Triple(2, "Você", R.drawable.ic_user),
        Triple(3, "Ajustes", R.drawable.ic_settings),
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, bottom = 14.dp, top = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = Color.Transparent,
            shadowElevation = if (isCosmic) 10.dp else 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = if (isCosmic) {
                        Brush.verticalGradient(
                            listOf(
                                Color(0xE60D282B),
                                Color(0xF5071D20),
                            ),
                        )
                    } else {
                        Brush.verticalGradient(
                            listOf(
                                Color(0xF7F6F4EE),
                                Color(0xFBEDE8DF),
                            ),
                        )
                    },
                    shape = RoundedCornerShape(32.dp),
                )
                .border(
                    BorderStroke(
                        1.dp,
                        if (isCosmic) {
                            Brush.linearGradient(
                                listOf(
                                    CosmicGoldBorder.copy(alpha = 0.90f),
                                    CosmicOutlineVariant.copy(alpha = 0.30f),
                                    CosmicGoldBorder.copy(alpha = 0.90f),
                                ),
                            )
                        } else {
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f),
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f),
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f),
                                ),
                            )
                        },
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
                destinations.forEach { (index, label, icon) ->
                    val isSelected = selectedPage == index
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .clickable(onClick = { onSelectPage(index) })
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
                                        brush = if (isCosmic) {
                                            Brush.radialGradient(
                                                listOf(
                                                    CosmicGoldGlow.copy(alpha = 0.42f),
                                                    Color(0x331C3838),
                                                ),
                                            )
                                        } else {
                                            Brush.radialGradient(
                                                listOf(
                                                    MaterialTheme.colorScheme.primaryContainer,
                                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f),
                                                ),
                                            )
                                        },
                                        shape = RoundedCornerShape(18.dp),
                                    )
                                    .border(
                                        BorderStroke(
                                            1.dp,
                                            if (isCosmic) CosmicGoldBorder.copy(alpha = 0.90f) else MaterialTheme.colorScheme.outlineVariant,
                                        ),
                                        shape = RoundedCornerShape(18.dp),
                                    )
                                    .padding(horizontal = 14.dp, vertical = 6.dp),
                            ) {
                                Icon(
                                    painter = painterResource(icon),
                                    contentDescription = null,
                                    tint = if (isCosmic) CosmicGoldSoft else MaterialTheme.colorScheme.primary,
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
                                    tint = if (isCosmic) CosmicOnSurfaceVariant.copy(alpha = 0.70f) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                                    modifier = Modifier.height(20.dp).width(20.dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
                                fontSize = 11.sp,
                            ),
                            color = if (isSelected) {
                                if (isCosmic) CosmicGoldSoft else MaterialTheme.colorScheme.primary
                            } else {
                                if (isCosmic) CosmicOnSurfaceVariant.copy(alpha = 0.70f) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                            },
                        )
                    }
                }
            }
        }
    }
}