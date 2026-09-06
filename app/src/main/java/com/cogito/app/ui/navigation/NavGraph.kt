package com.cogito.app.ui.navigation

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.cogito.app.CogitoApplication
import com.cogito.app.ui.screens.deckdetail.DeckDetailScreen
import com.cogito.app.ui.screens.deckdetail.DeckDetailViewModel
import com.cogito.app.ui.screens.decklist.DeckListScreen
import com.cogito.app.ui.screens.decklist.DeckListViewModel
import com.cogito.app.ui.screens.generate.GenerateDeckScreen
import com.cogito.app.ui.screens.generate.GenerateDeckViewModel
import com.cogito.app.ui.screens.review.ReviewScreen
import com.cogito.app.ui.screens.review.ReviewViewModel
import com.cogito.app.ui.screens.settings.SettingsScreen
import com.cogito.app.ui.screens.settings.SettingsViewModel
import com.cogito.app.ui.screens.stats.StatsScreen
import com.cogito.app.ui.screens.stats.StatsViewModel

@Composable
fun NavGraph(
    app: CogitoApplication,
    navController: NavHostController = rememberNavController()
) {
    NavHost(
        navController = navController,
        startDestination = Screen.DeckList.route
    ) {
        composable(Screen.DeckList.route) {
            val viewModel: DeckListViewModel = viewModel(
                factory = DeckListViewModel.Factory(app.repository)
            )
            DeckListScreen(
                viewModel = viewModel,
                onNavigateToGenerate = { navController.navigate(Screen.Generate.route) },
                onNavigateToReview = { deckId -> navController.navigate(Screen.Review.createRoute(deckId)) },
                onNavigateToDetail = { deckId -> navController.navigate(Screen.DeckDetail.createRoute(deckId)) },
                onNavigateToStats = { navController.navigate(Screen.Stats.route) },
                onNavigateToSettings = { navController.navigate(Screen.Settings.route) }
            )
        }

        composable(Screen.Generate.route) {
            val viewModel: GenerateDeckViewModel = viewModel(
                factory = GenerateDeckViewModel.Factory(
                    app.repository,
                    app.geminiClient,
                    app.gutenbergSearchService,
                    app.bookDownloader
                )
            )
            GenerateDeckScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToReview = { deckId ->
                    navController.popBackStack()
                    navController.navigate(Screen.Review.createRoute(deckId))
                },
                onNavigateToSettings = { navController.navigate(Screen.Settings.route) }
            )
        }

        composable(
            route = Screen.Review.route,
            arguments = listOf(navArgument("deckId") { type = NavType.LongType })
        ) { backStackEntry ->
            val deckId = backStackEntry.arguments?.getLong("deckId") ?: 0L
            val viewModel: ReviewViewModel = viewModel(
                factory = ReviewViewModel.Factory(deckId, app.repository)
            )
            ReviewScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Screen.DeckDetail.route,
            arguments = listOf(navArgument("deckId") { type = NavType.LongType })
        ) { backStackEntry ->
            val deckId = backStackEntry.arguments?.getLong("deckId") ?: 0L
            val viewModel: DeckDetailViewModel = viewModel(
                factory = DeckDetailViewModel.Factory(deckId, app.repository)
            )
            DeckDetailScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToReview = { id -> navController.navigate(Screen.Review.createRoute(id)) }
            )
        }

        composable(Screen.Stats.route) {
            val viewModel: StatsViewModel = viewModel(
                factory = StatsViewModel.Factory(app.repository)
            )
            StatsScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.Settings.route) {
            val viewModel: SettingsViewModel = viewModel(
                factory = SettingsViewModel.Factory(app.apiKeyManager, app.geminiClient, app)
            )
            SettingsScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}
