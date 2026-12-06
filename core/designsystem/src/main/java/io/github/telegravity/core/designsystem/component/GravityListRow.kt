package io.github.telegravity.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.telegravity.core.designsystem.theme.GravityColors
import io.github.telegravity.core.designsystem.theme.GravityDimens
import io.github.telegravity.core.designsystem.theme.GravityShapes
import io.github.telegravity.core.designsystem.theme.GravitySpacing

/** One focusable row with an optional initials or icon avatar and trailing status. */
@Composable
fun GravityListRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    trailingText: String? = null,
    @DrawableRes leadingIconRes: Int? = null,
    leadingLabel: String? = null,
    leadingDescription: String? = null,
    selected: Boolean = false,
    enabled: Boolean = true,
    style: GravityListRowStyle = GravityListRowStyle.DIVIDED
) {
    val card = style == GravityListRowStyle.CHAT_CARD
    GravityCard(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        selected = selected,
        enabled = enabled,
        background = if (card) {
            lerp(GravityColors.Surface, GravityColors.SurfaceElevated, 0.45f)
        } else {
            Color.Transparent
        },
        outline = if (card) lerp(GravityColors.Divider, GravityColors.Accent, 0.12f) else Color.Transparent,
        contentPadding = PaddingValues(0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = GravityDimens.rowWithSupportingLineHeight)
                .padding(horizontal = if (card) GravitySpacing.md else 12.dp, vertical = GravitySpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            RowAvatar(leadingIconRes, leadingLabel, leadingDescription, card)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = if (enabled) GravityColors.TextPrimary else GravityColors.TextDisabled,
                    maxLines = if (card) 2 else 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (supportingText != null) {
                    Text(
                        text = supportingText,
                        style = MaterialTheme.typography.labelMedium,
                        color = GravityColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (trailingText != null) {
                RowStatus(trailingText, card)
            }
        }
        if (!card) {
            Box(
                modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp)
                    .height(1.dp).background(GravityColors.Divider)
            )
        }
    }
}

@Composable
private fun RowAvatar(@DrawableRes iconRes: Int?, label: String?, description: String?, card: Boolean) {
    if (iconRes == null && label == null) {
        return
    }
    val surface = GravityColors.SelectedSurface
    val avatar = Modifier.size(40.dp)
    val background = if (card) {
        avatar.background(
            Brush.verticalGradient(listOf(lerp(surface, GravityColors.Accent, 0.18f), surface)),
            GravityShapes.compact
        )
    } else {
        avatar.background(surface, GravityShapes.pill)
    }
    Box(modifier = background, contentAlignment = Alignment.Center) {
        if (label != null) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleLarge,
                color = GravityColors.TextPrimary,
                maxLines = 1
            )
        } else if (iconRes != null) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = description,
                tint = GravityColors.Accent,
                modifier = Modifier.size(GravityDimens.iconSize)
            )
        }
    }
}

@Composable
private fun RowStatus(text: String, card: Boolean) {
    val modifier = if (card) {
        Modifier.widthIn(max = 144.dp)
            .background(GravityColors.SelectedSurface, GravityShapes.pill)
            .padding(horizontal = GravitySpacing.sm, vertical = GravitySpacing.xs)
    } else {
        Modifier
    }
    Text(
        text = text,
        modifier = modifier,
        style = MaterialTheme.typography.labelLarge,
        color = GravityColors.Accent,
        maxLines = if (card) 2 else 1,
        overflow = if (card) TextOverflow.Ellipsis else TextOverflow.Clip
    )
}

/** Deterministic initials used when no avatar image is available: at most two letters. */
fun chatInitials(title: String): String {
    val letters = title.filter { it.isLetterOrDigit() }
    if (letters.isEmpty()) {
        return ""
    }
    val words = title.split(' ', '.', '-', '_').filter { it.isNotBlank() }
    return if (words.size >= 2) {
        (words[0].first().uppercaseChar().toString() + words[1].first().uppercaseChar())
    } else {
        letters.take(2).uppercase()
    }
}

/** Selection and focus stay visible independently on a filter. */
@Composable
fun GravityChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    @DrawableRes iconRes: Int? = null,
    outlined: Boolean = true
) {
    val tint = when {
        !enabled -> GravityColors.TextDisabled
        selected -> GravityColors.Accent
        else -> GravityColors.TextSecondary
    }
    GravityCard(
        onClick = onClick,
        modifier = modifier,
        selected = selected,
        enabled = enabled,
        shape = GravityShapes.compact,
        background = if (outlined) GravityColors.Surface.copy(alpha = 0.55f) else Color.Transparent,
        outline = if (outlined) lerp(GravityColors.Divider, GravityColors.Accent, 0.10f) else Color.Transparent,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = GravitySpacing.xs)
    ) {
        GravityControlLabel(label, iconRes, tint)
    }
}

@Composable
internal fun GravityControlLabel(
    label: String,
    @DrawableRes iconRes: Int?,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (iconRes != null) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
