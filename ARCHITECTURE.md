# Architecture Specification — AI Wellness & Recovery

This document details the software architecture, data design, cryptographic safeguards, and calculation algorithms powering the **AI Wellness & Recovery** Android application.

---

## 1. Architectural Philosophy

The application is built on three core tenets:

1. **Local-First & Offline Authority:** The user's device is the single authoritative system of record. All health, sleep, hydration, and exercise entries are written directly to an on-device SQLite database via Android Room. The app remains 100% functional without an internet connection.
2. **Zero-Knowledge Privacy:** No health or biometric metrics are sent to any remote proprietary server. Backups are encrypted client-side using industry-standard cryptography before export or cloud sync.
3. **Deterministic Core with Optional AI Augmentation:** Core score calculations, streaks, and habit tracking are strictly deterministic and transparent. Generative AI (Google Gemini) is an optional enhancement for weekly habit summaries; if offline or if no API key is provided, the system gracefully falls back to a deterministic on-device coach.

---

## 2. Layered System Architecture

The codebase strictly adheres to **Clean Architecture** and **MVVM (Model-View-ViewModel)** with Unidirectional Data Flow (UDF).

```mermaid
flowchart TD
    subgraph Presentation["Presentation Layer (Jetpack Compose + Material 3)"]
        UI[Screens & Sheets\nHomeScreen, TrackScreens, InsightsScreen, SettingsScreens]
        VM[StateFlows & Coroutine Scopes\nUnidirectional Data Flow]
    end

    subgraph Domain["Domain Layer (Pure Business Logic)"]
        CALC[WellnessScoreCalculator\nDeterministic Scoring & Streaks]
        AI[AiInsightsService\nDual-Pipeline: Gemini AI + Local Algorithmic Coach]
    end

    subgraph Data["Data Layer (Persistence & Security)"]
        REPO[WellnessRepository\nSingle Source of Truth]
        CRYPTO[CryptoUtils\nPBKDF2-HMAC-SHA256 & AES-256-GCM]
        ROOM[(Room Database\nwellness_database.db)]
        AUTH[Android Credential Manager\nGoogle Identity & Guest Profiles]
    end

    UI -->|User Actions / Intents| VM
    VM -->|Observes UI State| UI
    VM -->|Executes Use Cases| Domain
    CALC -->|Computes Daily Scores| REPO
    AI -->|Fetches Aggregations| REPO
    REPO -->|Queries / Mutations| ROOM
    REPO -->|Encrypts Backups| CRYPTO
    REPO -->|Manages Sessions| AUTH
```

### 2.1 Presentation Layer (`com.example.ui`)
* **Single Activity:** `MainActivity.kt` hosts the entire UI using Jetpack Compose and `NavHost`.
* **Declarative Navigation:** Explicit type-safe routes (`Screen` sealed class) handle navigation between:
  * `Welcome` & `Onboarding` (first-launch guest or Google login)
  * `Home` (wellness ring, daily metrics, quick-log bar)
  * `Track` (dedicated tracking hub & modal sheets for Water, Sleep, Pushups, Recovery)
  * `Insights` (weekly score breakdown, trend cards, AI coaching)
  * `History` (chronological activity log with day-by-day filters)
  * `Settings` (personal goals, PIN security, theme, data export/backup)
  * `AppLock` (biometric/PIN guard)
* **UI Hardening:** Implements `WindowManager.LayoutParams.FLAG_SECURE` dynamically based on user preferences to prevent screenshots and screen previews in the Android Recent Apps switcher.

### 2.2 Domain Layer (`com.example.domain`)
* Contains zero Android framework UI dependencies.
* **`Calculators.kt` (`WellnessScoreCalculator`):**
  * Houses the authoritative mathematical models for computing wellness, sleep, activity, hydration, and recovery scores.
* **`AiInsightsService.kt`:**
  * Coordinates weekly metric aggregations and habit coaching.
  * Employs a dual-pipeline strategy: if a Gemini API key is configured, it calls Google Generative Language REST endpoints; otherwise, it falls back to on-device heuristic evaluation.

### 2.3 Data Layer (`com.example.data`)
* **`WellnessDatabase`:** Android Room database (`wellness_database.db`) with 9 relational tables and pre-compiled DAOs emitting reactive Kotlin `Flow`s.
* **`WellnessRepository`:** Acts as the single coordinator between local SQLite persistence, background summary rollups, CSV/JSON data exporters, and restore pipelines.
* **`CryptoUtils`:** Provides on-device cryptographic operations for App Lock PIN hashing and AES-256-GCM backup container packaging.

---

## 3. Algorithmic Score Engine

The application answers one question every day: *"How ready and recovered is my body today?"*

```mermaid
flowchart LR
    SL[Sleep Log\nDuration & Quality] --> SS[Sleep Score\n0-100]
    WA[Water Log\nIntake vs Goal] --> HS[Hydration Score\n0-100]
    EX[Exercise & Pushups\nMinutes & Reps] --> AS[Activity Score\n0-100]
    RC[Recovery Check-in\nEnergy, Soreness, Feeling] --> RS[Recovery Score\n0-100]

    SS --> WS[Daily Wellness Score\nWeighted Rollup: 0-100]
    HS --> WS
    AS --> WS
    RS --> WS
```

### 3.1 Sleep Score Calculation
$$\text{DurationRatio} = \min\left(\frac{\text{sleepDurationMin}}{\text{sleepGoalMin}}, 1.0\right)$$

Quality Multipliers:
* **EXCELLENT:** $1.00$
* **GOOD:** $0.80$
* **FAIR:** $0.50$
* **POOR:** $0.25$

$$\text{SleepScore} = \left[ 100 \times \left(0.80 \times \text{DurationRatio} + 0.20 \times \text{QualityFactor}\right) \right]$$

### 3.2 Hydration Score Calculation
$$\text{HydrationScore} = \left[ 100 \times \min\left(\frac{\text{waterMl}}{\text{waterGoalMl}}, 1.0\right) \right]$$

### 3.3 Activity Score Calculation
Balances cardiovascular/general workouts with bodyweight pushup volume:
$$\text{ExRatio} = \min\left(\frac{\text{exerciseMin}}{\text{exerciseGoalMin}}, 1.0\right), \quad \text{PushupRatio} = \min\left(\frac{\text{pushups}}{\text{pushupGoal}}, 1.0\right)$$

$$\text{ActivityScore} = \left[ 100 \times \max\left(\text{ExRatio}, 0.5 \times \text{ExRatio} + 0.5 \times \text{PushupRatio}\right) \right]$$

### 3.4 Recovery Score Calculation
Combines objective sleep data with subjective check-in dimensions (Energy $1\dots5$, Soreness $1\dots5$, Feeling rating):
$$\text{EnergyNorm} = \frac{\text{energy} - 1}{4}, \quad \text{SorenessNorm} = \frac{5 - \text{soreness}}{4}$$

$$\text{RecoveryScore} = \left[ 100 \times \left(0.35 \times \frac{\text{SleepScore}}{100} + 0.25 \times \text{EnergyNorm} + 0.15 \times \text{SorenessNorm} + 0.15 \times \text{FeelingFactor} + 0.10 \times \frac{\text{Consistency}}{100}\right) \right]$$

---

## 4. Dual-Pipeline AI Architecture

The application implements a resilient, privacy-preserving AI architecture designed around the **Bring Your Own Key (BYOK)** pattern:

```mermaid
sequenceDiagram
    autonumber
    actor User
    participant InsightsScreen
    participant AiService as AiInsightsService
    participant LocalCoach as Local Algorithmic Coach
    participant GeminiAPI as Google Gemini 2.5 Flash

    User->>InsightsScreen: Open Weekly Insights
    InsightsScreen->>AiService: generateInsight(aggregatedMetrics)
    alt API Key Provided & Valid
        AiService->>GeminiAPI: POST /v1beta/models/gemini-2.5-flash:generateContent
        alt Request Successful & Passes Guardrails
            GeminiAPI-->>AiService: JSON (Summary, Key Insight, Suggestions, Safety Note)
            AiService-->>InsightsScreen: Render Generative AI Coach Card
        else Network Error / Rate Limit / Unsafe Output
            AiService->>LocalCoach: generateLocalInsight(metrics)
            LocalCoach-->>AiService: Deterministic Coaching Analysis
            AiService-->>InsightsScreen: Render Local Smart Coach Card
        end
    else No API Key Configured
        AiService->>LocalCoach: generateLocalInsight(metrics)
        LocalCoach-->>AiService: Deterministic Coaching Analysis
        AiService-->>InsightsScreen: Render Local Smart Coach Card
    end
```

### Safety & Non-Diagnostic Guardrails
* The service systematically monitors both prompts and model responses.
* Blocks medical terminology (e.g., `diagnos`, `disease`, `disorder`, `prescrib`, `medication`, `cure`).
* If a model response violates safety boundaries, the application discards it and falls back to deterministic encouragement.

---

## 5. Security & Cryptographic Model

### 5.1 App Lock & PIN Security
* User PINs are never stored in plaintext.
* Derived using **PBKDF2WithHmacSHA256** with:
  * **Iterations:** 310,000 rounds
  * **Salt:** 16-byte cryptographically secure random salt generated via `java.security.SecureRandom`
  * **Key Length:** 256 bits
* Progressive failed attempt lockout protection prevents brute-force attempts.

### 5.2 Backup Container Specification (`.wrbk`)
Encrypted backups are packaged into a standalone binary container with authenticated metadata:

```
+-------------------------------------------------------------------+
| Magic Bytes: "WRBK" (4 bytes ASCII)                               |
+-------------------------------------------------------------------+
| Format Version: 0x0001 (2 bytes) | Schema Version: 0x0001 (2 bytes) |
+-------------------------------------------------------------------+
| Salt (16 bytes)                                                   |
+-------------------------------------------------------------------+
| AES-GCM IV (12 bytes)                                             |
+-------------------------------------------------------------------+
| AES-256-GCM Ciphertext (GZIP-compressed JSON payload)             |
+-------------------------------------------------------------------+
| GCM Authentication Tag (16 bytes / 128-bit integrity check)        |
+-------------------------------------------------------------------+
```

* **Passphrase Key Derivation:** PBKDF2WithHmacSHA256 with 600,000 iterations.
* **Payload Compression:** GZIP prior to encryption to minimize file footprint.
* **Integrity Guarantee:** Authenticated Additional Data (AAD) binds the container header to the ciphertext, preventing header tampering or downgrade attacks.

---

## 6. Database Schema (`Room`)

```mermaid
erDiagram
    users ||--o{ wellness_settings : "configures"
    users ||--o{ sleep_entries : "logs"
    users ||--o{ water_entries : "logs"
    users ||--o{ exercise_entries : "logs"
    users ||--o{ pushup_entries : "logs"
    users ||--o{ recovery_entries : "logs"
    users ||--o{ daily_summaries : "rolls up"
    users ||--o{ ai_insight_caches : "caches"

    users {
        string id PK
        string googleAccountId
        string displayName
        string email
        boolean isLocalProfile
        long createdAt
    }

    wellness_settings {
        string userId PK
        int sleepGoalMin
        int waterGoalMl
        int exerciseGoalMin
        int pushupGoal
        string units
        string theme
        boolean hideInRecents
        boolean appLockEnabled
        string pinHash
        string pinSalt
    }

    sleep_entries {
        string id PK
        string userId
        string localDate
        long bedtimeEpoch
        long wakeEpoch
        int durationMin
        string quality
        boolean isNap
    }

    water_entries {
        string id PK
        string userId
        string localDate
        int amountMl
        long epoch
    }

    exercise_entries {
        string id PK
        string userId
        string localDate
        string exerciseType
        int durationMin
        int sets
        int repetitions
    }

    pushup_entries {
        string id PK
        string userId
        string localDate
        int repetitions
        long epoch
    }

    recovery_entries {
        string id PK
        string userId
        string localDate
        int energy
        int soreness
        string feeling
        string calculatedLevel
    }

    daily_summaries {
        string id PK
        string userId
        string localDate
        int wellnessScore
        int sleepMin
        int waterMl
        int exerciseMin
        int pushups
        string recoveryLevel
    }
```

---

## 7. Build & Dependency Specifications

* **Language:** Kotlin 2.x
* **UI Toolkit:** Jetpack Compose + Material 3 (BOM managed)
* **Async Runtime:** Kotlin Coroutines & reactive `Flow`
* **Local Storage:** Android Room v2.6+ with KSP code generation
* **Networking:** OkHttp 4.12+ (TLS 1.3 enforced)
* **Secrets Management:** Gradle Secrets Plugin (loads compile-time keys from `.env` with fallback to `.env.example`)
* **Minimum Android API:** API 24 (Android 7.0 Nougat)
* **Target Android API:** API 36 (Android 15+)
