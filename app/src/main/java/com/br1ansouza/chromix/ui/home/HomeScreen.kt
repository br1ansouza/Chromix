package com.br1ansouza.chromix.ui.home

import com.br1ansouza.chromix.ui.theme.rememberEntrance
import com.br1ansouza.chromix.ui.theme.rise
import com.br1ansouza.chromix.ui.sound.rememberGameSounds
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.br1ansouza.chromix.ui.theme.pampa

@Composable
fun HomeScreen(
    currentLevel: Int,
    soundEnabled: Boolean,
    onStart: () -> Unit,
    onOpenLevels: () -> Unit,
    onUpdate: () -> Unit,
) {
    BoxWithConstraints(
        Modifier.fillMaxSize().pampa().safeDrawingPadding(),
        contentAlignment = Alignment.Center,
    ) {
        val entrance = rememberEntrance()
        val sounds = rememberGameSounds(soundEnabled, volume = 0.38f)
        val stageWidth = minOf(288.dp, maxHeight * 0.34f, maxWidth * 0.68f)
        val titleWidth = minOf(330.dp, maxHeight * 0.42f, maxWidth - 48.dp)
        Column(
            modifier = Modifier
                .widthIn(max = 410.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ChromixLettering(Modifier.rise(entrance, distance = -24f).width(titleWidth).aspectRatio(376f / 127f))
            WorkshopDemo(sounds, Modifier.rise(entrance, 0.15f).width(stageWidth).aspectRatio(280f / 238f))
            Text(
                "Um puzzle tri gaúcho",
                style = MaterialTheme.typography.titleMedium.copy(
                    shadow = Shadow(Color(0xF007101B), blurRadius = 6f),
                ),
                color = Color.White,
                modifier = Modifier.padding(top = 16.dp, bottom = 24.dp),
            )
            Button(
                onClick = onStart,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.rise(entrance, 0.22f).fillMaxWidth().heightIn(min = 66.dp),
            ) {
                Icon(Icons.Filled.PlayArrow, null, Modifier.size(32.dp))
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        if (currentLevel == 1) "Jogar" else "Continuar",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 20.sp,
                    )
                    Text("Nível $currentLevel", style = MaterialTheme.typography.bodyMedium)
                }
            }
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = onOpenLevels,
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                modifier = Modifier.rise(entrance, 0.28f).fillMaxWidth().heightIn(min = 56.dp),
            ) {
                Icon(Icons.Filled.GridView, null)
                Spacer(Modifier.width(10.dp))
                Text("Escolher nível", style = MaterialTheme.typography.titleMedium)
            }
            TextButton(onClick = onUpdate, modifier = Modifier.rise(entrance, 0.34f).padding(top = 12.dp)) {
                Icon(Icons.Filled.SystemUpdate, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Atualizar app")
            }
        }
    }
}
