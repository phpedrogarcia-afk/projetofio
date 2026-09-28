package com.projetofio.app.ui.archive

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.projetofio.app.domain.Entry
import com.projetofio.app.ui.theme.CosmicGoldBorder
import com.projetofio.app.ui.theme.CosmicGoldGlow
import com.projetofio.app.ui.theme.CosmicGoldSoft
import com.projetofio.app.ui.theme.CosmicOnBackground
import com.projetofio.app.ui.theme.CosmicOnSurfaceVariant
import com.projetofio.app.ui.theme.FioSpace
import com.projetofio.app.ui.theme.FioThemeContext
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

private data class PlanetPosition(
    val entry: Entry,
    val center: Offset,
    val radius: Float,
)

@Composable
internal fun UniverseView(
    entries: List<Entry>,
    onSelectEntry: (Entry) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cosmic = FioThemeContext.current.isCosmic
    var selectedPlanet by remember { mutableStateOf<Entry?>(null) }
    var planetPositions by remember { mutableStateOf<List<PlanetPosition>>(emptyList()) }

    val formatter = remember {
        DateTimeFormatter.ofPattern("d 'de' MMM", Locale.forLanguageTag("pt-BR"))
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val outlineVariantColor = MaterialTheme.colorScheme.outlineVariant
    val outlineColor = MaterialTheme.colorScheme.outline
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val onSurfaceVariantColor = MaterialTheme.colorScheme.onSurfaceVariant
    val surfaceColor = MaterialTheme.colorScheme.surface
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(entries) {
                detectTapGestures { tapOffset ->
                    val clicked = planetPositions.find { pos ->
                        val distance = (tapOffset - pos.center).getDistance()
                        distance <= pos.radius * 2.2f
                    }
                    if (clicked != null) {
                        selectedPlanet = clicked.entry
                    } else {
                        selectedPlanet = null
                    }
                }
            },
    ) {
        if (entries.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Nenhum fragmento de tempo nesta órbita.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (cosmic) CosmicOnSurfaceVariant else onSurfaceVariantColor,
                )
            }
            return@Box
        }

        // Cosmos Canvas with Orbits and Planetary Bodies
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height * 0.44f)
            val maxR = size.minDimension * 0.44f

            // Draw concentric orbital paths
            val orbits = listOf(0.32f, 0.58f, 0.86f)
            orbits.forEachIndexed { idx, frac ->
                drawCircle(
                    color = if (cosmic) CosmicGoldBorder.copy(alpha = 0.20f + idx * 0.05f) else outlineVariantColor.copy(alpha = 0.4f),
                    radius = maxR * frac,
                    center = center,
                    style = Stroke(width = 1.dp.toPx()),
                )
            }

            // Central personal sun/core
            drawCircle(
                brush = Brush.radialGradient(
                    colors = if (cosmic) {
                        listOf(
                            CosmicGoldSoft.copy(alpha = 0.70f),
                            CosmicGoldGlow.copy(alpha = 0.25f),
                            Color.Transparent,
                        )
                    } else {
                        listOf(
                            primaryColor.copy(alpha = 0.5f),
                            primaryColor.copy(alpha = 0.1f),
                            Color.Transparent,
                        )
                    },
                    center = center,
                    radius = 28.dp.toPx(),
                ),
                radius = 28.dp.toPx(),
                center = center,
            )
            drawCircle(
                color = if (cosmic) CosmicGoldSoft else primaryColor,
                radius = 7.dp.toPx(),
                center = center,
            )

            // Compute deterministic planetary positions on orbits
            val calculatedPositions = mutableListOf<PlanetPosition>()
            val now = Instant.now()

            entries.take(24).forEachIndexed { index, entry ->
                val orbitIndex = index % orbits.size
                val orbitRadius = maxR * orbits[orbitIndex]
                val itemsInOrbit = entries.size / orbits.size + 1
                val angleOffset = (orbitIndex * 0.65f)
                val angle = (index.toFloat() / itemsInOrbit) * (2f * Math.PI.toFloat()) + angleOffset

                val px = center.x + orbitRadius * cos(angle)
                val py = center.y + orbitRadius * sin(angle) * 0.78f // Perspective
                val pCenter = Offset(px, py)

                val isLocked = entry.isLocked(now)
                val isEphemeral = entry.expiresAt != null && !entry.isExpired(now)
                val isFavorite = entry.isFavorite
                val isPinned = entry.isPinned
                val baseRadius = if (isPinned) 14.dp.toPx() else 11.dp.toPx()

                // Planet Outer Halo (Favorite or Selected)
                if (isFavorite || selectedPlanet?.id == entry.id) {
                    drawCircle(
                        color = if (cosmic) CosmicGoldGlow.copy(alpha = 0.45f) else primaryColor.copy(alpha = 0.25f),
                        radius = baseRadius * 1.8f,
                        center = pCenter,
                    )
                }

                // Planet Body
                val planetColor1 = when {
                    isLocked -> if (cosmic) Color(0xFF5E4522) else Color(0xFF8B6B3E)
                    isEphemeral -> if (cosmic) Color(0xFF584224) else Color(0xFF7A5F35)
                    isFavorite -> if (cosmic) Color(0xFF336B6F) else Color(0xFF427B7A)
                    isPinned -> if (cosmic) Color(0xFF285458) else Color(0xFF3B6E70)
                    else -> if (cosmic) Color(0xFF163C40) else Color(0xFF557778)
                }
                val planetColor2 = when {
                    isLocked -> if (cosmic) Color(0xFF30220E) else Color(0xFF523E1E)
                    isEphemeral -> if (cosmic) Color(0xFF2D1F0E) else Color(0xFF48351B)
                    else -> if (cosmic) Color(0xFF091F22) else Color(0xFF284041)
                }

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(planetColor1, planetColor2),
                        center = pCenter - Offset(baseRadius * 0.3f, baseRadius * 0.3f),
                        radius = baseRadius,
                    ),
                    radius = baseRadius,
                    center = pCenter,
                )

                // Planet Border / Ring
                drawCircle(
                    color = if (cosmic) {
                        if (isFavorite) CosmicGoldSoft else CosmicGoldBorder.copy(alpha = 0.6f)
                    } else outlineColor,
                    radius = baseRadius,
                    center = pCenter,
                    style = Stroke(width = 1.dp.toPx()),
                )

                // Locked Dome / Planetary Ring
                if (isLocked) {
                    drawCircle(
                        color = if (cosmic) CosmicGoldSoft.copy(alpha = 0.8f) else tertiaryColor,
                        radius = baseRadius * 1.5f,
                        center = pCenter,
                        style = Stroke(width = 1.2.dp.toPx()),
                    )
                }

                calculatedPositions.add(PlanetPosition(entry, pCenter, baseRadius))
            }
            planetPositions = calculatedPositions
        }

        // Bottom Selected Memory Card Banner (Tappable to Open Note)
        selectedPlanet?.let { entry ->
            val now = Instant.now()
            val isLocked = entry.isLocked(now)
            val isEphemeral = entry.expiresAt != null && !entry.isExpired(now)
            val dateStr = entry.createdAt.atZone(ZoneId.systemDefault()).format(formatter)

            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = FioSpace.s4, vertical = FioSpace.s3)
                    .background(
                        brush = if (cosmic) {
                            Brush.verticalGradient(
                                listOf(
                                    Color(0xF00D282B),
                                    Color(0xF8071D20),
                                ),
                            )
                        } else {
                            Brush.verticalGradient(
                                listOf(
                                    surfaceColor,
                                    surfaceColor,
                                ),
                            )
                        },
                        shape = RoundedCornerShape(18.dp),
                    )
                    .border(
                        width = 1.dp,
                        color = if (cosmic) CosmicGoldBorder else outlineVariantColor,
                        shape = RoundedCornerShape(18.dp),
                    )
                    .clickable(
                        role = Role.Button,
                        onClickLabel = "Abrir lembrança",
                        onClick = { onSelectEntry(entry) },
                    )
                    .semantics(mergeDescendants = true) {
                        contentDescription = when {
                            isLocked -> "Abrir lembrança lacrada de $dateStr"
                            isEphemeral -> "Abrir nota efêmera de $dateStr: ${entry.content.take(80)}"
                            else -> "Abrir lembrança de $dateStr: ${entry.content.take(80)}"
                        }
                    }
                    .padding(horizontal = FioSpace.s4, vertical = FioSpace.s3),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (entry.isPinned) {
                                Text("📌 ", style = MaterialTheme.typography.bodySmall)
                            }
                            if (entry.isFavorite) {
                                Text("⭐ ", style = MaterialTheme.typography.bodySmall)
                            }
                            if (isLocked) {
                                Text("🔒 ", style = MaterialTheme.typography.bodySmall)
                            }
                            if (isEphemeral) {
                                Text("⏳ ", style = MaterialTheme.typography.bodySmall)
                            }
                            Text(
                                text = dateStr,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                color = if (cosmic) CosmicGoldSoft else primaryColor,
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = when {
                                isLocked -> "Memória protegida por lacre temporal"
                                isEphemeral -> "Nota efêmera · ${entry.content.take(70).ifBlank { "Sem conteúdo" }}"
                                else -> entry.content.take(80).ifBlank { "Sem conteúdo" }
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (cosmic) CosmicOnBackground else onSurfaceColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.width(FioSpace.s3))
                    Text(
                        text = "Abrir →",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (cosmic) CosmicGoldSoft else primaryColor,
                    )
                }
            }
        }
    }
}