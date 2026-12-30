package com.br1ansouza.chromix.ui.game

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object BallPalette {
    // Cada esmalte mantém a própria matiz nas faces em sombra.
    private class Enamel(val name: String, light: Long, body: Long, shade: Long, edge: Long) {
        val color = Color(body)
        val tones = listOf(Color(light), color, Color(shade), Color(edge))
    }

    private val enamels = listOf(
        Enamel("vermelho", 0xFFFFA178, 0xFFFF3337, 0xFFB50030, 0xFF74052D),
        Enamel("turquesa", 0xFFBCFFF0, 0xFF00E9CF, 0xFF0098A7, 0xFF045275),
        Enamel("amarelo", 0xFFFFFBB1, 0xFFFFDA14, 0xFFE89A00, 0xFFAF5802),
        Enamel("azul", 0xFF99DDFF, 0xFF3282FF, 0xFF1434CD, 0xFF100E7D),
        Enamel("laranja", 0xFFFFD98A, 0xFFFF8216, 0xFFEE4200, 0xFF902800),
        Enamel("verde", 0xFF9AFF9A, 0xFF12CD52, 0xFF008442, 0xFF004332),
        Enamel("rosa", 0xFFFFBAEF, 0xFFFF53BC, 0xFFCE0979, 0xFF80045C),
        Enamel("violeta", 0xFFE5C0FF, 0xFFAC58FF, 0xFF6F10C8, 0xFF390879),
        Enamel("pérola", 0xFFFFFFFF, 0xFFFFF6EA, 0xFFC4CAD9, 0xFF777F9B),
        Enamel("verde-limão", 0xFFEEFFA3, 0xFFBAF321, 0xFF74AA06, 0xFF426000),
    )

    fun nameOf(colorId: Int) = enamels[colorId].name
    fun colorOf(colorId: Int) = enamels[colorId].color

    fun DrawScope.drawBall(colorId: Int, center: Offset, radius: Float) {
        drawNut(colorId, center, radius, angle = 0f, threaded = true)
    }

    private class Face(val path: Path, val paint: Brush)
    private val shine = Brush.linearGradient(
        0f to Color.Transparent, 0.20f to Color(0x08FFFFFF),
        0.25f to Color(0x33FFFFFF), 0.34f to Color(0x15FFFFFF),
        0.35f to Color.Transparent, 1f to Color.Transparent,
        start = Offset(-0.30f, -0.95f), end = Offset(0.30f, 0.72f),
    )

    private class Nut(
        val faces: List<Face>,
        val edges: List<Pair<Offset, Offset>>,
        val rims: List<Pair<Offset, Offset>>,
        val cap: Path,
        val topPaint: Brush,
    )

    // A demonstração da abertura redesenha várias porcas paradas por frame.
    // Só recalculamos projeção e gradientes para a peça que está girando.
    private val resting by lazy { enamels.map { project(it, 0f) } }
    private val seam = Stroke(0.06f, join = StrokeJoin.Round)
    private val bevel = Stroke(0.065f, join = StrokeJoin.Round)
    private val cut by lazy {
        Path().apply {
            moveTo(-0.34f, -1.55f)
            lineTo(-0.34f, -1.02f)
            arcTo(Rect(-0.34f, -1.16f, 0.34f, -0.88f), 180f, -180f, false)
            lineTo(0.34f, -1.55f)
            close()
        }
    }

    // Iluminação fixa, faces em perspectiva oblíqua, rotação em torno do eixo do pino.
    private fun project(color: Enamel, angle: Float): Nut {
        val (light, body, shade, dark) = color.tones
        val faces = mutableListOf<Face>()
        val edges = mutableListOf<Pair<Offset, Offset>>()
        val rims = mutableListOf<Pair<Offset, Offset>>()
        val vertices = Array(6) { i ->
            val a = angle + i * (PI.toFloat() / 3f)
            Offset(cos(a), sin(a) * 0.44f)
        }
        val cap = Path()
        val top = Offset(0f, -1.02f)
        // Arredonda os vértices da face superior sem alterar a posição do eixo.
        vertices.forEachIndexed { i, point ->
            val previous = vertices[(i + 5) % 6]
            val next = vertices[(i + 1) % 6]
            val start = top + point * 0.84f + previous * 0.16f
            val end = top + point * 0.84f + next * 0.16f
            if (i == 0) cap.moveTo(start.x, start.y) else cap.lineTo(start.x, start.y)
            cap.quadraticTo(point.x, point.y + top.y, end.x, end.y)
        }
        vertices.forEachIndexed { i, point ->
            val a = top + point
            val next = vertices[(i + 1) % 6]
            if (point.x <= next.x) return@forEachIndexed
            val b = top + next
            val c = point * 1.12f + Offset(0f, -0.82f)
            val d = next * 1.12f + Offset(0f, -0.82f)
            val e = c + Offset(0f, 1.54f)
            val f = d + Offset(0f, 1.54f)
            val g = point + Offset(0f, 0.96f)
            val h = next + Offset(0f, 0.96f)
            fun face(p: Offset, q: Offset, r: Offset, s: Offset, paint: Brush) {
                val facet = Path()
                fun rounded(prev: Offset, tip: Offset, next: Offset) {
                    val before = tip * 0.92f + prev * 0.08f
                    val after = tip * 0.92f + next * 0.08f
                    facet.lineTo(before.x, before.y)
                    facet.quadraticTo(tip.x, tip.y, after.x, after.y)
                }
                val start = p * 0.92f + q * 0.08f
                facet.moveTo(start.x, start.y)
                rounded(p, q, r)
                rounded(q, r, s)
                rounded(r, s, p)
                rounded(s, p, q)
                facet.close()
                faces += Face(facet, paint)
            }
            val normal = (point.x + next.x) * 0.5f
            val enamel = if (normal < 0) lerp(body, light, -normal * 0.56f)
                else lerp(body, shade, normal * 1.15f)
            face(e, f, h, g, Brush.verticalGradient(listOf(shade, dark), e.y, g.y + 0.15f))
            face(c, d, f, e, Brush.verticalGradient(
                0f to lerp(enamel, light, 0.52f),
                0.18f to lerp(enamel, light, 0.16f),
                0.48f to enamel,
                0.85f to lerp(enamel, shade, 0.36f),
                1f to lerp(enamel, shade, 0.67f),
                startY = c.y, endY = e.y,
            ))
            face(a, b, d, c, Brush.horizontalGradient(
                listOf(light, lerp(enamel, light, 0.28f), enamel), d.x, c.x,
            ))
            edges += d to f
            rims += h to g
        }
        cap.close()
        return Nut(faces, edges, rims, cap, Brush.horizontalGradient(listOf(light, body), -1f, 0.8f))
    }

    internal fun DrawScope.drawNut(
        colorId: Int,
        center: Offset,
        radius: Float,
        angle: Float,
        threaded: Boolean,
    ) {
        val (light, _, _, dark) = enamels[colorId].tones
        val nut = if (angle == 0f) resting[colorId] else project(enamels[colorId], angle)
        translate(center.x, center.y) {
            scale(radius * (1.32f / 1.12f), radius, Offset.Zero) {
                nut.faces.forEachIndexed { i, face ->
                    drawPath(face.path, face.paint)
                    drawPath(face.path, face.paint, style = seam)
                    if (i % 3 == 1) drawPath(face.path, shine)
                }
                nut.edges.forEach { (d, f) ->
                    drawLine(light, d, f, 0.07f, StrokeCap.Round, alpha = 0.35f)
                    drawLine(Color.White, d, d + (f - d) * 0.55f, 0.026f, StrokeCap.Round, alpha = 0.65f)
                }
                nut.rims.forEach { (h, g) -> drawLine(dark, h, g, 0.06f, StrokeCap.Round) }
                fun drawCap() {
                    val bore = Rect(-0.40f, -1.18f, 0.40f, -0.86f)
                    drawPath(nut.cap, nut.topPaint)
                    drawPath(nut.cap, light, style = bevel)
                    drawOval(dark, bore.topLeft, bore.size)
                    drawOval(Color(0xFF0A1629), Offset(-0.34f, -1.08f), Size(0.68f, 0.20f))
                    drawArc(light, 0f, 180f, false, bore.topLeft, bore.size, style = Stroke(0.05f))
                }
                // O recorte deixa a haste aparecer pelo furo até a borda da frente.
                if (threaded) clipPath(cut, ClipOp.Difference) { drawCap() } else drawCap()
            }
        }
    }
}
