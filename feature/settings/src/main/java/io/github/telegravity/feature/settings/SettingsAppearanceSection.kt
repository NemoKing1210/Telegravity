package io.github.telegravity.feature.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.telegravity.core.designsystem.R as DsR
import io.github.telegravity.core.designsystem.component.GravityCard
import io.github.telegravity.core.designsystem.theme.GravityAccent
import io.github.telegravity.core.designsystem.theme.GravityColors
import io.github.telegravity.core.designsystem.theme.GravityDimens
import io.github.telegravity.core.designsystem.theme.GravitySpacing
import io.github.telegravity.core.model.AccentColor
import io.github.telegravity.core.model.AppAppearance
import io.github.telegravity.core.model.AppearanceChange
import io.github.telegravity.core.model.InterfaceScale
import io.github.telegravity.core.model.ThemeMode

internal const val APPEARANCE_FIRST_OPTION = "settings_theme_dark"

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

    AppearanceChoices(R.string.settings_appearance_theme) {
        ThemeMode.entries.forEach { theme ->
            AppearanceOption(
                label = stringResource(theme.labelRes),
                selected = appearance.theme == theme,
                modifier = focusTarget("settings_theme_${theme.name.lowercase()}"),
                onClick = { onChange(AppearanceChange.SelectTheme(theme)) }
            )
        }
    }

    AppearanceChoices(R.string.settings_appearance_accent) {
        AccentColor.entries.forEach { accent ->
            AppearanceOption(
                label = stringResource(accent.labelRes),
                selected = appearance.accent == accent,
                modifier = focusTarget("settings_accent_${accent.name.lowercase()}"),
                swatch = accent.toGravityAccent().color,
                onClick = { onChange(AppearanceChange.SelectAccent(accent)) }
            )
        }
    }

    AppearanceChoices(R.string.settings_appearance_scale) {
        InterfaceScale.entries.forEach { scale ->
            AppearanceOption(
                label = stringResource(R.string.settings_scale_percent, scale.percent),
                selected = appearance.scale == scale,
                modifier = focusTarget("settings_scale_${scale.name.lowercase()}"),
                onClick = { onChange(AppearanceChange.SelectScale(scale)) }
            )
        }
    }

    AppearanceChoices(R.string.settings_appearance_focus_animation) {
        AppearanceOption(
            label = stringResource(R.string.settings_appearance_focus_on),
            selected = appearance.focusAnimation,
            modifier = focusTarget("settings_focus_animation_on"),
            onClick = { onChange(AppearanceChange.SetFocusAnimation(true)) }
        )
        AppearanceOption(
            label = stringResource(R.string.settings_appearance_focus_off),
            selected = !appearance.focusAnimation,
            modifier = focusTarget("settings_focus_animation_off"),
            onClick = { onChange(AppearanceChange.SetFocusAnimation(false)) }
        )
    }

    GravityCard(
        onClick = { onChange(AppearanceChange.Reset) },
        modifier = focusTarget("settings_appearance_reset")
            .padding(top = GravitySpacing.lg, bottom = GravitySpacing.md)
    ) {
        Text(
            text = stringResource(R.string.settings_appearance_reset),
            style = MaterialTheme.typography.bodyLarge,
            color = GravityColors.TextPrimary
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppearanceChoices(@StringRes title: Int, options: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .padding(top = GravitySpacing.sm, bottom = GravitySpacing.sm)
            .fillMaxWidth()
            .background(GravityColors.Surface, RoundedCornerShape(GravityDimens.cardCorner))
            .padding(GravitySpacing.md),
        verticalArrangement = Arrangement.spacedBy(GravitySpacing.sm)
    ) {
        Text(
            text = stringResource(title),
            style = MaterialTheme.typography.titleMedium,
            color = GravityColors.TextSecondary
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(GravitySpacing.sm),
            verticalArrangement = Arrangement.spacedBy(GravitySpacing.sm)
        ) {
            options()
        }
    }
}

@Composable
private fun AppearanceOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    swatch: Color? = null
) {
    GravityCard(
        onClick = onClick,
        selected = selected,
        modifier = modifier.heightIn(min = GravityDimens.minFocusableTarget)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(GravitySpacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (swatch != null) {
                Box(
                    Modifier
                        .size(14.dp)
                        .background(swatch, CircleShape)
                        .border(1.dp, GravityColors.TextSecondary, CircleShape)
                )
            }
            Text(
                text = label,
                modifier = Modifier.weight(1f, fill = false),
                style = MaterialTheme.typography.bodyLarge,
                color = if (selected) GravityColors.Accent else GravityColors.TextPrimary
            )
            Box(Modifier.size(16.dp)) {
                if (selected) {
                    Icon(
                        painter = painterResource(DsR.drawable.gravity_ic_check),
                        contentDescription = null,
                        tint = GravityColors.Accent
                    )
                }
            }
        }
    }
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
