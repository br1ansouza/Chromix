package com.br1ansouza.chromix.ui.theme

import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.dp
import kotlin.random.Random

private val ChromixColorScheme = darkColorScheme(
    primary = Color(0xFF60E2C6),
    onPrimary = Color(0xFF072C2B),
    secondary = Color(0xFFFFC369),
    onSecondary = Color(0xFF331D06),
    background = Color(0xFF081320),
    onBackground = Color(0xFFF4F8FF),
    surface = Color(0xFF172839),
    onSurface = Color(0xFFF4F8FF),
    onSurfaceVariant = Color(0xFFB5C5D6),
    outline = Color(0xFF4F677C),
    error = Color(0xFFFF797F),
)

@Composable
fun ChromixTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = ChromixColorScheme) {
        Surface(color = ChromixColorScheme.background, content = content)
    }
}

fun Modifier.nightSky(): Modifier = background(
    Brush.verticalGradient(listOf(Color(0xFF142B40), ChromixColorScheme.background))
)

// Céu no fim do dia e duas coxilhas desenhadas uma vez por tamanho de tela.
fun Modifier.pampa(): Modifier = drawWithCache {
    val w = size.width
    val h = size.height
    val sky = Brush.verticalGradient(
        0f to Color(0xFF0B1829), 0.26f to Color(0xFF234455),
        0.46f to Color(0xFFB86B4A), 0.6f to Color(0xFF142838),
    )
    val random = Random(42)
    val stars = List(65) { Offset(random.nextFloat() * w, random.nextFloat() * h * 0.4f) }
    val hills = Path().apply {
        moveTo(0f, h * 0.41f)
        cubicTo(w * 0.27f, h * 0.39f, w * 0.48f, h * 0.56f, w, h * 0.42f)
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    val field = Path().apply {
        moveTo(0f, h * 0.48f)
        cubicTo(w * 0.41f, h * 0.55f, w * 0.75f, h * 0.41f, w, h * 0.46f)
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    val shadow = Brush.verticalGradient(
        listOf(Color(0xFF102537), ChromixColorScheme.background), startY = h * 0.45f
    )
    onDrawBehind {
        drawRect(sky)
        stars.forEachIndexed { i, center ->
            drawCircle(Color.White.copy(alpha = 0.4f), (0.5f + i % 3 * 0.3f).dp.toPx(), center)
        }
        drawPath(hills, Color(0xFF293746))
        drawPath(field, shadow)
    }
}
