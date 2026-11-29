package io.github.telegravity.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.telegravity.core.designsystem.theme.GravityColors
import io.github.telegravity.core.designsystem.theme.GravityDimens
import io.github.telegravity.core.designsystem.theme.GravitySpacing

/**
 * The one confirmation used for cache clearing, account removal and sign-out. It names the
 * object and the consequence, starts on Cancel so a stray OK is never destructive, and keeps
 * the confirm action visibly distinct. While a committed operation runs, both actions are
 * disabled and the status line explains the progress.
 */
@Composable
fun GravityConfirmDialog(
    title: String,
    body: String,
    confirmLabel: String,
    cancelLabel: String,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    confirmTag: String? = null,
    cancelTag: String? = null,
    destructive: Boolean = true,
    running: Boolean = false,
    runningLabel: String? = null
) {
    Dialog(
        onDismissRequest = onCancel,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val cancelRequester = remember { FocusRequester() }
        Column(
            modifier = modifier
                .width(640.dp)
                .background(GravityColors.Surface, RoundedCornerShape(GravityDimens.cardCorner))
                .padding(GravitySpacing.lg),
            verticalArrangement = Arrangement.spacedBy(GravitySpacing.md)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineLarge,
                color = GravityColors.TextPrimary
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyLarge,
                color = GravityColors.TextSecondary
            )
            if (running && runningLabel != null) {
                Text(
                    text = runningLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = GravityColors.Accent
                )
            }
            Spacer(Modifier.height(GravitySpacing.xs))
            Row(horizontalArrangement = Arrangement.spacedBy(GravitySpacing.md)) {
                GravityCard(
                    onClick = onCancel,
                    enabled = !running,
                    modifier = Modifier
                        .focusRequester(cancelRequester)
                        .then(if (cancelTag != null) Modifier.testTag(cancelTag) else Modifier)
                ) {
                    Text(
                        text = cancelLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = GravityColors.TextPrimary
                    )
                }
                GravityCard(
                    onClick = onConfirm,
                    enabled = !running,
                    modifier = if (confirmTag != null) Modifier.testTag(confirmTag) else Modifier
                ) {
                    Text(
                        text = confirmLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (destructive) GravityColors.Error else GravityColors.Accent,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
        LaunchedEffect(Unit) {
            runCatching { cancelRequester.requestFocus() }
        }
    }
}
