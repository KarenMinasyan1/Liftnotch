import Foundation
import Shared

extension Double {
    var kilogramsText: String {
        "\(formatted(.number.precision(.fractionLength(0...1)))) kg"
    }
}

extension SavedWorkout {
    var startDate: Date {
        Date(timeIntervalSince1970: Double(startedAt.toEpochMilliseconds()) / 1000)
    }

    var endDate: Date? {
        finishedAt.map { Date(timeIntervalSince1970: Double($0.toEpochMilliseconds()) / 1000) }
    }

    var durationText: String {
        let seconds = durationSeconds?.int64Value ?? 0
        let units: Set<Duration.UnitsFormatStyle.Unit> = seconds < 60 ? [.seconds] : [.hours, .minutes]
        return Duration.seconds(seconds).formatted(.units(allowed: units, width: .abbreviated))
    }
}

extension Load {
    var text: String {
        switch onEnum(of: self) {
        case .weighted(let load):
            load.weightKg.kilogramsText
        case .bodyweight(let load):
            load.addedKg > 0 ? "Bodyweight + \(load.addedKg.kilogramsText)" : "Bodyweight"
        }
    }
}

extension [WorkoutSet] {
    /// For example "60 kg × 8, 8, 7 · 65 kg × 5".
    var shortText: String {
        SetGroupKt.groupedByLoad(self)
            .map { group in "\(group.load.text) × \(group.reps.map { $0.intValue.formatted() }.joined(separator: ", "))" }
            .joined(separator: " · ")
    }
}
