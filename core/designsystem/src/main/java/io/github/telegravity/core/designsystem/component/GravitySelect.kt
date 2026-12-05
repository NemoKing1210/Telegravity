package io.github.telegravity.core.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.telegravity.core.designsystem.R
import io.github.telegravity.core.designsystem.theme.GravityColors
import io.github.telegravity.core.designsystem.theme.GravityDimens
import io.github.telegravity.core.designsystem.theme.GravitySpacing
import io.github.telegravity.core.designsystem.theme.LocalGravityFocusAnimation

/** Single-choice row with a modal list. Moving focus never applies a value. */
@Composable
fun <T> GravitySelect(
    label: String,
    selectedValue: T,
    options: List<GravitySelectOption<T>>,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    optionVisual: (@Composable (T) -> Unit)? = null
) {
    val selected = options.first { it.value == selectedValue }
    val launcher = remember { FocusRequester() }
    var open by remember { mutableStateOf(false) }
    var restoreFocus by remember { mutableStateOf(false) }
    val close = {
        restoreFocus = true
        open = false
    }

    SelectLauncher(label, selected.label, onClick = { open = true }, modifier.focusRequester(launcher))
    if (open) {
        SelectSheet(label, selected, options, optionVisual, close) { choice ->
            close()
            if (choice.value != selectedValue) onSelect(choice.value)
        }
    }
    LaunchedEffect(open) {
        if (!open && restoreFocus) {
            withFrameNanos { }
            launcher.requestFocus()
            restoreFocus = false
        }
    }
}

@Composable
private fun SelectLauncher(label: String, value: String, onClick: () -> Unit, modifier: Modifier) {
    GravityCard(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().semantics { role = Role.Button },
        outline = GravityColors.Divider
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(GravitySpacing.sm)
        ) {
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelLarge, color = GravityColors.TextSecondary)
                Text(value, style = MaterialTheme.typography.bodyLarge, color = GravityColors.TextPrimary)
            }
            Icon(
                painterResource(R.drawable.gravity_ic_chevron),
                contentDescription = null,
                modifier = Modifier.size(GravityDimens.iconSize).rotate(90f),
                tint = GravityColors.Accent
            )
        }
    }
}

@Composable
private fun <T> SelectSheet(
    label: String,
    selected: GravitySelectOption<T>,
    options: List<GravitySelectOption<T>>,
    optionVisual: (@Composable (T) -> Unit)?,
    onDismiss: () -> Unit,
    onSelect: (GravitySelectOption<T>) -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)
    ) {
        val selectedFocus = remember { FocusRequester() }
        val animate = LocalGravityFocusAnimation.current
        val reveal = remember { Animatable(if (animate) 1f else 0f) }
        LaunchedEffect(Unit) {
            withFrameNanos { }
            selectedFocus.requestFocus()
            if (animate) reveal.animateTo(0f, tween(GravityDimens.motionStandardMs))
        }
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = GravitySpacing.md, vertical = GravitySpacing.sm),
            contentAlignment = Alignment.BottomCenter
        ) {
            Column(
                modifier = Modifier.widthIn(max = 540.dp).fillMaxWidth()
                    .heightIn(max = maxHeight * 0.88f)
                    .testTag("gravity_select_sheet")
                    .graphicsLayer { translationY = reveal.value * size.height }
                    .background(GravityColors.Surface, sheetShape)
                    .border(1.dp, GravityColors.Divider, sheetShape)
                    .padding(GravitySpacing.md),
                verticalArrangement = Arrangement.spacedBy(GravitySpacing.xs)
            ) {
                SelectSheetHeader(label, onDismiss)
                Column(
                    modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())
                        .padding(vertical = GravitySpacing.xs),
                    verticalArrangement = Arrangement.spacedBy(GravitySpacing.xs)
                ) {
                    options.forEach { option ->
                        val active = option == selected
                        SelectSheetOption(
                            option,
                            selected = active,
                            onClick = { onSelect(option) },
                            modifier = if (active) Modifier.focusRequester(selectedFocus) else Modifier,
                            visual = optionVisual
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectSheetHeader(label: String, onDismiss: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(GravitySpacing.sm)
    ) {
        Text(
            label,
            modifier = Modifier.weight(1f).semantics { heading() },
            style = MaterialTheme.typography.headlineMedium,
            color = GravityColors.TextPrimary
        )
        GravityCard(
            onClick = onDismiss,
            background = Color.Transparent,
            contentPadding = PaddingValues(0.dp)
        ) {
            Box(Modifier.size(GravityDimens.minFocusableTarget), contentAlignment = Alignment.Center) {
                Icon(
                    painterResource(R.drawable.gravity_ic_clear),
                    contentDescription = stringResource(R.string.gravity_select_close),
                    tint = GravityColors.TextPrimary
                )
            }
        }
    }
}

@Composable
private fun <T> SelectSheetOption(
    option: GravitySelectOption<T>,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
    visual: (@Composable (T) -> Unit)?
) {
    GravityCard(
        onClick = onClick,
        selected = selected,
        background = Color.Transparent,
        modifier = modifier.fillMaxWidth().testTag(option.tag)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(GravitySpacing.sm)
        ) {
            visual?.invoke(option.value)
            Text(
                option.label,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge,
                color = if (selected) GravityColors.Accent else GravityColors.TextPrimary
            )
            Box(Modifier.size(GravityDimens.iconSize)) {
                if (selected) {
                    Icon(
                        painterResource(R.drawable.gravity_ic_check),
                        contentDescription = null,
                        tint = GravityColors.Accent
                    )
                }
            }
        }
    }
}

private val sheetShape = RoundedCornerShape(20.dp)
