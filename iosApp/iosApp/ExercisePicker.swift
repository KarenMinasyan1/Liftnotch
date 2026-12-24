import Shared
import SwiftUI

struct ExercisePicker: View {
    let selected: Exercise
    let onSelect: (Exercise) -> Void

    @Environment(\.dismiss) private var dismiss
    @State private var search = ""

    private var matches: [Exercise] {
        let all = ExerciseCatalog.shared.exercises
        return search.isEmpty ? all : all.filter { $0.name.localizedStandardContains(search) }
    }

    var body: some View {
        NavigationStack {
            List {
                section("Weights", matches.filter { !$0.isBodyweight })
                section("Bodyweight", matches.filter(\.isBodyweight))
            }
            .overlay {
                if matches.isEmpty { ContentUnavailableView.search(text: search) }
            }
            .searchable(text: $search, placement: .navigationBarDrawer(displayMode: .always), prompt: "Search exercises")
            .navigationTitle("Exercises")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Cancel") { dismiss() }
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
