import Shared
import SwiftUI

struct WorkoutView: View {
    let model: WorkoutModel
    let workout: SavedWorkout

    @State private var isConfirmingFinish = false
    @State private var isConfirmingDiscard = false

    var body: some View {
        let summary = workout.summary()

        ScrollViewReader { scroll in
            ScrollView {
                VStack(spacing: 12) {
                    StatsRow {
                        Stat(title: "Time") { Text(workout.startDate, style: .timer) }
                        Stat(title: "Volume") {
                            Text(summary.totalVolumeKg.kilogramsText).contentTransition(.numericText())
                        }
                        Stat(title: "Sets") {
                            Text(workout.sets.count, format: .number).contentTransition(.numericText())
                        }
                    }
                    if summary.exercises.isEmpty {
                        ContentUnavailableView(
                            "No sets yet",
                            systemImage: "list.bullet.clipboard",
                            description: Text("Choose an exercise below and log your first set.")
                        )
                        .padding(.top, 24)
                    }
                    ForEach(summary.exercises, id: \.exercise.name) { item in
                        ExerciseCard(item: item).id(item.exercise.name)
                    }
                }
                .padding(.horizontal, 16)
                .padding(.vertical, 12)
                .animation(.snappy, value: workout.sets.count)
            }
            .scrollDismissesKeyboard(.interactively)
            .onChange(of: workout.sets.count) {
                guard let name = workout.sets.last?.exercise.name else { return }
                withAnimation { scroll.scrollTo(name, anchor: .bottom) }
            }
        }
        .background(Color(.systemGroupedBackground))
        .safeAreaInset(edge: .bottom, spacing: 0) {
            SetComposer(model: model, workout: workout)
        }
        .sensoryFeedback(.success, trigger: workout.sets.count)
        .navigationTitle("Workout")
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            ToolbarItem(placement: .topBarLeading) {
                Button("Discard", systemImage: "trash") { isConfirmingDiscard = true }
                    .confirmationDialog("Discard this workout?", isPresented: $isConfirmingDiscard, titleVisibility: .visible) {
                        Button("Discard workout", role: .destructive, action: model.discard)
                    } message: {
                        Text("Its sets will be deleted.")
                    }
            }
            ToolbarItem(placement: .topBarTrailing) {
                Button("Finish") { isConfirmingFinish = true }
                    .fontWeight(.semibold)
                    .disabled(workout.sets.isEmpty)
                    .confirmationDialog("Finish this workout?", isPresented: $isConfirmingFinish, titleVisibility: .visible) {
                        Button("Finish workout", action: model.finish)
                    }
            }
        }
    }
}

/// One exercise with all its sets.
private struct ExerciseCard: View {
    let item: ExerciseSummary

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text(item.exercise.name).font(.headline)
            ForEach(Array(item.sets.enumerated()), id: \.offset) { index, set in
                HStack(spacing: 12) {
                    Text(index + 1, format: .number)
                        .font(.footnote.weight(.bold).monospacedDigit())
                        .foregroundStyle(.tint)
                        .frame(width: 28, height: 28)
                        .background(.tint.opacity(0.14), in: .circle)
                    Text(set.loadText)
                    Spacer()
                    Text("\(set.reps) reps").foregroundStyle(.secondary)
                }
                .monospacedDigit()
                .accessibilityElement(children: .combine)
            }
        }
        .card()
    }
}

extension SavedWorkout {
    var startDate: Date {
        Date(timeIntervalSince1970: Double(startedAt.toEpochMilliseconds()) / 1000)
    }
}

extension WorkoutSet {
    var loadText: String {
        switch onEnum(of: load) {
        case .weighted(let load):
            load.weightKg.kilogramsText
        case .bodyweight(let load):
            load.addedKg > 0 ? "Bodyweight + \(load.addedKg.kilogramsText)" : "Bodyweight"
        }
    }
}
