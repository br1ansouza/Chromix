package com.br1ansouza.chromix.ui.game

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate

private val steel = listOf(
    Color(0xFF435670), Color(0xFFEAF8FF), Color(0xFF9CB4CE),
    Color(0xFF526885), Color(0xFF31435D), Color(0xFFAEC3D8),
)

/** O plano de apoio fica em [bottom]. A origem da primeira porca é meio passo acima. */
internal fun DrawScope.drawSpindle(x: Float, bottom: Float, step: Float, capacity: Int) {
    translate(x, bottom) {
        scale(step * (1.4f / 1.2f), step, Offset.Zero) {
            val base = Brush.horizontalGradient(steel, -0.60f, 0.60f)
            val plate = Size(1.2f, 0.18f)
            drawOval(Color(0x88030D19), Offset(-0.63f, 0.11f), Size(1.26f, 0.20f))
            drawRoundRect(base, Offset(-0.60f, 0.01f), Size(1.20f, 0.20f), CornerRadius(0.05f))
            drawOval(base, Offset(-0.60f, 0.10f), plate)
            drawOval(Color(0xFFC3D3E6), Offset(-0.60f, -0.08f), plate)
            drawOval(Color(0xFF445C74), Offset(-0.52f, -0.06f), Size(1.04f, 0.15f))

            val top = -capacity - 0.31f
            val metal = Brush.horizontalGradient(steel, -0.17f, 0.17f)
            drawRoundRect(metal, Offset(-0.17f, top), Size(0.34f, -top + 0.04f), CornerRadius(0.055f))
            // Filetes em relevo: o sombreado e a aresta seguem o mesmo passo.
            repeat(capacity * 5 + 1) { i ->
                val y = top + 0.11f + i * 0.2f
                val a = Offset(-0.165f, y + 0.102f)
                val b = Offset(0.165f, y)
                drawLine(Color(0xFF263C57), a, b, 0.083f, StrokeCap.Round)
                val glint = Offset(0f, 0.043f)
                drawLine(metal, a - glint, b - glint, 0.075f, StrokeCap.Round)
                drawLine(Color(0xB9FFFFFF), a - glint, Offset(-0.045f, y + 0.021f), 0.026f, StrokeCap.Round)
            }
            drawOval(Color(0xFFE5F3FF), Offset(-0.163f, top - 0.037f), Size(0.326f, 0.090f))
        }
    }
}
