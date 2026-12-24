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

extension WorkoutSet {
    var loadText: String {
        switch onEnum(of: load) {
        case .weighted(let load):
            load.weightKg.kilogramsText
        case .bodyweight(let load):
            load.addedKg > 0 ? "Bodyweight + \(load.addedKg.kilogramsText)" : "Bodyweight"
        }
    }
}

extension [WorkoutSet] {
    /// Sets with the same weight are grouped: "60 kg × 8, 8, 7 · 65 kg × 5".
    var shortText: String {
        var groups: [(load: String, reps: [String])] = []
        for set in self {
            if groups.last?.load == set.loadText {
                groups[groups.count - 1].reps.append(set.reps.formatted())
            } else {
                groups.append((set.loadText, [set.reps.formatted()]))
            }
        }
        return groups.map { "\($0.load) × \($0.reps.joined(separator: ", "))" }.joined(separator: " · ")
    }
}
