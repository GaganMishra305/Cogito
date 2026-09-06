package com.cogito.app

import android.app.Application
import com.cogito.app.api.ApiKeyManager
import com.cogito.app.api.gemini.GeminiClient
import com.cogito.app.api.gutenberg.GutendexApiService
import com.cogito.app.api.gutenberg.GutenbergBookDownloader
import com.cogito.app.api.gutenberg.GutenbergSearchService
import com.cogito.app.data.AppDatabase
import com.cogito.app.data.DeckRepository

class CogitoApplication : Application() {

    lateinit var database: AppDatabase
        private set

    lateinit var repository: DeckRepository
        private set

    lateinit var apiKeyManager: ApiKeyManager
        private set

    lateinit var geminiClient: GeminiClient
        private set

    lateinit var gutendexService: GutendexApiService
        private set

    lateinit var gutenbergSearchService: GutenbergSearchService
        private set

    lateinit var bookDownloader: GutenbergBookDownloader
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this

        database = AppDatabase.getInstance(this)
        repository = DeckRepository(database.deckDao(), database.cardDao())
        apiKeyManager = ApiKeyManager(this)
        geminiClient = GeminiClient(apiKeyManager)
        gutendexService = GutendexApiService.create()
        gutenbergSearchService = GutenbergSearchService(gutendexService)
        bookDownloader = GutenbergBookDownloader()

        // Initialize Anti-Doomscroll notification channel & periodic schedule
        com.cogito.app.notification.AntiDoomscrollNotificationManager.initChannel(this)
        if (com.cogito.app.notification.AntiDoomscrollNotificationManager.isNudgesEnabled(this)) {
            com.cogito.app.notification.AntiDoomscrollNotificationManager.schedulePeriodicNudges(this)
        }
    }

    companion object {
        lateinit var instance: CogitoApplication
            private set
    }
}
