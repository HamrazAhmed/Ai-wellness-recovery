# User Manual — AI Wellness & Recovery

Welcome to **AI Wellness & Recovery**! This guide walks you through using the app on your phone to track your daily sleep, hydration, exercise, pushups, and recovery—easily, privately, and offline-first.

---

## 1. Quick Start (First Time Opening the App)

1. **Launch the App:** Tap the **AI Wellness & Recovery** icon on your phone.
2. **Choose Local Guest or Sign In:** Tap **Continue as Guest** for 100% offline local storage, or customize your display profile.
3. **Set Your Daily Targets:** Go to **Settings > Daily Goals** to adjust:
   - Sleep goal (default: `8 hrs` / `480 min`)
   - Daily hydration target (default: `2.5 L` / `2,500 ml`)
   - Daily exercise target (default: `30 min`)
   - Daily pushup target (default: `50 reps`)
4. **Set Security (Optional):** Enable the **In-App PIN Lock** in **Settings** to protect your personal wellness records.

---

## 2. Daily App Flow (Your 2-Minute Daily Routine)

```text
Morning: Log last night's sleep duration, quality & daily recovery check-in
  ↓
Throughout the Day: 1-tap log water intake, exercise sessions & pushups
  ↓
Evening: Review your 0–100 Daily Wellness Score and generate smart insights
```

---

## 3. Core Features & How to Use Them

### Daily Wellness Score (0–100)
- Calculated automatically from **Sleep**, **Hydration**, **Activity (Exercise + Pushups)**, **Recovery**, and **Consistency**.
- Tap the score card on the Home screen to inspect how each pillar is weighted. *(Note: Wellness scores unlock after at least 3 days of logged data to establish a reliable baseline.)*

### Rapid Hydration Tracker
- **Quick Log:** On the Home or Track tab, tap `+250 ml`, `+500 ml`, or `+750 ml` quick-add buttons whenever you drink water.
- **Custom Amount:** Open the hydration sheet to enter an exact milliliter amount.

### Sleep & Recovery Journal
- **Log Sleep:** Record bedtime, wake time, total duration, whether it was main sleep or a nap, and rate sleep quality (**Poor**, **Fair**, **Good**, **Excellent**).
- **Recovery Check-In:** Rate your energy (1–5), muscle soreness (1–5), and overall readiness (**Excellent**, **Good**, **Okay**, **Low**, **Poor**).

### Exercise & Pushup Tracker
- **Log Workouts:** Record exercise type, duration in minutes, optional sets, and repetitions.
- **Quick Pushups:** Log rapid bodyweight pushup sets to track daily rep totals toward your target.

### Smart Coach Insights (AI + Offline Fallback)
- **Get Guidance:** Open the **Insights** tab to generate a weekly wellness summary and actionable routine suggestions.
- **Offline-First:** Uses Google Gemini if a `GEMINI_API_KEY` is configured at build time, or automatically falls back to the built-in deterministic local coach offline. Non-medical lifestyle guidance only.

---

## 4. Viewing History & Trends

1. Open the **History** tab from the bottom navigation bar.
2. Browse your daily summaries, streaks, and past logs across Sleep, Hydration, Exercise, Pushups, and Recovery.

---

## 5. Data Privacy & Backup

- **Local-First Database:** All health logs stay in your device's encrypted Room SQLite database with `FLAG_SECURE` screen privacy enabled.
- **Google Drive Cloud Backup:** Go to **Settings > Google Drive Cloud Backup** to push or restore an AES-256-GCM encrypted snapshot (`Wellness_Encrypted_Backup.pvault`) directly linked to your Google Drive account.
- **Encrypted Local Backups & Export:** Create passphrase-protected backups or export plain **CSV** / **JSON** files anytime from **Settings**, or erase everything with **Delete All Local Data**.
