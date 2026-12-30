package com.br1ansouza.chromix.ui.theme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun Modifier.nightSky() = pampa(night = true)

@Composable
fun Modifier.pampa(night: Boolean = false, celebration: Boolean = false): Modifier {
    // Só o desenho lê o relógio. A composição e o layout do jogo ficam estáveis.
    val clock = rememberInfiniteTransition(label = "Vento do pampa")
    val cycle = clock.animateFloat(
        0f, 1f, infiniteRepeatable(tween(36000, easing = LinearEasing)), label = "Céu e campo"
    )
    return graphicsLayer().drawWithCache {
        val w = size.width
        val h = size.height
        val ridge = h * when {
            night -> 0.85f
            celebration -> 0.48f
            else -> 0.44f
        }
        val scale = minOf(w, h * 0.62f)
        val sky = if (night) Brush.verticalGradient(
            0f to Color(0xFF07152D), 0.54f to Color(0xFF11283D),
            0.86f to Color(0xFF254456), 1f to Color(0xFF081320),
        ) else if (celebration) Brush.verticalGradient(
            0f to Color(0xFF081537), 0.22f to Color(0xFF373562),
            0.35f to Color(0xFFB45065), 0.47f to Color(0xFFFFB856),
            0.64f to Color(0xFF101D30),
        ) else Brush.verticalGradient(
            0f to Color(0xFF07132F), 0.19f to Color(0xFF284969),
            0.32f to Color(0xFFAD5C65), 0.44f to Color(0xFFFFAE59),
            0.6f to Color(0xFF142838),
        )
        val sunRadius = scale * if (celebration) 0.106f else 0.066f
        val sun = if (celebration) Offset(w * 0.35f, ridge - sunRadius * 0.45f)
            else Offset(w * 0.098f, ridge - sunRadius)
        val halo = Brush.radialGradient(
            listOf(Color(0xAFFFF48A), Color(0x66FF863F), Color.Transparent), sun, w * 0.4f,
        )
        val hills = List(4) { i ->
            val y = ridge + i * h * 0.025f
            val rise = h * (if (i % 2 == 0) -0.047f else 0.045f)
            Path().apply {
                moveTo(0f, y)
                cubicTo(w * 0.34f, y + rise, w * 0.65f, y - rise * 1.8f, w, y + rise * 0.23f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
        }
        val layers = if (night) listOf(0xFF1B3546, 0xFF132939, 0xFF0E2131, 0xFF081524)
            else listOf(0xFF814555, 0xFF472F49, 0xFF242A40, 0xFF101D30)
        val random = Random(42)
        val stars = List(105) { Offset(random.nextFloat() * w, random.nextFloat() * ridge * 0.88f) }
        val lights = List(18) { Offset(random.nextFloat(), random.nextFloat()) }
        val blades = List(124) { random.nextFloat() * 0.065f + 0.015f }
        val ink = Color(0xFF061222)
        val path = Path()
        onDrawBehind {
            val phase = cycle.value + if (celebration) 0.12f else 0f
            val a = phase * (2 * PI).toFloat()
            drawRect(sky)
            stars.forEachIndexed { i, point ->
                val twinkle = sin(a * (4 + i % 5) + i * 3.7f)
                val light = (0.55f + 0.35f * twinkle) * (1f - point.y / ridge)
                val r = (0.45f + (i % 4) * 0.22f).dp.toPx()
                drawCircle(Color.White, r, point, light)
                if (i % 9 == 0) drawCircle(Color(0xFF98DEFF), r * 3, point, light * 0.17f)
            }
            if (!night) {
                drawCircle(halo, w * 0.4f, sun)
                drawCircle(Color(0xFFFFE4A0), sunRadius, sun)
                // Faixas finas de nuvens atravessam o disco solar.
                repeat(13) { i ->
                    val x = ((phase + i * 0.38f) % 1f * 1.55f - 0.4f) * w
                    val y = ridge * (0.68f + 0.024f * i)
                    drawLine(Color(0x50FFBD90), Offset(x, y), Offset(x + w * (0.15f + i % 4 * 0.06f), y),
                        (1 + i % 3).dp.toPx(), StrokeCap.Round)
                }
                // Bando de quero-queros, com batidas de asa defasadas.
                repeat(5) { i ->
                    val x = (1.25f - ((phase * 2 + 0.19f) % 1f) * 1.6f + i * 0.055f) * w
                    val y = ridge * (if (celebration) 0.79f else 0.72f) + sin(a * 4 + i) * w * 0.02f - i * w * 0.017f
                    val wing = w * (0.012f + 0.006f * cos(i.toFloat()))
                    val flap = wing * sin(a * 62 + i * 1.7f)
                    path.reset()
                    path.moveTo(x - wing, y - flap)
                    path.quadraticTo(x - wing / 2, y - wing / 2, x, y)
                    path.quadraticTo(x + wing / 2, y - wing / 2, x + wing, y - flap)
                    drawPath(path, ink, style = Stroke(1.35.dp.toPx(), cap = StrokeCap.Round))
                }
            } else {
                // Estrela cadente no alto, fora da área das jogadas.
                val t = phase * 4 % 1f * 7
                if (t < 1f) {
                    val point = Offset(w * (0.96f - 0.68f * t), h * (0.006f + 0.12f * t))
                    val tail = point + Offset(w * 0.2f, -h * 0.035f)
                    val glow = sin(t * PI).toFloat()
                    drawLine(Brush.linearGradient(listOf(Color.White, Color.Transparent), point, tail),
                        point, tail, 1.dp.toPx(), alpha = glow * 0.7f)
                    drawCircle(Color.White, 1.6.dp.toPx(), point, glow)
                }
            }
            hills.forEachIndexed { i, hill ->
                drawPath(hill, Color(layers[i]))
                if (i == 0 && !night) windmill(
                    Offset(w * (if (celebration) 0.81f else 0.914f), ridge + h * 0.025f), phase,
                )
                if (i == 2 && celebration) {
                    // Cerca em perspectiva na coxilha mais próxima.
                    val start = Offset(0f, ridge + h * 0.007f)
                    val end = Offset(w * 0.57f, ridge + h * 0.087f)
                    for (j in 0..8) {
                        val t = j / 8f
                        val top = start + (end - start) * t
                        drawLine(ink, top, top + Offset(0f, scale * (0.16f - 0.08f * t)),
                            scale * (0.013f - t * 0.009f), StrokeCap.Round)
                    }
                    for (j in 1..2) {
                        val drop = scale * j * 0.025f
                        drawLine(ink, start + Offset(0f, drop), end + Offset(0f, drop * 0.45f), 1.dp.toPx())
                    }
                }
            }
            // Vaga-lumes sobem entre as hastes de capim.
            lights.forEachIndexed { i, origin ->
                val x = w * (origin.x + sin(i + a * 3) * 0.032f)
                val y = h - w * (0.052f + origin.y * 0.16f + 0.03f * sin(a * 2 + i * 23f))
                val alpha = 0.45f + 0.41f * sin(a * 9 + i)
                drawCircle(Color(0xFFFFCA57), 4.dp.toPx(), Offset(x, y), alpha * 0.17f)
                drawCircle(Color(0xFFFFE589), 1.25.dp.toPx(), Offset(x, y), alpha)
            }
            path.reset()
            blades.forEachIndexed { i, length ->
                val x = w * i / blades.size
                val height = w * length
                val bend = height * (0.26f + 0.26f * sin(a * 12 - i * 0.14f) + 0.12f * sin(i * 37f + a * 22))
                path.moveTo(x, h)
                path.quadraticTo(x, h - height * 0.6f, x + bend, h - height)
                path.lineTo(x + w * 0.012f, h)
                path.close()
            }
            drawPath(path, ink)
        }
    }.graphicsLayer()
}

private fun DrawScope.windmill(base: Offset, phase: Float) {
    val r = minOf(size.width, size.height * 0.62f) * 0.062f
    val hub = base - Offset(0f, r * 2.5f)
    val steel = Color(0xFF292339)
    for (side in -1..1 step 2) {
        val foot = base + Offset(side * r * 0.47f, 0f)
        drawLine(steel, foot, hub, r * 0.085f)
        drawLine(steel, foot, hub + Offset(-side * r * 0.23f, r * 1.25f), r * 0.05f)
    }
    drawCircle(steel, r * 0.15f, hub)
    drawCircle(steel, r * 0.95f, hub, style = Stroke(r * 0.035f))
    rotate(phase * 360 * 6, hub) {
        repeat(12) {
            rotate(it * 30f, hub) {
                drawLine(steel, hub, hub - Offset(0f, r), r * 0.04f)
                drawLine(steel, hub - Offset(0f, r * 0.5f), hub - Offset(r * 0.08f, r), r * 0.16f)
            }
        }
    }
}
