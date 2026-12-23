import Shared

/// Stands in for HealthKit in SwiftUI previews and until the real one is written.
final class PreviewHealthStore: HealthStore {
    func availability() async throws -> HealthAvailability {
        .available
    }

    func latestBodyWeight() async throws -> any BodyWeightResult {
        BodyWeightResultFound(kilograms: 80)
    }
}
