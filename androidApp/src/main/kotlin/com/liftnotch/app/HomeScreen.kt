package com.liftnotch.app

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** Past workouts, the details of the one that was tapped, and the button to start a new one. */
@Composable
fun HomeScreen(
    history: List<SavedWorkout>,
    healthAvailability: HealthAvailability,
    onStart: () -> Unit,
    snackbarHost: @Composable () -> Unit,
) {
    var openWorkoutId by rememberSaveable { mutableStateOf<Long?>(null) }
    val listState = rememberLazyListState()

    BackHandler(enabled = openWorkoutId != null) { openWorkoutId = null }

    AnimatedContent(history.firstOrNull { it.id == openWorkoutId }, contentKey = { it?.id }, label = "home") { workout ->
        if (workout == null) {
            WorkoutList(history, listState, onOpen = { openWorkoutId = it.id }, onStart, snackbarHost)
        } else {
            WorkoutDetailScreen(workout, history, healthAvailability, onBack = { openWorkoutId = null })
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WorkoutList(
    history: List<SavedWorkout>,
    listState: LazyListState,
    onOpen: (SavedWorkout) -> Unit,
    onStart: () -> Unit,
    snackbarHost: @Composable () -> Unit,
) {
    Scaffold(
        topBar = {
            if (history.isNotEmpty()) {
                TopAppBar(title = { Text(stringResource(R.string.workouts), fontWeight = FontWeight.Bold) })
            }
        },
        bottomBar = {
            Box(Modifier.fillMaxWidth().navigationBarsPadding(), contentAlignment = Alignment.Center) {
                PrimaryButton(
                    stringResource(R.string.start_workout),
                    onStart,
                    Modifier.contentWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                )
            }
        },
        snackbarHost = snackbarHost,
    ) { padding ->
        if (history.isEmpty()) {
            Welcome(Modifier.padding(padding))
        } else {
            LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                modifier = Modifier.fillMaxSize().padding(padding),
            ) {
                items(history, key = { it.id }) { workout ->
                    WorkoutRow(workout, onClick = { onOpen(workout) })
                }
            }
        }
    }
}

/** The same as ic_launcher_background.xml, which Compose can't draw. */
private val IconGradient = Brush.verticalGradient(listOf(Color(0xFFF2611A), Color(0xFFCC3305)))

@Composable
private fun Welcome(modifier: Modifier = Modifier) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
    ) {
        Box(Modifier.size(128.dp).clip(RoundedCornerShape(36.dp)).background(IconGradient)) {
            // Launcher icons have a wide empty border
            Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.fillMaxSize().scale(1.4f))
        }
        Spacer(Modifier.height(36.dp))
        Text(
            stringResource(R.string.welcome_title),
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            stringResource(R.string.welcome_text),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun WorkoutRow(workout: SavedWorkout, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.contentWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                Text(workout.dateText(), style = MaterialTheme.typography.titleMedium)
                Text(
                    workout.sets.map { it.exercise.name }.distinct().joinToString(),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    stringResource(
                        R.string.duration_and_sets,
                        workout.durationText(),
                        pluralStringResource(R.plurals.sets, workout.sets.size, workout.sets.size),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
