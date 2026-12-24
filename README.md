# Liftnotch

A strength workout logger for iOS and Android, built with Kotlin Multiplatform. It shows what you lifted last time, so you know what to lift today and can see whether you're getting stronger.

The workout logic is shared in Kotlin. The UI is native on each platform: SwiftUI on iOS and Jetpack Compose on Android.

## Status

In development. The iOS app can log a workout from start to finish. The Android app still shows a placeholder screen.

**Built**
- Workout sets for weighted and bodyweight exercises
- Volume, estimated one-rep max and personal records
- Workout session (start, log sets, finish) and rest timer
- On-device storage: every set is saved when logged, and an unfinished workout resumes after a restart
- Workout history, with "last time" values while logging and a comparison afterwards
- iOS app in SwiftUI, with body weight from Apple Health
- Shared tests that run on both platforms

**Planned**
- Android workout screens in Compose
- Saving workouts to Apple Health, and Health Connect support on Android

See the [roadmap](docs/roadmap.md) for the full order and the [design](docs/design.md) for the reasoning.

## Architecture

```
iosApp (SwiftUI)          androidApp (Compose)
             \              /
              shared (Kotlin)
```

| Folder | Contents |
|---|---|
| [`shared/src/commonMain`](shared/src/commonMain) | Models and workout logic used by both apps |
| [`shared/src/iosMain`](shared/src/iosMain), [`shared/src/androidMain`](shared/src/androidMain) | Small platform-specific pieces, in Kotlin |
| [`shared/src/commonTest`](shared/src/commonTest) | Tests that run on both platforms |
| [`iosApp`](iosApp) | iOS app |
| [`androidApp`](androidApp) | Android app |

Health features will sit behind a shared `HealthStore` interface, implemented in Swift with HealthKit and in Kotlin with Health Connect. Each app passes its own implementation to the shared code, which keeps the shared logic testable without a device.

## Running the apps

You need Android Studio and, for iOS, a Mac with Xcode.

- **Android:** open the project in Android Studio and run `androidApp`, or build it with `./gradlew :androidApp:assembleDebug`.
- **iOS:** open `iosApp/iosApp.xcodeproj` in Xcode and run the `iosApp` scheme. Xcode builds the shared Kotlin code automatically.

## Running the tests

```bash
./gradlew :shared:testAndroidHostTest       # shared tests on the JVM
./gradlew :shared:iosSimulatorArm64Test     # shared tests on the iOS simulator
```
