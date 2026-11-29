package io.github.telegravity.core.designsystem.component

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.telegravity.core.designsystem.theme.GravityColors
import io.github.telegravity.core.designsystem.theme.GravitySpacing

/**
 * D-pad and TV-IME friendly labelled field. The label stays visible while editing, the focus
 * ring comes from [GravityFocusSurface], and the hint is only shown while the field is empty so
 * it never looks like a value. Credentials are masked by the caller.
 */
@Composable
fun GravityTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    hint: String? = null,
    supportingText: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    password: Boolean = false,
    enabled: Boolean = true,
    focusRequester: FocusRequester? = null
) {
    var focused by remember { mutableStateOf(false) }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val focusModifier = if (focusRequester != null) {
        Modifier.focusRequester(focusRequester)
    } else {
        Modifier
    }
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (enabled) GravityColors.TextSecondary else GravityColors.TextDisabled
        )
        Spacer(Modifier.height(GravitySpacing.xs))
        GravityFocusSurface(
            focused = focused && enabled,
            pressed = pressed && enabled,
            background = GravityColors.SurfaceElevated,
            shape = RoundedCornerShape(GravitySpacing.sm),
            modifier = Modifier.fillMaxWidth()
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                enabled = enabled,
                interactionSource = interaction,
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = if (enabled) GravityColors.TextPrimary else GravityColors.TextDisabled
                ),
                cursorBrush = SolidColor(GravityColors.Accent),
                visualTransformation = if (password) {
                    PasswordVisualTransformation()
                } else {
                    VisualTransformation.None
                },
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                modifier = Modifier
                    .fillMaxWidth()
                    .then(focusModifier)
                    .semantics { contentDescription = label }
                    .onFocusChanged { focused = it.isFocused }
                    .padding(horizontal = GravitySpacing.md, vertical = GravitySpacing.sm)
            )
        }
        val helper = supportingText ?: hint?.takeIf { value.isEmpty() }
        helper?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodySmall,
                color = GravityColors.TextSecondary
            )
        }
    }
}
