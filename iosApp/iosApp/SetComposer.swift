import Shared
import SwiftUI

/// The panel at the bottom of a workout: rest timer, exercise, weight, reps and the Log button.
struct SetComposer: View {
    let model: WorkoutModel
    let workout: SavedWorkout

    @State private var exercise: Exercise
    @State private var weightText: String
    @State private var repsText: String
    @State private var isChoosingExercise = false
    @FocusState private var focusedField: String?

    init(model: WorkoutModel, workout: SavedWorkout) {
        self.model = model
        self.workout = workout
        let exercise = workout.sets.last?.exercise ?? ExerciseCatalog.shared.exercises[0]
        let suggestion = workout.suggestedSet(exercise: exercise, history: model.history)
        _exercise = State(initialValue: exercise)
        _weightText = State(initialValue: NumberField.format(suggestion.weightKg))
        _repsText = State(initialValue: suggestion.reps.formatted())
    }

    private var lastTime: [WorkoutSet] {
        workout.lastTime(exercise: exercise, history: model.history)
    }

    var body: some View {
        VStack(spacing: 14) {
            if model.restSeconds > 0 {
                RestBanner(secondsLeft: model.restSeconds, onSkip: model.skipRest)
                    .transition(.move(edge: .bottom).combined(with: .opacity))
            }

            Button { isChoosingExercise = true } label: {
                HStack {
                    VStack(alignment: .leading, spacing: 2) {
                        Text(exercise.name).font(.headline)
                        if !lastTime.isEmpty {
                            Text("Last time: \(lastTime.shortText)")
                                .font(.subheadline)
                                .foregroundStyle(.secondary)
                                .multilineTextAlignment(.leading)
                        }
                    }
                    Spacer()
                    Group {
                        Text("Change").font(.subheadline)
                        Image(systemName: "chevron.up.chevron.down").font(.footnote)
                    }
                    .foregroundStyle(.tint)
                }
                .contentShape(.rect)
            }
            .buttonStyle(.plain)
            .accessibilityIdentifier("chooseExercise")

            HStack(spacing: 12) {
                NumberField(
                    title: exercise.isBodyweight ? "Added weight (kg)" : "Weight (kg)", identifier: "weight",
                    text: $weightText, step: 2.5, minimum: 0, keyboard: .decimalPad, focusedField: $focusedField
                )
                NumberField(
                    title: "Reps", identifier: "reps",
                    text: $repsText, step: 1, minimum: 1, keyboard: .numberPad, focusedField: $focusedField
                )
            }

            Button("Log set", action: logSet)
                .buttonStyle(.primary)
                .disabled(NumberField.parse(weightText) == nil || Int32(repsText) == nil)
        }
        .padding(16)
        .background {
            UnevenRoundedRectangle(topLeadingRadius: 28, topTrailingRadius: 28)
                .fill(Color(.secondarySystemGroupedBackground))
                .shadow(color: .black.opacity(0.12), radius: 16, y: -2)
                .ignoresSafeArea(edges: .bottom)
        }
        .animation(.snappy, value: model.restSeconds > 0)
        .toolbar {
            ToolbarItemGroup(placement: .keyboard) {
                Spacer()
                Button("Done") { focusedField = nil }
            }
        }
        .onChange(of: model.history.count) {
            // After a restart the history arrives a moment later than the workout
            if workout.sets.isEmpty { choose(exercise) }
        }
        .sheet(isPresented: $isChoosingExercise) {
            ExercisePicker(selected: exercise, onSelect: choose)
        }
    }

    private func choose(_ newExercise: Exercise) {
        exercise = newExercise
        let suggestion = workout.suggestedSet(exercise: newExercise, history: model.history)
        weightText = NumberField.format(suggestion.weightKg)
        repsText = suggestion.reps.formatted()
    }

    private func logSet() {
        guard let weightKg = NumberField.parse(weightText), let reps = Int32(repsText) else { return }
        if model.logSet(exercise, weightKg: weightKg, reps: reps) {
            focusedField = nil
        }
    }
}

private struct RestBanner: View {
    let secondsLeft: Int
    let onSkip: () -> Void

    var body: some View {
        HStack(spacing: 12) {
            ZStack {
                Circle().stroke(.tint.opacity(0.2), lineWidth: 5)
                Circle()
                    .trim(from: 0, to: Double(secondsLeft) / Double(WorkoutModel.restLength))
                    .stroke(.tint, style: StrokeStyle(lineWidth: 5, lineCap: .round))
                    .rotationEffect(.degrees(-90))
                    .animation(.linear(duration: 1), value: secondsLeft)
            }
            .frame(width: 36, height: 36)
            .accessibilityHidden(true)

            VStack(alignment: .leading, spacing: 0) {
                Text("Rest").font(.caption).foregroundStyle(.secondary)
                Text(Duration.seconds(secondsLeft), format: .time(pattern: .minuteSecond))
                    .font(.title3.weight(.bold).monospacedDigit())
                    .contentTransition(.numericText(countsDown: true))
                    .accessibilityIdentifier("restTime")
            }
            Spacer()
            Button("Skip", action: onSkip)
                .buttonStyle(.bordered)
                .buttonBorderShape(.capsule)
        }
        .padding(12)
        .background(.tint.opacity(0.1), in: .rect(cornerRadius: 16))
    }
}
