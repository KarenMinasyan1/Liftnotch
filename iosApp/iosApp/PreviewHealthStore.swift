import Shared

/// Stands in for HealthKit in SwiftUI previews and until the real one is written.
///
/// SKIE adds the `__` prefix to the methods Swift implements. Callers use the names without it.
final class PreviewHealthStore: HealthStore {
    func __availability() async throws -> HealthAvailability {
        .available
    }

    func __latestBodyWeight() async throws -> any BodyWeightResult {
        BodyWeightResultFound(kilograms: 80)
    }
}
