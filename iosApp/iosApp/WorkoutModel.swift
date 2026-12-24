import Foundation
import Observation
import Shared

/// Connects the shared workout code to SwiftUI. The rules live in Kotlin; this only passes things along.
@MainActor
@Observable
final class WorkoutModel {
    private(set) var state: any WorkoutState
    private(set) var restSeconds = 0
    /// Finished workouts, newest first.
    private(set) var history: [SavedWorkout] = []
    private(set) var hasLoadedHistory = false
    /// The built-in exercises and the user's own.
    private(set) var exercises: [Exercise] = ExerciseCatalog.shared.exercises
    var errorMessage: LocalizedStringResource?

    private let repository: WorkoutRepository
    private let workout: ActiveWorkout
    private let restTimer: RestTimer
    private let healthStore: HealthKitStore
    private let exporter: WorkoutExporter

    init(repository: WorkoutRepository, restTimer: RestTimer, healthStore: HealthKitStore) {
        self.repository = repository
        workout = ActiveWorkout(repository: repository)
        self.restTimer = restTimer
        self.healthStore = healthStore
        exporter = WorkoutExporter(repository: repository, healthStore: healthStore)
        state = workout.state.value
    }

    // These flows never end, so the loops run until the view's task is cancelled.

    func observeWorkout() async {
        for await state in workout.state {
            self.state = state
        }
    }

    func observeRest() async {
        for await seconds in restTimer.remainingSeconds {
            restSeconds = seconds.intValue
        }
    }

    func observeHistory() async {
        for await history in repository.history() {
            self.history = history
            hasLoadedHistory = true
        }
    }

    func observeExercises() async {
        for await exercises in repository.exercises() {
            self.exercises = exercises
        }
    }

    /// Copies finished workouts to Apple Health, including any that failed before.
    func exportPending() async {
        try? await exporter.exportPending()
    }

    func start() async {
        await healthStore.requestPermission()
        let bodyWeightKg = try? await healthStore.latestBodyWeightOrNull()
        if !workout.start(bodyWeightKg: bodyWeightKg) {
            errorMessage = "The workout couldn't be started. Please try again."
        }
    }

    /// Returns true if the set was logged.
    func logSet(_ exercise: Exercise, weightKg: Double, reps: Int32) -> Bool {
        switch onEnum(of: workout.logSet(exercise: exercise, weightKg: weightKg, reps: reps)) {
        case .logged:
            restTimer.start(seconds: REST_SECONDS)
            return true
        case .invalidReps:
            errorMessage = "Enter at least 1 rep."
        case .invalidWeight:
            errorMessage = "Enter a weight of 0 kg or more."
        case .notSaved:
            errorMessage = "The set couldn't be saved. Please try again."
        case .noActiveWorkout:
            errorMessage = "Start a workout first."
        }
        return false
    }

    /// `index` counts only the sets of `exercise`.
    func removeSet(_ exercise: Exercise, at index: Int) {
        if !workout.removeSet(exercise: exercise, index: Int32(index)) {
            errorMessage = "The set couldn't be removed. Please try again."
        }
    }

    func addExercise(name: String, isBodyweight: Bool) -> AddExerciseResult {
        repository.addExercise(name: name, isBodyweight: isBodyweight)
    }

    func skipRest() {
        restTimer.stop()
    }

    func finish() {
        if workout.finish() {
            restTimer.stop()
            Task { await exportPending() }
        } else {
            errorMessage = "The workout couldn't be finished. Please try again."
        }
    }

    func discard() {
        if workout.discard() {
            restTimer.stop()
        } else {
            errorMessage = "The workout couldn't be discarded. Please try again."
        }
    }

    func closeSummary() {
        workout.closeFinished()
    }
}
