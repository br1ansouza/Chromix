package com.br1ansouza.chromix.ui.home

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import com.br1ansouza.chromix.domain.Ball
import com.br1ansouza.chromix.domain.GameRules
import com.br1ansouza.chromix.domain.Move
import com.br1ansouza.chromix.domain.Tube
import com.br1ansouza.chromix.ui.game.BallPalette.drawBall
import com.br1ansouza.chromix.ui.game.BallPalette.drawNut
import com.br1ansouza.chromix.ui.game.drawSpindle
import com.br1ansouza.chromix.ui.sound.GameSounds
import kotlin.math.PI
import kotlin.math.sin

// A demonstração não lê nem altera o progresso da partida.
internal object Workshop {
    val moves = listOf(Move(0, 2), Move(4, 0), Move(1, 4), Move(3, 1), Move(2, 3))
    private val initial = listOf(
        listOf(5, 5, 5, 2), listOf(0, 0, 0, 3), emptyList(),
        listOf(2, 2, 2, 0), listOf(3, 3, 3, 5),
    ).mapIndexed { i, colors -> Tube(i, balls = colors.map(::Ball)) }

    val boards = moves.runningFold(initial) { tubes, move ->
        checkNotNull(GameRules.applyGroupMove(tubes, move)).first
    }
}

private const val TURN = 1040f
private const val START = 480f
private const val LOOP = 7200
private const val THREAD = 0.55f
private const val CONTACT = 0.82f

@Composable
internal fun WorkshopDemo(sounds: GameSounds, modifier: Modifier = Modifier) {
    val time = rememberInfiniteTransition(label = "Oficina").animateFloat(
        0f, LOOP.toFloat(), infiniteRepeatable(tween(LOOP, easing = LinearEasing)), label = "Montagem",
    )
    // A primeira demonstração tem som discreto. Deixar o menu aberto não repete o áudio.
    LaunchedEffect(sounds) {
        var previous = -1f
        var finished = false
        snapshotFlow { time.value }.collect { now ->
            if (now < previous) finished = true
            if (!finished) {
                for (i in Workshop.moves.indices) {
                    val start = START + i * TURN
                    fun crossed(t: Float) = previous < t && now >= t && now - t < 100f
                    when {
                        crossed(start) -> sounds.releaseNut()
                        crossed(start + TURN * THREAD) -> sounds.thread()
                        crossed(start + TURN * CONTACT) -> sounds.seat()
                    }
                }
            }
            previous = now
        }
    }
    Canvas(modifier.graphicsLayer()) {
        val unit = minOf(size.width / 280f, size.height / 238f)
        translate((size.width - 280 * unit) / 2, (size.height - 238 * unit) / 2) {
            scale(unit, Offset.Zero) { drawWorkshop(time.value) }
        }
    }
}

private fun DrawScope.drawWorkshop(ms: Float) {
    val turns = ((ms - START) / TURN).coerceIn(0f, Workshop.moves.size.toFloat())
    val index = turns.toInt()
    val t = turns - index
    val board = Workshop.boards[index]
    val move = Workshop.moves.getOrNull(index)
    val step = 36f
    fun x(i: Int) = 28f + 56f * i
    fun y(j: Int) = 226f - (j + 0.5f) * step

    for (pin in board) {
        val i = pin.id
        val reset = ((ms - 6440f - i * 60f) / 480f).coerceIn(0f, 1f)
        val pieces = if (reset > 0.5f) Workshop.boards.first()[i].balls else pin.balls
        val squash = 1f - sin(PI * reset).toFloat()
        val wave = ((ms - 5660f - i * 75f) / 380f).coerceIn(0f, 1f)
        translate(0f, -9f * sin(PI * wave).toFloat()) {
            drawSpindle(x(i), 226f, step, 4)
            if (squash > 0.001f) scale(squash, 1f, Offset(x(i), 0f)) {
                pieces.forEachIndexed { j, piece ->
                    if (i != move?.fromTubeId || j != pieces.lastIndex) {
                        drawBall(piece.colorId, Offset(x(i), y(j)), step / 2)
                    }
                }
            }
        }
    }
    if (move == null) return
    val from = board[move.fromTubeId]
    val to = board[move.toTubeId]
    val lift = (t / 0.22f).coerceIn(0f, 1f)
    val arc = ((t - 0.22f) / (THREAD - 0.22f)).coerceIn(0f, 1f)
    val drop = ((t - THREAD) / (CONTACT - THREAD)).coerceIn(0f, 1f)
    val bounce = ((t - CONTACT) / 0.12f).coerceIn(0f, 1f)
    val px = x(from.id) + (x(to.id) - x(from.id)) * arc * arc * (3 - 2 * arc)
    val py = 55f + (y(from.balls.lastIndex) - 55f) * (1 - lift) * (1 - lift) -
        32f * sin(arc * PI).toFloat() + (y(to.balls.size) - 55f) * drop * drop -
        3f * sin(bounce * PI).toFloat()
    drawNut(from.topBall!!.colorId, Offset(px, py), step / 2,
        (lift + drop) * PI.toFloat(), threaded = py >= 89f)
}

// Recorte específico para o ícone do Android.
internal fun DrawScope.drawChromixMark(phase: Float) {
    val unit = size.minDimension / 200f
    scale(unit, pivot = Offset.Zero) {
        for (i in 0..2) {
            val x = 37f + 63 * i
            drawSpindle(x, 167f, 42f, 3)
            repeat(3) { j ->
                val color = listOf(5, 0, 2)[i]
                drawNut(color, Offset(x, 146f - j * 42f), 21f, phase, true)
            }
        }
    }
}
