package com.projetofio.app.ui.theme.sereno

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.projetofio.app.ui.theme.Fraunces
import com.projetofio.app.ui.theme.SerenoAmberDim
import com.projetofio.app.ui.theme.SerenoEspressoDeep
import com.projetofio.app.ui.theme.SerenoMutedSage
import com.projetofio.app.ui.theme.SerenoOliveDark
import com.projetofio.app.ui.theme.SerenoOliveDarkDeep
import com.projetofio.app.ui.theme.SerenoOxidizedGold
import com.projetofio.app.ui.theme.SerenoOxidizedGoldBorder
import com.projetofio.app.ui.theme.SerenoPaperCream
import com.projetofio.app.ui.theme.SerenoPaperCreamDim
import com.projetofio.app.ui.theme.SerenoSmokeGrey
import com.projetofio.app.ui.theme.SerenoTobaccoBrown
import com.projetofio.app.ui.theme.SerenoTobaccoBrownDark
import kotlin.math.cos
import kotlin.math.sin

/**
 * Desenha a materialidade de papel analógico com envelhecimento perimétrico suave
 * e linhas de pauta milimétrica sutis.
 */
fun Modifier.serenoPaperBackground(
    shapeRadius: Dp = 16.dp,
    showLines: Boolean = true,
): Modifier = this.drawBehind {
    val w = size.width
    val h = size.height

    // Fundo base em Papel Creme com leve gradiente tonal
    drawRect(
        brush = Brush.verticalGradient(
            listOf(
                Color(0xFFEBE0C7),
                Color(0xFFE4D5B4),
                Color(0xFFDECFA8),
            ),
        ),
    )

    // Vinheta interna de envelhecimento perimétrico (aged paper vignette)
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.Transparent,
                Color(0x1AD8C39B),
                Color(0x3BBAA070),
            ),
            center = Offset(w * 0.5f, h * 0.5f),
            radius = size.maxDimension * 0.75f,
        ),
    )

    // Linhas de pauta sutis (subtle stationery ruling lines)
    if (showLines) {
        val lineSpacing = 32.dp.toPx()
        var y = lineSpacing * 1.5f
        while (y < h - 16.dp.toPx()) {
            drawLine(
                color = Color(0x187A5E35),
                start = Offset(16.dp.toPx(), y),
                end = Offset(w - 16.dp.toPx(), y),
                strokeWidth = 0.7f * density,
            )
            y += lineSpacing
        }
    }
}

/**
 * Astrolábio / Compasso do topo da Home Sereno (conforme CANONICAL_REFERENCE_SERENO_V1).
 */
@Composable
fun SerenoCompassAstrolabe(
    modifier: Modifier = Modifier,
    color: Color = SerenoOxidizedGold,
) {
    Canvas(modifier = modifier.size(34.dp).clearAndSetSemantics { }) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension / 2f * 0.85f
        val stroke = Stroke(width = 1.3f * density)

        // Círculo exterior com marcas astronômicas
        drawCircle(color = color, radius = radius, center = center, style = stroke)
        drawCircle(color = color.copy(alpha = 0.4f), radius = radius * 0.88f, center = center, style = Stroke(width = 0.6f * density))

        // Círculo concêntrico interior
        drawCircle(color = color.copy(alpha = 0.6f), radius = radius * 0.55f, center = center, style = Stroke(width = 0.8f * density))

        // Linhas cardeais / retículo
        drawLine(color = color, start = Offset(center.x, center.y - radius * 1.15f), end = Offset(center.x, center.y + radius * 1.15f), strokeWidth = 1f * density)
        drawLine(color = color, start = Offset(center.x - radius * 1.15f, center.y), end = Offset(center.x + radius * 1.15f, center.y), strokeWidth = 1f * density)

        // Ponto central
        drawCircle(color = color, radius = 2f * density, center = center)
    }
}

/**
 * Selo Alquímico / Carimbo do Tempo com monograma 'F' e graduações astronômicas.
 */
@Composable
fun SerenoTimeSeal(
    modifier: Modifier = Modifier,
    initials: String = "F",
    color: Color = SerenoOxidizedGold,
) {
    Box(
        modifier = modifier
            .size(104.dp)
            .clip(CircleShape)
            .background(SerenoOliveDarkDeep.copy(alpha = 0.95f))
            .border(1.5.dp, SerenoOxidizedGoldBorder, CircleShape)
            .semantics(mergeDescendants = true) {
                contentDescription = "Selo pessoal do tempo com monograma $initials"
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = size.minDimension / 2f

            // Anéis concêntricos graduados
            drawCircle(color = color.copy(alpha = 0.65f), radius = radius * 0.96f, center = center, style = Stroke(width = 1.2f * density))
            drawCircle(color = color.copy(alpha = 0.35f), radius = radius * 0.85f, center = center, style = Stroke(width = 0.8f * density))
            drawCircle(color = color.copy(alpha = 0.50f), radius = radius * 0.70f, center = center, style = Stroke(width = 0.8f * density))

            // 12 divisões de horas
            for (i in 0 until 12) {
                val angle = (i * 30.0) * (Math.PI / 180.0)
                val p1 = Offset((center.x + radius * 0.85f * cos(angle)).toFloat(), (center.y + radius * 0.85f * sin(angle)).toFloat())
                val p2 = Offset((center.x + radius * 0.96f * cos(angle)).toFloat(), (center.y + radius * 0.96f * sin(angle)).toFloat())
                drawLine(color = color.copy(alpha = 0.7f), start = p1, end = p2, strokeWidth = 1f * density)
            }

            // Triângulo / Pirâmide Alquímica interna
            val top = Offset(center.x, center.y - radius * 0.60f)
            val left = Offset(center.x - radius * 0.52f, center.y + radius * 0.38f)
            val right = Offset(center.x + radius * 0.52f, center.y + radius * 0.38f)
            val path = Path().apply {
                moveTo(top.x, top.y)
                lineTo(left.x, left.y)
                lineTo(right.x, right.y)
                close()
            }
            drawPath(path = path, color = color.copy(alpha = 0.45f), style = Stroke(width = 1f * density))
        }
        Text(
            text = initials,
            fontFamily = Fraunces,
            fontWeight = FontWeight.Medium,
            fontSize = 28.sp,
            color = SerenoPaperCream,
        )
    }
}

/**
 * Radar / Carta Orbital para o card "Seu Universo" na tela Arquivo Sereno.
 */
@Composable
fun SerenoOrbitRadar(
    modifier: Modifier = Modifier,
    color: Color = SerenoOxidizedGold,
) {
    Canvas(modifier = modifier.size(76.dp).clearAndSetSemantics { }) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension / 2f * 0.9f

        // Círculos orbitais com tracejado fino
        drawCircle(
            color = color.copy(alpha = 0.35f),
            radius = radius,
            center = center,
            style = Stroke(
                width = 0.9f * density,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f * density, 3f * density)),
            ),
        )
        drawCircle(
            color = color.copy(alpha = 0.45f),
            radius = radius * 0.65f,
            center = center,
            style = Stroke(width = 0.9f * density),
        )
        drawCircle(
            color = color.copy(alpha = 0.60f),
            radius = radius * 0.32f,
            center = center,
            style = Stroke(
                width = 0.8f * density,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f * density, 2f * density)),
            ),
        )

        // Linhas de eixo / mira de observatório
        drawLine(color = color.copy(alpha = 0.25f), start = Offset(center.x, 0f), end = Offset(center.x, size.height), strokeWidth = 0.7f * density)
        drawLine(color = color.copy(alpha = 0.25f), start = Offset(0f, center.y), end = Offset(size.width, center.y), strokeWidth = 0.7f * density)

        // Corpos celestes / sementes temporais impressas
        val p1 = Offset(center.x + radius * 0.65f * 0.72f, center.y - radius * 0.65f * 0.68f)
        val p2 = Offset(center.x - radius * 0.52f, center.y + radius * 0.42f)
        val p3 = Offset(center.x + radius * 0.85f * 0.55f, center.y + radius * 0.85f * 0.78f)

        drawCircle(color = SerenoAmberDim, radius = 3.2f * density, center = p1)
        drawCircle(color = SerenoMutedSage, radius = 2.8f * density, center = p2)
        drawCircle(color = SerenoPaperCream, radius = 2.4f * density, center = p3)
        drawCircle(color = SerenoOxidizedGold, radius = 1.6f * density, center = center)
    }
}

/**
 * Card de Citação Oficial Sereno: "O tempo não é inimigo. É o guardião do que importa."
 */
@Composable
fun SerenoQuoteCard(
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(
                brush = Brush.verticalGradient(
                    listOf(
                        Color(0xFF223124),
                        Color(0xFF1B271D),
                    ),
                ),
            )
            .border(1.dp, SerenoOxidizedGoldBorder.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            .padding(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(
                    text = "O tempo não é inimigo.",
                    fontFamily = Fraunces,
                    fontWeight = FontWeight.Normal,
                    fontSize = 15.sp,
                    color = SerenoPaperCream,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "É o guardião do que importa.",
                    fontFamily = Fraunces,
                    fontWeight = FontWeight.Normal,
                    fontSize = 13.sp,
                    color = SerenoMutedSage,
                )
            }
            SerenoVintageClockStamp(size = 46.dp)
        }
    }
}

/**
 * Carimbo de Relógio Vintage Analógico.
 */
@Composable
fun SerenoVintageClockStamp(
    size: Dp = 44.dp,
    modifier: Modifier = Modifier,
    color: Color = SerenoOxidizedGold,
) {
    Canvas(modifier = modifier.size(size).clearAndSetSemantics { }) {
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val radius = this.size.minDimension / 2f * 0.9f

        // Borda circular tracejada
        drawCircle(
            color = color.copy(alpha = 0.6f),
            radius = radius,
            center = center,
            style = Stroke(
                width = 1f * density,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f * density, 2f * density)),
            ),
        )
        drawCircle(color = color.copy(alpha = 0.35f), radius = radius * 0.85f, center = center, style = Stroke(width = 0.8f * density))

        // Marcadores de hora
        for (i in 0 until 12) {
            val angle = (i * 30.0) * (Math.PI / 180.0)
            val p1 = Offset((center.x + radius * 0.72f * cos(angle)).toFloat(), (center.y + radius * 0.72f * sin(angle)).toFloat())
            val p2 = Offset((center.x + radius * 0.82f * cos(angle)).toFloat(), (center.y + radius * 0.82f * sin(angle)).toFloat())
            drawLine(color = color.copy(alpha = 0.7f), start = p1, end = p2, strokeWidth = 0.9f * density)
        }

        // Ponteiros (09:41)
        val hourAngle = (-120.0) * (Math.PI / 180.0)
        val minAngle = (60.0) * (Math.PI / 180.0)
        drawLine(
            color = color,
            start = center,
            end = Offset((center.x + radius * 0.45f * cos(hourAngle)).toFloat(), (center.y + radius * 0.45f * sin(hourAngle)).toFloat()),
            strokeWidth = 1.3f * density,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = color,
            start = center,
            end = Offset((center.x + radius * 0.65f * cos(minAngle)).toFloat(), (center.y + radius * 0.65f * sin(minAngle)).toFloat()),
            strokeWidth = 1.1f * density,
            cap = StrokeCap.Round,
        )
        drawCircle(color = color, radius = 1.6f * density, center = center)
    }
}

/**
 * Ficha de Arquivo Físico em Papel Creme para a lista de memórias do Arquivo Sereno.
 */
@Composable
fun SerenoFileCard(
    title: String,
    snippet: String,
    dateText: String,
    isLocked: Boolean,
    isFavorite: Boolean,
    isPinned: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .serenoPaperBackground(shapeRadius = 12.dp, showLines = false)
            .border(1.dp, SerenoOxidizedGoldBorder.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .semantics(mergeDescendants = true) {
                contentDescription = com.projetofio.app.ui.archiveEntryCardDescription(
                    title = title,
                    snippet = snippet,
                    isLocked = isLocked,
                    isPinned = isPinned,
                    isFavorite = isFavorite,
                )
            }
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Ícone de pasta/ficha à esquerda
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0x226E4427)),
                contentAlignment = Alignment.Center,
            ) {
                SerenoIconArchive(size = 18.dp, tint = SerenoTobaccoBrown)
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title.ifBlank { "Sem título" },
                    fontFamily = Fraunces,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = SerenoTobaccoBrownDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (snippet.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = snippet,
                        fontSize = 13.sp,
                        color = SerenoTobaccoBrown.copy(alpha = 0.85f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = dateText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF7A6548),
                    )
                    if (isPinned) {
                        Spacer(Modifier.width(8.dp))
                        SerenoIconPin(size = 12.dp, tint = SerenoTobaccoBrown)
                    }
                }
            }

            // Indicadores de status à direita
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(start = 8.dp),
            ) {
                if (isLocked) {
                    SerenoIconLock(size = 14.dp, tint = SerenoTobaccoBrown)
                    Spacer(Modifier.height(4.dp))
                }
                Text(
                    text = "›",
                    fontSize = 18.sp,
                    color = SerenoOxidizedGold,
                )
            }
        }
    }
}
