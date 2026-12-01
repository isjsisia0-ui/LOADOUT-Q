package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.ai.configureAppCheck
import com.example.data.model.PillarType
import com.example.ui.screens.GameSelectorScreen
import com.example.ui.screens.PillarDashboardScreen
import com.example.ui.screens.QuizScreen
import com.example.ui.screens.ResultScreen
import com.example.ui.theme.LoadoutIQTheme
import com.example.ui.viewmodel.LoadoutViewModel

private const val ROUTE_GAME_SELECTOR = "game_selector"
private const val ROUTE_DASHBOARD = "dashboard/{gameId}"
private const val ROUTE_QUIZ = "quiz/{gameId}/{pillar}"
private const val ROUTE_RESULT = "result/{gameId}/{pillar}"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        setContent {
            LoadoutIQTheme {
                LoadoutIQApp()
            }
        }
    }
}

@Composable
private fun LoadoutIQApp(
    viewModel: LoadoutViewModel = viewModel()
) {
    val navController = rememberNavController()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()

    NavHost(
        navController = navController,
        startDestination = ROUTE_GAME_SELECTOR
    ) {
        composable(route = ROUTE_GAME_SELECTOR) {
            GameSelectorScreen(
                uiState = uiState,
                isOnline = isOnline,
                onSelectGenre = viewModel::selectGenreFilter,
                onSelectGame = { gameId ->
                    navController.navigate("dashboard/$gameId")
                }
            )
        }

        composable(
            route = ROUTE_DASHBOARD,
            arguments = listOf(navArgument("gameId") { type = NavType.StringType })
        ) { backStackEntry ->
            val gameId = backStackEntry.arguments?.getString("gameId") ?: return@composable
            val game = viewModel.getGame(gameId) ?: return@composable

            PillarDashboardScreen(
                game = game,
                calibrations = uiState.calibrations,
                onBack = { navController.popBackStack() },
                onStartPillarQuiz = { pillarType ->
                    viewModel.startQuiz(gameId, pillarType)
                    navController.navigate("quiz/$gameId/${pillarType.routeKey}")
                },
                onOpenPillarResult = { pillarType ->
                    navController.navigate("result/$gameId/${pillarType.routeKey}")
                }
            )
        }

        composable(
            route = ROUTE_QUIZ,
            arguments = listOf(
                navArgument("gameId") { type = NavType.StringType },
                navArgument("pillar") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val gameId = backStackEntry.arguments?.getString("gameId") ?: return@composable
            val pillarKey = backStackEntry.arguments?.getString("pillar") ?: return@composable
            val pillarType = PillarType.fromRouteKey(pillarKey)
            val game = viewModel.getGame(gameId) ?: return@composable
            val pillar = game.getPillar(pillarType) ?: return@composable

            QuizScreen(
                game = game,
                pillar = pillar,
                quizState = uiState.activeQuiz,
                onBack = { navController.popBackStack() },
                onSelectOption = viewModel::selectQuizOption,
                onPreviousStep = viewModel::goToPreviousStep,
                onNextStep = { viewModel.goToNextStep(pillar.questions.size) },
                onSubmitQuiz = {
                    if (viewModel.completeQuizAndScore(gameId, pillarType)) {
                        navController.navigate("result/$gameId/${pillarType.routeKey}") {
                            popUpTo("quiz/$gameId/${pillarType.routeKey}") { inclusive = true }
                        }
                    }
                }
            )
        }

        composable(
            route = ROUTE_RESULT,
            arguments = listOf(
                navArgument("gameId") { type = NavType.StringType },
                navArgument("pillar") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val gameId = backStackEntry.arguments?.getString("gameId") ?: return@composable
            val pillarKey = backStackEntry.arguments?.getString("pillar") ?: return@composable
            val pillarType = PillarType.fromRouteKey(pillarKey)
            val game = viewModel.getGame(gameId) ?: return@composable
            val pillar = game.getPillar(pillarType) ?: return@composable
            val record = viewModel.getCalibration(gameId, pillarType) ?: return@composable

            ResultScreen(
                game = game,
                pillar = pillar,
                record = record,
                isOnline = isOnline,
                onBack = { navController.popBackStack() },
                onSelectPreset = { presetId ->
                    viewModel.selectInspectedPreset(gameId, pillarType, presetId)
                },
                onRetakeQuiz = {
                    viewModel.startQuiz(gameId, pillarType)
                    navController.navigate("quiz/$gameId/${pillarType.routeKey}") {
                        popUpTo("result/$gameId/${pillarType.routeKey}") { inclusive = true }
                    }
                },
                onAskCoach = { question ->
                    viewModel.askAiCoach(gameId, pillarType, question)
                },
                onFormatFullSettings = { scored ->
                    viewModel.formatFullSettingsForClipboard(
                        gameName = game.name,
                        pillarTitle = pillar.title,
                        presetName = scored.preset.name,
                        roleTag = scored.preset.roleTag,
                        shareCodeLabel = scored.preset.shareCodeLabel,
                        shareCode = scored.preset.shareCode,
                        settings = scored.preset.settings,
                        whyThisWorks = scored.preset.whyThisWorks
                    )
                }
            )
        }
    }
}
