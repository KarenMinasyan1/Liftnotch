import Shared
import SwiftUI

struct ExercisePicker: View {
    let model: WorkoutModel
    let selected: Exercise
    let onSelect: (Exercise) -> Void

    @Environment(\.dismiss) private var dismiss
    @State private var search = ""
    @State private var isAddingExercise = false

    private var matches: [Exercise] {
        search.isEmpty ? model.exercises : model.exercises.filter { $0.name.localizedStandardContains(search) }
    }

    var body: some View {
        NavigationStack {
            List {
                section("Weights", matches.filter { !$0.isBodyweight })
                section("Bodyweight", matches.filter(\.isBodyweight))
            }
            .overlay {
                if matches.isEmpty {
                    ContentUnavailableView {
                        Label("No exercise found", systemImage: "magnifyingglass")
                    } actions: {
                        Button("Add “\(search)”") { isAddingExercise = true }
                    }
                }
            }
            .searchable(text: $search, placement: .navigationBarDrawer(displayMode: .always), prompt: "Search exercises")
            .navigationTitle("Exercises")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Cancel") { dismiss() }
                }
                ToolbarItem(placement: .primaryAction) {
                    Button("Add exercise", systemImage: "plus") { isAddingExercise = true }
                }
            }
            .navigationDestination(isPresented: $isAddingExercise) {
                AddExerciseView(model: model, name: matches.isEmpty ? search : "") { exercise in
                    onSelect(exercise)
                    dismiss()
                }
            }
        }
    }

    @ViewBuilder
    private func section(_ title: LocalizedStringKey, _ exercises: [Exercise]) -> some View {
        if !exercises.isEmpty {
            Section(title) {
                ForEach(exercises, id: \.name) { exercise in
                    Button {
                        onSelect(exercise)
                        dismiss()
                    } label: {
                        HStack {
                            Text(exercise.name).foregroundStyle(Color.primary)
                            Spacer()
                            if exercise == selected {
                                Image(systemName: "checkmark").fontWeight(.semibold)
                            }
                        }
                    }
                    .accessibilityAddTraits(exercise == selected ? .isSelected : [])
                }
            }
        }
    }
}
