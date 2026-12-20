# LevelUP

An offline-first, high-contrast dark Android app built with Kotlin and Jetpack Compose that combines a **daily habit tracker**, **freeform notes vault**, and **smart alarms with interactive dismiss challenges**—with zero login or backend required.

## Features

### Today — Daily Anchors & Habit Tracker
- Daily completion progress ring and streak counter
- Customizable daily habits/anchors with target times, cues, and streak tracking
- **Weekend Catch-Up Queue**: skipped habits calmly roll over (both automatically on day change and manually via one-tap move) instead of showing harsh overdue alerts, with Saturday/Sunday scheduling
- Quick-access **Pinned / Recent Notes** and **Next Alarm** preview cards
- **Pause Mode** pill in the header to freeze streaks and quiet non-essential alarms during exams or rest days

### Notes — Freeform Personal Vault
- Write and keep anything—notes, lists, ideas, reminders, or study summaries
- Grid and list view toggle
- Live search and filter chips (`All`, `Pinned`, and custom tags)
- Distraction-free editor with pin/unpin, 6 accent color strips, custom tags, checklist (`☐`) and bullet (`•`) quick-insert toolbar, copy, and share

### Alarms — Interactive Dismiss Challenges
- Recurring alarms with **weekly day pills** (Mon–Sun) or **day-interval** scheduling
- Exact time picker, category tags, sound/vibration toggles, and snooze durations (`5`, `10`, `15` min)
- **Work-to-stop dismiss challenges** (Easy or Hard) that open a full-screen challenge overlay when the alarm fires:
  - **Math Addition** — solve quick mental math sums with a thumb-friendly keypad
  - **Choose the Tiles** — memorize and tap matching glowing tiles on a 3×3 or 4×4 grid
  - **Random** — picks Math or Tiles each time
  - **Simple Dismiss** — standard stop button
- Per-alarm **Keep in Pause Mode** toggle and **Test Ring** preview button
- Uses native Android `AlarmManager` with notification channels, Snooze / Solve-to-Stop actions, and reboot rescheduling

### Stats & Settings
- **Pause Mode** master switch
- Weekly overview metrics and **7-day consistency grid** (Mon–Sun)
- Selectable accent colors (**Emerald**, **Cyan**, **Amber**, **Indigo**) and default snooze duration
- Habit management
- Full local **JSON Export, Share, and Import** backup via Android Storage Access Framework (no storage permissions required)
- **Reset to Defaults** with confirmation dialog

## Tech Stack

- **Language & UI**: Kotlin, Jetpack Compose, Material 3 (edge-to-edge adaptive `NavigationBar` / `NavigationRail`)
- **Typography**: Bundled Space Grotesk, Inter, and JetBrains Mono
- **Local Persistence**: Room (SQLite + KSP) and Jetpack DataStore Preferences
- **Serialization / Backup**: Moshi
- **Alarms & Notifications**: Android `AlarmManager`, `NotificationCompat`, `BroadcastReceiver` (including `BOOT_COMPLETED`)
- **Navigation & State**: Navigation Compose, `ViewModel`, Kotlin Coroutines & `StateFlow`

## Build Requirements

- Android Studio (with AGP 9.1.1+ / Kotlin 2.4+)
- Android SDK `compileSdk 37`, `targetSdk 37`, `minSdk 24`
- Java 11

## Getting Started

1. Clone this repository.
2. Open the project in Android Studio and let Gradle sync.
3. Run the `app` configuration on a device or emulator.

No API keys, accounts, or backend services are needed—all data stays on your device.

## Permissions

- `POST_NOTIFICATIONS` — delivers scheduled alarm notifications (requested at runtime on Android 13+)
- `RECEIVE_BOOT_COMPLETED` — reschedules active alarms after device restart or time changes
- `VIBRATE` — optional alarm vibration
- `SCHEDULE_EXACT_ALARM` — exact alarm timing when permitted (gracefully falls back to inexact scheduling otherwise)
