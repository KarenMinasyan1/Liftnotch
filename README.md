# Liftnotch

A strength workout logger for iOS and Android, built with Kotlin Multiplatform. It shows what you lifted last time, so you know what to lift today and can see whether you're getting stronger.

The workout logic is shared in Kotlin. The UI is native on each platform: SwiftUI on iOS and Jetpack Compose on Android.

## Features

- Log sets for weighted and bodyweight exercises in a couple of taps, with the next set already filled in
- See what you lifted last time while logging, and a comparison afterwards
- Rest timer that stays correct while the app is in the background
- Volume, heaviest lift and estimated one-rep max
- Add your own exercises
- Every set is saved on the device when it is logged, and an unfinished workout resumes after a restart
- Apple Health and Health Connect: reads your body weight, and saves finished workouts without duplicates
- No account and no server

The [design](docs/design.md) explains the reasoning, and the [roadmap](docs/roadmap.md) shows the order it was built in.

## Architecture

```
iosApp (SwiftUI)          androidApp (Compose)
             \              /
              shared (Kotlin)
```

| Folder | Contents |
|---|---|
| [`shared/src/commonMain`](shared/src/commonMain) | Models and workout logic used by both apps |
| [`shared/src/iosMain`](shared/src/iosMain), [`shared/src/androidMain`](shared/src/androidMain) | Database drivers, the only platform-specific Kotlin |
| [`shared/src/commonTest`](shared/src/commonTest) | Tests that run on both platforms |
| [`iosApp`](iosApp) | iOS app |
| [`androidApp`](androidApp) | Android app |

Health features sit behind a shared `HealthStore` interface, implemented in Swift with HealthKit and in Kotlin with Health Connect. Each app passes its own implementation to the shared code, which keeps the shared logic testable without a device.

## Running the apps

You need Android Studio and, for iOS, a Mac with Xcode.

- **Android:** open the project in Android Studio and run `androidApp`, or build it with `./gradlew :androidApp:assembleDebug`.
- **iOS:** open `iosApp/iosApp.xcodeproj` in Xcode and run the `iosApp` scheme. Xcode builds the shared Kotlin code automatically.

## Running the tests

```bash
./gradlew :shared:testAndroidHostTest        # shared tests on the JVM
./gradlew :shared:iosSimulatorArm64Test      # shared tests on the iOS simulator
./gradlew :shared:connectedAndroidDeviceTest # shared tests on a connected Android device or emulator
./gradlew :androidApp:testDebugUnitTest      # tests of the Android app
```
