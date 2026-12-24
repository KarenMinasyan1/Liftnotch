import Shared
import SwiftUI

struct SummaryView: View {
    let workout: SavedWorkout
    let onDone: () -> Void

    @State private var hasAppeared = false

    var body: some View {
        let summary = workout.summary()

        ScrollView {
            VStack(spacing: 12) {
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

                StatsRow {
                    Stat(title: "Volume") { Text(summary.totalVolumeKg.kilogramsText) }
                    Stat(title: "Sets") { Text(workout.sets.count, format: .number) }
                    Stat(title: "Exercises") { Text(summary.exercises.count, format: .number) }
                }

                ForEach(summary.exercises, id: \.exercise.name) { item in
                    VStack(alignment: .leading, spacing: 14) {
                        HStack {
                            Text(item.exercise.name).font(.headline)
                            Spacer()
                            Text("^[\(item.sets.count) set](inflect: true)").foregroundStyle(.secondary)
                        }
                        if let records = item.records {
                            HStack(alignment: .top, spacing: 12) {
                                Stat(title: "Heaviest") { Text(records.heaviestLoadKg.kilogramsText) }
                                Stat(title: "Estimated one-rep max") { Text(records.bestOneRepMaxKg.kilogramsText) }
                            }
                        }
                    }
                    .card()
                }
            }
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
