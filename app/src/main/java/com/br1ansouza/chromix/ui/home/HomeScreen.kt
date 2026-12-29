package com.br1ansouza.chromix.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.br1ansouza.chromix.R
import com.br1ansouza.chromix.ui.theme.pampa

@Composable
fun HomeScreen(
    currentLevel: Int,
    onStart: () -> Unit,
    onOpenLevels: () -> Unit,
    onUpdate: () -> Unit,
) {
    BoxWithConstraints(
        Modifier.fillMaxSize().pampa().safeDrawingPadding(),
        contentAlignment = Alignment.Center,
    ) {
        val logoSize = minOf(232.dp, maxHeight * 0.31f, maxWidth * 0.62f)
        val titleSize = with(LocalDensity.current) {
            minOf(56f, ((maxWidth - 56.dp) / 4.3f).toSp().value).sp
        }
        Column(
            modifier = Modifier
                .widthIn(max = 410.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(
                painter = painterResource(R.drawable.logo_chromix),
                contentDescription = null,
                modifier = Modifier.size(logoSize),
            )
            Text(
                text = "Chromix",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = titleSize,
                    lineHeight = titleSize * 1.1f,
                    shadow = Shadow(Color(0xCC07101B), blurRadius = 12f),
                ),
                fontWeight = FontWeight.Black,
                letterSpacing = (-2).sp,
                color = Color(0xFFFFF1D6),
                modifier = Modifier.padding(bottom = 12.dp),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(Color(0xFF20C472), Color(0xFFFF544F), Color(0xFFFFCB36)).forEach {
                    Spacer(Modifier.size(30.dp, 4.dp).background(it, RoundedCornerShape(2.dp)))
                }
            }
            Text(
                "Um puzzle tri gaúcho",
                style = MaterialTheme.typography.titleMedium.copy(
                    shadow = Shadow(Color(0xF007101B), blurRadius = 6f),
                ),
                color = Color.White,
                modifier = Modifier.padding(top = 10.dp, bottom = 32.dp),
            )
            Button(
                onClick = onStart,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 66.dp),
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
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            ) {
                Icon(Icons.Filled.GridView, null)
                Spacer(Modifier.width(10.dp))
                Text("Escolher nível", style = MaterialTheme.typography.titleMedium)
            }
            TextButton(onClick = onUpdate, modifier = Modifier.padding(top = 12.dp)) {
                Icon(Icons.Filled.SystemUpdate, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Atualizar app")
            }
        }
    }
}
