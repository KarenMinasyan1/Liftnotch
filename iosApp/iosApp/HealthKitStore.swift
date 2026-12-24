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
        try? await store.requestAuthorization(toShare: [.workoutType()], read: [bodyMass])
    }

    func __export(workout: SavedWorkout) async throws -> ExportResult {
        // Unlike reading, HealthKit does tell us whether we may write
        guard store.authorizationStatus(for: .workoutType()) == .sharingAuthorized else { return .notPermitted }
        guard let endDate = workout.endDate else { return .failed }

        let configuration = HKWorkoutConfiguration()
        configuration.activityType = .traditionalStrengthTraining
        let builder = HKWorkoutBuilder(healthStore: store, configuration: configuration, device: .local())
        do {
            try await builder.beginCollection(at: workout.startDate)
            // Saving the same identifier again doesn't create a second workout
            try await builder.addMetadata([
                HKMetadataKeySyncIdentifier: workout.exportId,
                HKMetadataKeySyncVersion: 1,
            ])
            try await builder.endCollection(at: endDate)
            try await builder.finishWorkout()
            return .exported
        } catch {
            return .failed
        }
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
