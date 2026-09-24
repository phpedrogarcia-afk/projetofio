package com.projetofio.app.ui.theme.sereno

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.projetofio.app.ui.theme.SerenoOxidizedGold
import kotlin.math.cos
import kotlin.math.sin

/**
 * Família canônica de ícones vetoriais do Tema Sereno.
 * Compartilham a mesma espessura (1.5dp), mesma terminação arredondada,
 * caixa de 24x24dp e gramática de instrumento analógico de observatório/arquivo.
 */

private fun Modifier.serenoIconSemantics(contentDescription: String?): Modifier =
    if (contentDescription != null) {
        semantics {
            this.contentDescription = contentDescription
            this.role = Role.Image
        }
    } else {
        clearAndSetSemantics { }
    }

@Composable
fun SerenoIconWrite(
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
    tint: Color = SerenoOxidizedGold,
    contentDescription: String? = null,
) {
    Canvas(modifier = modifier.size(size).serenoIconSemantics(contentDescription)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = Stroke(width = 1.5f * density, cap = StrokeCap.Round, join = StrokeJoin.Round)

        // Folha / Prancheta
        val sheet = Path().apply {
            moveTo(w * 0.22f, h * 0.15f)
            lineTo(w * 0.65f, h * 0.15f)
            lineTo(w * 0.65f, h * 0.35f)
            lineTo(w * 0.85f, h * 0.35f)
            lineTo(w * 0.85f, h * 0.85f)
            lineTo(w * 0.22f, h * 0.85f)
            close()
        }
        drawPath(path = sheet, color = tint.copy(alpha = 0.65f), style = stroke)

        // Lápis / Pena apontando
        val pen = Path().apply {
            moveTo(w * 0.40f, h * 0.60f)
            lineTo(w * 0.78f, h * 0.22f)
            lineTo(w * 0.88f, h * 0.32f)
            lineTo(w * 0.50f, h * 0.70f)
            lineTo(w * 0.35f, h * 0.75f)
            close()
        }
        drawPath(path = pen, color = tint, style = stroke)

        // Linhas de escrita na folha
        drawLine(tint.copy(alpha = 0.5f), Offset(w * 0.32f, h * 0.45f), Offset(w * 0.50f, h * 0.45f), stroke.width * 0.8f, cap = StrokeCap.Round)
        drawLine(tint.copy(alpha = 0.5f), Offset(w * 0.32f, h * 0.55f), Offset(w * 0.45f, h * 0.55f), stroke.width * 0.8f, cap = StrokeCap.Round)
    }
}

@Composable
fun SerenoIconArchive(
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
    tint: Color = SerenoOxidizedGold,
    contentDescription: String? = null,
) {
    Canvas(modifier = modifier.size(size).serenoIconSemantics(contentDescription)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = Stroke(width = 1.5f * density, cap = StrokeCap.Round, join = StrokeJoin.Round)

        // Gaveteiro / Caixa de arquivo
        val box = Path().apply {
            moveTo(w * 0.18f, h * 0.32f)
            lineTo(w * 0.38f, h * 0.32f)
            lineTo(w * 0.46f, h * 0.22f)
            lineTo(w * 0.82f, h * 0.22f)
            lineTo(w * 0.82f, h * 0.80f)
            lineTo(w * 0.18f, h * 0.80f)
            close()
        }
        drawPath(path = box, color = tint, style = stroke)

        // Puxador / Placa de metal central
        val handle = Path().apply {
            moveTo(w * 0.38f, h * 0.52f)
            lineTo(w * 0.62f, h * 0.52f)
            lineTo(w * 0.62f, h * 0.62f)
            lineTo(w * 0.38f, h * 0.62f)
            close()
        }
        drawPath(path = handle, color = tint.copy(alpha = 0.8f), style = Stroke(width = 1.2f * density, cap = StrokeCap.Round))
    }
}

@Composable
fun SerenoIconUser(
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
    tint: Color = SerenoOxidizedGold,
    contentDescription: String? = null,
) {
    Canvas(modifier = modifier.size(size).serenoIconSemantics(contentDescription)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = Stroke(width = 1.5f * density, cap = StrokeCap.Round, join = StrokeJoin.Round)

        // Cabeça / Círculo
        drawCircle(
            color = tint,
            radius = w * 0.20f,
            center = Offset(w * 0.5f, h * 0.34f),
            style = stroke,
        )

        // Ombros / Ficha de busto
        val shoulders = Path().apply {
            moveTo(w * 0.20f, h * 0.82f)
            cubicTo(
                w * 0.20f, h * 0.62f,
                w * 0.80f, h * 0.62f,
                w * 0.80f, h * 0.82f,
            )
        }
        drawPath(path = shoulders, color = tint, style = stroke)
    }
}

@Composable
fun SerenoIconSettings(
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
    tint: Color = SerenoOxidizedGold,
    contentDescription: String? = null,
) {
    Canvas(modifier = modifier.size(size).serenoIconSemantics(contentDescription)) {
        val w = this.size.width
        val h = this.size.height
        val center = Offset(w * 0.5f, h * 0.5f)
        val stroke = Stroke(width = 1.5f * density, cap = StrokeCap.Round, join = StrokeJoin.Round)

        // Círculo interno
        drawCircle(
            color = tint,
            radius = w * 0.16f,
            center = center,
            style = stroke,
        )

        // Dentes da engrenagem mecânica (6 dentes)
        val outerRadius = w * 0.36f
        val innerRadius = w * 0.26f
        val gearPath = Path()
        for (i in 0 until 6) {
            val angleMid = (i * 60.0) * (Math.PI / 180.0)
            val angleA = (i * 60.0 - 15.0) * (Math.PI / 180.0)
            val angleB = (i * 60.0 + 15.0) * (Math.PI / 180.0)
            val angleNextA = ((i + 1) * 60.0 - 15.0) * (Math.PI / 180.0)

            val pA = Offset((center.x + innerRadius * cos(angleA)).toFloat(), (center.y + innerRadius * sin(angleA)).toFloat())
            val pTopA = Offset((center.x + outerRadius * cos(angleA)).toFloat(), (center.y + outerRadius * sin(angleA)).toFloat())
            val pTopB = Offset((center.x + outerRadius * cos(angleB)).toFloat(), (center.y + outerRadius * sin(angleB)).toFloat())
            val pB = Offset((center.x + innerRadius * cos(angleB)).toFloat(), (center.y + innerRadius * sin(angleB)).toFloat())
            val pNextA = Offset((center.x + innerRadius * cos(angleNextA)).toFloat(), (center.y + innerRadius * sin(angleNextA)).toFloat())

            if (i == 0) gearPath.moveTo(pA.x, pA.y)
            gearPath.lineTo(pTopA.x, pTopA.y)
            gearPath.lineTo(pTopB.x, pTopB.y)
            gearPath.lineTo(pB.x, pB.y)
            gearPath.lineTo(pNextA.x, pNextA.y)
        }
        gearPath.close()
        drawPath(path = gearPath, color = tint, style = stroke)
    }
}

@Composable
fun SerenoIconTime(
    modifier: Modifier = Modifier,
    size: Dp = 18.dp,
    tint: Color = SerenoOxidizedGold,
    contentDescription: String? = null,
) {
    Canvas(modifier = modifier.size(size).serenoIconSemantics(contentDescription)) {
        val w = this.size.width
        val h = this.size.height
        val center = Offset(w * 0.5f, h * 0.5f)
        val radius = w * 0.42f
        val stroke = Stroke(width = 1.4f * density, cap = StrokeCap.Round)

        drawCircle(color = tint, radius = radius, center = center, style = stroke)

        // 4 pontos cardeais
        for (i in 0 until 4) {
            val angle = (i * 90.0) * (Math.PI / 180.0)
            val p1 = Offset((center.x + radius * 0.70f * cos(angle)).toFloat(), (center.y + radius * 0.70f * sin(angle)).toFloat())
            val p2 = Offset((center.x + radius * 0.90f * cos(angle)).toFloat(), (center.y + radius * 0.90f * sin(angle)).toFloat())
            drawLine(tint, p1, p2, strokeWidth = 1f * density)
        }

        // Ponteiros às 09:41
        val hAngle = (-120.0) * (Math.PI / 180.0)
        val mAngle = (60.0) * (Math.PI / 180.0)
        drawLine(tint, center, Offset((center.x + radius * 0.50f * cos(hAngle)).toFloat(), (center.y + radius * 0.50f * sin(hAngle)).toFloat()), strokeWidth = 1.3f * density, cap = StrokeCap.Round)
        drawLine(tint, center, Offset((center.x + radius * 0.70f * cos(mAngle)).toFloat(), (center.y + radius * 0.70f * sin(mAngle)).toFloat()), strokeWidth = 1.1f * density, cap = StrokeCap.Round)
    }
}

@Composable
fun SerenoIconLock(
    modifier: Modifier = Modifier,
    size: Dp = 16.dp,
    tint: Color = SerenoOxidizedGold,
    contentDescription: String? = null,
) {
    Canvas(modifier = modifier.size(size).serenoIconSemantics(contentDescription)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = Stroke(width = 1.4f * density, cap = StrokeCap.Round, join = StrokeJoin.Round)

        // Arco do cadeado
        val shackle = Path().apply {
            moveTo(w * 0.30f, h * 0.28f)
            cubicTo(
                w * 0.30f, h * 0.10f,
                w * 0.70f, h * 0.10f,
                w * 0.70f, h * 0.28f,
            )
            lineTo(w * 0.70f, h * 0.45f)
        }
        drawPath(path = shackle, color = tint, style = stroke)

        // Corpo do cadeado
        val body = Path().apply {
            moveTo(w * 0.20f, h * 0.45f)
            lineTo(w * 0.80f, h * 0.45f)
            lineTo(w * 0.80f, h * 0.88f)
            lineTo(w * 0.20f, h * 0.88f)
            close()
        }
        drawPath(path = body, color = tint, style = stroke)

        // Buraco da fechadura
        drawCircle(tint, radius = 1.2f * density, center = Offset(w * 0.5f, h * 0.62f))
        drawLine(tint, Offset(w * 0.5f, h * 0.62f), Offset(w * 0.5f, h * 0.75f), strokeWidth = 1.2f * density, cap = StrokeCap.Round)
    }
}

@Composable
fun SerenoIconHourglass(
    modifier: Modifier = Modifier,
    size: Dp = 16.dp,
    tint: Color = SerenoOxidizedGold,
    contentDescription: String? = null,
) {
    Canvas(modifier = modifier.size(size).serenoIconSemantics(contentDescription)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = Stroke(width = 1.4f * density, cap = StrokeCap.Round, join = StrokeJoin.Round)

        // Molduras superior e inferior
        drawLine(tint, Offset(w * 0.20f, h * 0.15f), Offset(w * 0.80f, h * 0.15f), stroke.width, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.20f, h * 0.85f), Offset(w * 0.80f, h * 0.85f), stroke.width, cap = StrokeCap.Round)

        // Corpo de vidro
        val glass = Path().apply {
            moveTo(w * 0.25f, h * 0.15f)
            lineTo(w * 0.75f, h * 0.15f)
            lineTo(w * 0.55f, h * 0.50f)
            lineTo(w * 0.75f, h * 0.85f)
            lineTo(w * 0.25f, h * 0.85f)
            lineTo(w * 0.45f, h * 0.50f)
            close()
        }
        drawPath(path = glass, color = tint, style = stroke)
    }
}

@Composable
fun SerenoIconSearch(
    modifier: Modifier = Modifier,
    size: Dp = 18.dp,
    tint: Color = SerenoOxidizedGold,
    contentDescription: String? = null,
) {
    Canvas(modifier = modifier.size(size).serenoIconSemantics(contentDescription)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = Stroke(width = 1.4f * density, cap = StrokeCap.Round)

        val radius = w * 0.30f
        val center = Offset(w * 0.42f, h * 0.42f)
        drawCircle(tint, radius = radius, center = center, style = stroke)

        val handleAngle = (45.0) * (Math.PI / 180.0)
        val p1 = Offset((center.x + radius * cos(handleAngle)).toFloat(), (center.y + radius * sin(handleAngle)).toFloat())
        val p2 = Offset(w * 0.85f, h * 0.85f)
        drawLine(tint, p1, p2, strokeWidth = 1.6f * density, cap = StrokeCap.Round)
    }
}

@Composable
fun SerenoIconPin(
    modifier: Modifier = Modifier,
    size: Dp = 16.dp,
    tint: Color = SerenoOxidizedGold,
    contentDescription: String? = null,
) {
    Canvas(modifier = modifier.size(size).serenoIconSemantics(contentDescription)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = Stroke(width = 1.3f * density, cap = StrokeCap.Round)

        val pinHead = Path().apply {
            moveTo(w * 0.35f, h * 0.20f)
            lineTo(w * 0.65f, h * 0.20f)
            lineTo(w * 0.60f, h * 0.50f)
            lineTo(w * 0.75f, h * 0.55f)
            lineTo(w * 0.25f, h * 0.55f)
            lineTo(w * 0.40f, h * 0.50f)
            close()
        }
        drawPath(path = pinHead, color = tint, style = stroke)
        drawLine(tint, Offset(w * 0.50f, h * 0.55f), Offset(w * 0.50f, h * 0.85f), strokeWidth = 1.3f * density, cap = StrokeCap.Round)
    }
}
