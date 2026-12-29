package com.br1ansouza.chromix.ui.game

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate

object BallPalette {
    // A sombra muda de matiz junto com o vidro para manter a saturação nas bordas.
    private class Glass(val name: String, light: Long, body: Long, shade: Long, edge: Long) {
        val color = Color(body)
        val tones = listOf(Color(light), color, Color(shade), Color(edge))
    }

    private val glasses = listOf(
        Glass("vermelho", 0xFFFFA178, 0xFFFF3337, 0xFFB50030, 0xFF74052D),
        Glass("turquesa", 0xFFBCFFF0, 0xFF00E9CF, 0xFF0098A7, 0xFF045275),
        Glass("amarelo", 0xFFFFFBB1, 0xFFFFDA14, 0xFFE89A00, 0xFFAF5802),
        Glass("azul", 0xFF99DDFF, 0xFF3282FF, 0xFF1434CD, 0xFF100E7D),
        Glass("laranja", 0xFFFFD98A, 0xFFFF8216, 0xFFEE4200, 0xFF902800),
        Glass("verde", 0xFF9AFF9A, 0xFF12CD52, 0xFF008442, 0xFF004332),
        Glass("rosa", 0xFFFFBAEF, 0xFFFF53BC, 0xFFCE0979, 0xFF80045C),
        Glass("violeta", 0xFFE5C0FF, 0xFFAC58FF, 0xFF6F10C8, 0xFF390879),
        Glass("pérola", 0xFFFFFFFF, 0xFFFFF6EA, 0xFFC4CAD9, 0xFF777F9B),
        Glass("verde-limão", 0xFFEEFFA3, 0xFFBAF321, 0xFF74AA06, 0xFF426000),
    )

    fun nameOf(colorId: Int) = glasses[colorId].name
    fun colorOf(colorId: Int) = glasses[colorId].color

    // Coordenadas locais para manter a mesma iluminação no tubo e durante o voo.
    fun DrawScope.drawBall(colorId: Int, center: Offset, radius: Float) {
        val tones = glasses[colorId].tones
        val r = radius
        translate(center.x, center.y) {
            drawCircle(Color(0x78010D20), r * 1.04f, Offset(0f, r * 0.065f))
            drawCircle(
                Brush.radialGradient(tones, Offset(-0.24f * r, -0.42f * r), 1.52f * r),
                r, Offset.Zero,
            )
            // Luz refratada na base da esfera e reflexo fino no lado direito.
            drawCircle(
                Brush.radialGradient(
                    listOf(tones.first().copy(alpha = 0.80f), Color.Transparent),
                    Offset(0.12f * r, 0.82f * r), r * 0.68f,
                ), r, Offset.Zero,
            )
            drawArc(tones.first(), 12f, 112f, false, Offset(-0.87f * r, -0.87f * r),
                Size(1.74f * r, 1.74f * r), alpha = 0.56f, style = Stroke(r * 0.05f, cap = StrokeCap.Round))
            drawCircle(Color(0x70FFFFFF), r * 0.98f, Offset.Zero, style = Stroke(r * 0.035f))
            rotate(-28f, Offset.Zero) {
                drawOval(
                    Brush.verticalGradient(listOf(Color(0xB0FFFFFF), Color.Transparent), -0.92f * r, -0.16f * r),
                    Offset(-0.65f * r, -0.92f * r), Size(1.30f * r, 0.84f * r),
                )
                drawOval(Color(0xEEFFFFFF), Offset(-0.36f * r, -0.80f * r), Size(0.48f * r, 0.20f * r))
                drawCircle(Color.White, r * 0.075f, Offset(0.30f * r, -0.67f * r))
            }
        }
    }
}
