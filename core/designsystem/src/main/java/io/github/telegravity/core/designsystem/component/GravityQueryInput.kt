package io.github.telegravity.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.telegravity.core.designsystem.theme.GravityColors
import kotlinx.coroutines.flow.drop

/** A query stays in the ViewModel across detail navigation. The IME opens on OK or a touch. */
@Composable
fun GravityQueryInput(
    query: String,
    label: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null
) {
    val field = remember { TextFieldState(initialText = query) }
    val onChange by rememberUpdatedState(onQueryChange)
    val keyboard = LocalSoftwareKeyboardController.current
    var editing by remember { mutableStateOf(false) }

    LaunchedEffect(field) {
        snapshotFlow { field.text.toString() }.drop(1).collect { onChange(it) }
    }
    LaunchedEffect(query) {
        if (query.isEmpty() && field.text.isNotEmpty()) {
            field.edit { replace(0, length, "") }
        }
    }

    BasicTextField(
        state = field,
        lineLimits = TextFieldLineLimits.SingleLine,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search, showKeyboardOnFocus = editing),
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = GravityColors.TextPrimary),
        cursorBrush = SolidColor(GravityColors.Accent),
        modifier = modifier
            .onFocusChanged { if (!it.isFocused) editing = false }
            .onPreviewKeyEvent { event ->
                val activate = event.key == Key.DirectionCenter || event.key == Key.Enter
                if (activate && event.type == KeyEventType.KeyDown) {
                    if (editing) keyboard?.show()
                    editing = true
                }
                activate
            }
            .semantics { contentDescription = label },
        decorator = { input ->
            Box {
                if (placeholder != null && field.text.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyLarge,
                        color = GravityColors.TextSecondary
                    )
                }
                input()
            }
        }
    )
}
