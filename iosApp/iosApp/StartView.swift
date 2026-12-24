import SwiftUI

struct StartView: View {
    let model: WorkoutModel

    var body: some View {
        VStack(spacing: 0) {
            Spacer()
            Image(systemName: "dumbbell.fill")
                .font(.system(size: 52, weight: .bold))
                .foregroundStyle(.white)
                .frame(width: 128, height: 128)
                .background(Color.brand.gradient, in: .rect(cornerRadius: 36))
                .shadow(color: .brand.opacity(0.35), radius: 24, y: 12)
                .accessibilityHidden(true)
            Text("Lift a notch more")
                .font(.largeTitle.bold())
                .multilineTextAlignment(.center)
                .padding(.top, 36)
            Text("Log every set in a couple of taps. It's saved right away, even if you close the app.")
                .font(.body)
                .foregroundStyle(.secondary)
                .multilineTextAlignment(.center)
                .padding(.top, 10)
            Spacer()
            Spacer()
            Button("Start workout") {
                Task { await model.start() }
            }
            .buttonStyle(.primary)
        }
        .padding(.horizontal, 24)
        .padding(.bottom, 12)
        .frame(maxWidth: .infinity)
        .background(Color(.systemGroupedBackground))
        .toolbar {
            ToolbarItem(placement: .principal) {
                Text("Liftnotch").font(.headline)
            }
        }
        .navigationBarTitleDisplayMode(.inline)
    }
}
