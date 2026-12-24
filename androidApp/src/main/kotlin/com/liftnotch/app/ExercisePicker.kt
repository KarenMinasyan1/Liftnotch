package com.liftnotch.app

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** A full-screen list of exercises, with a form to add one. */
@Composable
fun ExercisePicker(
    viewModel: WorkoutViewModel,
    selected: Exercise,
    onSelect: (Exercise) -> Unit,
    onDismiss: () -> Unit,
) {
    val exercises by viewModel.exercises.collectAsStateWithLifecycle()
    var search by rememberSaveable { mutableStateOf("") }
    /** The name to start the form with. Null while the list is shown. */
    var newName by rememberSaveable { mutableStateOf<String?>(null) }

    Dialog(onDismiss, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        MatchStatusBarToTheme()
        BackHandler(enabled = newName != null) { newName = null }

        when (val name = newName) {
            null -> ExerciseList(
                exercises = exercises,
                selected = selected,
                search = search,
                onSearchChange = { search = it },
                onSelect = onSelect,
                onAdd = { newName = it },
                onDismiss = onDismiss,
            )
            else -> NewExercise(
                initialName = name,
                addExercise = viewModel::addExercise,
                onAdded = onSelect,
                onBack = { newName = null },
            )
        }
    }
}

/** A dialog has its own window, which doesn't take this over from the activity. */
@Composable
private fun MatchStatusBarToTheme() {
    val view = LocalView.current
    val isDark = isSystemInDarkTheme()
    SideEffect {
        val window = (view.parent as? DialogWindowProvider)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !isDark
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExerciseList(
    exercises: List<Exercise>,
    selected: Exercise,
    search: String,
    onSearchChange: (String) -> Unit,
    onSelect: (Exercise) -> Unit,
    onAdd: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val matches = exercises.filter { it.name.contains(search.trim(), ignoreCase = true) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.exercises)) },
                navigationIcon = {
                    IconButton(onDismiss) { Icon(painterResource(R.drawable.ic_close), stringResource(R.string.cancel)) }
                },
                actions = {
                    IconButton(onClick = { onAdd("") }) {
                        Icon(painterResource(R.drawable.ic_add), stringResource(R.string.add_exercise))
                    }
                },
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding).imePadding(), contentAlignment = Alignment.TopCenter) {
            Column(Modifier.contentWidth()) {
                OutlinedTextField(
                    value = search,
                    onValueChange = onSearchChange,
                    placeholder = { Text(stringResource(R.string.search_exercises)) },
                    leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                )
                if (matches.isEmpty()) {
                    NoMatch(search.trim(), onAdd)
                } else {
                    LazyColumn(Modifier.fillMaxWidth()) {
                        section(R.string.weights, matches.filter { !it.isBodyweight }, selected, onSelect)
                        section(R.string.bodyweight, matches.filter { it.isBodyweight }, selected, onSelect)
                    }
                }
            }
        }
    }
}

private fun LazyListScope.section(
    @StringRes title: Int,
    exercises: List<Exercise>,
    selected: Exercise,
    onSelect: (Exercise) -> Unit,
) {
    if (exercises.isEmpty()) return
    item(key = title) {
        Text(
            stringResource(title),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 24.dp, top = 16.dp, bottom = 4.dp),
        )
    }
    items(exercises, key = { it.name }) { exercise ->
        val isSelected = exercise == selected
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .selectable(isSelected, role = Role.RadioButton) { onSelect(exercise) }
                .heightIn(min = 56.dp)
                .padding(horizontal = 24.dp),
        ) {
            Text(exercise.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            if (isSelected) {
                Icon(painterResource(R.drawable.ic_check), null, tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun NoMatch(search: String, onAdd: (String) -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxWidth().padding(24.dp),
    ) {
        Text(stringResource(R.string.no_exercise_found), style = MaterialTheme.typography.titleMedium)
        FilledTonalButton(onClick = { onAdd(search) }) {
            Text(stringResource(R.string.add_exercise_named, search))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NewExercise(
    initialName: String,
    addExercise: (name: String, isBodyweight: Boolean) -> AddExerciseResult,
    onAdded: (Exercise) -> Unit,
    onBack: () -> Unit,
) {
    val name = rememberTextFieldState(initialName)
    var isBodyweight by rememberSaveable { mutableStateOf(false) }
    var problem by remember { mutableStateOf<AddExerciseResult?>(null) }
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    LaunchedEffect(name.text) { problem = null }

    val add = {
        when (val result = addExercise(name.text.toString(), isBodyweight)) {
            is AddExerciseResult.Added -> onAdded(result.exercise)
            else -> problem = result
        }
    }
    val errorText = when (val result = problem) {
        AddExerciseResult.MissingName -> stringResource(R.string.error_missing_name)
        AddExerciseResult.NotSaved -> stringResource(R.string.error_exercise_not_saved)
        is AddExerciseResult.AlreadyExists -> stringResource(R.string.error_exercise_exists, result.exercise.name)
        is AddExerciseResult.Added, null -> null
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.new_exercise)) },
                navigationIcon = {
                    IconButton(onBack) { Icon(painterResource(R.drawable.ic_arrow_back), stringResource(R.string.back)) }
                },
                actions = { TextButton(add) { Text(stringResource(R.string.add)) } },
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding).imePadding(), contentAlignment = Alignment.TopCenter) {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.contentWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            ) {
                OutlinedTextField(
                    state = name,
                    label = { Text(stringResource(R.string.exercise_name)) },
                    isError = errorText != null,
                    supportingText = errorText?.let { { Text(it) } },
                    lineLimits = TextFieldLineLimits.SingleLine,
                    keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                    onKeyboardAction = { add() },
                    modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.toggleable(isBodyweight, role = Role.Switch) { isBodyweight = it },
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.bodyweight_exercise), style = MaterialTheme.typography.bodyLarge)
                        Text(
                            stringResource(R.string.bodyweight_exercise_text),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(isBodyweight, onCheckedChange = null)
                }
            }
        }
    }
}
