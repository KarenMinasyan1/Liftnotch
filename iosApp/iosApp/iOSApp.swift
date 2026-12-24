import Shared
import SwiftUI

@main
struct iOSApp: App {
    @State private var model = WorkoutModel(
        workout: ActiveWorkout(repository: createWorkoutRepository()),
        restTimer: RestTimer(),
        healthStore: PreviewHealthStore()
    )

    var body: some Scene {
        WindowGroup {
            ContentView(model: model)
        }
    }
}
