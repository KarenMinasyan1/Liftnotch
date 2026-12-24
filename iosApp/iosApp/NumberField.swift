import SwiftUI

/// A number with large − and + buttons. Tapping the number itself allows typing it.
struct NumberField: View {
    let title: LocalizedStringKey
    let identifier: String
    @Binding var text: String
    let step: Double
    let minimum: Double
    let keyboard: UIKeyboardType
    /// The identifier of the field being typed in.
    var focusedField: FocusState<String?>.Binding

    @State private var selection: TextSelection?

    private var value: Double { Self.parse(text) ?? minimum }

    var body: some View {
        VStack(spacing: 6) {
            Text(title)
                .font(.caption)
                .foregroundStyle(.secondary)
            HStack(spacing: 0) {
                stepButton("minus", label: "Decrease", by: -step)
                    .disabled(value <= minimum)
                TextField("0", text: $text, selection: $selection)
                    .font(.title2.weight(.bold).monospacedDigit())
                    .multilineTextAlignment(.center)
                    .minimumScaleFactor(0.6)
                    .keyboardType(keyboard)
                    .focused(focusedField, equals: identifier)
                    .accessibilityLabel(Text(title))
                    .accessibilityIdentifier(identifier)
                stepButton("plus", label: "Increase", by: step)
            }
            .background(Color(.tertiarySystemFill), in: .rect(cornerRadius: 14))
        }
        .sensoryFeedback(.selection, trigger: text)
        .onChange(of: focusedField.wrappedValue) { _, field in
            guard field == identifier else { return }
            // Select everything, so typing replaces the old number. Wait until the tap has placed the cursor.
            Task { selection = TextSelection(range: text.startIndex..<text.endIndex) }
        }
    }

    private func stepButton(_ symbol: String, label: LocalizedStringKey, by change: Double) -> some View {
        Button {
            text = Self.format(max(minimum, value + change))
        } label: {
            Image(systemName: symbol)
                .font(.body.weight(.semibold))
                .frame(width: 44, height: 52)
                .contentShape(.rect)
        }
        .buttonRepeatBehavior(.enabled)
        .accessibilityLabel(Text(label))
        .accessibilityIdentifier("\(identifier).\(symbol)")
    }

    static func parse(_ text: String) -> Double? {
        try? Double(text, format: .number)
    }

    static func format(_ value: Double) -> String {
        value.formatted(.number.grouping(.never).precision(.fractionLength(0...2)))
    }
}
