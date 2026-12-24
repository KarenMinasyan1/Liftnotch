import Shared
import SwiftUI

struct ContentView: View {
    @Bindable var model: WorkoutModel

    var body: some View {
        NavigationStack {
            switch onEnum(of: model.state) {
            case .idle:
                StartView(model: model)
            case .inProgress(let state):
                WorkoutView(model: model, workout: state.workout)
            case .finished(let state):
                SummaryView(workout: state.workout, onDone: model.closeSummary)
            }
        }
        .task { await model.observeWorkout() }
        .task { await model.observeRest() }
        .alert(
            "That didn't work",
            isPresented: Binding(
                get: { model.errorMessage != nil },
                set: { if !$0 { model.errorMessage = nil } }
            )
        ) {
            Button("OK") {}
        } message: {
            Text(model.errorMessage ?? "")
        }
    }
}
