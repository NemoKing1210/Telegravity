package io.github.telegravity.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.telegravity.core.designsystem.theme.GravityColors
import io.github.telegravity.core.designsystem.theme.GravityDimens
import io.github.telegravity.core.designsystem.theme.GravitySpacing

/**
 * One focusable row shared by Chats and global Search, so both lists share the same geometry.
 * A real avatar is not decoded anywhere in the app yet, so the fallback is deterministic:
 * initials when the title has letters, otherwise the chat-type glyph.
 */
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
    enabled: Boolean = true
) {
    GravityCard(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        selected = selected,
        enabled = enabled,
        contentPadding = PaddingValues(
            horizontal = GravitySpacing.md,
            vertical = GravitySpacing.sm
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = GravityDimens.rowWithSupportingLineHeight),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(GravitySpacing.md)
        ) {
            RowAvatar(iconRes = leadingIconRes, label = leadingLabel, description = leadingDescription)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = if (enabled) GravityColors.TextPrimary else GravityColors.TextDisabled,
                    maxLines = 1,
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
                Text(
                    text = trailingText,
                    style = MaterialTheme.typography.labelLarge,
                    color = GravityColors.Accent,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun RowAvatar(@DrawableRes iconRes: Int?, label: String?, description: String?) {
    if (iconRes == null && label == null) {
        return
    }
    Box(
        modifier = Modifier
            .size(GravityDimens.minFocusableTarget)
            .background(GravityColors.SurfaceElevated, CircleShape),
        contentAlignment = Alignment.Center
    ) {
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
                tint = GravityColors.TextSecondary,
                modifier = Modifier.size(GravityDimens.iconSize)
            )
        }
    }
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

/** Compact selectable pill used for filters and tabs. Selection is exposed as semantics. */
@Composable
fun GravityChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    GravityCard(
        onClick = onClick,
        modifier = modifier,
        selected = selected,
        enabled = enabled,
        contentPadding = PaddingValues(
            horizontal = GravitySpacing.md,
            vertical = GravitySpacing.sm
        )
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = when {
                    !enabled -> GravityColors.TextDisabled
                    selected -> GravityColors.Accent
                    else -> GravityColors.TextSecondary
                },
                maxLines = 1
            )
            if (selected) {
                Spacer(Modifier.width(GravitySpacing.sm))
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(GravityColors.Accent, CircleShape)
                )
            }
        }
    }
}
