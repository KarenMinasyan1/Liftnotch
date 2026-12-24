import Shared
import SwiftUI

/// A form for the user's own exercise.
struct AddExerciseView: View {
    let model: WorkoutModel
    let onAdd: (Exercise) -> Void

    @State private var name: String
    @State private var isBodyweight = false
    @State private var errorMessage: LocalizedStringKey?
    @FocusState private var isNameFocused: Bool

    init(model: WorkoutModel, name: String, onAdd: @escaping (Exercise) -> Void) {
        self.model = model
        self.onAdd = onAdd
        _name = State(initialValue: name)
    }

    var body: some View {
        Form {
            Section {
                TextField("Name", text: $name)
                    .focused($isNameFocused)
                    .submitLabel(.done)
                    .onSubmit(add)
            } footer: {
                if let errorMessage {
                    Text(errorMessage).foregroundStyle(.red)
                }
            }
            Section {
                Toggle("Bodyweight exercise", isOn: $isBodyweight)
            } footer: {
                Text("For exercises like pull-ups, where you lift your own body.")
            }
        }
        .navigationTitle("New exercise")
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            ToolbarItem(placement: .confirmationAction) {
                Button("Add", action: add)
            }
        }
        .onAppear { isNameFocused = true }
        .onChange(of: name) { errorMessage = nil }
    }

    private func add() {
        switch onEnum(of: model.addExercise(name: name, isBodyweight: isBodyweight)) {
        case .added(let result):
            onAdd(result.exercise)
        case .missingName:
            errorMessage = "Enter a name."
        case .alreadyExists(let result):
            errorMessage = "“\(result.exercise.name)” is already in your list."
        case .notSaved:
            errorMessage = "The exercise couldn't be saved. Please try again."
        }
    }
}
