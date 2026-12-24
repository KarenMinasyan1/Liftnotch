import Shared
import SwiftUI

/// A finished workout from the history.
struct WorkoutDetailView: View {
    let workout: SavedWorkout
    let history: [SavedWorkout]

    var body: some View {
        ScrollView {
            WorkoutResults(workout: workout, history: history)
                .padding(.horizontal, 16)
                .padding(.vertical, 12)
        }
        .background(Color(.systemGroupedBackground))
        .navigationTitle(Text(workout.startDate, format: .dateTime.weekday(.wide).day().month()))
        .navigationBarTitleDisplayMode(.inline)
    }
}

/// The numbers of a finished workout, compared with last time.
struct WorkoutResults: View {
    let workout: SavedWorkout
    let history: [SavedWorkout]

    /// The history is updated when the export finishes, while `workout` stays as it was.
    private var isInAppleHealth: Bool {
        history.first { $0.id == workout.id }?.isExported ?? workout.isExported
    }

    var body: some View {
        let summary = workout.summary(history: history)

        VStack(spacing: 12) {
            HStack(alignment: .top, spacing: 12) {
                Stat(title: "Duration") { Text(workout.durationText) }
                Stat(title: "Sets") { Text(workout.sets.count, format: .number) }
                Stat(title: "Volume") { Text(summary.totalVolumeKg?.doubleValue.kilogramsText ?? "–") }
            }
            .card()

            ForEach(summary.exercises, id: \.exercise.name) { item in
                ExerciseResults(item: item)
            }

            Label(
                isInAppleHealth ? "Saved to Apple Health" : "Not in Apple Health",
                systemImage: isInAppleHealth ? "heart.fill" : "heart.slash"
            )
            .font(.footnote)
            .foregroundStyle(.secondary)
            .padding(.top, 4)
        }
    }
}

private struct ExerciseResults: View {
    let item: ExerciseSummary

    var body: some View {
        VStack(alignment: .leading, spacing: 14) {
            VStack(alignment: .leading, spacing: 4) {
                Text(item.exercise.name).font(.headline)
                Text(item.sets.shortText).foregroundStyle(.secondary)
            }
            if let records = item.records {
                HStack(alignment: .top, spacing: 12) {
                    Stat(title: "Heaviest") { Text(records.heaviestLoadKg.kilogramsText) }
                    // An estimate, so decimals would look more exact than it is
                    Stat(title: "Could lift once") { Text("About \(records.bestOneRepMaxKg.rounded().kilogramsText)") }
                }
            } else {
                Text("Add your body weight in the Health app, and allow Liftnotch to read it, to see more here.")
                    .font(.subheadline)
                    .foregroundStyle(.secondary)
            }
            if let change = item.volumeChangeKg?.doubleValue {
                Label {
                    Text(change.volumeChangeText)
                } icon: {
                    Image(systemName: change > 0 ? "arrow.up.right" : change < 0 ? "arrow.down.right" : "equal")
                        .foregroundStyle(change > 0 ? AnyShapeStyle(.green) : AnyShapeStyle(.secondary))
                }
                .font(.subheadline.weight(.medium))
            }
        }
        .card()
    }
}

private extension Double {
    var volumeChangeText: String {
        switch self {
        case 0: "Same volume as last time"
        case ..<0: "\(magnitude.kilogramsText) less volume than last time"
        default: "\(kilogramsText) more volume than last time"
        }
    }
}
