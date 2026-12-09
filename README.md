# TaskFlow 2.0: Advanced Android Concepts Demo

[![Android build](https://github.com/sanskritikumari/Androidtrainningassingment2/actions/workflows/android-build.yml/badge.svg)](https://github.com/sanskritikumari/Androidtrainningassingment2/actions/workflows/android-build.yml)

Version 2.0 of the [Android Concepts Demo](https://github.com/sanskritikumari/Androidtrainningassingment1).
It is the same Task Manager idea, rebuilt with **advanced, modern Android**: Jetpack Compose,
Hilt, Retrofit, DataStore, Room migrations, a typed foreground service and unit tests.
Every class says which concept it shows (`CONCEPT:`) and which concepts it combines (`COMBINATION:`).

📄 **Full project report:** [REPORT.md](REPORT.md)
📱 **Download the APK:** [latest release](https://github.com/sanskritikumari/Androidtrainningassingment2/releases/latest), built and tested by GitHub Actions on every push.

## What's new in 2.0 (vs 1.0)

| 1.0 (basic) | 2.0 (advanced) |
|---|---|
| XML layouts + ViewBinding | **Jetpack Compose** + Material 3 + dynamic color |
| Several Activities + Fragments | **Single Activity** + **Navigation Compose** + **deep links** |
| Hand-written singletons | **Hilt** dependency injection (incl. `@HiltViewModel`, `@HiltWorker`, `@AndroidEntryPoint` Service) |
| LiveData | **StateFlow / UDF**, `combine`, `debounce`, `flatMapLatest`, `stateIn`, `callbackFlow` |
| Room v1 | Room **v2 with Migration**, TypeConverter, search + filter query |
| SharedPreferences | **DataStore** (Flow-based) |
| No networking | **Retrofit + OkHttp + kotlinx.serialization**, offline-first sync |
| Started Service | **Typed Foreground Service** (Android 14) with ongoing notification + Stop action |
| BroadcastReceiver for airplane mode | **ConnectivityManager callback → Flow** (live offline banner) |
| One-off WorkManager reminder | **Periodic + one-time** work, constraints, back-off, live `WorkInfo` |
| No tests | **Unit tests** with fakes, test dispatcher and virtual time |

## Combinations to try
1. **Import from cloud (⟳):** Retrofit → Room (unique `remoteId`, so no duplicates) → Flow → Compose list.
   Turn on airplane mode: the offline banner appears and the button is disabled.
2. **Search + filter:** typing is debounced 300 ms, then `flatMapLatest` swaps the Room query live.
3. **Focus session:** open a task → *Start focus (30 s demo)*. The foreground service counts down. The banner on the
   list and the ongoing notification update every second. At the end the task is **marked done in Room**, and a
   notification **deep-links** back to that task.
4. **Share:** the shared text contains `taskflow://task/{id}`. Tapping it on the phone opens the task.
5. **Settings:** theme, dynamic color and name change instantly (DataStore Flow). *Auto-sync* schedules periodic
   WorkManager sync; *Sync now* shows live work status.
6. **Swipe left** to delete, then **Undo** from the snackbar.
7. **Rotate / kill the process** while editing: drafts survive via `SavedStateHandle`.

## Screenshots: real app on an Android emulator

Captured automatically by the UI tests (`app/src/androidTest/.../AppFlowTest.kt`) running on an Android 10 emulator in CI.

| Task list | Search | Task detail | Swipe-delete + Undo |
|---|---|---|---|
| ![](docs/screenshots/01_task_list.png) | ![](docs/screenshots/02_search.png) | ![](docs/screenshots/03_task_detail.png) | ![](docs/screenshots/04_undo_snackbar.png) |
| **Settings** | **Greeting from DataStore** | **Focus timer (Service)** | **Live focus banner** |
| ![](docs/screenshots/05_settings.png) | ![](docs/screenshots/06_greeting.png) | ![](docs/screenshots/07_focus_running.png) | ![](docs/screenshots/08_focus_banner.png) |

## Build and test
Open in Android Studio (Koala+), sync Gradle, run on Android 8.0+ (API 26). The Gradle wrapper is included.

```bash
./gradlew assembleDebug               # build the APK
./gradlew testDebugUnitTest           # 6 ViewModel unit tests (JVM)
./gradlew connectedDebugAndroidTest   # 6 end-to-end UI tests (needs a running emulator/device)
```
Every push runs all three in GitHub Actions: unit tests → APK → emulator UI tests → screenshots.

## Architecture
```
Compose screens ──events──▶ @HiltViewModel (StateFlow UiState) ──▶ TaskRepository (interface)
      ▲                                │                                  │           │
      └────── collectAsStateWithLifecycle                               Room       Retrofit
                                                                          ▲
   FocusTimerService ──▶ FocusTimer (@Singleton StateFlow) ◀── ViewModels │
   SyncWorker (WorkManager) ─────────────────────────────────▶ Repository ┘
   Hilt wires everything · DataStore holds settings · NetworkMonitor = callbackFlow
```
