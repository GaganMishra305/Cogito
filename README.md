# Cogito

Native Android micro-learning and spaced-repetition (SM-2) app built with Kotlin and Jetpack Compose. Turn Project Gutenberg public-domain books or custom topics into bite-sized AI flashcards and track book mastery as a mountain climb.

## Features

- **Project Gutenberg Book Decks**: Search public-domain classics via the Gutendex API (with an offline curated catalog fallback), split text into chapters, and generate flashcards chapter-by-chapter.
- **Topic Decks**: Generate spaced-repetition decks for any topic using the Gemini API.
- **Mountain Progress Visualization**: Book decks render as mountains showing chapter coverage progress and peaks to revisit.
- **SM-2 Spaced Repetition**: Pure Kotlin SM-2 scheduler (`Again`, `Hard`, `Good`, `Easy`) with due queues, streak tracking, and review statistics.
- **Anti-Doomscroll Nudges**: Optional local notification reminders to swap scrolling for quick flashcard sessions.
- **Local-First & Encrypted API Key Storage**: All decks and cards live in Room SQLite; your Gemini API key is stored locally via `EncryptedSharedPreferences`.

## Tech Stack

- **Language**: Kotlin
- **UI**: Jetpack Compose + Material 3
- **Database**: Room (SQLite)
- **Networking**: Retrofit, OkHttp, Gson
- **Security**: `androidx.security:security-crypto` (`EncryptedSharedPreferences`)
- **Min / Target SDK**: 26 / 34

## Setup

1. Clone the repository and open it in Android Studio (or build via Gradle).
2. Add your Gemini API key in the in-app **Settings** screen (or set `GEMINI_API_KEY=...` in `local.properties` before building).
3. Run unit tests or build a debug APK:

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
```
