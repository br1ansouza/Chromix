package com.br1ansouza.chromix.ui.game

import com.br1ansouza.chromix.ui.theme.rememberEntrance
import com.br1ansouza.chromix.ui.theme.rise
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import com.br1ansouza.chromix.ui.theme.pampa
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.Home
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import com.br1ansouza.chromix.ui.theme.nightSky
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.viewmodel.compose.viewModel
import com.br1ansouza.chromix.R
import com.br1ansouza.chromix.domain.GameState
import com.br1ansouza.chromix.ui.haptics.GameHaptics
import com.br1ansouza.chromix.ui.sound.rememberGameSounds
import com.br1ansouza.chromix.viewmodel.GameViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

@Composable
fun GameScreen(
    viewModel: GameViewModel = viewModel(),
    onOpenLevels: () -> Unit = {},
    onOpenHome: () -> Unit = {},
) {
    val loadedState by viewModel.uiState.collectAsState()
    val background = MaterialTheme.colorScheme.background
    val state = loadedState ?: run {
        // Progresso ainda carregando (milissegundos): mantém a tela vazia.
        Box(modifier = Modifier.fillMaxSize().background(background))
        return
    }
    val context = LocalContext.current
    val haptics = remember { GameHaptics(context) }
    val sounds = rememberGameSounds(state.soundEnabled)

    // (tubeId, seq) para reiniciar a animação de shake a cada movimento inválido.
    var shakeTrigger by remember { mutableStateOf<Pair<Int, Long>?>(null) }
    LaunchedEffect(Unit) {
        var seq = 0L
        viewModel.events.collect { event ->
            val vibrate = viewModel.uiState.value?.vibrationEnabled == true
            val sound = viewModel.uiState.value?.soundEnabled == true
            when (event) {
                is GameViewModel.GameEvent.TubeSelected -> {
                    if (sound) sounds.releaseNut()
                    if (vibrate) haptics.tubeSelected()
                }
                is GameViewModel.GameEvent.TubeDeselected -> if (sound) sounds.seat()
                is GameViewModel.GameEvent.InvalidMove -> {
                    if (sound) sounds.invalidMove()
                    shakeTrigger = event.tubeId to ++seq
                    if (vibrate) haptics.invalidMove()
                }
                is GameViewModel.GameEvent.ValidMove -> if (vibrate) haptics.validMove()
                is GameViewModel.GameEvent.TubeCompleted -> if (vibrate) haptics.tubeCompleted()
                is GameViewModel.GameEvent.ExtraTubeAdded -> if (vibrate) haptics.tubeCompleted()
                // LevelWon: feedback disparado junto com o overlay (com delay
                // pra animação de voo/pulso terminar), não aqui.
                is GameViewModel.GameEvent.LevelWon -> Unit
            }
        }
    }

    // Overlay de vitória espera o voo do último grupo e o pulso do tubo
    // terminarem antes de aparecer; som e vibração tocam junto com ele.
    var showWinOverlay by remember { mutableStateOf(false) }
    LaunchedEffect(state.gameState, state.levelNumber) {
        if (state.gameState == GameState.WON) {
            val flightMs = state.lastMove
                ?.let { flightDuration(it.count).toLong() } ?: 0L
            delay(flightMs + 650L)
            showWinOverlay = true
            if (viewModel.uiState.value?.soundEnabled == true) sounds.levelWon()
            if (viewModel.uiState.value?.vibrationEnabled == true) haptics.levelWon()
        } else {
            showWinOverlay = false
        }
    }

    // Reset com respiro: tabuleiro encolhe/some (120ms), regenera, volta (180ms).
    val entrance = rememberEntrance(state.levelNumber)
    val scope = rememberCoroutineScope()
    val boardVisibility = remember { Animatable(1f) }
    val animatedReset: () -> Unit = {
        scope.launch {
            boardVisibility.animateTo(0f, tween(120, easing = FastOutSlowInEasing))
            viewModel.resetLevel()?.join()
            boardVisibility.animateTo(1f, tween(180, easing = FastOutSlowInEasing))
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .nightSky(),
    ) {
        Column(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
            GameHud(
                levelNumber = state.levelNumber,
                vibrationEnabled = state.vibrationEnabled,
                soundEnabled = state.soundEnabled,
                onToggleVibration = viewModel::toggleVibration,
                onAddExtraTube = viewModel::addExtraTube,
                onToggleSound = viewModel::toggleSound,
                onOpenLevels = onOpenLevels,
                onOpenHome = onOpenHome,
            )

            Crossfade(
                targetState = state.levelNumber,
                animationSpec = tween(220),
                label = "level-transition",
                modifier = Modifier.weight(1f).rise(entrance, 0.12f, 34f),
            ) { levelNumber ->
                // O Crossfade mantém o tabuleiro antigo durante a transição;
                // só o nível atual usa o estado vivo do ViewModel.
                if (levelNumber == state.levelNumber) {
                    GameBoard(
                        state = state,
                        shakeTrigger = shakeTrigger,
                        onTubeTap = viewModel::onTubeTap,
                        onThread = sounds::thread,
                        onSeat = sounds::seat,
                        modifier = Modifier
                            .padding(start = 8.dp, end = 8.dp, top = 26.dp, bottom = 8.dp)
                            .graphicsLayer {
                                alpha = boardVisibility.value
                                val scale = 0.94f + 0.06f * boardVisibility.value
                                scaleX = scale
                                scaleY = scale
                            },
                    )
                }
            }
            GameControls(
                moveCount = state.moveCount,
                canUndo = state.canUndo,
                onUndo = viewModel::undo,
                onReset = animatedReset,
            )
        }

        // Aviso de beco sem saída: flutua sob o HUD, sem deslocar o tabuleiro.
        AnimatedVisibility(
            visible = state.noMovesLeft,
            enter = fadeIn(tween(220)) + scaleIn(initialScale = 0.9f, animationSpec = tween(220)),
            exit = fadeOut(tween(150)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .safeDrawingPadding()
                .padding(top = 64.dp),
        ) {
            Text(
                text = "Bah, sem saída — desfaz ou reinicia, tchê",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier
                    .background(
                        MaterialTheme.colorScheme.surface,
                        RoundedCornerShape(16.dp),
                    )
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(16.dp),
                    )
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }

        WinOverlay(
            visible = showWinOverlay,
            levelNumber = state.levelNumber,
            moveCount = state.moveCount,
            onNextLevel = { viewModel.nextLevel() },
            onBackToLevels = onOpenLevels,
        )
    }
}

@Composable
private fun GameHud(
    levelNumber: Int,
    vibrationEnabled: Boolean,
    soundEnabled: Boolean,
    onToggleVibration: () -> Unit,
    onAddExtraTube: () -> Unit,
    onToggleSound: () -> Unit,
    onOpenLevels: () -> Unit,
    onOpenHome: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier.weight(1f).heightIn(min = 48.dp).clickable(onClick = onOpenHome),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Filled.Home, "Início",
                modifier = Modifier.padding(horizontal = 8.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = "Nível $levelNumber",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )
        }
        IconButton(onClick = onToggleSound) {
            Icon(
                imageVector = if (soundEnabled) {
                    Icons.AutoMirrored.Filled.VolumeUp
                } else {
                    Icons.AutoMirrored.Filled.VolumeOff
                },
                contentDescription = if (soundEnabled) "Desativar som" else "Ativar som",
                tint = if (soundEnabled) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.48f),
            )
        }
        // Seis toques rápidos preservam a preferência inicial. Segurar 3s também funciona.
        Box(
            modifier = Modifier
                .size(48.dp)
                .semantics {
                    onClick {
                        onToggleVibration()
                        true
                    }
                }
                .pointerInput(levelNumber) {
                    var taps = 0
                    var lastTap = 0L
                    var longPressFired = false
                    detectTapGestures(
                        onPress = {
                            longPressFired = false
                            val released = withTimeoutOrNull(3_000L) { tryAwaitRelease() }
                            if (released == null) {
                                longPressFired = true
                                taps = 0
                                onAddExtraTube()
                            }
                        },
                        onTap = {
                            if (!longPressFired) {
                                onToggleVibration()
                                val now = android.os.SystemClock.uptimeMillis()
                                taps = if (now - lastTap <= 450) taps + 1 else 1
                                lastTap = now
                                if (taps == 6) {
                                    taps = 0
                                    onAddExtraTube()
                                }
                            }
                        },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.Vibration,
                contentDescription = if (vibrationEnabled) {
                    "Desativar vibração"
                } else {
                    "Ativar vibração"
                },
                tint = if (vibrationEnabled) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.48f),
            )
        }
        IconButton(onClick = onOpenLevels) {
            Icon(
                imageVector = Icons.Filled.GridView,
                contentDescription = "Escolher nível",
                tint = Color.White,
            )
        }
    }
}

@Composable
private fun GameControls(
    moveCount: Int,
    canUndo: Boolean,
    onUndo: () -> Unit,
    onReset: () -> Unit,
) {
    Row(
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(24.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onUndo, enabled = canUndo) {
            Icon(Icons.AutoMirrored.Filled.Undo, "Desfazer")
        }
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                "$moveCount",
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                if (moveCount == 1) "jogada" else "jogadas",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelMedium,
            )
        }
        IconButton(onClick = onReset) {
            Icon(Icons.Filled.Refresh, "Reiniciar fase")
        }
    }
}

@Composable
private fun WinOverlay(
    visible: Boolean,
    levelNumber: Int,
    moveCount: Int,
    onNextLevel: () -> Unit,
    onBackToLevels: () -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(420)),
        exit = fadeOut(tween(180)),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .pampa(celebration = true)
                .victorySky()
                .pointerInput(Unit) { detectTapGestures { } }
                .safeDrawingPadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            val reveal = rememberEntrance()
            val sceneHeight = maxHeight
            val compact = sceneHeight < 640.dp
            val exclamations = remember {
                listOf(
                    "Bah, tri massa!",
                    "Tchê, mandou bem!",
                    "Barbaridade!",
                    "Afudê!",
                    "Tri legal!",
                    "Baita jogada!",
                    "Bah tchê, que jogo!",
                    "Aí sim, tchê!",
                    "Bagual demais!",
                    "Caíram os butiá do bolso!",
                    "Tu é tri!",
                    "Mandou ver, vivente!",
                )
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .widthIn(max = 440.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 28.dp),
            ) {
                Box(
                    Modifier.fillMaxWidth().heightIn(min = sceneHeight * 0.43f),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = exclamations[levelNumber % exclamations.size],
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFFFFF2D5),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.rise(reveal, 0.10f, -32f).padding(vertical = 20.dp),
                    )
                }
                Spacer(Modifier.height(sceneHeight * 0.17f))
                Row {
                    listOf(
                        Color(0xFF00963F),
                        Color(0xFFDF2A33),
                        Color(0xFFECBE13),
                    ).forEach { color ->
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 2.dp)
                                .size(width = 30.dp, height = 4.dp)
                                .background(color, RoundedCornerShape(2.dp)),
                        )
                    }
                }
                Text(
                    text = "Nível $levelNumber concluído",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.rise(reveal, 0.22f).padding(top = if (compact) 6.dp else 14.dp),
                )
                Text(
                    text = if (moveCount == 1) "1 jogada" else "$moveCount jogadas",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.padding(top = 2.dp),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .rise(reveal, 0.34f)
                        .padding(top = if (compact) 12.dp else 24.dp),
                ) {
                    Button(
                        onClick = onNextLevel,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                    ) {
                        Text(
                            text = "Próximo nível",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(vertical = 4.dp),
                        )
                    }
                    // Os dois quadros do GIF original (docs/mate.gif), 200 ms cada.
                    // O primeiro já aparece com a vitória, mesmo sem animações no Android.
                    val mate = rememberInfiniteTransition(label = "Chimarrão").animateFloat(
                        0f, 2f,
                        infiniteRepeatable(tween(400, easing = LinearEasing)),
                        label = "Quadro da cuia",
                    )
                    val frame by remember(mate) {
                        derivedStateOf { if (mate.value < 1f) R.drawable.mate_1 else R.drawable.mate_2 }
                    }
                    Image(
                        painter = painterResource(frame),
                        contentDescription = "Chimarrão",
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = 10.dp, y = 16.dp)
                            .size(width = 50.dp, height = 76.dp)
                            .rotate(14f)
                            .zIndex(1f),
                    )
                }
                TextButton(
                    onClick = onBackToLevels,
                    modifier = Modifier.padding(top = 8.dp, bottom = if (compact) 4.dp else 20.dp),
                ) {
                    Text("Voltar aos níveis", color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}
