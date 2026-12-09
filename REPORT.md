# Project Report: TaskFlow 2.0, Advanced Android Concepts

**Project type:** Educational Android application (version 2.0 of Android Concepts Demo)
**Language / platform:** Kotlin, Android (min API 26 / Android 8.0, target API 34 / Android 14)
**UI toolkit:** Jetpack Compose with Material 3
**Build:** Gradle 8.7 (Kotlin DSL), Android Gradle Plugin 8.5.2, GitHub Actions CI
**Repository:** https://github.com/sanskritikumari/Androidtrainningassingment2
**Date:** December 2026

---

## 1. Abstract

TaskFlow 2.0 is a task manager rebuilt to show **advanced Android concepts and how they work
together**. It continues the first assignment's app (version 1.0), which showed the basics:
Activities, Fragments, LiveData, Room, a started Service, BroadcastReceivers and
SharedPreferences. Version 2.0 replaces or extends each of these with its modern, advanced
equivalent: Jetpack Compose, single-Activity navigation with deep links, Hilt dependency
injection, StateFlow-based unidirectional data flow, Room schema migrations, DataStore,
Retrofit networking with an offline-first repository, a typed foreground service, a
callback-to-Flow network monitor, WorkManager periodic sync and unit tests. The app is built so
that most user actions pass through several of these concepts at once. For example, finishing a
focus session goes from the **foreground service** to **Room**, then to the **Flow-driven
Compose UI**, and finally to a **notification with a deep link**.

## 2. Objectives

1. Demonstrate advanced Android concepts beyond the basics covered in 1.0.
2. Show each concept **combined** with others in realistic user flows.
3. Follow Google's recommended architecture: UI layer → ViewModel → data layer, with a single
   source of truth and unidirectional data flow.
4. Meet modern platform requirements: Android 13 notification permission, Android 14 foreground
   service types, edge-to-edge display and Material You dynamic color.
5. Make the code **testable** through dependency injection and interfaces, and prove it with
   unit tests.
6. Build and test the app automatically (CI) and publish an installable APK.

## 3. Tools and technologies

| Area | Technology | Version |
|---|---|---|
| Language | Kotlin (coroutines, Flow, sealed types) | 1.9.24 |
| UI | Jetpack Compose (BOM), Material 3 | 2024.06.00 |
| Navigation | Navigation Compose | 2.7.7 |
| DI | Hilt (Dagger), hilt-navigation-compose, hilt-work | 2.51.1 / 1.2.0 |
| Architecture | Lifecycle ViewModel, runtime-compose | 2.7.0 |
| Database | Room (KSP) | 2.6.1 |
| Settings | DataStore Preferences | 1.1.1 |
| Networking | Retrofit, OkHttp, kotlinx.serialization | 2.11.0 / 4.12.0 / 1.6.3 |
| Background | WorkManager | 2.9.0 |
| Testing | JUnit 4, kotlinx-coroutines-test | 4.13.2 / 1.8.1 |
| CI/CD | GitHub Actions (tests → APK → GitHub Release) | – |

## 4. Evolution from version 1.0

| Concern | 1.0 (basic) | 2.0 (advanced) | Why it's better |
|---|---|---|---|
| UI | XML + ViewBinding | Jetpack Compose | Declarative: the UI is a function of state, with far less boilerplate |
| Screens | 3 Activities + 2 Fragments | 1 Activity + Navigation Compose | One back stack, typed arguments, deep links |
| Dependencies | Manual singletons | Hilt | Lifecycle-scoped, swappable, testable |
| UI state | LiveData | StateFlow + UDF | One immutable `UiState`, powerful operators, coroutine-native |
| Database | Room v1 | Room v2 + Migration + TypeConverter | Upgrades keep user data; richer schema |
| Settings | SharedPreferences | DataStore | Asynchronous, transactional, observable Flow |
| Network | – | Retrofit + offline-first | Works offline; sync results appear in the list on their own |
| Long-running work | Started Service | Typed Foreground Service | Survives backgrounding; complies with Android 14 |
| System events | BroadcastReceiver | `callbackFlow` NetworkMonitor | Lifecycle-safe, composable with other Flows |
| Background jobs | One-time Worker | Periodic + constrained + observable work | Battery-friendly and guaranteed |
| Quality | No tests | Unit tests + CI | Regressions are caught automatically |

## 5. Architecture

```
┌──────────────────────────── UI layer (Compose) ─────────────────────────────┐
│ MainActivity (single activity, edge-to-edge, theme from DataStore)          │
│   └─ AppNavHost: TasksScreen · TaskDetailScreen · SettingsScreen            │
│        (deep link taskflow://task/{id} → TaskDetailScreen)                  │
└───────────────┬────────────────────────────────────────▲────────────────────┘
                │ events (onQueryChange, save, …)        │ StateFlow<UiState>
┌───────────────▼────────────────────────────────────────┴────────────────────┐
│ @HiltViewModel: TasksViewModel · TaskDetailViewModel · SettingsViewModel    │
└───────┬───────────────┬───────────────┬────────────────┬────────────────────┘
        │               │               │                │
┌───────▼──────┐ ┌──────▼───────┐ ┌─────▼──────┐ ┌───────▼────────┐
│TaskRepository│ │NetworkMonitor│ │ FocusTimer │ │SettingsRepo /  │
│ (interface)  │ │ callbackFlow │ │ @Singleton │ │SyncScheduler   │
└──┬────────┬──┘ └──────────────┘ └─────▲──────┘ └──┬──────────┬──┘
   │        │                           │           │          │
┌──▼──┐ ┌───▼─────┐        ┌────────────┴─────┐ ┌───▼─────┐ ┌──▼─────────┐
│Room │ │Retrofit │        │FocusTimerService │ │DataStore│ │WorkManager │
│ v2  │ │+ OkHttp │        │ (foreground)     │ └─────────┘ │ SyncWorker │
└─────┘ └─────────┘        └──────────────────┘             └────────────┘
            Hilt (AppModule, BindingsModule) builds and injects every box
```

## 6. Project structure

```
app/src/main/java/com/example/taskflow/
├── TaskFlowApp.kt            @HiltAndroidApp, WorkManager config, channels
├── MainActivity.kt           single activity, theme, edge-to-edge
├── di/AppModule.kt           Hilt providers (Room, Retrofit, OkHttp, DataStore) + @Binds
├── data/
│   ├── local/Task.kt         entity, Priority, TaskFilter, TypeConverter
│   ├── local/TaskDao.kt      search/filter/sort query, Flows, IGNORE inserts
│   ├── local/AppDatabase.kt  Room v2 + MIGRATION_1_2
│   ├── remote/TodoApi.kt     Retrofit interface + @Serializable DTO
│   ├── TaskRepository.kt     interface + offline-first implementation
│   ├── SettingsRepository.kt DataStore
│   └── NetworkMonitor.kt     callbackFlow over ConnectivityManager
├── service/
│   ├── FocusTimer.kt         sealed FocusState + shared StateFlow
│   └── FocusTimerService.kt  typed foreground service
├── work/
│   ├── SyncWorker.kt         @HiltWorker
│   └── SyncScheduler.kt      periodic / one-time / observe
├── ui/
│   ├── navigation/AppNavHost.kt
│   ├── tasks/                TasksViewModel, TasksScreen
│   ├── detail/               TaskDetailViewModel, TaskDetailScreen
│   ├── settings/             SettingsViewModel, SettingsScreen
│   └── theme/Theme.kt
└── util/Notifications.kt     channels, deep-link PendingIntents
app/src/test/…/TasksViewModelTest.kt, Fakes.kt   unit tests
.github/workflows/android-build.yml               CI: tests → APK → Release
```

## 7. Advanced concepts demonstrated

| # | Concept | Where | What it shows |
|---|---|---|---|
| 1 | Jetpack Compose | `ui/**/…Screen.kt` | Declarative UI, state hoisting, `LaunchedEffect`, `rememberSaveable`, `rememberUpdatedState` |
| 2 | Material 3 + dynamic color | `ui/theme/Theme.kt` | Light/dark schemes, Material You (Android 12+) |
| 3 | Edge-to-edge | `MainActivity` | Transparent system bars whose icons follow the app theme |
| 4 | Single-Activity + Navigation Compose | `AppNavHost.kt` | Routes, typed `LongType` argument, back stack |
| 5 | Deep links | Manifest + `AppNavHost` + `Notifications` | `taskflow://task/{id}` from notifications and shared text |
| 6 | Hilt DI | `di/`, all `@Inject` constructors | `@HiltAndroidApp`, `@AndroidEntryPoint` (Activity and Service), `@HiltViewModel`, `@HiltWorker`, `@Binds`, `@Provides`, `@Singleton` |
| 7 | UDF with StateFlow | `TasksViewModel` | One immutable `UiState`; events via `Channel` |
| 8 | Advanced Flow operators | `TasksViewModel` | `debounce`, `combine` (5 sources), `flatMapLatest`, `distinctUntilChanged`, `stateIn(WhileSubscribed)` |
| 9 | `callbackFlow` | `NetworkMonitor.kt` | Callback API turned into a lifecycle-safe Flow with `awaitClose` |
| 10 | Room migration | `AppDatabase.MIGRATION_1_2` | Adds columns and a unique index without data loss |
| 11 | TypeConverter + complex query | `Task.kt`, `TaskDao.kt` | Enum storage; search + filter + multi-column sort in one query |
| 12 | DataStore | `SettingsRepository.kt` | Flow-based, error-safe preferences |
| 13 | Retrofit + kotlinx.serialization | `TodoApi.kt`, `AppModule` | Typed REST client, JSON parsing, logging interceptor |
| 14 | Offline-first repository | `DefaultTaskRepository` | Network → DB → UI; idempotent import; correct cancellation handling |
| 15 | Typed foreground service | `FocusTimerService.kt` | `specialUse` type (Android 14), ongoing notification, Stop action |
| 16 | Shared state via DI | `FocusTimer.kt` | The Service writes and the UI reads, with no binding or broadcasts |
| 17 | Sealed types | `FocusState`, `DetailEvent` | Exhaustive `when` over UI states and events |
| 18 | WorkManager (advanced) | `SyncScheduler.kt`, `SyncWorker.kt` | Unique periodic work, constraints, exponential back-off, retries, live `WorkInfo` |
| 19 | SavedStateHandle | `TaskDetailViewModel` | Navigation arguments and drafts that survive process death |
| 20 | Runtime permissions in Compose | `TasksScreen` | `rememberLauncherForActivityResult` |
| 21 | Advanced Compose components | `TasksScreen` | `SwipeToDismissBox`, `animateItemPlacement`, Snackbar with Undo, `FilterChip`, `FlowRow` |
| 22 | Unit testing | `src/test/` | Fakes, `MainDispatcherRule`, `runTest`, virtual time |
| 23 | CI/CD | `.github/workflows/` | Tests → build → GitHub Release on every push |

## 8. Combinations of concepts (user flows)

| Flow | Concepts combined | Sequence |
|---|---|---|
| **A. Cloud import** | Compose, ViewModel, Repository, Retrofit, kotlinx.serialization, Room (unique index, IGNORE), Flow, Snackbar | ⟳ → `importFromCloud()` → API → `insertAll` → Room Flow re-emits → list updates → "Imported N task(s)" |
| **B. Live search and filter** | Compose TextField, StateFlow, `debounce`, `combine`, `flatMapLatest`, Room query | Typing stops for 300 ms → old query cancelled → new Room query → list |
| **C. Offline awareness** | ConnectivityManager, `callbackFlow`, Hilt `@Binds`, `combine`, Compose | Network lost → Flow emits `false` → banner shown, import disabled |
| **D. Focus session** | Compose, implicit event, typed foreground service, Hilt in Service, shared StateFlow, Room, notifications, deep link | Start → ongoing notification + live banner → end → task marked done in DB → list and detail update → notification opens the task |
| **E. Share with deep link** | Implicit `ACTION_SEND` Intent, deep link, Navigation | Share → recipient taps `taskflow://task/5` → app opens on task 5 |
| **F. Settings** | DataStore, Flow, Activity-level collection, Material You, edge-to-edge | Theme/name change → whole app re-themes instantly, with no restart |
| **G. Background sync** | DataStore, WorkManager (periodic, constraints, back-off), `@HiltWorker`, Repository, notification, `WorkInfo` → Flow | Auto-sync on → work scheduled → runs only online → notification → status in Settings |
| **H. Safe editing** | SavedStateHandle, Navigation arguments, Room observation | Edit → process killed → reopen → draft restored; Done reflects DB changes live |
| **I. Delete with Undo** | `SwipeToDismissBox`, `rememberUpdatedState`, Channel events, Snackbar, Room | Swipe → delete → Undo → re-insert with the same id |

## 9. Implementation highlights

- **Single source of truth:** the UI only ever reads Room. Network results, the service and the
  worker all write to Room, so every screen stays consistent with no manual refresh.
- **Testability by design:** ViewModels depend on the `TaskRepository` and `NetworkMonitor`
  *interfaces*; Hilt binds the real implementations, and tests pass in fakes.
- **Lifecycle safety:** `collectAsStateWithLifecycle` stops collecting in the background, and
  `stateIn(WhileSubscribed(5000))` keeps upstream Flows alive through rotation but not forever.
  `callbackFlow`'s `awaitClose` unregisters the system callback.
- **Correct coroutine use:** the repository re-throws `CancellationException`; `flatMapLatest`
  cancels stale queries; the service owns its own `CoroutineScope` and cancels it in `onDestroy`.
- **Hilt + WorkManager:** the default WorkManager initializer is removed in the manifest and
  `TaskFlowApp` supplies `HiltWorkerFactory`. `SyncScheduler` gets WorkManager lazily to avoid
  an initialization-order bug.
- **Platform compliance:** `POST_NOTIFICATIONS` is requested at runtime; the foreground service
  declares `specialUse` with a subtype property; PendingIntents are `FLAG_IMMUTABLE`.

## 10. Testing

### 10.1 Automated unit tests (`TasksViewModelTest`, run in CI before every build)

| Test | Verifies |
|---|---|
| `initialState_showsAllTasksAndPendingCount` | Initial UiState from repository Flows |
| `filterPending_hidesDoneTasks` | Filter → `flatMapLatest` → filtered list |
| `search_isDebouncedAndMatchesDescription` | Debounced search with virtual time; matches description |
| `deleteThenUndo_restoresTask` | Delete event carries the task; Undo restores it |
| `importSuccess_sendsMessage` | Import result → one-off snackbar event |
| `offlineAndFocusState_flowIntoUiState` | Network monitor and FocusTimer combine into UiState |

### 10.2 Automated UI tests on an emulator (`AppFlowTest`, Android 10 emulator in CI)

These launch the real app (real Hilt graph, Room, DataStore and foreground service) and drive
it like a user with the Compose testing APIs. **All 6 pass**, and each saves screenshots
(see `docs/screenshots/` and the README).

| Test | Verifies end to end |
|---|---|
| `addTask_appearsInList` | FAB → form → Room insert → Flow → list row |
| `search_filtersTheList` | Debounced search swaps the Room query; non-matching rows disappear |
| `editTask_changesPriority` | Navigation argument → edit → save → "High" badge on the list |
| `swipeToDelete_thenUndo` | `SwipeToDismissBox` → delete → Snackbar → Undo restores the row |
| `settings_nameAppearsInGreeting` | DataStore write → Activity-level Flow → greeting "Hi, Asha" |
| `focusSession_showsLiveBannerAndStops` | Foreground service starts → live countdown on detail and list (shared StateFlow) → Stop clears it |

Stable `testTag`s (`ui/tasks/TestTags.kt`) are used for the FAB and task rows. The first
emulator run showed that the extended FAB's label is not reliably exposed as merged text, and
tags fixed this.

### 10.3 Manual test checklist (remaining device checks)

| # | Test | Expected result |
|---|---|---|
| 1 | Tap ⟳ (online) | Ten tasks imported; tapping again shows "Already up to date" |
| 2 | Enable airplane mode | Offline banner; ⟳ disabled; local tasks still editable |
| 3 | Type in search | List filters after a short pause; "No tasks match" when empty |
| 4 | Filter chips | All / Pending / Done lists are correct |
| 5 | New task with empty title | "Title is required" error |
| 6 | Swipe a task left, then Undo | Task removed, then restored |
| 7 | Open a task → Start focus (30 s) → press Home | Ongoing notification counts down |
| 8 | Wait for the end | Task marked done; notification opens that task |
| 9 | Share a task; tap the `taskflow://` link | App opens on the task |
| 10 | Settings: dark mode / dynamic color / name | Applied instantly |
| 11 | Settings: Sync now | Status goes Waiting → Syncing → "Last sync: N new task(s)" |
| 12 | Edit a task, rotate | Draft kept |

## 11. Build and run

**Quickest:** install `TaskFlow-2.0-debug.apk` from
[Releases → latest](https://github.com/sanskritikumari/Androidtrainningassingment2/releases/latest)
on an Android 8.0+ phone.

**From source:** clone the repository, open it in Android Studio (Koala or newer), sync Gradle and
run. The Gradle wrapper is included: `./gradlew assembleDebug`, `./gradlew testDebugUnitTest`,
and with an emulator running `./gradlew connectedDebugAndroidTest`.

**CI pipeline (every push):** unit tests → debug APK → GitHub Release → Android 10 emulator →
6 UI tests → screenshots.

## 12. Limitations

- Cloud import uses a public read-only test API (jsonplaceholder), so local edits are not uploaded.
- The UI tests cover the main flows on Android 10. Items in 10.3 that the tests don't cover
  (cloud import over the network, airplane mode, deep links from notifications, focus completion
  after 30 s) should still be checked by hand on a phone.
- No instrumented tests (Room DAO, Compose UI) yet.

## 13. Future enhancements

- Two-way sync with a real backend and conflict resolution.
- Instrumented tests: Room migration tests and Compose UI tests.
- Paging 3 for very large lists; a home-screen widget (Glance).
- Modularisation (`:core:data`, `:feature:tasks`) and baseline profiles for startup speed.

## 14. Conclusion

TaskFlow 2.0 moves the 1.0 app from basic Android components to the modern, recommended stack,
and shows that the main value of these advanced concepts comes from **combining** them. Hilt makes
the pieces swappable and testable. Flows connect the database, network, system services and
foreground service into one reactive UI. WorkManager and foreground services handle work outside
the screen. The automated tests and CI show that the architecture is not only clean but
verifiably correct.
