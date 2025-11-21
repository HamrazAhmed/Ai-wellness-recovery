# AI Wellness & Recovery

> **A private, local-first daily wellness companion for Android.**  
> Track sleep, hydration, exercise, and recovery—with a dynamic daily wellness score, on-device encryption, and zero cloud tracking.

[![Platform](https://img.shields.io/badge/Platform-Android_7.0+_(API_24+)-3DDC84?logo=android&logoColor=white)](https://developer.android.com)
[![Language](https://img.shields.io/badge/Kotlin-2.x-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![UI](https://img.shields.io/badge/UI-Jetpack_Compose_Material_3-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Database](https://img.shields.io/badge/Database-Room_SQLite_(Local)-003B57?logo=sqlite&logoColor=white)](https://developer.android.com/training/data-storage/room)
[![License](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

---

## Why AI Wellness & Recovery?

Most modern health and fitness apps require expensive subscriptions, force you into vendor lock-in, and upload your intimate biological habits to remote cloud servers.

**AI Wellness & Recovery** was built on a different principle: **Your health data belongs to you.**

It runs completely on your physical phone, stores everything inside an encrypted on-device database, and answers one essential question every morning:

> **"How ready and recovered is my body today?"**

---

## Features at a Glance

### Dynamic Daily Wellness Score
* A weighted **0–100 score** calculated every day based on 4 foundational pillars:
  * **Sleep Score:** Duration vs. personal goal + subjective sleep quality rating.
  * **Hydration Score:** Real-time fluid balance against daily intake targets.
  * **Activity Score:** Balanced metric combining cardio/gym workouts with daily pushup volume.
  * **Recovery Score:** Synthesizes sleep quality, muscle soreness, energy levels, and consistency.
* Interactive ring visualization with multi-day trend indicators.

### Rapid Hydration Logging
* Single-tap quick-log buttons for standard amounts (+250 ml, +500 ml, +750 ml).
* Custom fluid entry sheet with time-stamped log history.
* Configurable daily hydration target (default: 2,500 ml).

### Circadian & Sleep Journal
* Log bedtime, wake time, and total sleep duration.
* Distinguish between main nocturnal sleep and afternoon naps.
* Sleep quality grading (**Poor**, **Fair**, **Good**, **Excellent**) that dynamically weights your daily readiness score.

### Exercise & Bodyweight Tracker
* Log distinct workout sessions with duration, sets, and repetitions.
* Dedicated **Pushup Tracker** with rapid repetition logging to build habit streaks.

### Dual-Pipeline Smart Coach (AI + Offline Deterministic)
* **Generative AI Coach:** Summarizes your weekly trends, spots subtle habit patterns, and provides actionable lifestyle tips using Google Gemini.
* **100% Offline Local Fallback:** No internet? No API key? No problem. The app seamlessly falls back to a built-in deterministic heuristic coach that evaluates your metrics directly on your CPU.
* **Strict Medical Safety Guardrails:** Programmed to never diagnose or prescribe. It acts purely as a supportive wellness accountability companion.

### Ironclad Privacy & Security
* **Local Guest Profile:** Use the entire app completely offline without signing in. No account needed.
* **Screen Privacy (`FLAG_SECURE`):** Automatically blanks out app screenshots in the Android Recent Apps switcher to prevent shoulder-surfing.
* **In-App PIN Lock:** Protect your data with an encrypted PIN powered by **PBKDF2-HMAC-SHA256 (310,000 iterations)** with brute-force lockout protection.
* **Encrypted Backups (`.wrbk`):** Export military-grade encrypted backups using **AES-256-GCM (600,000 PBKDF2 iterations)** and GZIP compression.
* **Google Drive Cloud Sync:** Direct zero-dependency REST v3 Google Drive cloud backup (`Wellness_Encrypted_Backup.pvault`). Upload and restore encrypted vaults with end-to-end passphrase derivation and offline snapshot caching.
* **Data Sovereignty:** One-click export to plain **CSV** or **JSON**, plus a complete "Delete All Data" button for total GDPR compliance.

---

## Directly Runnable Out of the Box?

> **YES! The app is 100% directly runnable out of the box.**

* **No server setup required:** There is no backend service, node server, or cloud database to deploy.
* **No paid subscription or mandatory accounts:** Everything runs locally on the device using SQLite/Room.
* **No mandatory API keys:** The app builds and runs without any API key. If no Gemini key is provided, the app automatically runs its built-in local algorithmic coach.

---

## What Do You Need to Supply? (BYOK)

| Component | Status | Where to Get It / Notes |
|---|---|---|
| **Core App & Database** | **Included (Zero Setup)** | Runs entirely on-device via Room / SQLite. |
| **Local Smart Coach** | **Included (Zero Setup)** | Built-in deterministic Kotlin heuristic engine. |
| **Google Gemini API Key** | **Optional** | For live generative AI summaries. Get a 100% free personal key from [Google AI Studio](https://aistudio.google.com/). |
| **Google Sign-In** | **Optional** | Uses Android Credential Manager if configured; otherwise tap **"Continue as Guest"** for full local operation. |
| **Release Signing Key** | **Optional** | Only needed if building a signed release APK for the Google Play Store. |

---

## Quickstart: Running the App Locally

### Prerequisites
* [Android Studio](https://developer.android.com/studio) (Koala, Ladybug, or newer recommended).
* Android SDK (API 24 or newer).
* JDK 17 or JDK 21 (bundled with Android Studio).

### Step 1: Clone the Repository
```bash
git clone https://github.com/HamrazAhmed/Ai-wellness-recovery.git
cd Ai-wellness-recovery
```

### Step 2: Configure Environment Variables (Optional)
If you want to enable Google Gemini AI coaching:
1. Create a `.env` file in the project root:
   ```bash
   cp .env.example .env
   ```
2. Open `.env` and paste your free Gemini API key:
   ```env
   GEMINI_API_KEY=AIzaSyYourActualKeyHere
   ```
*(If you skip this step, the app will still run smoothly using its built-in offline local coach!)*

### Step 3: Open in Android Studio & Run
1. Open Android Studio, click **Open**, and select the project folder.
2. Wait for Gradle sync to complete.
3. Select an Android emulator (API 24+) or connect a physical Android device with USB Debugging enabled.
4. Press the green **Run** button (or `Shift + F10`).

### Step 4 (Alternative): Build APK from Terminal
```bash
# On Linux / macOS:
./gradlew assembleDebug

# On Windows (PowerShell):
.\gradlew.bat assembleDebug
```
The compiled debug APK will be generated at:  
`app/build/outputs/apk/debug/app-debug.apk`

---

## Architecture & Codebase

This project is engineered using **Clean Architecture** with unidirectional data flow (UDF):

```
app/src/main/java/com/example/
├── MainActivity.kt          # Single Activity with Compose Navigation & FLAG_SECURE
├── WellnessApp.kt           # Application lifecycle setup
├── data/
│   ├── crypto/              # PBKDF2 PIN hashing & AES-256-GCM backup container (CryptoUtils)
│   ├── db/                  # Room Database & DAOs for all 9 health entities
│   ├── model/               # Data classes & Entity definitions
│   └── repository/          # WellnessRepository (single source of truth & data rollups)
├── domain/
│   ├── ai/                  # AiInsightsService (Dual-Pipeline: Gemini + Local Heuristics)
│   └── calc/                # WellnessScoreCalculator (sleep, hydration, activity algorithms)
└── ui/
    ├── components/          # Reusable Compose widgets, bottom sheets, and metric cards
    ├── screens/             # HomeScreen, TrackHub, Insights, History, Settings, AppLock
    └── theme/               # Material 3 colors, dark/light themes, typography (Plus Jakarta)
```

 For full system design, algorithmic specifications, and security flows, see **[SYSTEM_DESIGN.md](SYSTEM_DESIGN.md)**, **[ARCHITECTURE.md](ARCHITECTURE.md)**, and **[USER_MANUAL.md](USER_MANUAL.md)**.

---

## Security & Privacy Practices

* **No Tracking or Telemetry:** No analytics libraries, no crash trackers, no third-party ad networks.
* **Data Portability:** Your logs are stored as plain SQLite tables. You can export everything to standard CSV or JSON at any moment.
* **Encrypted Backups:** Backups use authenticated AES-GCM encryption with password-derived keys so you can safely store them anywhere.

---

## Contributing

Contributions, bug reports, and suggestions are welcome!
1. Fork the Project.
2. Create your Feature Branch (`git checkout -b feature/NewFeature`).
3. Commit your Changes (`git commit -m 'Add NewFeature'`).
4. Push to the Branch (`git push origin feature/NewFeature`).
5. Open a Pull Request.

---

## License

Distributed under the **MIT License**. See `LICENSE` for more information.
