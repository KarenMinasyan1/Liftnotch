package com.liftnotch.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.absoluteValue
import kotlin.math.round

/** Shown right after finishing a workout. */
@Composable
fun SummaryScreen(
    workout: SavedWorkout,
    history: List<SavedWorkout>,
    healthAvailability: HealthAvailability,
    onDone: () -> Unit,
) {
    BackHandler(onBack = onDone)

    Scaffold(
        bottomBar = {
            Box(Modifier.fillMaxWidth().navigationBarsPadding(), contentAlignment = Alignment.Center) {
                PrimaryButton(
                    stringResource(R.string.done),
                    onDone,
                    Modifier.contentWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                )
            }
        },
    ) { padding ->
        ResultsColumn(workout, history, healthAvailability, Modifier.padding(padding)) {
            Spacer(Modifier.height(24.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(64.dp).background(MaterialTheme.colorScheme.primary, CircleShape),
            ) {
                Icon(
                    painterResource(R.drawable.ic_check),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(36.dp),
                )
            }
            Text(
                stringResource(R.string.workout_complete),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(workout.dateText(), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))
        }
    }
}

/** A finished workout from the history. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutDetailScreen(
    workout: SavedWorkout,
    history: List<SavedWorkout>,
    healthAvailability: HealthAvailability,
    onBack: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(workout.dateText()) },
                navigationIcon = {
                    IconButton(onBack) { Icon(painterResource(R.drawable.ic_arrow_back), stringResource(R.string.back)) }
                },
            )
        },
    ) { padding ->
        ResultsColumn(workout, history, healthAvailability, Modifier.padding(padding))
    }
}

/** The numbers of a finished workout, compared with last time. */
@Composable
private fun ResultsColumn(
    workout: SavedWorkout,
    history: List<SavedWorkout>,
    healthAvailability: HealthAvailability,
    modifier: Modifier,
    header: @Composable () -> Unit = {},
) {
    val summary = remember(workout, history) { workout.summary(history) }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        header()
        SectionCard(Modifier.contentWidth()) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Stat(stringResource(R.string.duration), workout.durationText(), Modifier.weight(1f))
                Stat(stringResource(R.string.sets_label), "${workout.sets.size}", Modifier.weight(1f))
                Stat(
                    stringResource(R.string.volume),
                    summary.totalVolumeKg?.let { kilogramsText(it) } ?: stringResource(R.string.unknown),
                    Modifier.weight(1f),
                )
            }
        }
        summary.exercises.forEach { ExerciseResults(it, healthAvailability) }
        HealthStatus(
            // The history is updated when the export finishes, while the workout itself stays as it was
            isExported = history.firstOrNull { it.id == workout.id }?.isExported ?: workout.isExported,
            availability = healthAvailability,
        )
    }
}

@Composable
private fun ExerciseResults(item: ExerciseSummary, healthAvailability: HealthAvailability) {
    SectionCard(Modifier.contentWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(item.exercise.name, style = MaterialTheme.typography.titleMedium)
                Text(item.sets.shortText(), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            when (val records = item.records) {
                null -> Text(
                    stringResource(
                        if (healthAvailability == HealthAvailability.Available) R.string.body_weight_not_found
                        else R.string.body_weight_unknown
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                else -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Stat(stringResource(R.string.heaviest), kilogramsText(records.heaviestLoadKg), Modifier.weight(1f))
                    // An estimate, so decimals would look more exact than it is
                    Stat(
                        stringResource(R.string.could_lift_once),
                        stringResource(R.string.about, kilogramsText(round(records.bestOneRepMaxKg))),
                        Modifier.weight(1f),
                    )
                }
            }
            item.volumeChangeKg?.let { VolumeChange(it) }
        }
    }
}

/** Whether the workout is in Health Connect, and what to do if it isn't. Hidden on phones without Health Connect. */
@Composable
private fun HealthStatus(isExported: Boolean, availability: HealthAvailability) {
    val context = LocalContext.current
    val healthStore = (context.applicationContext as LiftnotchApplication).healthStore

    when {
        isExported -> HealthStatusRow(stringResource(R.string.in_health_connect), showIcon = true)
        availability == HealthAvailability.Available -> HealthStatusRow(stringResource(R.string.not_in_health_connect)) {
            TextButton(onClick = { context.startActivity(healthStore.settingsIntent()) }) {
                Text(stringResource(R.string.health_connect_settings))
            }
        }
        availability == HealthAvailability.NeedsUpdate ->
            HealthStatusRow(stringResource(R.string.health_connect_needs_update)) {
                TextButton(onClick = { context.startActivity(healthStore.updateIntent()) }) {
                    Text(stringResource(R.string.health_connect_update))
                }
            }
    }
}

@Composable
private fun HealthStatusRow(text: String, showIcon: Boolean = false, action: @Composable () -> Unit = {}) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.heightIn(min = 48.dp),
    ) {
        val color = MaterialTheme.colorScheme.onSurfaceVariant
        if (showIcon) Icon(painterResource(R.drawable.ic_favorite), null, Modifier.size(18.dp), color)
        Text(text, style = MaterialTheme.typography.bodyMedium, color = color)
        action()
    }
}

@Composable
private fun VolumeChange(changeKg: Double) {
    val amount = kilogramsText(changeKg.absoluteValue)
    val (icon, text) = when {
        changeKg > 0 -> R.drawable.ic_trending_up to stringResource(R.string.more_volume, amount)
        changeKg < 0 -> R.drawable.ic_trending_down to stringResource(R.string.less_volume, amount)
        else -> R.drawable.ic_trending_flat to stringResource(R.string.same_volume)
    }
    val color = if (changeKg > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant

    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(painterResource(icon), contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}
