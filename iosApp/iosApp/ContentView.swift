import Shared
import SwiftUI

struct ContentView: View {
    @Bindable var model: WorkoutModel

    var body: some View {
        NavigationStack {
            switch onEnum(of: model.state) {
            case .idle:
                HomeView(model: model)
            case .inProgress(let state):
                WorkoutView(model: model, workout: state.workout)
            case .finished(let state):
                SummaryView(workout: state.workout, history: model.history, onDone: model.closeSummary)
            }
        }
        .task { await model.observeWorkout() }
        .task { await model.observeRest() }
        .task { await model.observeHistory() }
        .task { await model.observeExercises() }
        .task { await model.exportPending() }
        .alert(
            "That didn't work",
            isPresented: Binding(
                get: { model.errorMessage != nil },
                set: { if !$0 { model.errorMessage = nil } }
            )
        ) {
            Button("OK") {}
        } message: {
            if let message = model.errorMessage { Text(message) }
        }
    }
}
