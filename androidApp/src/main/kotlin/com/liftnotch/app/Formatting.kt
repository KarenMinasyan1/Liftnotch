package com.liftnotch.app

import android.icu.text.MeasureFormat
import android.icu.util.Measure
import android.icu.util.MeasureUnit
import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import java.text.NumberFormat
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.time.toJavaInstant

/** The language the app is shown in. */
val currentLocale: Locale
    @Composable get() = LocalConfiguration.current.locales[0]

@Composable
fun kilogramsText(kilograms: Double): String {
    val number = NumberFormat.getInstance(currentLocale).apply { maximumFractionDigits = 1 }
    return stringResource(R.string.kilograms, number.format(kilograms))
}

/** For example "Monday, December 21". */
@Composable
fun SavedWorkout.dateText(): String {
    val pattern = DateFormat.getBestDateTimePattern(currentLocale, "EEEEdMMMM")
    return DateTimeFormatter.ofPattern(pattern, currentLocale)
        .format(startedAt.toJavaInstant().atZone(ZoneId.systemDefault()))
}

/** For example "1 hr, 5 min". */
@Composable
fun SavedWorkout.durationText(): String {
    val seconds = durationSeconds ?: 0
    val (hours, minutes) = seconds / 3600 to seconds / 60 % 60
    val measures = buildList {
        if (hours > 0) add(Measure(hours, MeasureUnit.HOUR))
        if (minutes > 0) add(Measure(minutes, MeasureUnit.MINUTE))
        if (isEmpty()) add(Measure(seconds, MeasureUnit.SECOND))
    }
    return MeasureFormat.getInstance(currentLocale, MeasureFormat.FormatWidth.SHORT)
        .formatMeasures(*measures.toTypedArray())
}

@Composable
fun Load.text(): String = when (this) {
    is Load.Weighted -> kilogramsText(weightKg)
    is Load.Bodyweight ->
        if (addedKg > 0) stringResource(R.string.bodyweight_plus, kilogramsText(addedKg))
        else stringResource(R.string.bodyweight)
}

/** For example "60 kg × 8, 8, 7 · 65 kg × 5". */
@Composable
fun List<WorkoutSet>.shortText(): String =
    groupedByLoad()
        .map { stringResource(R.string.set_group, it.load.text(), it.reps.joinToString()) }
        .joinToString(" · ")
