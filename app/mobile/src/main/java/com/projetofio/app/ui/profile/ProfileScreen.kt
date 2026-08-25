package com.projetofio.app.ui.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.projetofio.app.R
import com.projetofio.app.ui.FioUiState
import com.projetofio.app.ui.theme.CosmicGoldBorder
import com.projetofio.app.ui.theme.CosmicGoldGlow
import com.projetofio.app.ui.theme.CosmicGoldSoft
import com.projetofio.app.ui.theme.CosmicOnBackground
import com.projetofio.app.ui.theme.CosmicOnSurfaceVariant
import com.projetofio.app.ui.theme.FioRadius
import com.projetofio.app.ui.theme.FioSpace
import com.projetofio.app.ui.theme.FioThemeContext
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun ProfileScreen(
    state: FioUiState,
    profile: UserProfile?,
    padding: PaddingValues,
    onEditProfile: () -> Unit,
) {
    val cosmic = FioThemeContext.current.isCosmic
    val scrollState = rememberScrollState()

    val formatter = remember {
        DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", Locale.forLanguageTag("pt-BR"))
    }
    val startDateFormatted = remember(profile?.createdAt) {
        val instant = profile?.createdAt ?: java.time.Instant.now()
        instant.atZone(ZoneId.systemDefault()).format(formatter)
    }

    val totalEntries = state.entries.size
    val favoriteCount = state.entries.count { it.isFavorite }
    val lockedCount = state.entries.count { it.lockedUntil != null && it.lockedUntil.isAfter(java.time.Instant.now()) }
    val isConfigured = profile != null && profile.firstName.isNotBlank()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .verticalScroll(scrollState)
            .padding(horizontal = FioSpace.s5, vertical = FioSpace.s5),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Title
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = "Você",
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.semantics {
                        heading()
                        contentDescription = "Tela Você"
                    },
                )
                if (cosmic) {
                    Text(
                        text = "SEU OBSERVATÓRIO PESSOAL NO TEMPO",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 1.6.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = CosmicGoldSoft.copy(alpha = 0.88f),
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
        }

        Spacer(Modifier.height(FioSpace.s5))

        // Personal Celestial Body / Avatar Planet
        Box(
            modifier = Modifier
                .size(110.dp)
                .semantics { contentDescription = "Planeta pessoal de ${if (isConfigured) profile?.fullName else "Você"}" },
            contentAlignment = Alignment.Center,
        ) {
            if (cosmic) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val r = size.minDimension / 2f

                    // Outer orbital halo
                    drawCircle(
                        color = CosmicGoldGlow.copy(alpha = 0.25f),
                        radius = r * 0.98f,
                        center = center,
                    )
                    drawCircle(
                        color = CosmicGoldBorder.copy(alpha = 0.60f),
                        radius = r * 0.95f,
                        center = center,
                        style = Stroke(width = 1.2.dp.toPx()),
                    )

                    // Planet sphere gradient
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF285458),
                                Color(0xFF13363A),
                                Color(0xFF071B1D),
                            ),
                            center = center - Offset(r * 0.2f, r * 0.2f),
                            radius = r * 0.82f,
                        ),
                        radius = r * 0.80f,
                        center = center,
                    )

                    // Planet equator line-art ring
                    drawCircle(
                        color = CosmicGoldSoft.copy(alpha = 0.50f),
                        radius = r * 0.80f,
                        center = center,
                        style = Stroke(width = 1.dp.toPx()),
                    )
                }
                Text(
                    text = if (isConfigured) (profile?.initials ?: "F") else "F",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                    ),
                    color = CosmicGoldSoft,
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(88.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (isConfigured) (profile?.initials ?: "F") else "F",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
        }

        Spacer(Modifier.height(FioSpace.s3))

        // Full Name & Email or Placeholder
        if (isConfigured) {
            Text(
                text = profile?.fullName ?: "",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                color = if (cosmic) CosmicOnBackground else MaterialTheme.colorScheme.onBackground,
            )

            if (!profile?.email.isNullOrBlank()) {
                Spacer(Modifier.height(FioSpace.s1))
                Text(
                    text = profile.email,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (cosmic) CosmicOnSurfaceVariant else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            Text(
                text = "Seu espaço no Fio",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                color = if (cosmic) CosmicOnBackground else MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(FioSpace.s1))
            Text(
                text = "Seu espaço ainda não foi configurado.",
                style = MaterialTheme.typography.bodyMedium,
                color = if (cosmic) CosmicOnSurfaceVariant else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Spacer(Modifier.height(FioSpace.s5))

        // Observatory Space Capsule Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = if (cosmic) {
                        Brush.verticalGradient(
                            listOf(
                                Color(0x800D282B),
                                Color(0xB3071D20),
                            ),
                        )
                    } else {
                        Brush.verticalGradient(
                            listOf(
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            ),
                        )
                    },
                    shape = RoundedCornerShape(20.dp),
                )
                .border(
                    width = 1.dp,
                    color = if (cosmic) CosmicGoldBorder.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant,
                    shape = RoundedCornerShape(20.dp),
                )
                .padding(FioSpace.s5),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "SEU ESPAÇO",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 1.4.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = if (cosmic) CosmicGoldSoft else MaterialTheme.colorScheme.primary,
                )

                Spacer(Modifier.height(FioSpace.s4))

                // Metric 1: Total memories
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Fragmentos preservados",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (cosmic) CosmicOnBackground else MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "$totalEntries",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (cosmic) CosmicGoldSoft else MaterialTheme.colorScheme.primary,
                    )
                }

                if (favoriteCount > 0) {
                    Spacer(Modifier.height(FioSpace.s3))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Memórias favoritas",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (cosmic) CosmicOnBackground else MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "$favoriteCount",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (cosmic) CosmicGoldSoft else MaterialTheme.colorScheme.primary,
                        )
                    }
                }

                if (lockedCount > 0) {
                    Spacer(Modifier.height(FioSpace.s3))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Lacradas no tempo",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (cosmic) CosmicOnBackground else MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "$lockedCount",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (cosmic) CosmicGoldSoft else MaterialTheme.colorScheme.primary,
                        )
                    }
                }

                if (isConfigured) {
                    Spacer(Modifier.height(FioSpace.s4))
                    // Start date
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Início da jornada",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (cosmic) CosmicOnBackground else MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = startDateFormatted,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (cosmic) CosmicOnSurfaceVariant else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(FioSpace.s5))

        // Complete/Edit Profile Button
        OutlinedButton(
            onClick = onEditProfile,
            shape = RoundedCornerShape(24.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = if (cosmic) CosmicGoldSoft else MaterialTheme.colorScheme.primary,
            ),
            border = BorderStroke(
                width = 1.dp,
                brush = if (cosmic) {
                    Brush.horizontalGradient(
                        listOf(
                            CosmicGoldBorder.copy(alpha = 0.6f),
                            CosmicGoldSoft.copy(alpha = 0.6f),
                        ),
                    )
                } else {
                    Brush.horizontalGradient(
                        listOf(
                            MaterialTheme.colorScheme.outline,
                            MaterialTheme.colorScheme.outline,
                        ),
                    )
                },
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(if (isConfigured) "Editar informações" else "Completar meu espaço")
        }
    }
}