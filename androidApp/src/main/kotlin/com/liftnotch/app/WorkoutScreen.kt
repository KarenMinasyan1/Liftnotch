package com.liftnotch.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

private enum class Confirmation { Finish, Discard }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutScreen(
    viewModel: WorkoutViewModel,
    workout: SavedWorkout,
    history: List<SavedWorkout>,
    snackbarHost: @Composable () -> Unit,
) {
    val exercises = remember(workout, history) { workout.summary(history).exercises }
    var confirmation by rememberSaveable { mutableStateOf<Confirmation?>(null) }

    val listState = rememberLazyListState()
    val haptics = LocalHapticFeedback.current
    var setCount by remember { mutableIntStateOf(workout.sets.size) }
    LaunchedEffect(workout.sets.size) {
        val wasSetAdded = workout.sets.size > setCount
        setCount = workout.sets.size
        if (wasSetAdded) {
            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
            val exercise = workout.sets.last().exercise
            listState.animateScrollToItem(exercises.indexOfFirst { it.exercise == exercise })
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.workout), fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = { confirmation = Confirmation.Discard }) {
                        Icon(painterResource(R.drawable.ic_delete), stringResource(R.string.discard))
                    }
                    TextButton(onClick = { confirmation = Confirmation.Finish }, enabled = workout.sets.isNotEmpty()) {
                        Text(stringResource(R.string.finish), style = MaterialTheme.typography.titleMedium)
                    }
                },
            )
        },
        bottomBar = { SetComposer(viewModel, workout, history) },
        snackbarHost = snackbarHost,
    ) { padding ->
        LazyColumn(
            state = listState,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            modifier = Modifier.fillMaxSize().padding(padding),
        ) {
            if (exercises.isEmpty()) item { NoSets() }
            items(exercises, key = { it.exercise.name }) { item ->
                ExerciseCard(item, onRemoveSet = { index -> viewModel.removeSet(item.exercise, index) })
            }
        }
    }

    when (confirmation) {
        Confirmation.Finish -> ConfirmDialog(
            title = stringResource(R.string.finish_title),
            text = null,
            confirmText = stringResource(R.string.finish_workout),
            onConfirm = viewModel::finish,
            onDismiss = { confirmation = null },
        )
        Confirmation.Discard -> ConfirmDialog(
            title = stringResource(R.string.discard_title),
            text = stringResource(R.string.discard_text),
            confirmText = stringResource(R.string.discard_workout),
            onConfirm = viewModel::discard,
            onDismiss = { confirmation = null },
        )
        null -> {}
    }
}

@Composable
private fun NoSets() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 48.dp),
    ) {
        Text(stringResource(R.string.no_sets_title), style = MaterialTheme.typography.titleLarge)
        Text(
            stringResource(R.string.no_sets_text),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/** One exercise with all its sets. */
@Composable
private fun ExerciseCard(item: ExerciseSummary, onRemoveSet: (Int) -> Unit) {
    var setToRemove by rememberSaveable { mutableStateOf<Int?>(null) }

    SectionCard(Modifier.contentWidth()) {
        Text(item.exercise.name, style = MaterialTheme.typography.titleMedium)
        item.sets.forEachIndexed { index, set ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(28.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                ) {
                    Text(
                        "${index + 1}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                Text(set.load.text(), Modifier.weight(1f))
                Text(
                    pluralStringResource(R.plurals.reps, set.reps, set.reps),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                IconButton(onClick = { setToRemove = index }) {
                    Icon(
                        painterResource(R.drawable.ic_close),
                        stringResource(R.string.remove_set_number, index + 1),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }

    setToRemove?.let { index ->
        val set = item.sets.getOrNull(index) ?: return@let
        ConfirmDialog(
            title = stringResource(R.string.remove_set_title),
            text = stringResource(R.string.remove_set_text, item.exercise.name, set.load.text(), set.reps),
            confirmText = stringResource(R.string.remove_set),
            onConfirm = { onRemoveSet(index) },
            onDismiss = { setToRemove = null },
        )
    }
}
