package com.liftnotch.app

import androidx.annotation.DrawableRes
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.selectAll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** A number with large − and + buttons. Tapping the number itself allows typing it. */
@Composable
fun NumberField(
    title: String,
    state: TextFieldState,
    keyboardType: KeyboardType,
    canDecrease: Boolean,
    /** Gets 1 or -1. */
    onStep: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier,
    ) {
        Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Surface(color = MaterialTheme.colorScheme.surfaceContainerHighest, shape = RoundedCornerShape(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                StepButton(R.drawable.ic_remove, stringResource(R.string.decrease, title), canDecrease) { onStep(-1) }
                NumberInput(title, state, keyboardType, Modifier.weight(1f))
                StepButton(R.drawable.ic_add, stringResource(R.string.increase, title)) { onStep(1) }
            }
        }
    }
}

@Composable
private fun NumberInput(title: String, state: TextFieldState, keyboardType: KeyboardType, modifier: Modifier) {
    val focusManager = LocalFocusManager.current
    var isFocused by remember { mutableStateOf(false) }

    LaunchedEffect(isFocused) {
        // Select everything, so typing replaces the old number
        if (isFocused) state.edit { selectAll() }
    }

    BasicTextField(
        state = state,
        lineLimits = TextFieldLineLimits.SingleLine,
        textStyle = MaterialTheme.typography.titleLarge.copy(
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        ),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = ImeAction.Done),
        onKeyboardAction = { focusManager.clearFocus() },
        modifier = modifier
            .onFocusChanged { isFocused = it.isFocused }
            .semantics { contentDescription = title },
    )
}

/** Keeps stepping while it is held down. */
@Composable
private fun StepButton(@DrawableRes icon: Int, description: String, enabled: Boolean = true, onStep: () -> Unit) {
    val interactions = remember { MutableInteractionSource() }
    val isPressed by interactions.collectIsPressedAsState()
    val currentOnStep by rememberUpdatedState(onStep)
    var hasRepeated by remember { mutableStateOf(false) }

    LaunchedEffect(isPressed) {
        if (!isPressed) return@LaunchedEffect
        hasRepeated = false
        delay(HOLD_DELAY_MS)
        hasRepeated = true
        while (true) {
            currentOnStep()
            delay(REPEAT_DELAY_MS)
        }
    }

    IconButton(
        // Letting go after holding also counts as a click, which would be one step too many
        onClick = { if (!hasRepeated) onStep() else hasRepeated = false },
        enabled = enabled,
        interactionSource = interactions,
    ) {
        Icon(painterResource(icon), description)
    }
}

private const val HOLD_DELAY_MS = 500L
private const val REPEAT_DELAY_MS = 100L
