# ⏱️ D.E.T.O.X

**D.E.T.O.X** is a native Android digital well-being and productivity application built with Kotlin and Firebase. Designed to eliminate smartphone distractions and encourage deep work, the app strictly blocks user-selected distracting applications, silences notifications, and uses a gamified point system to keep users accountable.

## 🚀 Core Features

*   **Focus Sessions (Timer):** Initiate dedicated focus sessions ranging from 15 to 60+ minutes.
*   **Active App Blocking:** Uses Android Foreground Services (`AppBlockerService`) and Usage Stats to detect and instantly intercept restricted applications if opened during an active session.
*   **Zen Mode (Do Not Disturb):** Dynamically modifies Android `NotificationManager` policies to silence notifications, pop-ups, and vibrations while a session is running.
*   **Gamified Accountability:** Earn proportional focus points based on minutes completed (100 pts/hour). Ending a session before the timer finishes incurs a 1,000-point penalty.
*   **Global Leaderboard & Point Store:** Track session history, compete with other users on a real-time global leaderboard, and unlock point packages in the in-app Point Store.
*   **Modern Dark UI:** A clean, dark-themed Material Design interface with edge-to-edge display handling.

## 🛠️ Technology Stack

**Frontend (Android/Mobile)**
*   **Language:** Kotlin
*   **UI/UX:** XML, `ConstraintLayout`, `MaterialCardView`, `ScrollView` (with `fitsSystemWindows` camera-cutout protection)
*   **Local Storage:** `SharedPreferences` (for state recovery and background survival)

**Backend (BaaS)**
*   **Database:** Firebase Cloud Firestore (NoSQL)
*   **Authentication:** Firebase Auth (Email/Password, Email Verification, and Password Reset)

**Core Android APIs Used**
*   `ForegroundService` (Persistent background tracking)
*   `PACKAGE_USAGE_STATS` (Detecting foreground applications)
*   `SYSTEM_ALERT_WINDOW` (Drawing the block screen over restricted apps)
*   `NotificationManager` (Do Not Disturb / Interruption Filters)
*   `CountDownTimer` & `TimeUnit` (Time formatting & state logic)

## 🧠 Architectural Highlights

*   **Background Survival:** Calculates a fixed future `End Time` timestamp instead of relying on a blind countdown. If the app is swiped away or killed by the OS, it recalculates the exact remaining time upon reopening.
*   **Real-Time Data Flow:** Uses Firestore's `addSnapshotListener` instead of REST API polling, allowing the dashboard and leaderboard to update instantaneously as points change.
*   **Responsive Safe-Zone UI:** Combines `fitsSystemWindows` with a scrollable root layout so dashboard elements never overlap camera cutouts or get clipped by system navigation bars.

## ⚙️ Installation & Setup

1. Clone this repository:
   ```bash
   git clone [https://github.com/Anurrag05/D.E.T.O.X.git](https://github.com/Anurrag05/D.E.T.O.X.git)
