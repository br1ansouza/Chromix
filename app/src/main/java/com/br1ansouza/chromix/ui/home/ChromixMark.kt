package com.br1ansouza.chromix.ui.home

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun ChromixMark(modifier: Modifier = Modifier) {
    val loop = rememberInfiniteTransition(label = "Chromix")
    val phase by loop.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3600, easing = LinearEasing)),
        label = "Troca de bolinhas",
    )
    Canvas(modifier.graphicsLayer()) { drawChromixMark(phase) }
}

private val ink = Color(0xFF081932)
private val ivory = Color(0xFFFFF5D7)
private val mint = listOf(Color(0xFF97FFCF), Color(0xFF20E3AB), Color(0xFF008B92))
private val cherry = listOf(Color(0xFFFF9D79), Color(0xFFFF4E60), Color(0xFFB81561))
private val sun = listOf(Color(0xFFFFF892), Color(0xFFFFBD24), Color(0xFFEE6419))
private val sky = listOf(Color(0xFFB3FAFF), Color(0xFF35BCFF), Color(0xFF3E46CE))

/** Desenho em 240 unidades, independente da resolução. Uma volta tem duas trocas. */
internal fun DrawScope.drawChromixMark(phase: Float) {
    val side = size.minDimension
    translate((size.width - side) / 2, (size.height - side) / 2) {
        scale(side / 240f, pivot = Offset.Zero) {
            val exchange = phase * 2
            val direction = if (exchange in 0.5f..<1.5f) -1f else 1f
            val time = (exchange + 0.5f) % 1f * 2 - 1f
            val beat = cos(phase * 4 * PI).toFloat()
            sparkle(Offset(26f, 71f), 9f + beat * 3f)
            sparkle(Offset(206f, 43f), 10f - beat * 3f)
            sparkle(Offset(221f, 67f), 4.5f + beat)
            drawCircle(ivory, 2.6f, Offset(46f, 45f))

            // A boca fica atrás das bolas no salto e a borda frontal as encobre na queda.
            tubeBack(66f)
            tubeBack(174f)
            marble(Offset(66f, 192f), mint)
            marble(Offset(174f, 192f), cherry)
            jump(time, direction, 29f, sun)
            jump(time, -direction, 82f, sky)
            tubeFront(66f)
            tubeFront(174f)
        }
    }
}

private fun DrawScope.jump(time: Float, direction: Float, apex: Float, colors: List<Color>) {
    // O deslocamento horizontal só começa quando a esfera já passou pela boca.
    val flight = (time / 0.6f).coerceIn(-1f, 1f)
    val x = 120 + direction * 54 * sin(flight * (PI.toFloat() / 2))
    val t = abs(time)
    val y = when {
        t <= 0.6f -> apex + (90 - apex) * flight * flight
        t <= 0.82f -> {
            val fall = (t - 0.6f) / 0.22f
            90 + 54 * fall * (0.65f + 0.35f * fall)
        }
        t <= 0.95f -> 144 - 4 * sin((t - 0.82f) / 0.13f * PI).toFloat()
        else -> 144f
    }
    marble(Offset(x, y), colors)
}

private fun DrawScope.marble(center: Offset, colors: List<Color>) {
    drawCircle(ink, 24.5f, center)
    drawCircle(
        Brush.radialGradient(colors, center - Offset(6f, 9f), 31f),
        22.5f,
        center,
    )
    drawArc(
        Color.White, 204f, 45f, false, center - Offset(15f, 15f),
        Size(30f, 30f), style = Stroke(4.5f, cap = StrokeCap.Round),
    )
    drawCircle(Color.White, 2f, center + Offset(1f, -15f))
    drawArc(
        colors.first(), 25f, 42f, false, center - Offset(18f, 18f),
        Size(36f, 36f), alpha = 0.7f, style = Stroke(2f, cap = StrokeCap.Round),
    )
}

private fun DrawScope.tubeBack(x: Float) {
    val vessel = Path().apply {
        moveTo(x - 32, 114f)
        lineTo(x - 32, 192f)
        arcTo(Rect(x - 32, 160f, x + 32, 224f), 180f, -180f, false)
        lineTo(x + 32, 114f)
        close()
    }
    val edge = Brush.horizontalGradient(
        0f to Color(0xFF78BDE5), 0.24f to Color.White, 0.72f to ivory, 1f to Color(0xFF7FE1F0),
        startX = x - 32, endX = x + 32,
    )
    drawPath(vessel, ink, style = Stroke(12f))
    drawPath(vessel, Color(0xFF16345A))
    drawPath(vessel, edge, style = Stroke(5f))
    val mouth = Offset(x - 39, 102f)
    drawOval(ink, mouth, Size(78f, 20f))
    drawOval(ink, mouth, Size(78f, 20f), style = Stroke(11f))
    drawOval(edge, mouth, Size(78f, 20f), style = Stroke(5f))
}

private fun DrawScope.tubeFront(x: Float) {
    val mouth = Offset(x - 39, 102f)
    drawArc(ink, 0f, 180f, false, mouth, Size(78f, 20f), style = Stroke(11f))
    drawArc(
        Brush.horizontalGradient(
            listOf(Color(0xFF7BD3EE), Color.White, ivory, Color(0xFF96E9F0)),
            startX = x - 39, endX = x + 39,
        ),
        0f, 180f, false, mouth, Size(78f, 20f), style = Stroke(5f),
    )
    drawLine(Color(0xAAACF2FF), Offset(x - 27, 132f), Offset(x - 27, 173f), 2.5f, StrokeCap.Round)
    drawLine(ivory, Offset(x - 27, 181f), Offset(x - 27, 185f), 2.5f, StrokeCap.Round)
}

private fun DrawScope.sparkle(center: Offset, r: Float) {
    translate(center.x, center.y) {
        val star = Path().apply {
            moveTo(0f, -r * 1.3f)
            quadraticTo(0f, 0f, r, 0f)
            quadraticTo(0f, 0f, 0f, r * 1.3f)
            quadraticTo(0f, 0f, -r, 0f)
            quadraticTo(0f, 0f, 0f, -r * 1.3f)
            close()
        }
        drawPath(star, ivory)
    }
}
