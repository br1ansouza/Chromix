package com.br1ansouza.chromix.ui.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Três fogos nas cores da bandeira, sobre o pôr do sol. A animação termina sozinha. */
@Composable
internal fun Modifier.victorySky(): Modifier {
    val elapsed = remember { Animatable(0f) }
    LaunchedEffect(Unit) { elapsed.animateTo(3.2f, tween(3200, easing = LinearEasing)) }
    return drawWithCache {
        val colors = listOf(Color(0xFF50E89B), Color(0xFFFF6254), Color(0xFFFFCD59))
        val centers = listOf(
            Offset(size.width * 0.16f, size.height * 0.11f),
            Offset(size.width * 0.83f, size.height * 0.09f),
            Offset(size.width * 0.52f, size.height * 0.07f),
        )
        val random = Random(51)
        val velocities = List(46) { index ->
            val angle = (2 * PI * index / 46).toFloat()
            Offset(cos(angle), sin(angle)) * ((0.07f + random.nextFloat() * 0.17f) * size.width)
        }
        onDrawBehind {
            centers.forEachIndexed { i, center ->
                val t = elapsed.value - i * 0.68f
                val color = colors[i]
                if (t in 0f..1.6f) {
                    val fade = 1f - t / 1.6f
                    val fall = Offset(0f, size.height * t * t * 0.054f)
                    drawCircle(color, size.width * 0.18f * t, center, fade * fade * 0.07f)
                    velocities.forEachIndexed { j, velocity ->
                        val ray = velocity * (1f - fade * fade)
                        val tip = center + ray + fall
                        val tail = tip - velocity * (fade * 0.14f) - fall * 0.12f
                        drawLine(color, tail, tip, 1.7.dp.toPx(), StrokeCap.Round, alpha = fade)
                        if (j % 3 == 0) drawCircle(Color.White, 1.2.dp.toPx(), tip, fade)
                    }
                }
            }
        }
    }.graphicsLayer()
}
