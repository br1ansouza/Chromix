package com.br1ansouza.chromix.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

/** Uma só linha do tempo para escalonar a entrada dos elementos de cada tela. */
@Composable
internal fun rememberEntrance(key: Any = Unit): Animatable<Float, AnimationVector1D> {
    val clock = remember(key) { Animatable(0f) }
    LaunchedEffect(clock) {
        clock.animateTo(1f, tween(520, easing = LinearEasing))
    }
    return clock
}

internal fun Modifier.rise(
    clock: Animatable<Float, AnimationVector1D>,
    delay: Float = 0f,
    distance: Float = 24f,
): Modifier = graphicsLayer {
    val fraction = ((clock.value - delay) / 0.64f).coerceIn(0f, 1f)
    val eased = FastOutSlowInEasing.transform(fraction)
    alpha = eased
    translationY = distance.dp.toPx() * (1 - eased)
    scaleX = 0.94f + 0.06f * eased
    scaleY = scaleX
}
