package com.liftnotch.app

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** The panel at the bottom of a workout: rest timer, exercise, weight, reps and the Log button. */
@Composable
fun SetComposer(viewModel: WorkoutViewModel, workout: SavedWorkout, history: List<SavedWorkout>) {
    val locale = currentLocale
    val focusManager = LocalFocusManager.current
    val restSeconds by viewModel.restSeconds.collectAsStateWithLifecycle()

    var exercise by rememberSaveable(stateSaver = ExerciseSaver) {
        mutableStateOf(workout.sets.lastOrNull()?.exercise ?: ExerciseCatalog.exercises.first())
    }
    val firstSuggestion = workout.suggestedSet(exercise, history)
    val weightText = rememberTextFieldState(firstSuggestion.weightKg.toInputText(locale))
    val repsText = rememberTextFieldState(firstSuggestion.reps.toString())
    var isChoosingExercise by rememberSaveable { mutableStateOf(false) }

    val weightKg = weightText.text.toString().toWeightOrNull()
    val reps = repsText.text.toString().toIntOrNull()

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        shadowElevation = 12.dp,
    ) {
        Box(Modifier.fillMaxWidth().navigationBarsPadding().imePadding(), contentAlignment = Alignment.TopCenter) {
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.contentWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            ) {
                AnimatedVisibility(restSeconds > 0) {
                    RestBanner(restSeconds, onSkip = viewModel::skipRest)
                }
                ChosenExercise(
                    exercise = exercise,
                    lastTime = workout.lastTime(exercise, history),
                    onChange = { isChoosingExercise = true },
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    NumberField(
                        title = stringResource(if (exercise.isBodyweight) R.string.added_weight_kg else R.string.weight_kg),
                        state = weightText,
                        keyboardType = KeyboardType.Decimal,
                        canDecrease = (weightKg ?: 0.0) > 0,
                        onStep = { direction ->
                            val newWeight = (weightKg ?: 0.0) + direction * WEIGHT_STEP_KG
                            weightText.setTextAndPlaceCursorAtEnd(newWeight.coerceAtLeast(0.0).toInputText(locale))
                        },
                        modifier = Modifier.weight(1f),
                    )
                    NumberField(
                        title = stringResource(R.string.reps_label),
                        state = repsText,
                        keyboardType = KeyboardType.Number,
                        canDecrease = (reps ?: 1) > 1,
                        onStep = { direction ->
                            repsText.setTextAndPlaceCursorAtEnd("${((reps ?: 1) + direction).coerceAtLeast(1)}")
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
                PrimaryButton(
                    text = stringResource(R.string.log_set),
                    enabled = weightKg != null && reps != null,
                    onClick = {
                        if (weightKg != null && reps != null && viewModel.logSet(exercise, weightKg, reps)) {
                            focusManager.clearFocus()
                        }
                    },
                )
            }
        }
    }

    if (isChoosingExercise) {
        ExercisePicker(
            viewModel = viewModel,
            selected = exercise,
            onSelect = { newExercise ->
                exercise = newExercise
                val suggestion = workout.suggestedSet(newExercise, history)
                weightText.setTextAndPlaceCursorAtEnd(suggestion.weightKg.toInputText(locale))
                repsText.setTextAndPlaceCursorAtEnd("${suggestion.reps}")
                isChoosingExercise = false
            },
            onDismiss = { isChoosingExercise = false },
        )
    }
}

private const val WEIGHT_STEP_KG = 2.5

private val ExerciseSaver: Saver<Exercise, Any> = listSaver(
    save = { listOf(it.name, it.isBodyweight) },
    restore = { Exercise(it[0] as String, it[1] as Boolean) },
)

@Composable
private fun ChosenExercise(exercise: Exercise, lastTime: List<WorkoutSet>, onChange: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onChange)
            .padding(vertical = 4.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(exercise.name, style = MaterialTheme.typography.titleMedium)
            if (lastTime.isNotEmpty()) {
                Text(
                    stringResource(R.string.last_time, lastTime.shortText()),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Text(
            stringResource(R.string.change),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        Icon(
            painterResource(R.drawable.ic_unfold_more),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 4.dp).size(18.dp),
        )
    }
}

@Composable
private fun RestBanner(secondsLeft: Int, onSkip: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shape = RoundedCornerShape(16.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            CircularProgressIndicator(
                progress = { secondsLeft / REST_SECONDS.toFloat() },
                strokeWidth = 5.dp,
                trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                modifier = Modifier.size(36.dp).clearAndSetSemantics {},
            )
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.rest), style = MaterialTheme.typography.labelMedium)
                Text(
                    "%d:%02d".format(currentLocale, secondsLeft / 60, secondsLeft % 60),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
            FilledTonalButton(onClick = onSkip) { Text(stringResource(R.string.skip)) }
        }
    }
}
