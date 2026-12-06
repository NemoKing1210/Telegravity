package io.github.telegravity.feature.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.telegravity.core.designsystem.component.GravityCard
import io.github.telegravity.core.designsystem.component.GravitySelect
import io.github.telegravity.core.designsystem.component.GravitySelectOption
import io.github.telegravity.core.designsystem.component.GravityThemePreview
import io.github.telegravity.core.designsystem.theme.GravityAccent
import io.github.telegravity.core.designsystem.theme.GravityColors
import io.github.telegravity.core.designsystem.theme.GravityShapes
import io.github.telegravity.core.designsystem.theme.GravitySpacing
import io.github.telegravity.core.designsystem.theme.GravityThemeStyle
import io.github.telegravity.core.model.AccentColor
import io.github.telegravity.core.model.AppAppearance
import io.github.telegravity.core.model.AppearanceChange
import io.github.telegravity.core.model.InterfaceScale
import io.github.telegravity.core.model.ThemeMode

internal const val APPEARANCE_FIRST_OPTION = "settings_theme_select"

@Composable
internal fun AppearanceSection(
    appearance: AppAppearance,
    firstFocus: FocusRequester,
    focusedOption: String,
    onOptionFocused: (String) -> Unit,
    onChange: (AppearanceChange) -> Unit
) {
    fun focusTarget(tag: String): Modifier = Modifier
        .then(if (tag == focusedOption) Modifier.focusRequester(firstFocus) else Modifier)
        .onFocusChanged { state -> if (state.isFocused) onOptionFocused(tag) }
        .testTag(tag)

    Column(verticalArrangement = Arrangement.spacedBy(GravitySpacing.sm)) {
        GravitySelect(
            label = stringResource(R.string.settings_appearance_theme),
            selectedValue = appearance.theme,
            options = ThemeMode.entries.map { theme ->
                GravitySelectOption(theme, stringResource(theme.labelRes), "settings_theme_${theme.name.lowercase()}")
            },
            onSelect = { onChange(AppearanceChange.SelectTheme(it)) },
            modifier = focusTarget(APPEARANCE_FIRST_OPTION),
            optionVisual = { theme ->
                GravityThemePreview(
                    theme.toGravityThemeStyle(),
                    Modifier.width(72.dp).testTag("settings_theme_${theme.name.lowercase()}_preview")
                )
            }
        )
        GravitySelect(
            label = stringResource(R.string.settings_appearance_accent),
            selectedValue = appearance.accent,
            options = AccentColor.entries.map { accent ->
                GravitySelectOption(
                    accent,
                    stringResource(accent.labelRes),
                    "settings_accent_${accent.name.lowercase()}"
                )
            },
            onSelect = { onChange(AppearanceChange.SelectAccent(it)) },
            modifier = focusTarget("settings_accent_select"),
            optionVisual = { accent -> AccentSwatch(accent) }
        )
        GravitySelect(
            label = stringResource(R.string.settings_appearance_scale),
            selectedValue = appearance.scale,
            options = InterfaceScale.entries.map { scale ->
                GravitySelectOption(
                    scale,
                    stringResource(R.string.settings_scale_percent, scale.percent),
                    "settings_scale_${scale.name.lowercase()}"
                )
            },
            onSelect = { onChange(AppearanceChange.SelectScale(it)) },
            modifier = focusTarget("settings_scale_select")
        )
        GravitySelect(
            label = stringResource(R.string.settings_appearance_focus_animation),
            selectedValue = appearance.focusAnimation,
            options = listOf(
                GravitySelectOption(
                    true,
                    stringResource(R.string.settings_appearance_focus_on),
                    "settings_focus_animation_on"
                ),
                GravitySelectOption(
                    false,
                    stringResource(R.string.settings_appearance_focus_off),
                    "settings_focus_animation_off"
                )
            ),
            onSelect = { onChange(AppearanceChange.SetFocusAnimation(it)) },
            modifier = focusTarget("settings_focus_animation_select")
        )
        GravityCard(
            onClick = { onChange(AppearanceChange.Reset) },
            modifier = focusTarget("settings_appearance_reset")
        ) {
            Text(
                text = stringResource(R.string.settings_appearance_reset),
                style = MaterialTheme.typography.bodyLarge,
                color = GravityColors.TextPrimary
            )
        }
    }
}

@Composable
private fun AccentSwatch(accent: AccentColor) {
    Box(
        Modifier.size(20.dp)
            .background(accent.toGravityAccent().color, GravityShapes.pill)
            .border(1.dp, GravityColors.TextSecondary, GravityShapes.pill)
    )
}

private val ThemeMode.labelRes: Int
    @StringRes get() = when (this) {
        ThemeMode.DARK -> R.string.settings_theme_cinema
        ThemeMode.BLACK -> R.string.settings_theme_black
        ThemeMode.SLATE -> R.string.settings_theme_slate
    }

private val AccentColor.labelRes: Int
    @StringRes get() = when (this) {
        AccentColor.BLUE -> R.string.settings_accent_blue
        AccentColor.VIOLET -> R.string.settings_accent_violet
        AccentColor.MINT -> R.string.settings_accent_mint
        AccentColor.AMBER -> R.string.settings_accent_amber
        AccentColor.ROSE -> R.string.settings_accent_rose
    }

fun AccentColor.toGravityAccent(): GravityAccent = when (this) {
    AccentColor.BLUE -> GravityAccent.BLUE
    AccentColor.VIOLET -> GravityAccent.VIOLET
    AccentColor.MINT -> GravityAccent.MINT
    AccentColor.AMBER -> GravityAccent.AMBER
    AccentColor.ROSE -> GravityAccent.ROSE
}

fun ThemeMode.toGravityThemeStyle(): GravityThemeStyle = when (this) {
    ThemeMode.DARK -> GravityThemeStyle.CINEMA
    ThemeMode.BLACK -> GravityThemeStyle.BLACK
    ThemeMode.SLATE -> GravityThemeStyle.SLATE
}
