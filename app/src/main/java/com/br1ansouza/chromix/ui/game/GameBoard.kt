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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.br1ansouza.chromix.domain.GameRules
import com.br1ansouza.chromix.domain.Tube
import com.br1ansouza.chromix.ui.game.BallPalette.drawBall
import com.br1ansouza.chromix.viewmodel.GameViewModel
import kotlin.math.ceil
import kotlin.math.min

/**
 * Medidas do tabuleiro em px, compartilhadas entre tubos e o overlay de voo.
 * O composable do tubo tem exatamente a altura do vidro: a bolinha levantada é
 * desenhada acima dos limites, no intervalo entre as fileiras.
 */
private data class BoardMetrics(
    val ballSize: Float,
    val tubeWidth: Float,
    val tubeHeight: Float,
    val bottomPad: Float,
) {
    /** Centro da bolinha [index] (0 = fundo) relativo à origem do composable do tubo. */
    fun ballCenter(index: Int): Offset = Offset(
        x = tubeWidth / 2f,
        y = tubeHeight - bottomPad - ballSize / 2f - index * ballSize,
    )

    /** Posição da bolinha "levantada", acima da boca do tubo (y negativo). */
    val liftedCenter: Offset get() = Offset(tubeWidth / 2f, -ballSize * 0.55f)
}

private const val MAX_ROWS = 3
private val MAX_BALL_SIZE = 72.dp
private const val FLIGHT_SEGMENT_MS = 220
private const val FLIGHT_STAGGER_MS = 90

@Composable
fun GameBoard(
    state: GameViewModel.GameUiState,
    shakeTrigger: Pair<Int, Long>?, // (tubeId, seq) do movimento inválido
    onTubeTap: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val tubeCount = state.tubes.size
        val capacity = state.tubeCapacity
        val selected = state.tubes.firstOrNull { it.id == state.selectedTubeId }

        // Escolhe o número de fileiras que maximiza o tamanho da bolinha
        // (6 tubos numa fileira só desperdiçava a tela: 2x3 rende bolinhas
        // muito maiores). Empate favorece menos fileiras.
        var rows = 1
        var ballSizeDp: Dp = 0.dp
        for (candidateRows in 1..MAX_ROWS) {
            if (candidateRows > tubeCount) break
            val candidatePerRow = ceil(tubeCount / candidateRows.toFloat()).toInt()
            val widthBased = (maxWidth / candidatePerRow) - 18.dp
            // Reserva uma bolinha acima de cada fileira para a seleção.
            val heightBased = (maxHeight / candidateRows - 12.dp) / (capacity + 1.12f)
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
                tubeWidth = ball + 10.dp.toPx(),
                tubeHeight = ball * capacity + 12.dp.toPx(),
                bottomPad = 6.dp.toPx(),
            )
        }
        val tubeWidthDp = with(density) { metrics.tubeWidth.toDp() }
        val gap = (maxWidth / perRow - tubeWidthDp).coerceIn(8.dp, 22.dp)
        val tubeHeightDp = with(density) { metrics.tubeHeight.toDp() }

        val tubePositions = remember { mutableStateMapOf<Int, Offset>() }
        var boardOrigin by remember { mutableStateOf(Offset.Zero) }

        // O voo é derivado do estado na própria composição: no mesmo frame em que
        // o movimento é aplicado, a bolinha destino já nasce escondida e o overlay
        // já desenha na posição inicial — sem "teleporte" antes da animação.
        var completedFlightSeq by remember { mutableLongStateOf(0L) }
        val pendingMove = state.lastMove?.takeIf { it.seq > completedFlightSeq }
        var flightProgress by remember(pendingMove?.seq) { mutableFloatStateOf(0f) }

        LaunchedEffect(state.lastMove?.seq) {
            val record = state.lastMove ?: return@LaunchedEffect
            if (record.seq <= completedFlightSeq) return@LaunchedEffect
            // Grupo: bolinhas decolam em fila (stagger), cada uma com seu
            // segmento de voo; o progresso mestre é linear e o easing é
            // aplicado por segmento no desenho.
            val totalMs = FLIGHT_SEGMENT_MS + (record.count - 1) * FLIGHT_STAGGER_MS
            try {
                Animatable(0f).animateTo(
                    1f,
                    tween(durationMillis = totalMs, easing = LinearEasing),
                ) {
                    flightProgress = value
                }
            } finally {
                completedFlightSeq = record.seq
            }
        }

        val hiddenTubeId = pendingMove?.move?.toTubeId
        // No destino, as últimas [count] bolinhas ficam escondidas enquanto o
        // overlay as desenha voando (ou já pousadas, no fim do segmento).
        val hiddenFromIndex = pendingMove?.let { pm ->
            state.tubes.first { it.id == pm.move.toTubeId }.balls.size - pm.count
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { boardOrigin = it.positionInRoot() },
            // O espaço entre fileiras evita encobrir a cor do tubo de cima.
            verticalArrangement = Arrangement.spacedBy(
                ballSizeDp * 1.10f,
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
                            isTarget = selected != null && GameRules.canMove(selected, tube),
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

        // Overlay das bolinhas em voo, em arco Bézier quadrático, em fila.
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
                val totalMs = FLIGHT_SEGMENT_MS + (record.count - 1) * FLIGHT_STAGGER_MS

                repeat(record.count) { i ->
                    val end = toPos + metrics.ballCenter(baseIndex + i)
                    val raw = ((flightProgress * totalMs - i * FLIGHT_STAGGER_MS) /
                        FLIGHT_SEGMENT_MS).coerceIn(0f, 1f)
                    val t = FastOutSlowInEasing.transform(raw)

                    val control = Offset(
                        (start.x + end.x) / 2f,
                        min(start.y, end.y) - metrics.ballSize * 1.4f,
                    )
                    fun at(progress: Float): Offset {
                        val u = 1f - progress
                        return start * (u * u) + control * (2 * u * progress) + end * (progress * progress)
                    }
                    // A cauda acompanha a curva da primeira bolinha e se apaga ao pousar.
                    if (i == 0 && raw > 0f && raw < 1f) {
                        val light = BallPalette.colorOf(record.colorId)
                        for (step in 1..9) {
                            val fade = (10 - step) / 10f
                            val trail = at((t - step * 0.035f).coerceAtLeast(0f))
                            drawCircle(light, metrics.ballSize * fade * 0.32f, trail, fade * (1 - raw) * 0.52f)
                            drawCircle(Color.White, metrics.ballSize * fade * 0.065f, trail, fade * (1 - raw))
                        }
                    }
                    val pos = at(t)
                    drawBall(record.colorId, pos, metrics.ballSize / 2f * 0.92f)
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
    isTarget: Boolean,
    isFlightSource: Boolean,
    hiddenFromIndex: Int?,
    shakeSeq: Long?,
    onTap: () -> Unit,
    onPositioned: (Offset) -> Unit,
) {
    val glass = remember(metrics) {
        val w = metrics.tubeWidth
        val h = metrics.tubeHeight
        Path().apply {
            moveTo(0f, 0f)
            lineTo(0f, h - w / 2)
            arcTo(Rect(0f, h - w, w, h), 180f, -180f, false)
            lineTo(w, 0f)
        }
    }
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
    LaunchedEffect(tube.isComplete) {
        if (tube.isComplete) {
            pulse.animateTo(1.08f, tween(120))
            pulse.animateTo(1f, tween(160))
        }
    }

    // Levantada suave da bolinha do topo ao selecionar. Quando a deseleção vem
    // de um movimento (o voo assume a bolinha), o recuo é instantâneo para a
    // nova bolinha do topo não aparecer descendo do nada.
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
                    append("Tubo ${tube.id + 1}, ")
                    if (tube.isEmpty) append("vazio")
                    else append(tube.balls.asReversed().joinToString { BallPalette.nameOf(it.colorId) })
                    if (isSelected) append(", selecionado")
                    if (isTarget) append(", destino possível")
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
            val ballRadius = metrics.ballSize / 2f * 0.92f

            val w = metrics.tubeWidth
            val h = metrics.tubeHeight
            val outline = when {
                isSelected -> Color(0xFFFFC369)
                isTarget -> Color(0xFF60E2C6)
                tube.isComplete -> Color(0xFF6CCBB7)
                else -> Color(0xFF809BB4)
            }
            drawPath(
                path = glass,
                brush = Brush.horizontalGradient(
                    0f to outline.copy(alpha = 0.22f),
                    0.1f to Color.White.copy(alpha = 0.15f),
                    0.32f to Color.White.copy(alpha = 0.035f),
                    0.78f to Color.Black.copy(alpha = 0.16f),
                    1f to outline.copy(alpha = 0.20f),
                ),
            )
            drawPath(
                path = glass,
                color = outline,
                style = Stroke(width = if (isSelected || isTarget) 2.5.dp.toPx() else 1.25.dp.toPx()),
            )
            // Borda do vidro e indicador de destino, legíveis também sem cor.
            val lip = 1.dp.toPx()
            drawLine(outline, Offset(-lip, 0f), Offset(w + lip, 0f), lip * 4, StrokeCap.Round)
            drawLine(Color.White.copy(alpha = 0.55f), Offset(0f, -lip), Offset(w, -lip), lip)
            if (isTarget) {
                val arrow = Path().apply {
                    moveTo(w * 0.32f, -w * 0.3f)
                    lineTo(w * 0.5f, -w * 0.12f)
                    lineTo(w * 0.68f, -w * 0.3f)
                }
                drawPath(arrow, outline, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round))
            }
            if (tube.isComplete) {
                drawLine(outline, Offset(w * 0.25f, h), Offset(w * 0.75f, h), 4.dp.toPx(), StrokeCap.Round)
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
                drawBall(ball.colorId, center, ballRadius)
            }
        }
    }
}
