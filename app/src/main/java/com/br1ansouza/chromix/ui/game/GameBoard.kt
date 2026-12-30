package com.br1ansouza.chromix.ui.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.br1ansouza.chromix.domain.Tube
import com.br1ansouza.chromix.ui.game.BallPalette.drawBall
import com.br1ansouza.chromix.ui.game.BallPalette.drawNut
import com.br1ansouza.chromix.viewmodel.GameViewModel
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.min
import kotlin.math.sin

/**
 * Medidas do tabuleiro em px, compartilhadas entre tubos e o overlay de voo.
 * A porca levantada fica acima do pino e é
 * desenhada acima dos limites, no intervalo entre as fileiras.
 */
private data class BoardMetrics(
    val ballSize: Float,
    val tubeWidth: Float,
    val tubeHeight: Float,
    val bottomPad: Float,
) {
    /** Centro da porca [index] (0 = fundo) relativo à origem do composable do tubo. */
    fun ballCenter(index: Int): Offset = Offset(
        x = tubeWidth / 2f,
        y = tubeHeight - bottomPad - ballSize / 2f - index * ballSize,
    )

    /** Posição da porca "levantada", acima da ponta do pino (y negativo). */
    val liftedCenter: Offset get() = Offset(tubeWidth / 2f, -ballSize * 0.68f)
}

private const val MAX_ROWS = 3
private val MAX_BALL_SIZE = 72.dp
private const val FLIGHT_SEGMENT_MS = 420
private const val FLIGHT_STAGGER_MS = 110
private const val THREAD_MS = 210
private const val SEAT_MS = 390
private val TURN = (PI * 2 / 3).toFloat()

internal fun flightDuration(count: Int) = FLIGHT_SEGMENT_MS + (count - 1) * FLIGHT_STAGGER_MS

@Composable
fun GameBoard(
    state: GameViewModel.GameUiState,
    shakeTrigger: Pair<Int, Long>?, // (tubeId, seq) do movimento inválido
    onTubeTap: (Int) -> Unit,
    onThread: () -> Unit,
    onSeat: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val tubeCount = state.tubes.size
        val capacity = state.tubeCapacity

        // Escolhe o número de fileiras que maximiza o tamanho da porca
        // (6 tubos numa fileira só desperdiçava a tela: 2x3 rende porcas
        // muito maiores). Empate favorece menos fileiras.
        var rows = 1
        var ballSizeDp: Dp = 0.dp
        for (candidateRows in 1..MAX_ROWS) {
            if (candidateRows > tubeCount) break
            val candidatePerRow = ceil(tubeCount / candidateRows.toFloat()).toInt()
            val widthBased = (maxWidth / candidatePerRow - 8.dp) / 1.40f
            // Reserva uma porca acima de cada fileira para a seleção.
            val heightBased = maxHeight / candidateRows / (capacity + 2.12f)
            val candidateBall = minOf(MAX_BALL_SIZE, widthBased, heightBased)
            if (candidateBall > ballSizeDp) {
                ballSizeDp = candidateBall
                rows = candidateRows
            }
        }
        if (ballSizeDp <= 0.dp) return@BoxWithConstraints
        val perRow = ceil(tubeCount / rows.toFloat()).toInt()

        val density = LocalDensity.current
        val metrics = with(density) {
            val ball = ballSizeDp.toPx()
            BoardMetrics(
                ballSize = ball,
                tubeWidth = ball * 1.4f,
                tubeHeight = ball * (capacity + 0.68f),
                bottomPad = ball * 0.30f,
            )
        }
        val tubeWidthDp = with(density) { metrics.tubeWidth.toDp() }
        val gap = (maxWidth / perRow - tubeWidthDp).coerceIn(8.dp, 22.dp)
        val tubeHeightDp = with(density) { metrics.tubeHeight.toDp() }

        val tubePositions = remember { mutableStateMapOf<Int, Offset>() }
        var boardOrigin by remember { mutableStateOf(Offset.Zero) }

        // O voo é derivado do estado na própria composição: no mesmo frame em que
        // o movimento é aplicado, a porca destino já nasce escondida e o overlay
        // já desenha na posição inicial — sem "teleporte" antes da animação.
        // Voltar da grade não deve repetir o voo nem o som da jogada anterior.
        var completedFlightSeq by remember { mutableLongStateOf(state.lastMove?.seq ?: 0L) }
        val pendingMove = state.lastMove?.takeIf { it.seq > completedFlightSeq }
        var flightProgress by remember(pendingMove?.seq) { mutableFloatStateOf(0f) }

        val thread by rememberUpdatedState(onThread)
        val seat by rememberUpdatedState(onSeat)
        LaunchedEffect(state.lastMove?.seq) {
            val record = state.lastMove ?: return@LaunchedEffect
            if (record.seq <= completedFlightSeq) return@LaunchedEffect
            // Grupo: porcas decolam em fila (stagger), cada uma com seu
            // segmento de voo; o progresso mestre é linear e o easing é
            // aplicado por segmento no desenho.
            val totalMs = flightDuration(record.count)
            var threaded = 0
            var seated = 0
            try {
                Animatable(0f).animateTo(
                    1f,
                    tween(durationMillis = totalMs, easing = LinearEasing),
                ) {
                    flightProgress = value
                    // Cruzamento dos limiares no relógio da animação. Mesmo
                    // com frames pulados cada evento dispara uma única vez.
                    val ms = value * totalMs
                    while (threaded < record.count && ms >= THREAD_MS + threaded * FLIGHT_STAGGER_MS) {
                        thread()
                        threaded++
                    }
                    while (seated < record.count && ms >= SEAT_MS + seated * FLIGHT_STAGGER_MS) {
                        seat()
                        seated++
                    }
                }
            } finally {
                completedFlightSeq = record.seq
            }
        }

        val hiddenTubeId = pendingMove?.move?.toTubeId
        // No destino, as últimas [count] porcas ficam escondidas enquanto o
        // overlay as desenha voando (ou já pousadas, no fim do segmento).
        val hiddenFromIndex = pendingMove?.let { pm ->
            state.tubes.first { it.id == pm.move.toTubeId }.balls.size - pm.count
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { boardOrigin = it.positionInRoot() },
            // O espaço entre fileiras acomoda a porca levantada sem encobrir a base de cima.
            verticalArrangement = Arrangement.spacedBy(
                ballSizeDp * 1.42f,
                Alignment.CenterVertically,
            ),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            state.tubes.chunked(perRow).forEach { rowTubes ->
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    rowTubes.forEach { tube ->
                        TubeView(
                            tube = tube,
                            metrics = metrics,
                            widthDp = tubeWidthDp,
                            heightDp = tubeHeightDp,
                            isSelected = state.selectedTubeId == tube.id,
                            isFlightSource = pendingMove?.move?.fromTubeId == tube.id,
                            hiddenFromIndex = if (tube.id == hiddenTubeId) hiddenFromIndex else null,
                            shakeSeq = shakeTrigger?.takeIf { it.first == tube.id }?.second,
                            onTap = { onTubeTap(tube.id) },
                            onPositioned = { pos -> tubePositions[tube.id] = pos },
                        )
                    }
                }
            }
        }

        // Overlay das porcas em voo, em arco Bézier quadrático, em fila.
        pendingMove?.let { record ->
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(2f)
            ) {
                val fromPos = tubePositions[record.move.fromTubeId]?.minus(boardOrigin)
                    ?: return@Canvas
                val toPos = tubePositions[record.move.toTubeId]?.minus(boardOrigin)
                    ?: return@Canvas
                val baseIndex = hiddenFromIndex ?: return@Canvas
                val start = fromPos + metrics.liftedCenter
                val totalMs = flightDuration(record.count)

                val entry = toPos + metrics.liftedCenter
                val left = state.tubes.first { it.id == record.move.fromTubeId }.balls.size
                val changesRow = kotlin.math.abs(entry.y - start.y) > metrics.ballSize
                val control = Offset(
                    (start.x + entry.x) / 2f,
                    min(start.y, entry.y) - metrics.ballSize * 0.72f,
                )
                repeat(record.count) { i ->
                    val end = toPos + metrics.ballCenter(baseIndex + i)
                    val elapsed = flightProgress * totalMs - i * FLIGHT_STAGGER_MS
                    val radius = metrics.ballSize / 2f
                    if (i > 0 && elapsed < 0f) {
                        // As demais porcas do grupo saem do próprio encaixe,
                        // em vez de surgirem todas empilhadas acima da haste.
                        val slot = fromPos + metrics.ballCenter(left + record.count - 1 - i)
                        val lift = ((elapsed + FLIGHT_STAGGER_MS) / FLIGHT_STAGGER_MS).coerceAtLeast(0f)
                        val pos = slot + (start - slot) * lift
                        drawNut(record.colorId, pos, radius, -TURN * lift, pos.y > fromPos.y + radius * 1.10f)
                    } else if (elapsed < THREAD_MS) {
                        val t = FastOutSlowInEasing.transform(elapsed / THREAD_MS)
                        val u = 1f - t
                        val pos = start * (u * u) + control * (2 * u * t) + entry * (t * t)
                        // Entre fileiras, a porca sai do plano dos pinos.
                        // O relevo cresce no meio do arco e zera antes de rosquear.
                        val depth = if (changesRow) sin(t * PI.toFloat()).coerceAtLeast(0f) else 0f
                        if (depth > 0f) {
                            val shadow = pos + Offset(0f, radius * depth * 0.86f)
                            val spread = radius * 2.7f
                            drawCircle(
                                Brush.radialGradient(listOf(Color(0xD9030C1B), Color.Transparent), shadow, spread),
                                spread, shadow, alpha = depth,
                            )
                        }
                        drawNut(record.colorId, pos, radius * (1 + depth * 0.38f), 0f, threaded = false)
                    } else {
                        // A porca desce verticalmente e só então assenta na base.
                        val t = ((elapsed - THREAD_MS) / (SEAT_MS - THREAD_MS)).coerceAtMost(1f)
                        val turn = 1 - (1 - t) * (1 - t)
                        val settle = ((elapsed - SEAT_MS) / (FLIGHT_SEGMENT_MS - SEAT_MS)).coerceIn(0f, 1f)
                        val pos = entry + (end - entry) * turn -
                            Offset(0f, radius * 0.085f * sin(settle * PI.toFloat()))
                        drawNut(record.colorId, pos, radius, TURN * (turn - 1), pos.y > toPos.y + radius * 1.10f)
                    }
                }
            }
        }
    }
}

@Composable
private fun TubeView(
    tube: Tube,
    metrics: BoardMetrics,
    widthDp: Dp,
    heightDp: Dp,
    isSelected: Boolean,
    isFlightSource: Boolean,
    hiddenFromIndex: Int?,
    shakeSeq: Long?,
    onTap: () -> Unit,
    onPositioned: (Offset) -> Unit,
) {
    val shakeOffset = remember { Animatable(0f) }
    LaunchedEffect(shakeSeq) {
        if (shakeSeq == null) return@LaunchedEffect
        shakeOffset.animateTo(
            0f,
            keyframes {
                durationMillis = 150
                -8f at 25
                8f at 60
                -5f at 95
                5f at 125
                0f at 150
            },
        )
    }

    val pulse = remember { Animatable(1f) }
    val seated = tube.isComplete && hiddenFromIndex == null
    LaunchedEffect(seated) {
        if (seated) {
            pulse.animateTo(1.08f, tween(120))
            pulse.animateTo(1f, tween(160))
        }
    }

    // Levantada suave da porca do topo ao selecionar. Quando a deseleção vem
    // de um movimento (o voo assume a porca), o recuo é instantâneo para a
    // nova porca do topo não aparecer descendo do nada.
    val lift = remember { Animatable(0f) }
    LaunchedEffect(isSelected) {
        when {
            isSelected -> lift.animateTo(1f, tween(140, easing = FastOutSlowInEasing))
            isFlightSource -> lift.snapTo(0f)
            lift.value > 0f -> lift.animateTo(0f, tween(120))
        }
    }

    Box(
        modifier = Modifier
            .size(widthDp, heightDp)
            .semantics {
                contentDescription = buildString {
                    append("Pino ${tube.id + 1}, ")
                    if (tube.isEmpty) append("vazio")
                    else append(tube.balls.asReversed().joinToString { BallPalette.nameOf(it.colorId) })
                    if (isSelected) append(", selecionado")
                    if (tube.isComplete) append(", completo")
                }
            }
            .graphicsLayer {
                translationX = shakeOffset.value
                scaleX = pulse.value
                scaleY = pulse.value
            }
            .onGloballyPositioned { onPositioned(it.positionInRoot()) }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onTap,
            ),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val ballRadius = metrics.ballSize / 2
            val x = metrics.tubeWidth / 2
            val bottom = metrics.tubeHeight - metrics.bottomPad
            drawSpindle(x, bottom, metrics.ballSize, tube.capacity)
            if (isSelected || seated) {
                val stripe = Offset(x, bottom + ballRadius * 0.39f)
                val delta = Offset(ballRadius * 0.86f, 0f)
                drawLine(if (isSelected) Color(0xFFFFCB77) else Color(0xFF62F7D1),
                    stripe - delta, stripe + delta, ballRadius * 0.115f, StrokeCap.Round)
            }

            tube.balls.forEachIndexed { index, ball ->
                if (hiddenFromIndex != null && index >= hiddenFromIndex) return@forEachIndexed
                val isTop = index == tube.balls.lastIndex
                val center = if (isTop && lift.value > 0f) {
                    val slot = metrics.ballCenter(index)
                    Offset(
                        slot.x,
                        slot.y + (metrics.liftedCenter.y - slot.y) * lift.value,
                    )
                } else {
                    metrics.ballCenter(index)
                }
                if (isTop && lift.value > 0f) {
                    drawNut(ball.colorId, center, ballRadius, -TURN * lift.value, center.y > ballRadius * 1.10f)
                } else {
                    drawBall(ball.colorId, center, ballRadius)
                }
            }
        }
    }
}
