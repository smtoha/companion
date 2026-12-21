# Companion

**Your Faith. Your Finances. Your Daily Life.**

Companion is an Android lifestyle management app built with Kotlin and Jetpack Compose that brings together an Islamic companion, personal money management, task and alarm scheduling, and a multilingual AI voice & chat assistant in a frosted liquid-glass interface.

---

## Key Features

### Islamic Companion (Deen)
- Live prayer time calculator with real-time next-prayer countdown
- GPS and city-based location detection
- Interactive Qibla compass
- Per-prayer Adhan alarms
- Daily 5-prayer completion tracker
- Verified Duas and Islamic learning content
- Digital Tasbih counter with saved session history
- Hijri calendar and Ramadan mode (Sehri/Iftar times and daily fasting tracker)

### Personal Money Management (Money)
- Multi-currency income and expense tracking (BDT and additional currencies)
- Monthly budget and per-category spending limits with 85% and 100% threshold alerts
- Savings goals with live progress tracking
- Recurring bills and transaction templates
- AI receipt photo scanning to extract merchant, total, date, and category
- Monthly PDF financial report generation and sharing

### Essential Tasks & Alarms (Tasks)
- Priority-based task manager with Today, Upcoming, Done, and Overdue filters
- Calendar view for scheduled tasks
- Recurring reminders
- Native exact Android alarms with boot persistence

### Multilingual AI Voice & Chat Assistant
- Understands and replies naturally in **English**, **Bangla (বাংলা)**, and **Banglish**
- Powered by Groq AI:
  - Text & intent parsing: `openai/gpt-oss-120b` (with automatic failover to `openai/gpt-oss-20b`)
  - Receipt photo scanning (vision): `qwen/qwen3.8-27b`
- Voice input (speech recognition) and spoken Text-to-Speech (TTS) replies
- Resolves relative dates (`today`, `tomorrow`, `kal`, `ajke`) and prayer-relative times (e.g., *"15 minutes before Asr"*)
- Interactive inline editable confirmation cards before saving reminders, tasks, expenses, or income

### Home Screen Widget & Experience
- **Companion Glass** home screen widget displaying next prayer time, monthly spending vs. budget, today's tasks, and completed prayers
- Full bilingual UI (**English** and **Bangla**)
- Light and Dark Liquid Glass Material 3 themes
- Google Sign-In via Android Credential Manager and Firebase Auth
- Real-time Cloud Firestore sync with offline persistence

---

## Tech Stack

- **Language & UI:** Kotlin, Jetpack Compose (Material 3), Coroutines & Flow
- **Backend & Auth:** Firebase Auth, Cloud Firestore, Firebase App Check, Android Credential Manager
- **AI & Networking:** Groq Chat & Vision API via OkHttp
- **Location & Reports:** Google Play Services Location, Android PDF generation
- **Configuration & CI:** Secrets Gradle Plugin (`.env` → `BuildConfig`), GitHub Actions

---

## Local Setup

### Prerequisites
- Android Studio (or JDK 21 + Android SDK)
- A Groq API key from [console.groq.com/keys](https://console.groq.com/keys)
- A Firebase project configured for package `com.aistudio.companion.krmxqv`

### Steps
1. Clone the repository:
   ```bash
   git clone https://github.com/smtoha/companion.git
   cd companion
   ```
2. Create your local `.env` file from `.env.example` and add your Groq API key:
   ```bash
   cp .env.example .env
   ```
   ```env
   GROQ_API_KEY=your_groq_api_key_here
   ```
   `.env` is gitignored and injected into `BuildConfig.GROQ_API_KEY` at build time by the Secrets Gradle Plugin.
3. Ensure `app/google-services.json` matches your Firebase project and add your debug/release **SHA-1** and **SHA-256** fingerprints in **Firebase Console → Project Settings → Your Apps (`com.aistudio.companion.krmxqv`)** so Google Sign-In works on physical devices.
4. Build the APK:
   ```bash
   # Debug APK
   ./gradlew :app:assembleDebug

   # Release APK (requires my-upload-key.jks, STORE_PASSWORD, and KEY_PASSWORD)
   ./gradlew :app:assembleRelease
   ```

---

## Automated APK Builds (GitHub Actions)

The workflow at [`.github/workflows/build-android-apk.yml`](.github/workflows/build-android-apk.yml) automatically builds signed Release and Debug APKs on pushes to `main` (affecting Android source/build files) or manual dispatch, and uploads them as workflow artifacts (`companion-release-apk` and `companion-debug-apk`).

Configure the following **Repository Secrets** under **Settings → Secrets and variables → Actions**:

| Secret | Description |
| :--- | :--- |
| `GROQ_API_KEY` | Groq API key injected into `.env` during the build |
| `RELEASE_KEYSTORE_BASE64` | Base64-encoded `my-upload-key.jks` release keystore |
| `RELEASE_STORE_PASSWORD` | Password for the release keystore |
| `RELEASE_KEY_PASSWORD` | Password for the `upload` key alias |
| `DEBUG_KEYSTORE_BASE64` | Base64-encoded `debug.keystore` for consistent debug signing |
