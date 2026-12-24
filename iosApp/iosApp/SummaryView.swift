import Shared
import SwiftUI

/// Shown right after finishing a workout.
struct SummaryView: View {
    let workout: SavedWorkout
    let history: [SavedWorkout]
    let onDone: () -> Void

    @State private var hasAppeared = false

    var body: some View {
        ScrollView {
            VStack(spacing: 8) {
                Image(systemName: "checkmark.circle.fill")
                    .font(.system(size: 64))
                    .foregroundStyle(.white, Color.brand.gradient)
                    .symbolEffect(.bounce, value: hasAppeared)
                    .accessibilityHidden(true)
                Text("Workout complete").font(.title.bold())
                Text(workout.startDate, format: .dateTime.weekday(.wide).day().month(.wide))
                    .foregroundStyle(.secondary)
            }
            .padding(.vertical, 24)

            WorkoutResults(workout: workout, history: history)
                .padding(.horizontal, 16)
                .padding(.bottom, 12)
        }
        .background(Color(.systemGroupedBackground))
        .safeAreaInset(edge: .bottom) {
            Button("Done", action: onDone)
                .buttonStyle(.primary)
                .padding(.horizontal, 16)
                .padding(.vertical, 12)
                .background(Color(.systemGroupedBackground))
        }
        .sensoryFeedback(.success, trigger: hasAppeared)
        .onAppear { hasAppeared = true }
    }
}
