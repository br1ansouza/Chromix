package com.br1ansouza.chromix

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.scaleOut
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.br1ansouza.chromix.ui.game.GameScreen
import com.br1ansouza.chromix.ui.home.HomeScreen
import com.br1ansouza.chromix.ui.levels.LevelsScreen
import com.br1ansouza.chromix.ui.theme.ChromixTheme
import com.br1ansouza.chromix.viewmodel.GameViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Imersivo: barra de navegação escondida; swipe da borda revela as
        // barras em modo transiente (somem sozinhas em poucos segundos).
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.navigationBars())
            systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }

        setContent {
            ChromixTheme {
                // ViewModel no escopo da Activity, compartilhado pelas duas telas.
                val gameViewModel: GameViewModel = viewModel()
                val navController = rememberNavController()

                NavHost(
                    navController = navController,
                    startDestination = "home",
                    enterTransition = {
                        if (targetState.destination.route == "levels") {
                            fadeIn(tween(240)) + slideInVertically(tween(360)) { it / 4 }
                        } else {
                            fadeIn(tween(250)) + scaleIn(tween(380), initialScale = 0.92f)
                        }
                    },
                    exitTransition = { fadeOut(tween(190)) + scaleOut(tween(310), targetScale = 1.07f) },
                    popEnterTransition = { fadeIn(tween(260)) + scaleIn(tween(310), initialScale = 1.06f) },
                    popExitTransition = { fadeOut(tween(210)) + slideOutVertically(tween(310)) { it / 5 } },
                ) {
                    composable("home") {
                        var checkingUpdate by remember { mutableStateOf(false) }
                        if (checkingUpdate) UpdateDialog { checkingUpdate = false }
                        val state by gameViewModel.uiState.collectAsState()
                        HomeScreen(
                            soundEnabled = state?.soundEnabled == true && !checkingUpdate,
                            currentLevel = state?.levelNumber ?: 1,
                            onStart = { navController.navigate("game") },
                            onUpdate = { checkingUpdate = true },
                            onOpenLevels = { navController.navigate("levels") },
                        )
                    }
                    composable("game") {
                        GameScreen(
                            viewModel = gameViewModel,
                            onOpenLevels = { navController.navigate("levels") },
                            onOpenHome = {
                                navController.popBackStack("home", inclusive = false)
                            },
                        )
                    }
                    composable("levels") {
                        val state by gameViewModel.uiState.collectAsState()
                        LevelsScreen(
                            currentLevel = state?.levelNumber ?: 1,
                            bestLevelReached = state?.bestLevelReached ?: 1,
                            onLevelSelected = { level ->
                                // Tocar no nível em andamento não reinicia o progresso.
                                if (level != state?.levelNumber) {
                                    gameViewModel.loadLevel(level)
                                }
                                // Sempre cai na tela de jogo, viesse da home ou do jogo.
                                navController.navigate("game") { popUpTo("home") }
                            },
                            onBack = { navController.popBackStack() },
                        )
                    }
                }
            }
        }
    }
}
