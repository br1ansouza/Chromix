package com.br1ansouza.chromix.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics

/** Letreiro de oficina, com sombra deslocada e três pinceladas nas cores do RS. */
@Composable
internal fun ChromixLettering(modifier: Modifier) {
    val script = remember {
        Path().apply {
            moveTo(67f, 26f)
            cubicTo(72f, -2f, 21f, 8f, 14f, 51f)
            cubicTo(8f, 85f, 39f, 88f, 59f, 62f)
            moveTo(89f, 13f)
            lineTo(74f, 76f)
            moveTo(81f, 49f)
            cubicTo(95f, 27f, 116f, 29f, 110f, 51f)
            lineTo(104f, 76f)
            moveTo(135f, 35f)
            lineTo(125f, 76f)
            moveTo(132f, 51f)
            quadraticTo(146f, 32f, 156f, 35f)
            moveTo(197f, 54f)
            cubicTo(191f, 85f, 154f, 85f, 161f, 54f)
            cubicTo(167f, 26f, 203f, 26f, 197f, 54f)
            moveTo(224f, 35f)
            lineTo(214f, 76f)
            moveTo(220f, 51f)
            cubicTo(233f, 28f, 253f, 29f, 248f, 49f)
            lineTo(241f, 76f)
            moveTo(248f, 49f)
            cubicTo(262f, 28f, 281f, 29f, 275f, 51f)
            lineTo(269f, 76f)
            moveTo(301f, 35f)
            lineTo(291f, 76f)
            moveTo(323f, 35f)
            lineTo(348f, 76f)
            moveTo(356f, 35f)
            lineTo(314f, 76f)
        }
    }
    Canvas(modifier.semantics { contentDescription = "Chromix" }) {
        val unit = minOf(size.width / 376, size.height / 127)
        translate((size.width - 376 * unit) / 2, (size.height - 127 * unit) / 2) {
            scale(unit, Offset.Zero) {
                rotate(-4f, Offset(188f, 62f)) {
                    val ink = Color(0xFF071B2D)
                    val cream = Color(0xFFFFF0CB)
                    fun layer(color: Color, thickness: Float) {
                        drawPath(script, color, style = Stroke(thickness, cap = StrokeCap.Round, join = StrokeJoin.Round))
                        drawCircle(color, thickness / 2 + 1, Offset(306f, 13f))
                    }
                    translate(0f, 6f) { layer(ink, 23f) }
                    layer(ink, 22f)
                    layer(cream, 15f)
                    listOf(0xFF46E59B, 0xFFFF5154, 0xFFFFC247).forEachIndexed { i, color ->
                        val x = 26f + i * 104f
                        val y = 111f - i * 5f
                        drawLine(Color(color), Offset(x, y), Offset(x + 100f, y - 5f), 6f)
                    }
                }
            }
        }
    }
}
