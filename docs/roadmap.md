# Liftnotch: Learning Roadmap

Design: `docs/design.md`

Each step adds one working piece and teaches one group of KMP ideas. A step is planned in detail when we reach it. It is finished when both apps build, the shared tests pass, and its ideas can be explained without notes.

| # | Build | Learn | Status |
|---|---|---|---|
| 1 | Native UI over a shared module | Modules, targets, source sets, Gradle, `expect`/`actual` | Built |
| 2 | Models, volume, and personal records | Kotlin types, null safety, sealed types, shared tests | Built |
| 3 | `ActiveWorkout` and `RestTimer` | Coroutines, `StateFlow`, scopes, testing time | Built |
| 4 | `HealthStore` implemented in Swift | Swift interop, SKIE, `suspend`, errors, cancellation, memory | Built |
| 5 | Storage and history | SQLDelight, drivers per platform, `Flow` queries | Built |
| 6 | SwiftUI screens | Using shared state from SwiftUI | Built |
| 7 | HealthKit export and body weight | Platform boundary in practice | Built |
| 8 | Compose screens | Compose, Android lifecycle, view models | Built |
| 9 | Health Connect export and body weight | Android permissions, comparing both health stores | Built |
