# Liftnotch: Design

Date: 2026-12-23
Status: version 1 is built. The steps are in `docs/roadmap.md`.

## 1. Product

**Purpose:** help people who lift weights know what to lift today and see whether they are getting stronger.

**User:** someone who trains in a gym several times a week, follows their own routine, and currently logs in a notes app or not at all.

**Problem:** progress in strength training comes from gradually doing more than last time. That requires remembering the last weight and reps for every exercise, in the middle of a workout.

**Core loop:**
1. Start a workout and pick an exercise.
2. See what was done last time for that exercise.
3. Log a set quickly, then rest with a timer.
4. Finish, see volume and new personal records, and save to the phone's health app.

**Principles:**
- Logging a set must be fast and must work with no connection.
- A logged set is never lost, even if the app is killed.
- The user's data stays on the device, apart from what they choose to export to the health store.

**Project goal:** learn KMP by building a real app. It should show a clear shared/native boundary, tested shared logic, and good Swift interop.

## 2. Scope

**Included**
- Start, resume, finish, and discard a workout
- Built-in exercise list, plus custom exercises
- Sets with weight and reps; weighted and bodyweight exercises
- Remove a set that was logged by mistake
- "Last time" values for each exercise
- In-app rest timer
- History, workout volume, and personal records
- Export finished workouts to HealthKit or Health Connect
- Read latest body weight from the health store

**Excluded:** accounts, cloud sync, networking, routines, watch apps, heart rate, Live Activities, widgets, rest timer notifications, pounds (v1 is kilograms only).

## 3. Architecture

Native UI over a shared Kotlin module.

| Part | Responsibility |
|---|---|
| `shared/commonMain` | Models, workout logic, calculations, repository, `HealthStore` interface |
| `shared/androidMain`, `shared/iosMain` | SQLDelight drivers only |
| `shared/commonTest` | Tests and `FakeHealthStore` |
| `androidApp` | Compose UI, Health Connect implementation, permission flow |
| `iosApp` | SwiftUI, HealthKit implementation in Swift, permission flow |

Dependencies are passed through constructors. There is no DI framework in v1.

**Main libraries:** coroutines, SQLDelight, SKIE.

**Versions:** Kotlin 2.5.0 with SKIE 0.10.17 or later. Upgrade Kotlin only once SKIE supports the new version. Android's minimum SDK is 26, which the Health Connect client requires.

## 4. Shared components

- **`ActiveWorkout`**: state holder with states `Idle`, `InProgress`, and `Finished`. Exposes `StateFlow`; platform view models are thin wrappers around it.
- **`RestTimer`**: stores an end timestamp and derives the remaining time from an injected clock, so it stays correct after backgrounding.
- **`WorkoutStats`**: pure functions for volume and personal records.
- **`WorkoutRepository`**: the only access point to the database. Queries are exposed as `Flow`.
- **`WorkoutExporter`**: exports finished workouts and records which ones are done.
- **`HealthStore`**: the platform boundary.

### Calculation rules
- Volume = sum of load x reps.
- Load for a weighted exercise is the entered weight.
- Load for a bodyweight exercise is body weight plus any added weight. Body weight is copied onto the set when logged, so later changes do not rewrite history.
- If body weight is unknown, the set is saved but left out of volume.
- Personal records per exercise: heaviest load, and best estimated one-rep max using Epley: `load x (1 + reps / 30)`. For a single rep, use the load itself.

### Health boundary

```kotlin
interface HealthStore {
    suspend fun availability(): HealthAvailability
    suspend fun latestBodyWeight(): BodyWeightResult
    suspend fun export(workout: SavedWorkout): ExportResult
}
```

- `HealthAvailability`: `Available`, `NeedsUpdate`, `Unavailable`
- `BodyWeightResult`: `Found(kilograms)`, `NoData`, `Failed`
- `ExportResult`: `Exported`, `NotPermitted`, `Failed`

**Why an injected interface, not `expect`/`actual`:** it can be faked in tests, and the iOS implementation can be written in Swift.

**Permission requests are not in the interface.** On Android they are launched from the UI through an activity result contract, so each app owns its own flow.

**`NoData` is deliberately ambiguous.** HealthKit does not reveal that read access was denied, so the shared code must not claim to know.

## 5. Data

Tables: `exercise`, `workout`, `workout_set`.

- Weights are stored in kilograms and times as UTC instants.
- `workout.finished_at` is null while a workout is in progress. At most one such row may exist.
- `workout.is_exported` says whether the workout is in the health app.

**Flow:** UI action -> `ActiveWorkout` -> `WorkoutRepository` -> database -> `Flow` -> UI.

Each set is written when logged. On launch, an unfinished workout continues where it left off.

The local database is the source of truth. Health stores are export targets because their models differ: Health Connect can hold segments with rep counts, while HealthKit workouts have no direct equivalent. Both apps export only the workout with its start and end, because segments need a time for every set, which is not recorded.

## 6. Error handling

- Finishing a workout never depends on export. It is saved locally first, then exported.
- Workouts that are not exported yet are tried again after the next workout and when the app starts.
- Exports carry a stable ID made from the workout's start time (HealthKit sync identifier, Health Connect client record ID), so a retry does not create duplicates.
- Expected failures cross the Swift boundary as result types, not exceptions.
- When the health store is unavailable, health features are hidden and everything else works.
- Reps must be at least 1, and weight cannot be negative.

## 7. Testing

- **Shared:** state transitions, resuming, timer with a fake clock, volume, records, unknown body weight, and export success, failure, and retry.
- **Database:** repository tests against an in-memory database.
- **Platform:** mapping tests for HealthKit and Health Connect, plus manual checks of permission granted, denied, and unavailable.

## 8. Build order

1. Shared models, workout logic, and tests
2. Interop check: a Swift class implementing `HealthStore`, called from Kotlin
3. SQLDelight storage and `Flow` history
4. SwiftUI screens
5. HealthKit export and body weight
6. Compose screens
7. Health Connect export and body weight

Step 2 comes early because implementing Kotlin `suspend` functions in Swift is the riskiest assumption. If it is awkward, the fallback is a callback-based Swift adapter wrapped by Kotlin code in `iosMain`.

If time is short, reduce Android to one screen but keep both health integrations.

## 9. Done when

- A workout can be logged, resumed after killing the app, finished, and seen in history on both platforms.
- It appears once in Apple Health and in Health Connect, even after a retry.
- Shared tests pass on both the Android and iOS targets.
