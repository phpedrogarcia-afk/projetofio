package com.projetofio.app.ui.theme.cosmic

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import com.projetofio.app.ui.theme.CosmicGoldSoft
import com.projetofio.app.ui.theme.FioThemeContext

/** Decorative, semantic-free line art used only when Céu Noturno is active. */
internal enum class CosmicOrnament { COMPASS, ASTROLABE, OBSERVATORY, ORBIT, MANDALA, STAR, CONSTELLATION_NODE, PYRAMID, ASTROLABE_RING }

@Composable
internal fun CosmicOrnament(
    ornament: CosmicOrnament,
    modifier: Modifier = Modifier,
    opacity: Float = 1f,
) {
    if (!FioThemeContext.current.isCosmic) return
    Canvas(modifier = modifier.fillMaxSize().alpha(opacity)) {
        val center = Offset(size.width * .5f, size.height * .5f)
        val radius = size.minDimension * .38f
        val line = CosmicGoldSoft.copy(alpha = .54f)
        val fine = Stroke(width = .8f * density)
        when (ornament) {
            CosmicOrnament.COMPASS -> {
                drawCircle(line, radius, center, style = fine)
                drawCircle(line.copy(alpha = .62f), radius * .66f, center, style = fine)
                repeat(8) { index ->
                    val angle = Math.toRadians((index * 45.0) - 90.0)
                    val end = Offset(
                        center.x + kotlin.math.cos(angle).toFloat() * radius,
                        center.y + kotlin.math.sin(angle).toFloat() * radius,
                    )
                    val start = Offset(
                        center.x + kotlin.math.cos(angle).toFloat() * radius * .34f,
                        center.y + kotlin.math.sin(angle).toFloat() * radius * .34f,
                    )
                    drawLine(line, start, end, fine.width)
                }
                drawCircle(CosmicGoldSoft.copy(alpha = .72f), radius * .06f, center)
            }
            CosmicOrnament.ASTROLABE -> {
                drawCircle(line, radius, center, style = fine)
                drawCircle(line.copy(alpha = .72f), radius * .68f, center, style = fine)
                drawCircle(line.copy(alpha = .55f), radius * .34f, center, style = fine)
                drawOval(line.copy(alpha = .78f), topLeft = Offset(center.x - radius, center.y - radius * .45f), size = androidx.compose.ui.geometry.Size(radius * 2f, radius * .90f), style = fine)
                drawLine(line, Offset(center.x - radius, center.y), Offset(center.x + radius, center.y), fine.width)
            }
            CosmicOrnament.OBSERVATORY -> {
                val base = size.height * .88f
                val left = size.width * .08f
                val width = size.width * .84f
                // Observatory structure
                repeat(4) { step ->
                    val inset = width * step * .08f
                    val y = base - step * size.height * .09f
                    drawLine(line, Offset(left + inset, y), Offset(left + width - inset, y), fine.width)
                }
                // Observatory dome
                val domeRadius = width * .28f
                val domeCenter = Offset(left + width * .5f, base - size.height * .36f)
                drawCircle(line.copy(alpha = .75f), domeRadius, domeCenter, style = fine)
                drawLine(line.copy(alpha = .60f), Offset(domeCenter.x - domeRadius, domeCenter.y), Offset(domeCenter.x + domeRadius, domeCenter.y), fine.width)
                drawLine(line.copy(alpha = .60f), Offset(domeCenter.x, domeCenter.y - domeRadius), Offset(domeCenter.x, domeCenter.y + domeRadius), fine.width)
                // Telescope line
                drawLine(CosmicGoldSoft.copy(alpha = .80f), domeCenter - Offset(domeRadius * .6f, domeRadius * .7f), domeCenter + Offset(domeRadius * .6f, domeRadius * .7f), fine.width * 1.3f)
            }
            CosmicOrnament.ORBIT -> {
                drawOval(line, topLeft = Offset(center.x - radius, center.y - radius * .42f), size = androidx.compose.ui.geometry.Size(radius * 2f, radius * .84f), style = fine)
                drawOval(line.copy(alpha = .72f), topLeft = Offset(center.x - radius * .72f, center.y - radius), size = androidx.compose.ui.geometry.Size(radius * 1.44f, radius * 2f), style = fine)
                drawCircle(CosmicGoldSoft.copy(alpha = .72f), radius * .07f, Offset(center.x + radius * .82f, center.y))
            }
            CosmicOrnament.MANDALA -> {
                // Outer celestial rings
                drawCircle(line, radius * 1.15f, center, style = fine)
                drawCircle(line.copy(alpha = .72f), radius * 0.95f, center, style = fine)
                drawCircle(line.copy(alpha = .55f), radius * 0.65f, center, style = fine)
                drawCircle(line.copy(alpha = .80f), radius * 0.35f, center, style = fine)
                // 12 Astrological ray spokes
                repeat(12) { index ->
                    val angle = Math.toRadians(index * 30.0)
                    val outer = Offset(
                        center.x + kotlin.math.cos(angle).toFloat() * radius * 1.15f,
                        center.y + kotlin.math.sin(angle).toFloat() * radius * 1.15f,
                    )
                    val inner = Offset(
                        center.x + kotlin.math.cos(angle).toFloat() * radius * 0.65f,
                        center.y + kotlin.math.sin(angle).toFloat() * radius * 0.65f,
                    )
                    drawLine(line.copy(alpha = .40f), inner, outer, fine.width)
                }
                // Central bright star core
                drawCircle(CosmicGoldSoft.copy(alpha = .90f), radius * .08f, center)
            }
            CosmicOrnament.STAR -> {
                val r = radius * 0.8f
                // 4-pointed radiant star
                drawLine(line, center - Offset(r, 0f), center + Offset(r, 0f), fine.width)
                drawLine(line, center - Offset(0f, r), center + Offset(0f, r), fine.width)
                val diagR = r * 0.45f
                drawLine(line.copy(alpha = .6f), center - Offset(diagR, diagR), center + Offset(diagR, diagR), fine.width)
                drawLine(line.copy(alpha = .6f), center - Offset(diagR, -diagR), center + Offset(diagR, -diagR), fine.width)
                drawCircle(CosmicGoldSoft.copy(alpha = .85f), r * 0.12f, center)
            }
            CosmicOrnament.CONSTELLATION_NODE -> {
                drawCircle(line.copy(alpha = .4f), radius * 0.8f, center, style = fine)
                drawCircle(CosmicGoldSoft.copy(alpha = .8f), radius * 0.3f, center)
            }
            CosmicOrnament.PYRAMID -> {
                val baseY = size.height * .94f
                val topY = size.height * .28f
                val left = size.width * .06f
                val right = size.width * .94f
                val width = right - left
                val centerX = size.width * .5f
                val steps = 8
                for (i in 0 until steps) {
                    val progress = i.toFloat() / steps
                    val y = baseY - (baseY - topY) * progress
                    val inset = (width * .38f) * progress
                    val x1 = left + inset
                    val x2 = right - inset
                    // Step terrace line
                    drawLine(line.copy(alpha = .70f), Offset(x1, y), Offset(x2, y), fine.width)
                    // Step risers
                    if (i < steps - 1) {
                        val nextY = baseY - (baseY - topY) * ((i + 1).toFloat() / steps)
                        drawLine(line.copy(alpha = .45f), Offset(x1, y), Offset(x1, nextY), fine.width)
                        drawLine(line.copy(alpha = .45f), Offset(x2, y), Offset(x2, nextY), fine.width)
                    }
                }
                // Central staircase
                for (i in 0 until steps) {
                    val progress = i.toFloat() / steps
                    val y = baseY - (baseY - topY) * progress
                    val stairHalfWidth = (size.width * .12f) * (1f - progress * 0.45f)
                    drawLine(line.copy(alpha = .85f), Offset(centerX - stairHalfWidth, y), Offset(centerX + stairHalfWidth, y), fine.width)
                }
                // Stairway lateral borders
                drawLine(line.copy(alpha = .70f), Offset(centerX - size.width * .12f, baseY), Offset(centerX - size.width * .06f, topY), fine.width)
                drawLine(line.copy(alpha = .70f), Offset(centerX + size.width * .12f, baseY), Offset(centerX + size.width * .06f, topY), fine.width)
                // Summit temple platform
                val templeWidth = size.width * .16f
                val templeHeight = size.height * .08f
                drawRect(
                    color = line.copy(alpha = .75f),
                    topLeft = Offset(centerX - templeWidth * .5f, topY - templeHeight),
                    size = androidx.compose.ui.geometry.Size(templeWidth, templeHeight),
                    style = fine,
                )
                // Summit radiant star
                val starCenter = Offset(centerX, topY - templeHeight - size.height * .06f)
                drawCircle(CosmicGoldSoft.copy(alpha = .95f), radius * .09f, starCenter)
                val starR = radius * .38f
                drawLine(CosmicGoldSoft.copy(alpha = .75f), starCenter - Offset(starR, 0f), starCenter + Offset(starR, 0f), fine.width * 1.2f)
                drawLine(CosmicGoldSoft.copy(alpha = .75f), starCenter - Offset(0f, starR), starCenter + Offset(0f, starR), fine.width * 1.2f)
                val starDiag = starR * .5f
                drawLine(CosmicGoldSoft.copy(alpha = .50f), starCenter - Offset(starDiag, starDiag), starCenter + Offset(starDiag, starDiag), fine.width)
                drawLine(CosmicGoldSoft.copy(alpha = .50f), starCenter - Offset(starDiag, -starDiag), starCenter + Offset(starDiag, -starDiag), fine.width)
            }
            CosmicOrnament.ASTROLABE_RING -> {
                // Concentric calibrated astrolabe ring with degree ticks and radiant star
                drawCircle(line.copy(alpha = .75f), radius, center, style = fine)
                drawCircle(line.copy(alpha = .50f), radius * .88f, center, style = fine)
                drawCircle(line.copy(alpha = .65f), radius * .65f, center, style = fine)
                drawCircle(line.copy(alpha = .40f), radius * .38f, center, style = fine)
                // Degree tick marks
                repeat(24) { i ->
                    val angle = Math.toRadians(i * 15.0)
                    val cos = kotlin.math.cos(angle).toFloat()
                    val sin = kotlin.math.sin(angle).toFloat()
                    val tickLen = if (i % 6 == 0) radius * .12f else radius * .06f
                    val outer = Offset(center.x + cos * radius, center.y + sin * radius)
                    val inner = Offset(center.x + cos * (radius - tickLen), center.y + sin * (radius - tickLen))
                    drawLine(line.copy(alpha = if (i % 6 == 0) .8f else .45f), inner, outer, fine.width)
                }
                // Diagonal crosshairs
                val crossR = radius * 1.15f
                drawLine(line.copy(alpha = .35f), center - Offset(crossR, 0f), center + Offset(crossR, 0f), fine.width)
                drawLine(line.copy(alpha = .35f), center - Offset(0f, crossR), center + Offset(0f, crossR), fine.width)
                // Central radiant star
                drawCircle(CosmicGoldSoft.copy(alpha = .95f), radius * .08f, center)
                val starR = radius * .32f
                drawLine(CosmicGoldSoft.copy(alpha = .80f), center - Offset(starR, 0f), center + Offset(starR, 0f), fine.width * 1.2f)
                drawLine(CosmicGoldSoft.copy(alpha = .80f), center - Offset(0f, starR), center + Offset(0f, starR), fine.width * 1.2f)
                val starDiag = starR * .5f
                drawLine(CosmicGoldSoft.copy(alpha = .55f), center - Offset(starDiag, starDiag), center + Offset(starDiag, starDiag), fine.width)
                drawLine(CosmicGoldSoft.copy(alpha = .55f), center - Offset(starDiag, -starDiag), center + Offset(starDiag, -starDiag), fine.width)
            }
        }
    }
}


