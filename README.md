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

## Styles

Companion has three styles, each with a light and a dark mode. Pick one in **Settings > Appearance > Style**:

- **Emerald Noor:** calm emerald and gold with a soft Islamic star pattern (default)
- **Midnight Aurora:** glowing violet to cyan
- **Mati Clay:** warm terracotta and teal with big soft shapes

The style is saved on the device. Light, Dark or System mode still comes from the Appearance setting.

## AI setup (your own key)

In **Settings > AI setup**, turn on "Use your own AI key" and choose Groq, OpenAI, OpenRouter or Custom.
Enter the API address (base URL), your API key and the model names, tap **Test connection**, then **Save**.
Any OpenAI-compatible `/chat/completions` service works. The key is stored only on the phone, encrypted with
the Android Keystore. With the switch off, the app uses the built-in Groq connection.

To stop shipping a Groq key inside the APK, delete the `GROQ_API_KEY` repository secret (the build now
continues without it) and rotate the old key on Groq's site. Users then add their own key in AI setup.

## Adhan sound

Prayer alarms play the phone's alarm tone by default. To play a real Adhan, add an audio file named
`adhan.mp3` (or `adhan.ogg`) to `app/src/main/res/raw/` and rebuild. Prayer alarms whose sound is set to
"adhan" then use it automatically.

## Tech Stack

- **Language & UI:** Kotlin, Jetpack Compose (Material 3), Coroutines & Flow
- **Backend & Auth:** Firebase Auth, Cloud Firestore, Firebase App Check, Android Credential Manager
- **AI & Networking:** Groq Chat & Vision API via OkHttp
- **Location & Reports:** Google Play Services Location, Android PDF generation
- **Configuration & CI:** Secrets Gradle Plugin (`.env` → `BuildConfig`), GitHub Actions

---

## Download APK

Download the latest signed Android APKs from the [v1.0.0 Release](https://github.com/smtoha/companion/releases/tag/v1.0.0):

| Build | File | Size | Notes |
| :--- | :--- | :--- | :--- |
| **Release (Recommended)** | [Companion-v1.0-release.apk](https://github.com/smtoha/companion/releases/download/v1.0.0/Companion-v1.0-release.apk) | ~20 MB | Optimized build for daily use on Android devices |
| **Debug** | [Companion-v1.0-debug.apk](https://github.com/smtoha/companion/releases/download/v1.0.0/Companion-v1.0-debug.apk) | ~27 MB | Debug build for testing and development |

> To install on your Android device, download the APK and allow **Install unknown apps** when prompted.
