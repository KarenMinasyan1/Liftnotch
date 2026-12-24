import Shared
import SwiftUI

/// Past workouts, and the button to start a new one.
struct HomeView: View {
    let model: WorkoutModel

    var body: some View {
        Group {
            if !model.hasLoadedHistory {
                Color.clear
            } else if model.history.isEmpty {
                Welcome()
            } else {
                ScrollView {
                    LazyVStack(spacing: 12) {
                        ForEach(model.history, id: \.id) { workout in
                            NavigationLink {
                                WorkoutDetailView(workout: workout, history: model.history)
                            } label: {
                                WorkoutRow(workout: workout)
                            }
                            .buttonStyle(.plain)
                        }
                    }
                    .padding(.horizontal, 16)
                    .padding(.vertical, 12)
                }
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(Color(.systemGroupedBackground))
        .safeAreaInset(edge: .bottom) {
            Button("Start workout") {
                Task { await model.start() }
            }
            .buttonStyle(.primary)
            .padding(.horizontal, 16)
            .padding(.vertical, 12)
            .background(Color(.systemGroupedBackground))
        }
        .navigationTitle(model.history.isEmpty ? "Liftnotch" : "Workouts")
        .navigationBarTitleDisplayMode(model.history.isEmpty ? .inline : .large)
    }
}

private struct Welcome: View {
    var body: some View {
        VStack(spacing: 0) {
            Image(systemName: "dumbbell.fill")
                .font(.system(size: 52, weight: .bold))
                .foregroundStyle(.white)
                .frame(width: 128, height: 128)
                .background(Color.brand.gradient, in: .rect(cornerRadius: 36))
                .shadow(color: .brand.opacity(0.35), radius: 24, y: 12)
                .accessibilityHidden(true)
            Text("Lift a notch more")
                .font(.largeTitle.bold())
                .padding(.top, 36)
            Text("Log every set in a couple of taps, and see what you lifted last time.")
                .foregroundStyle(.secondary)
                .padding(.top, 10)
        }
        .multilineTextAlignment(.center)
        .padding(.horizontal, 24)
    }
}

private struct WorkoutRow: View {
    let workout: SavedWorkout

    private var exerciseNames: String {
        var names: [String] = []
        for set in workout.sets where !names.contains(set.exercise.name) {
            names.append(set.exercise.name)
        }
        return names.formatted(.list(type: .and, width: .narrow))
    }

    var body: some View {
        HStack(spacing: 12) {
            VStack(alignment: .leading, spacing: 4) {
                Text(workout.startDate, format: .dateTime.weekday(.wide).day().month(.wide))
                    .font(.headline)
                Text(exerciseNames)
                    .lineLimit(2)
                Text("\(workout.durationText) · ^[\(workout.sets.count) set](inflect: true)")
                    .font(.subheadline)
                    .foregroundStyle(.secondary)
            }
            Spacer(minLength: 0)
            Image(systemName: "chevron.right")
                .font(.footnote.weight(.semibold))
                .foregroundStyle(.tertiary)
        }
        .multilineTextAlignment(.leading)
        .card()
        .contentShape(.rect)
        .accessibilityElement(children: .combine)
    }
}
