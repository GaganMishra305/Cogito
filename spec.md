# Cogito — Micro-Learning Android App

## Overview
Cogito is a native Android app for bite-sized, spaced-repetition learning, focused primarily on reading and absorbing classic/public-domain books. The user picks a book (fetched from Project Gutenberg) or a general topic, the app generates flashcards via the Gemini API (free tier), and reviews happen through a spaced-repetition scheduler (SM-2 algorithm). Books are visualized as "mountains to climb," with a completion percentage based on flashcard coverage. No ads, no paywall, $0 to run since it uses Gemini's free API tier.

## Goals
- Fully native Android app, installable APK, no backend server required (all local storage).
- Zero ads, zero paywalls, zero subscriptions, $0 ongoing cost (Gemini free tier).
- Primary use case: pick a public-domain classic book, generate flashcards grounded in its real text, track reading/absorption progress as a percentage.
- Secondary use case: generate flashcards for any general topic (title-only, using the model's own knowledge).
- Stretch feature: allow the user to upload their own text/PDF as a source for flashcard generation (for non-public-domain books).
- Standard spaced-repetition review loop (Anki-style).
- Clean, minimal, fast — should feel lightweight, not bloated.

## Tech Stack
- **Language:** Kotlin
- **UI:** Jetpack Compose (Material 3)
- **Local DB:** Room (SQLite)
- **Architecture:** MVVM (ViewModel + Repository pattern)
- **Networking:** Retrofit + OkHttp (for Claude API calls)
- **Async:** Kotlin Coroutines + Flow
- **Min SDK:** 26 (Android 8.0+)
- **Target SDK:** latest stable

## Data Model (Room Entities)

### `Deck`
| Field | Type | Notes |
|---|---|---|
| id | Long (PK, autogen) | |
| title | String | e.g. "Roman Empire" or book title |
| createdAt | Long (timestamp) | |
| cardCount | Int | denormalized count for list UI |
| sourceType | Enum | `TOPIC`, `GUTENBERG_BOOK`, `UPLOADED_TEXT` |
| gutenbergBookId | Int? | nullable, set when sourceType = GUTENBERG_BOOK |
| totalChapters | Int? | nullable; used for "mountain" progress calc on books |
| chaptersCovered | Int | default 0; incremented as chapters are turned into cards |
| coveragePercent | Float | derived: chaptersCovered / totalChapters * 100 (or card-based fallback, see Progress Tracking) |

### `Card`
| Field | Type | Notes |
|---|---|---|
| id | Long (PK, autogen) | |
| deckId | Long (FK -> Deck.id) | |
| front | String | question/prompt |
| back | String | answer |
| easeFactor | Float | default 2.5, SM-2 |
| intervalDays | Int | default 0 |
| repetitions | Int | default 0 |
| dueDate | Long (timestamp) | default = now |
| lastReviewed | Long? (timestamp, nullable) | |

## Spaced Repetition Logic (SM-2 Algorithm)
Implement the standard SM-2 algorithm:
- On review, user rates recall quality 0-5 (map to a simpler 4-button UI: Again / Hard / Good / Easy → internally map to quality scores e.g. 1, 3, 4, 5).
- If quality < 3: reset repetitions to 0, interval to 1 day.
- If quality >= 3:
  - repetitions == 0 → interval = 1 day
  - repetitions == 1 → interval = 6 days
  - repetitions > 1 → interval = round(previous interval * easeFactor)
  - repetitions += 1
- Update easeFactor: `easeFactor = easeFactor + (0.1 - (5 - quality) * (0.08 + (5 - quality) * 0.02))`, clamped to minimum 1.3.
- Set `dueDate = now + interval days`.
- Implement this as a pure, unit-testable Kotlin function (no Android dependencies) so it can be tested in isolation.

## Screens

### 1. Deck List (Home Screen)
- List of all decks with title, card count, and "due today" count per deck.
- Book-sourced decks (GUTENBERG_BOOK or UPLOADED_TEXT) render as a **"mountain" visual**: a simple mountain illustration with a fill/climb indicator showing `coveragePercent` (e.g. a hiker icon or fill-line partway up the mountain). Topic decks render as a normal list row.
- FAB button: "+ New Deck" → opens Generate Deck screen (with a choice: Search a Book / Enter a Topic / Upload Text).
- Tapping a deck opens Review Screen (only if cards are due) or Deck Detail (browse all cards, edit/delete, see chapter/coverage breakdown for books).

### 2. Generate Deck Screen
Three modes, selectable via tabs or a segmented control:

**Mode A — Search a Book (primary use case):**
- Text input: book title/author search (e.g. "Pride and Prejudice").
- Calls the Gutendex API (`GET https://gutendex.com/books?search={query}`) and shows matching results (title, author, language) for the user to pick from.
- On selection, fetch the book's plain-text file (from the `formats` field in the Gutendex response, `text/plain` entry).
- Split the text into chapters (simple heuristic: split on "CHAPTER" / "Chapter" markers, or roughly equal-sized chunks if no clear chapter markers exist — flag this as a known imperfect heuristic to refine later).
- Generate flashcards **per chapter**, calling the Gemini API once per chapter (or batched, to manage rate limits — see API Integration). Each successful chapter generation increments `chaptersCovered` and updates `coveragePercent`.
- Show a progress bar during generation ("Climbing chapter 3 of 24...").

**Mode B — Enter a Topic:**
- Text input: topic (e.g. "Photosynthesis basics", "World War 2 key events").
- Optional: number of cards slider (default 15, range 5-30).
- "Generate" button → calls Gemini API, shows loading state, then saves generated cards into a new Deck (sourceType = TOPIC, no mountain visual) and navigates back to Deck List.

**Mode C — Upload Text (stretch feature, not required for v1):**
- Let user pick a `.txt` or `.pdf` file from device storage.
- Extract text (PDF text extraction via a library like `PdfBox-Android` or similar).
- Same chapter-splitting + per-chapter generation flow as Mode A, but sourceType = UPLOADED_TEXT and no `gutenbergBookId`.
- Mark this entire mode as a documented v2/stretch item — build Mode A and B first, and structure the chapter-splitting + generation pipeline so it's reusable for Mode C later without rework.

Handle API errors gracefully in all modes (retry option per-chapter if one fails, clear error message, don't lose already-generated chapters on a partial failure).

### Progress Tracking ("Mountain" mechanic)
- For book decks, `coveragePercent = chaptersCovered / totalChapters * 100`.
- If chapter detection fails/is unclear for a given book, fall back to a card-count-based estimate (e.g. assume ~15 cards represents full coverage of an average chapter, and estimate percent from total cards generated vs. an estimated target based on book length/word count).
- Visual: a simple SVG/Compose-drawn mountain per book deck, with a fill or marker climbing up proportional to `coveragePercent`. Keep the art simple for v1 (a triangle mountain with a gradient fill or a dot marker on a path) — polish later.

### 3. Review Screen
- Shows one card at a time from the due queue for a deck.
- Front side shown first, tap/button to "Flip" and reveal back.
- After flip, show 4 buttons: Again / Hard / Good / Easy — each triggers SM-2 update and moves to next due card.
- Progress indicator (e.g. "3/12 due today").
- When queue is empty: "All done for today" screen with option to review ahead (optional stretch feature) or return home.

### 4. Deck Detail Screen
- List of all cards in a deck (front text only, scrollable).
- Tap a card to view/edit front & back manually.
- Swipe or long-press to delete a card.
- Option to delete entire deck.

### 5. Stats Screen (simple, optional for v1 but include if time allows)
- Total cards due today (across all decks).
- Current streak (consecutive days with at least one review).
- Total cards reviewed all-time.

## API Integration

### LLM: Gemini API (free tier — $0 cost for personal use)
- Use Google's Gemini Developer API via Retrofit: `POST https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent?key={API_KEY}`.
- Recommended model: `gemini-2.5-flash` (or the latest Flash model available at build time — Flash models are the ones covered by the free tier; avoid Pro models, which are paid-only as of 2026). Confirm current model name/free-tier status at build time since this changes periodically.
- Free tier is sufficient for personal use: roughly 10-15 requests/minute and ~1,000-1,500 requests/day, no credit card required, via a free API key from Google AI Studio (aistudio.google.com).
- Store the API key in local `local.properties` / a `BuildConfig` field — **never hardcode in source, never commit to git**. Add a Settings screen field where the user can paste their own API key if not present in build config, stored via Android `EncryptedSharedPreferences`.
- Note: on the free tier, Google may use submitted content to improve their products (not the case on paid tiers) — acceptable for personal use with public-domain text, worth flagging in a Settings/About screen for transparency.
- Prompt instructs the model to return **strict JSON only**, no markdown fences, no preamble, in this shape:
```json
[
  {"front": "question text", "back": "answer text"},
  ...
]
```
- Topic mode prompt template:
  > "Generate {N} flashcards for studying the topic: '{topic}'. Each card should have a clear, concise question on the front and a correct, concise answer on the back. Return ONLY a JSON array of objects with 'front' and 'back' string fields. No other text."
- Book chapter mode prompt template:
  > "Here is the text of a chapter from '{book_title}':\n\n{chapter_text}\n\nGenerate {N} flashcards testing understanding of the key events, characters, ideas, or arguments in this chapter. Each card should have a clear question on the front and a correct, concise answer on the back. Return ONLY a JSON array of objects with 'front' and 'back' string fields. No other text."
  - Note: long chapters may need truncation or chunking to stay within reasonable input size — Gemini Flash supports large context (1M tokens) so this is rarely a practical constraint, but keep an eye on free-tier TPM (tokens per minute) limits when generating many chapters back-to-back; add a small delay between chapter requests if hitting rate limits.
- Parse response defensively: strip any accidental code fences, validate JSON shape before inserting into Room; on parse failure, show a retry option to the user rather than crashing.

### Book source: Gutendex API (Project Gutenberg — free, no auth)
- Base URL: `https://gutendex.com/`
- Search: `GET https://gutendex.com/books?search={query}` — returns paginated JSON with book metadata (title, authors, languages, download_count, formats).
- Each result's `formats` field contains direct URLs for various formats — use the `text/plain` (or `text/plain; charset=utf-8`) entry to fetch the full raw book text.
- No API key or authentication required.
- Scope note: Gutendex only covers public-domain works (generally pre-1928, extending slowly each year) — classics, philosophy, historical texts. It will not have modern copyrighted books; those must go through Mode B (topic-style, title-only) or the future Mode C (user-uploaded text).

## Non-Functional Requirements
- App must work fully offline for reviewing existing decks (only deck *generation* requires network).
- No analytics, no ad SDKs, no third-party trackers.
- Dark mode support (Material 3 dynamic theming), matching a clean/minimal aesthetic.
- Handle configuration changes (rotation) without losing review state.
- Local notification (optional stretch): daily reminder if cards are due, using WorkManager — no server push needed.

## Suggested Build Order (for the agent)
1. Project scaffold: Kotlin + Compose + Room + Retrofit dependencies wired up, basic navigation graph (Deck List ↔ Generate ↔ Review ↔ Deck Detail).
2. Room entities + DAOs (`Deck` with book-progress fields, `Card`) + Repository layer.
3. SM-2 algorithm as standalone, unit-tested Kotlin object/class.
4. Deck List screen wired to real Room data (empty state initially, plain rows only — mountain visual comes later).
5. Gemini API client (Retrofit service, request/response models, JSON parsing with defensive error handling).
6. Generate Deck screen, **Mode B (topic) first** — simplest end-to-end path: topic input → Gemini call → save cards → back to Deck List.
7. Review screen with full SM-2 review loop wired end-to-end (test with topic-generated decks).
8. Gutendex API client (search + fetch plain text).
9. Chapter-splitting logic (standalone, testable function — text in, list of chapter strings out).
10. Generate Deck screen, **Mode A (book search)**: search UI → book selection → fetch text → chapter split → per-chapter Gemini generation loop → progress bar → save to Room with `totalChapters`/`chaptersCovered` populated.
11. Mountain progress visual on Deck List for book decks (simple Compose-drawn shape, fill proportional to `coveragePercent`).
12. Deck Detail screen (browse/edit/delete, chapter/coverage breakdown for books).
13. Stats screen.
14. Polish: dark mode, empty states, error states, loading states.
15. Basic instrumentation: confirm SM-2 scheduling produces sane due dates across a simulated multi-day review sequence; confirm chapter-splitting heuristic works reasonably across a few different Gutenberg books before finalizing.
16. **Stretch (v2, only after 1-15 are solid):** Mode C — upload text/PDF, reusing the chapter-splitting + generation pipeline from Mode A.

## Out of Scope for v1
- Cloud sync / multi-device support.
- Social features, sharing decks.
- Image/audio flashcards (text-only for v1).
- Multiple SRS algorithm options (SM-2 only for now).
- Upload-your-own-text mode (Mode C) — documented above as a planned v2 feature, not required for initial build.
- Highly accurate chapter detection — v1 uses a simple heuristic and accepts imperfection; refine later if it proves too rough on real books.
