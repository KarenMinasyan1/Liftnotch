package com.liftnotch.app

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch

@Composable
fun App(viewModel: WorkoutViewModel = viewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val loadedHistory by viewModel.history.collectAsStateWithLifecycle()

    val healthAvailability by viewModel.healthAvailability.collectAsStateWithLifecycle()
    LifecycleResumeEffect(Unit) {
        viewModel.onResume()
        onPauseOrDispose {}
    }

    val scope = rememberCoroutineScope()
    val healthPermission = rememberLauncherForActivityResult(
        PermissionController.createRequestPermissionResultContract()
    ) {
        // The workout works without health data, so it starts whatever the answer was
        viewModel.start()
    }
    val start: () -> Unit = {
        scope.launch {
            if (viewModel.needsHealthPermission()) healthPermission.launch(HealthConnectStore.permissions)
            else viewModel.start()
        }
    }

    val snackbar = remember { SnackbarHostState() }
    val snackbarHost = @Composable { SnackbarHost(snackbar) }
    viewModel.errorMessage.collectAsStateWithLifecycle().value?.let { errorMessage ->
        val text = stringResource(errorMessage)
        LaunchedEffect(errorMessage) {
            snackbar.showSnackbar(text)
            viewModel.errorShown()
        }
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        // Loading takes a moment. Showing the welcome screen until then would make it flash by.
        val history = loadedHistory ?: return@Surface

        AnimatedContent(state, contentKey = { it::class }, label = "screen") { state ->
            when (state) {
                WorkoutState.Idle -> HomeScreen(history, healthAvailability, onStart = start, snackbarHost)
                is WorkoutState.InProgress -> WorkoutScreen(viewModel, state.workout, history, snackbarHost)
                is WorkoutState.Finished -> SummaryScreen(
                    workout = state.workout,
                    history = history,
                    healthAvailability = healthAvailability,
                    onDone = viewModel::closeSummary,
                )
            }
        }
    }
}
