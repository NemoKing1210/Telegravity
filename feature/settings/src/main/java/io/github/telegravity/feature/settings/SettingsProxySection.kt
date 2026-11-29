package io.github.telegravity.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.telegravity.core.designsystem.component.GravityCard
import io.github.telegravity.core.designsystem.component.GravityTextField
import io.github.telegravity.core.designsystem.theme.GravityColors
import io.github.telegravity.core.designsystem.theme.GravitySpacing
import io.github.telegravity.core.model.ProxyConfig
import io.github.telegravity.core.model.ProxyDraft
import io.github.telegravity.core.model.ProxyMode
import io.github.telegravity.core.model.ProxyValidation

/**
 * The proxy can be changed while signed in: saving applies the choice to the running session,
 * so the form reports the save and the tested latency instead of closing on its own.
 */
@Composable
internal fun ProxySection(
    proxy: ProxyConfig,
    editor: ProxyEditorUiState,
    onOpen: () -> Unit,
    onClose: () -> Unit,
    onEdit: (ProxyDraft) -> Unit,
    onSave: () -> Unit,
    onTest: () -> Unit,
    firstFocus: FocusRequester? = null
) {
    var wasEditing by remember { mutableStateOf(editor.editing) }
    LaunchedEffect(editor.editing) {
        if (wasEditing != editor.editing) {
            firstFocus?.requestFocus()
            wasEditing = editor.editing
        }
    }
    SectionTitle(stringResource(R.string.settings_proxy_title))
    if (editor.editing) {
        ProxyEditor(editor, onClose, onEdit, onSave, onTest, firstFocus)
    } else {
        ProxySummary(proxy, onOpen, firstFocus)
    }
}

@Composable
private fun ProxySummary(proxy: ProxyConfig, onOpen: () -> Unit, firstFocus: FocusRequester?) {
    Text(
        text = proxyText(proxy),
        style = MaterialTheme.typography.bodyLarge,
        color = GravityColors.TextPrimary
    )
    Text(
        text = stringResource(R.string.settings_proxy_hint),
        style = MaterialTheme.typography.bodyMedium,
        color = GravityColors.TextSecondary
    )
    Text(
        text = stringResource(R.string.settings_proxy_scope),
        style = MaterialTheme.typography.bodyMedium,
        color = GravityColors.TextSecondary
    )
    Spacer(Modifier.height(GravitySpacing.sm))
    GravityCard(
        onClick = onOpen,
        modifier = Modifier
            .testTag("settings_proxy_edit")
            .then(if (firstFocus != null) Modifier.focusRequester(firstFocus) else Modifier)
    ) {
        Text(
            text = stringResource(R.string.settings_proxy_change),
            style = MaterialTheme.typography.titleMedium,
            color = GravityColors.TextPrimary
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProxyEditor(
    editor: ProxyEditorUiState,
    onClose: () -> Unit,
    onEdit: (ProxyDraft) -> Unit,
    onSave: () -> Unit,
    onTest: () -> Unit,
    firstFocus: FocusRequester?
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(GravitySpacing.md),
        verticalArrangement = Arrangement.spacedBy(GravitySpacing.sm)
    ) {
        ProxyMode.entries.forEach { mode ->
            ChoiceOption(
                label = stringResource(proxyModeText(mode)),
                selected = editor.draft.mode == mode,
                tag = "settings_proxy_mode_${mode.name.lowercase()}",
                focusRequester = firstFocus.takeIf { mode == editor.draft.mode },
                onClick = { onEdit(editor.draft.copy(mode = mode)) }
            )
        }
    }
    ProxyFields(editor.draft, onEdit)
    ProxyStatusLines(editor)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(GravitySpacing.md),
        verticalArrangement = Arrangement.spacedBy(GravitySpacing.sm)
    ) {
        EditorButton(
            text = stringResource(R.string.settings_proxy_save),
            tag = "settings_proxy_save",
            enabled = !editor.busy,
            onClick = onSave
        )
        EditorButton(
            text = stringResource(R.string.settings_proxy_test),
            tag = "settings_proxy_test",
            enabled = !editor.busy && editor.draft.mode != ProxyMode.DIRECT,
            onClick = onTest
        )
        EditorButton(
            text = stringResource(R.string.settings_proxy_back),
            tag = "settings_proxy_back",
            enabled = true,
            onClick = onClose
        )
    }
}

@Composable
private fun ProxyFields(draft: ProxyDraft, onEdit: (ProxyDraft) -> Unit) {
    if (draft.mode == ProxyMode.DIRECT) {
        return
    }
    GravityTextField(
        label = stringResource(R.string.settings_proxy_host),
        value = draft.host,
        onValueChange = { onEdit(draft.copy(host = it)) }
    )
    GravityTextField(
        label = stringResource(R.string.settings_proxy_port),
        value = draft.port,
        keyboardType = KeyboardType.Number,
        onValueChange = { onEdit(draft.copy(port = it)) }
    )
    if (draft.mode == ProxyMode.SOCKS5) {
        GravityTextField(
            label = stringResource(R.string.settings_proxy_username),
            value = draft.username,
            onValueChange = { onEdit(draft.copy(username = it)) }
        )
        GravityTextField(
            label = stringResource(R.string.settings_proxy_password),
            value = draft.password,
            password = true,
            onValueChange = { onEdit(draft.copy(password = it)) }
        )
    } else {
        GravityTextField(
            label = stringResource(R.string.settings_proxy_secret),
            value = draft.secret,
            password = true,
            onValueChange = { onEdit(draft.copy(secret = it)) }
        )
    }
}

@Composable
private fun ProxyStatusLines(editor: ProxyEditorUiState) {
    editor.issue?.let { issue ->
        Text(
            text = stringResource(proxyIssueText(issue)),
            style = MaterialTheme.typography.bodyMedium,
            color = GravityColors.Error
        )
    }
    editor.latencyMs?.let { latency ->
        Text(
            text = stringResource(R.string.settings_proxy_latency, latency),
            style = MaterialTheme.typography.bodyMedium,
            color = GravityColors.Accent
        )
    }
    if (editor.saved) {
        Text(
            text = stringResource(R.string.settings_proxy_saved),
            modifier = Modifier.testTag("settings_proxy_saved"),
            style = MaterialTheme.typography.bodyMedium,
            color = GravityColors.Accent
        )
    }
}

private fun proxyModeText(mode: ProxyMode): Int = when (mode) {
    ProxyMode.DIRECT -> R.string.settings_proxy_direct
    ProxyMode.SOCKS5 -> R.string.settings_proxy_socks5
    ProxyMode.MTPROTO -> R.string.settings_proxy_mtproto
}

private fun proxyIssueText(issue: ProxyValidation.Invalid.Reason): Int = when (issue) {
    ProxyValidation.Invalid.Reason.EMPTY_HOST,
    ProxyValidation.Invalid.Reason.INVALID_HOST
    -> R.string.settings_proxy_invalid_host
    ProxyValidation.Invalid.Reason.INVALID_PORT -> R.string.settings_proxy_invalid_port
    ProxyValidation.Invalid.Reason.EMPTY_SECRET -> R.string.settings_proxy_empty_secret
    ProxyValidation.Invalid.Reason.INVALID_SECRET -> R.string.settings_proxy_invalid_secret
    ProxyValidation.Invalid.Reason.INCOMPLETE_CREDENTIALS -> R.string.settings_proxy_incomplete_credentials
}

@Composable
private fun proxyText(proxy: ProxyConfig): String = when (proxy) {
    ProxyConfig.Direct -> stringResource(R.string.settings_proxy_direct)
    is ProxyConfig.Socks5 -> stringResource(R.string.settings_proxy_socks5)
    is ProxyConfig.MtProto -> stringResource(R.string.settings_proxy_mtproto)
}

@Composable
private fun EditorButton(text: String, tag: String, enabled: Boolean, onClick: () -> Unit) {
    GravityCard(
        onClick = { if (enabled) onClick() },
        modifier = Modifier.testTag(tag)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            color = if (enabled) GravityColors.TextPrimary else GravityColors.TextSecondary
        )
    }
}
