# System Design — AI Wellness & Recovery

**AI Wellness & Recovery** is a local-first Android health and readiness platform built with **Kotlin, Jetpack Compose, Room SQLite, OkHttp, and AES-256-GCM cryptography**. It converts daily sleep, hydration, exercise, pushup, and recovery inputs into a deterministic daily wellness score, augmented by optional Gemini coaching and encrypted Google Drive cloud sync.

---

## 1. System Goals & Architectural Tenets

1. **Local-First Authority:** All user data (`SleepEntry`, `WaterEntry`, `ExerciseEntry`, `PushupEntry`, `RecoveryEntry`, `DailySummary`, `WellnessSettings`, `AiInsightCache`, `User`) persists in on-device Room SQLite (`wellness_database.db`). Network connectivity is never required for core tracking or scoring.
2. **Deterministic Scoring Core:** Daily readiness scores (`0–100`) are computed strictly on-device via `WellnessScoreCalculator` with transparent weights and zero black-box dependency.
3. **Dual-Pipeline Resilience (AI + Offline Fallback):** `AiInsightsService` requests Gemini summaries when `BuildConfig.GEMINI_API_KEY` is present and passes non-diagnostic filters, falling back immediately to `generateLocalInsight()` when offline, unconfigured, or blocked by safety guardrails.
4. **End-to-End Encrypted Cloud Portability:** Both local `.wrbk` exports (`CryptoUtils`) and Google Drive REST v3 backups (`GoogleDriveSyncManager`) encrypt payloads client-side using **AES-256-GCM** and **PBKDF2WithHmacSHA256** before leaving internal storage.

---

## 2. High-Level Component Architecture

```mermaid
flowchart TD
    subgraph UI["Presentation Layer (Jetpack Compose + Material 3)"]
        MA["MainActivity (NavHost + FLAG_SECURE)"]
        HOME["HomeScreen (Score Ring & Quick Sheets)"]
        TRACK["TrackHubScreen & Track Detail Screens"]
        HIST["HistoryScreen (Filterable Feed + Soft Delete)"]
        INS["InsightsScreen (Weekly Summary & Coach)"]
        SET["SettingsScreens (Goals, PIN, Export, Drive Sync)"]
    end

    subgraph Domain["Domain Layer"]
        CALC["WellnessScoreCalculator & StreakCalculator"]
        AI["AiInsightsService (Gemini REST + Local Coach)"]
    end

    subgraph Data["Data & Persistence Layer"]
        REPO["WellnessRepository (Single Source of Truth)"]
        DB[("WellnessDatabase (Room SQLite)")]
        CRYPTO["CryptoUtils (PBKDF2 + AES-256-GCM)"]
        DRIVE["GoogleDriveSyncManager (OkHttp REST v3)"]
    end

    UI -->|Events / Mutations| REPO
    REPO -->|Reactive Flow| UI
    REPO --> CALC & AI & DB & CRYPTO & DRIVE
    AI -->|HTTPS POST (Optional BYOK)| GeminiAPI["Google Gemini API"]
    DRIVE -->|Multipart / Media PATCH| GDriveAPI["Google Drive REST v3"]
```

---

## 3. Data Model & Domain Storage (`WellnessDatabase`)

`WellnessRepository` coordinates 9 Room DAOs and recomputes `DailySummary` rollups whenever hydration, sleep, exercise, pushup, or recovery entries change:

- **Core Log Entities:** `water_entries`, `sleep_entries`, `exercise_entries`, `pushup_entries`, `recovery_entries` (supporting soft deletion with undo in `HistoryScreen`).
- **Rollup & State Entities:** `daily_summaries` (materialized daily scores & metric totals), `wellness_settings` (daily goals, units, theme, `hideInRecents`, `appLockEnabled`, `pinHash`, `pinSalt`), `users`, and `ai_insight_caches`.

---

## 4. Algorithmic Pipelines

### 4.1 Deterministic Readiness & Score Engine (`WellnessScoreCalculator`)
1. **Sleep Score:** `80%` normalized duration (`min(sleepDurationMin / goalMin, 1.0)`) + `20%` quality factor (`EXCELLENT = 1.0`, `GOOD = 0.8`, `FAIR = 0.5`, `POOR = 0.25`).
2. **Hydration Score:** `100 * min(waterMl / goalMl, 1.0)`.
3. **Activity Score:** `100 * max(exRatio, 0.5 * exRatio + 0.5 * pushupRatio)`.
4. **Recovery Score:** Combines `sleepScore` (`35%`), normalized `energy` (`25%`), inverse `soreness` (`15%`), `feeling` (`15%`), and `consistencyScore` (`10%`), with automatic fatigue capping (`"Fair"`) when soreness `>= 4` follows hard exercise.
5. **Baseline Gate:** Overall daily wellness score unlocks once at least `neededDays = 3` days of data are logged.

### 4.2 Dual-Pipeline Coaching & Non-Diagnostic Safety (`AiInsightsService`)
- Aggregates `DailySummary` records into `AggregatedWellnessMetrics` (average sleep hours, hydration percentage, workout totals, weekly pushups, dominant recovery level).
- **Guardrail Filter:** Maintains a blocked-phrase list (`"diagnos"`, `"disease"`, `"disorder"`, `"prescrib"`, `"medication"`, `"cure"`, `"treatment"`, `"you have"`, `"symptom of"`, `"clinical"`). Any remote Gemini response containing blocked clinical phrases is rejected in favor of `generateLocalInsight()`.

---

## 5. Security, Cryptographic Design & Cloud Sync

### 5.1 PIN Lock & Screen Privacy
- **Screen Capture Guard:** `FLAG_SECURE` hides app thumbnails in Android's Recent Apps switcher when `hideInRecents` is enabled.
- **PIN Storage (`CryptoUtils`):** PINs are salted with 16 random `SecureRandom` bytes and derived via **PBKDF2WithHmacSHA256 (`310,000` iterations)** with progressive failed-attempt lockout in `AuthAndLockScreens`.

### 5.2 Encrypted Backup & Google Drive REST v3 Flow

```mermaid
sequenceDiagram
    autonumber
    actor User
    participant UI as SettingsScreens
    participant Repo as WellnessRepository
    participant Crypto as CryptoUtils
    participant Drive as GoogleDriveSyncManager
    participant API as Google Drive v3 API

    User->>UI: Enters Master Passphrase (+ Optional OAuth Token)
    UI->>Repo: pushBackupToGoogleDrive(userId, passphrase, token, context)
    Repo->>Repo: exportJson(userId)
    Repo->>Crypto: encryptBackup(json, passphrase) [600k PBKDF2 + AES-256-GCM]
    Crypto-->>Repo: Encrypted byte container -> Base64
    Repo->>Drive: uploadToGoogleDrive(base64Payload, token)
    Drive->>Drive: Write local cache (filesDir/Wellness_Encrypted_Backup.pvault)
    alt OAuth Token Provided
        Drive->>API: GET /drive/v3/files?q=name='Wellness_Encrypted_Backup.pvault'
        alt File Exists
            Drive->>API: PATCH /upload/drive/v3/files/{fileId}?uploadType=media
        else New File
            Drive->>API: POST /upload/drive/v3/files?uploadType=multipart
        end
        API-->>Drive: HTTP 200 (fileId)
    end
    Drive-->>UI: Sync Status / Result
```

---

## 6. Operational Trade-Offs & Non-Functional Considerations

- **Local Snapshot Fallback:** Because Drive OAuth tokens are passed explicitly on-demand rather than stored long-term in background services, `GoogleDriveSyncManager` always writes the encrypted payload to `context.filesDir` first so offline/tokenless backups remain durable and restorable locally.
- **Data Portability & Erasure:** `WellnessRepository` supports plaintext `CSV`/`JSON` export alongside encrypted Drive sync, and `deleteAllData()` clears all 9 Room tables atomically.
- **Manifest Hardening:** `android:allowBackup="false"` prevents unauthenticated ADB extraction of `wellness_database.db`.
