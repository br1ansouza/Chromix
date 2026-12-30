package com.br1ansouza.chromix.ui.levels

import com.br1ansouza.chromix.ui.theme.rememberEntrance
import com.br1ansouza.chromix.ui.theme.rise
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.br1ansouza.chromix.ui.theme.nightSky
import kotlinx.coroutines.launch

private const val MIN_GRID_LEVELS = 9999
private const val LOOKAHEAD_LEVELS = 100

@Composable
fun LevelsScreen(
    currentLevel: Int,
    bestLevelReached: Int,
    onLevelSelected: (Int) -> Unit,
    onBack: () -> Unit,
) {
    val gridState = rememberLazyGridState(
        initialFirstVisibleItemIndex = (currentLevel - 1).coerceAtLeast(0),
    )
    val entrance = rememberEntrance()
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxSize().nightSky().safeDrawingPadding()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
            }
            Column(Modifier.weight(1f)) {
                Text("Níveis", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                val completed = bestLevelReached - 1
                Text(
                    if (completed == 1) "1 concluído" else "$completed concluídos",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(onClick = {
                scope.launch { gridState.scrollToItem(bestLevelReached - 1) }
            }) {
                Text("Ir ao $bestLevelReached")
            }
        }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 68.dp),
            state = gridState,
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(count = maxOf(bestLevelReached + LOOKAHEAD_LEVELS, MIN_GRID_LEVELS)) { index ->
                val level = index + 1
                LevelCell(
                    modifier = Modifier.rise(entrance, (index - currentLevel + 1).coerceIn(0, 20) * 0.017f),
                    level = level,
                    isCompleted = level < bestLevelReached,
                    isCurrent = level == currentLevel,
                    isUnlocked = level <= bestLevelReached,
                    onClick = { onLevelSelected(level) },
                )
            }
        }
    }
}

@Composable
private fun LevelCell(
    modifier: Modifier,
    level: Int,
    isCompleted: Boolean,
    isCurrent: Boolean,
    isUnlocked: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val background = when {
        isCurrent -> colors.primary
        isCompleted -> colors.primary.copy(alpha = 0.10f)
        else -> Color.White.copy(alpha = 0.045f)
    }
    val ink = when {
        isCurrent -> colors.onPrimary
        isCompleted -> colors.primary
        isUnlocked -> colors.secondary
        else -> colors.onSurfaceVariant.copy(alpha = 0.75f)
    }
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = modifier
            .defaultMinSize(minHeight = 68.dp)
            .clip(shape)
            .background(background)
            .border(1.dp, if (isUnlocked) ink.copy(alpha = 0.48f) else Color.Transparent, shape)
            .clickable(enabled = isUnlocked, onClick = onClick)
            .semantics { if (isCurrent) stateDescription = "Nível atual" }
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            "$level",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = if (isUnlocked) FontWeight.Bold else FontWeight.Normal,
            color = ink,
        )
        Icon(
            imageVector = when {
                isCompleted -> Icons.Filled.Check
                isUnlocked -> Icons.Filled.PlayArrow
                else -> Icons.Filled.Lock
            },
            contentDescription = when {
                isCompleted -> "Concluído"
                isUnlocked -> "Disponível"
                else -> "Bloqueado"
            },
            tint = ink,
            modifier = Modifier.size(15.dp),
        )
    }
}
