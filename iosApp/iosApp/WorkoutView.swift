import Shared
import SwiftUI

struct WorkoutView: View {
    let model: WorkoutModel
    let workout: SavedWorkout

    @State private var isConfirmingFinish = false
    @State private var isConfirmingDiscard = false

    var body: some View {
        let summary = workout.summary(history: model.history)

        ScrollViewReader { scroll in
            ScrollView {
                VStack(spacing: 12) {
                    if summary.exercises.isEmpty {
                        ContentUnavailableView(
                            "No sets yet",
                            systemImage: "list.bullet.clipboard",
                            description: Text("Choose an exercise below and log your first set.")
                        )
                        .padding(.top, 48)
                    }
                    ForEach(summary.exercises, id: \.exercise.name) { item in
                        ExerciseCard(item: item) { index in model.removeSet(item.exercise, at: index) }
                            .id(item.exercise.name)
                    }
                }
                .padding(.horizontal, 16)
                .padding(.vertical, 12)
                .animation(.snappy, value: workout.sets.count)
            }
            .scrollDismissesKeyboard(.immediately)
            .onChange(of: workout.sets.count) { oldCount, newCount in
                guard newCount > oldCount else { return }
                guard let name = workout.sets.last?.exercise.name else { return }
                withAnimation { scroll.scrollTo(name, anchor: .bottom) }
            }
        }
        .background(Color(.systemGroupedBackground))
        .safeAreaInset(edge: .bottom, spacing: 0) {
            SetComposer(model: model, workout: workout)
        }
        .sensoryFeedback(.success, trigger: workout.sets.count) { oldCount, newCount in newCount > oldCount }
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
    let onRemoveSet: (Int) -> Void

    @State private var setToRemove: Int?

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
                    Text(set.load.text)
                    Spacer()
                    Text("\(set.reps) reps").foregroundStyle(.secondary)
                    Button("Remove set \(index + 1)", systemImage: "xmark") { setToRemove = index }
                        .labelStyle(.iconOnly)
                        .font(.footnote.weight(.semibold))
                        .foregroundStyle(.tertiary)
                        .frame(width: 44, height: 44)
                        .contentShape(.rect)
                        .padding(.vertical, -8)
                        .padding(.trailing, -12)
                }
                .monospacedDigit()
            }
        }
        .card()
        .confirmationDialog(
            "Remove this set?",
            isPresented: Binding(get: { setToRemove != nil }, set: { if !$0 { setToRemove = nil } }),
            titleVisibility: .visible,
            presenting: setToRemove
        ) { index in
            Button("Remove set", role: .destructive) { onRemoveSet(index) }
        } message: { index in
            if item.sets.indices.contains(index) {
                Text("\(item.exercise.name), \(item.sets[index].load.text) × \(item.sets[index].reps)")
            }
        }
    }
}
