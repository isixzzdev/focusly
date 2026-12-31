# FOCUSLY

**Focus Today. A Brighter You.**

A native Android student productivity ecosystem built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Room**, **DataStore**, **Media3**, **WorkManager**, **ML Kit OCR**, and **GitHub Actions CI/CD** — paired with an optional secure Node.js backend for **Gemini AI tutoring** and **rate-limited `yt-dlp`/FFmpeg audio downloads**.

---

## Key Features

- **Liquid Glass Lavender Design System** — Custom reusable glass cards (`LiquidGlass.kt`), animated drifting aurora backgrounds honoring Android reduced-motion settings, full **Light / Dark / System** themes, bundled **Plus Jakarta Sans**, **Inter**, and **Manrope** variable fonts, and Lucide-inspired vector stroke icons (`FocuslyIcons.kt`).
- **Animated Splash & 3-Step Onboarding** — Captures student name, academic level, main subjects, study goal, preferred language (English / සිංහල), and daily study target.
- **Secure Local Authentication** — PBKDF2-HMAC-SHA256 password hashing with random per-user salts, password validation, local password recovery, session persistence, logout, account deletion, and an explicitly labelled **Local Guest Mode**.
- **Home Dashboard** — Personalized greeting, daily progress hero card, live **Virtual Study Plant**, real focus statistics, quick actions, today's tasks, Continue Learning cards, offline motivation quotes, and upcoming exam countdowns.
- **Focus AI (Personal Study Assistant)** — 6 learning modes (**Tutor**, **Exam**, **Quick Answer**, **Deep Learning**, **Quiz Master**, **Sinhala Tutor**), streaming reveal, copy/regenerate, history management, voice input, image/document attachment, and honest unconfigured guidance (never fabricates fake AI responses).
- **AI Flashcards & Real SM-2 Spaced Repetition** — Decks, 3D card flip animations, Hard/Medium/Easy SM-2 scheduling, New/Learning/Review/Mastered tracking, bookmarks, shuffle, search, JSON export, and AI card generation.
- **Immersive Pomodoro Timer** — Persisted wall-clock end timestamps (`TimerEngine.kt` + `PomodoroService` foreground service) so accuracy never depends on UI coroutines, customizable durations, phase auto-advance, and quick ambient sound toggle.
- **Smart Study Planner** — Daily / Weekly / All views, task CRUD, postpone rescheduling, and weighted timetable generation prioritizing weak subjects and exam proximity.
- **Digital Study Notebook** — Markdown notes, debounced autosave, subject folders, tags, pinning, document import, and AI summarize / key-point extraction.
- **AI & Offline Flashcard Quizzes** — MCQ, True/False, Fill-in-the-blank, and Short Answer formats with live timer, automatic scoring, weak-subject analysis, and persisted history.
- **Focus Music** — Offline procedural soundscapes (**Soft Window Rain**, **Warm Brown Noise**, **Pure White Noise**, **Lavender Deep Focus**, **Evening Breeze**, **Gentle Study Drone**, **Moonlight Calm**), AndroidX **Media3 ExoPlayer** background playback, animated visualizer, favorites, playlists, and secure backend `yt-dlp`/FFmpeg download manager.
- **Analytics & Progress** — 100% real-data aggregations with date filters (7d / 30d / All Time), animated Canvas charts, streaks, and subject productivity breakdown.
- **Gamification & Virtual Study Plant** — 6 joyful growth stages (*Seed → Flowering Plant*), unlockable pot themes (`Lavender`, `Mint`, `Sakura`, `Starlight`), and 8 encouraging achievements.
- **Exam Preparation & Smart Tools** — Exam countdowns, syllabus chapter tracking, global search, **on-device ML Kit OCR textbook scanner**, AI Homework Helper, Revision Predictor, and Daily AI Report.

---

## Screenshots

> Add device screenshots inside `docs/screenshots/` after installing your compiled APK.

---

## Technology Stack

| Layer | Technology |
| --- | --- |
| Language & UI | Kotlin 2.0.20, Jetpack Compose (BOM 2024.09.02), Material 3 |
| Navigation & State | Navigation Compose 2.8.2, Coroutines 1.9.0, StateFlow, Lifecycle 2.8.6 |
| Local Persistence | Room 2.6.1 (KSP), DataStore Preferences 1.1.1, Android Keystore AES-256-GCM |
| Audio & Background | AndroidX Media3 1.4.1, AudioTrack ambient synth, WorkManager 2.9.1 |
| Networking & Vision | Retrofit 2.11.0, OkHttp 4.12.0, Kotlinx Serialization 1.7.3, Coil 2.7.0, ML Kit OCR |
| Build & CI | Gradle 8.8 (Kotlin DSL), AGP 8.5.2, JDK 17/21, GitHub Actions |
| Optional Backend | Node.js 22, Express, Helmet, Rate Limit, Gemini API proxy, `yt-dlp`, FFmpeg |

---

## GitHub Actions Build Instructions

This repository builds automatically on GitHub Actions with **zero local Android Studio required**:

1. Push this project to a GitHub repository on branch `main`.
2. Open the **Actions** tab and select **Android Debug Build** (runs on every push, PR, or manual `workflow_dispatch`).
3. Download the compiled APK artifact named **`FOCUSLY-Android-APK`** (`app/build/outputs/apk/debug/app-debug.apk`).

### Signed Release APK (Optional)

Add these GitHub Repository Secrets under **Settings → Secrets and variables → Actions**:

- `ANDROID_KEYSTORE_BASE64` — Base64-encoded release `.jks` keystore
- `ANDROID_KEYSTORE_PASSWORD`
- `ANDROID_KEY_ALIAS`
- `ANDROID_KEY_PASSWORD`

Then trigger the **Android Release Build** workflow manually via `workflow_dispatch`.

---

## Local Setup & Build

```bash
chmod +x gradlew
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

Debug APK output: `app/build/outputs/apk/debug/app-debug.apk`

---

## Backend & AI Configuration (Optional)

**No API secrets are ever committed or hardcoded inside the Android APK.**

To enable **Focus AI**, **remote music search**, and **authorized server-side `yt-dlp` downloads**:

1. Copy `.env.example` to `backend/.env` and set your `GEMINI_API_KEY` and `FOCUSLY_SERVER_TOKEN`.
2. Start the backend locally or with Docker:

```bash
cd backend
npm install
npm start
```

3. Inside the FOCUSLY app, open **Profile → AI & Backend Configuration** and enter:
   - Your HTTPS backend URL (or `http://10.0.2.2:8787` when running on the Android Emulator).
   - *(Alternative)* An optional personal Gemini API key, encrypted locally with **Android Keystore AES-256-GCM**.

---

## Security Practices

- API credentials stay server-side in `backend/.env` (excluded via `.gitignore`).
- Passwords hashed with `PBKDF2WithHmacSHA256` (120,000 iterations, random salt).
- Network traffic enforces HTTPS via `network_security_config.xml` (loopback permitted only for local development).
- Backend `yt-dlp` execution uses `child_process.spawn(..., { shell: false })` with strict HTTPS allowlist checks, format whitelist, `--` end-of-options guards, max file size limits, and path-traversal protection.
- Only download media you have explicit permission to download. No DRM or paywall bypassing is implemented.

---

## Troubleshooting

- **Focus AI says "not configured"**: Open **Profile → AI & Backend Configuration** and connect either your backend proxy URL or a personal Gemini key.
- **Gradle download rate limits**: `settings.gradle.kts` prioritizes Google's Maven Central mirror (`https://maven-central.storage-download.googleapis.com/maven2/`) automatically.
- **Notifications not showing on Android 13+**: Grant notification permission in Android App Settings.
