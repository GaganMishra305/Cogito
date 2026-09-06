package com.cogito.app.ui.navigation

sealed class Screen(val route: String) {
    data object DeckList : Screen("deck_list")
    data object Generate : Screen("generate")
    data object Stats : Screen("stats")
    data object Settings : Screen("settings")

    data object Review : Screen("review/{deckId}") {
        fun createRoute(deckId: Long): String = "review/$deckId"
    }

    data object DeckDetail : Screen("deck_detail/{deckId}") {
        fun createRoute(deckId: Long): String = "deck_detail/$deckId"
    }
}
