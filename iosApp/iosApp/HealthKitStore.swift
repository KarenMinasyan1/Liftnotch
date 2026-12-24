import HealthKit
import Shared

/// Gives the shared code access to Apple Health.
///
/// SKIE adds the `__` prefix to the methods Swift implements. Callers use the names without it.
final class HealthKitStore: HealthStore {
    private let store = HKHealthStore()
    private let bodyMass = HKQuantityType(.bodyMass)

    /// Shows Apple's permission sheet the first time. After that, it does nothing.
    /// We never learn whether reading was allowed: HealthKit keeps that private.
    func requestPermission() async {
        guard HKHealthStore.isHealthDataAvailable() else { return }
        try? await store.requestAuthorization(toShare: [], read: [bodyMass])
    }

    func __availability() async throws -> HealthAvailability {
        HKHealthStore.isHealthDataAvailable() ? .available : .unavailable
    }

    func __latestBodyWeight() async throws -> any BodyWeightResult {
        let latest = HKSampleQueryDescriptor(
            predicates: [.quantitySample(type: bodyMass)],
            sortDescriptors: [SortDescriptor(\.endDate, order: .reverse)],
            limit: 1
        )
        do {
            guard let sample = try await latest.result(for: store).first else {
                return BodyWeightResultNoData.shared
            }
            return BodyWeightResultFound(kilograms: sample.quantity.doubleValue(for: .gramUnit(with: .kilo)))
        } catch {
            // Kotlin doesn't expect exceptions from us, so failures are returned as a value
            return BodyWeightResultFailed.shared
        }
    }
}
