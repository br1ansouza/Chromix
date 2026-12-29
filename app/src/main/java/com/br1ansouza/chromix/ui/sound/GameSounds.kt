package com.br1ansouza.chromix.ui.sound

import android.media.AudioAttributes
import android.media.SoundPool
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.br1ansouza.chromix.R

@Composable
fun rememberGameSounds(enabled: Boolean, volume: Float = 1f): GameSounds {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val sounds = remember(context, volume) { GameSounds(context, volume) }
    SideEffect { sounds.enabled = enabled }
    DisposableEffect(lifecycle, sounds) {
        val observer = LifecycleEventObserver { _, _ ->
            sounds.active = lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            sounds.release()
        }
    }
    return sounds
}

class GameSounds(context: android.content.Context, private val volume: Float) {
    private val pool = SoundPool.Builder()
        .setMaxStreams(6)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        ).build()

    var enabled = false
        set(value) {
            if (field && !value) pool.autoPause()
            field = value
        }
    var active = false
        set(value) {
            if (field && !value) pool.autoPause()
            field = value
        }

    private val lift = pool.load(context, R.raw.nut_lift, 1)
    private val turn = pool.load(context, R.raw.nut_thread, 1)
    private val hit = pool.load(context, R.raw.nut_seat, 1)
    private val blocked = pool.load(context, R.raw.nut_blocked, 1)
    private val win = pool.load(context, R.raw.level_win, 1)

    fun releaseNut() = play(lift)
    fun thread() = play(turn)
    fun seat() = play(hit)
    fun invalidMove() = play(blocked)
    fun levelWon() = play(win)

    private fun play(soundId: Int) {
        if (enabled && active) pool.play(soundId, volume, volume, 1, 0, 1f)
    }

    fun release() = pool.release()
}
