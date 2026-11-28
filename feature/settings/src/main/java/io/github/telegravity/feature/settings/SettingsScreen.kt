package io.github.telegravity.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.telegravity.core.designsystem.component.GravityCard
import io.github.telegravity.core.designsystem.theme.GravityColors
import io.github.telegravity.core.designsystem.theme.GravityDimens
import io.github.telegravity.core.designsystem.theme.GravitySpacing
import io.github.telegravity.core.model.AppLanguage
import io.github.telegravity.core.model.ConnectionState

@Composable
fun SettingsScreen(
    onSignedOut: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.signedOut) {
        if (state.signedOut) {
            onSignedOut()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                horizontal = GravityDimens.contentHorizontalPadding,
                vertical = GravitySpacing.xl
            )
    ) {
        Text(
            text = stringResource(R.string.settings_title),
            modifier = Modifier.testTag("settings_title"),
            style = MaterialTheme.typography.displayLarge,
            color = GravityColors.TextPrimary
        )
        Spacer(Modifier.height(GravitySpacing.lg))

        AccountSection(state)
        AccountsSection(
            accounts = state.accounts,
            onSwitch = viewModel::switchAccount,
            onAdd = viewModel::addAccount,
            onRequestRemove = viewModel::requestRemoveAccount,
            onConfirmRemove = viewModel::confirmRemoveAccount,
            onCancelRemove = viewModel::cancelRemoveAccount
        )
        LanguageSection(state.language, viewModel)
        ProxySection(
            proxy = state.proxy,
            editor = state.proxyEditor,
            onOpen = { viewModel.proxyEditor.open(state.proxy) },
            onClose = viewModel.proxyEditor::close,
            onEdit = viewModel.proxyEditor::edit,
            onSave = viewModel.proxyEditor::save,
            onTest = viewModel.proxyEditor::test
        )
        StorageSection(state, viewModel)
        PlaybackSection(
            resumePlayback = state.resumePlayback,
            onSetResumePlayback = viewModel::setResumePlayback
        )
        SectionTitle(stringResource(R.string.settings_privacy_title))
        Text(
            text = stringResource(R.string.settings_privacy_body),
            modifier = Modifier.testTag("settings_privacy_body"),
            style = MaterialTheme.typography.bodyMedium,
            color = GravityColors.TextSecondary
        )
        LogoutSection(state, viewModel)
        state.error?.let {
            Spacer(Modifier.height(GravitySpacing.sm))
            GravityCard(onClick = viewModel::dismissError) {
                Text(
                    text = stringResource(R.string.settings_error),
                    style = MaterialTheme.typography.bodyMedium,
                    color = GravityColors.Error
                )
            }
        }

        SectionTitle(stringResource(R.string.settings_about_title))
        Text(
            text = stringResource(R.string.settings_about_body),
            style = MaterialTheme.typography.bodyMedium,
            color = GravityColors.TextSecondary
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StorageSection(state: SettingsUiState, viewModel: SettingsViewModel) {
    SectionTitle(stringResource(R.string.settings_storage_title))
    Text(
        text = stringResource(R.string.settings_storage_hint),
        style = MaterialTheme.typography.bodyMedium,
        color = GravityColors.TextSecondary
    )
    Spacer(Modifier.height(GravitySpacing.sm))
    Text(
        text = stringResource(R.string.settings_cache_limit_title),
        style = MaterialTheme.typography.titleSmall,
        color = GravityColors.TextPrimary
    )
    Spacer(Modifier.height(GravitySpacing.xs))
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(GravitySpacing.sm),
        verticalArrangement = Arrangement.spacedBy(GravitySpacing.xs)
    ) {
        CACHE_LIMIT_OPTIONS.forEach { mib ->
            ChoiceOption(
                label = stringResource(R.string.settings_cache_limit_option, mib),
                selected = state.cacheLimitMiB == mib,
                tag = "settings_cache_limit_$mib",
                onClick = { viewModel.setCacheLimit(mib) }
            )
        }
    }
    Text(
        text = stringResource(R.string.settings_cache_limit_hint),
        style = MaterialTheme.typography.bodyMedium,
        color = GravityColors.TextSecondary
    )
    Spacer(Modifier.height(GravitySpacing.sm))
    if (state.confirmingClearCache) {
        ConfirmRow(
            confirmLabel = stringResource(R.string.settings_clear_cache_confirm),
            cancelLabel = stringResource(R.string.settings_clear_cache_cancel),
            confirmTag = "settings_clear_cache_confirm",
            cancelTag = "settings_clear_cache_cancel",
            onConfirm = viewModel::confirmClearCache,
            onCancel = viewModel::cancelClearCache
        )
    } else {
        GravityCard(
            onClick = viewModel::requestClearCache,
            modifier = Modifier.testTag("settings_clear_cache")
        ) {
            Text(
                text = stringResource(
                    if (state.clearingCache) {
                        R.string.settings_clearing_cache
                    } else {
                        R.string.settings_clear_cache
                    }
                ),
                style = MaterialTheme.typography.titleMedium,
                color = GravityColors.TextPrimary
            )
        }
    }
    if (state.cacheCleared) {
        Spacer(Modifier.height(GravitySpacing.xs))
        Text(
            text = stringResource(R.string.settings_cache_cleared),
            modifier = Modifier.testTag("settings_cache_cleared"),
            style = MaterialTheme.typography.bodyMedium,
            color = GravityColors.Accent
        )
    }
}

/**
 * The player reads this before every start, so turning resume off opens the next media at the
 * beginning without deleting recorded progress.
 */
@Composable
internal fun PlaybackSection(resumePlayback: Boolean, onSetResumePlayback: (Boolean) -> Unit) {
    SectionTitle(stringResource(R.string.settings_playback_title))
    Text(
        text = stringResource(R.string.settings_playback_resume_hint),
        style = MaterialTheme.typography.bodyMedium,
        color = GravityColors.TextSecondary
    )
    Spacer(Modifier.height(GravitySpacing.sm))
    Row(horizontalArrangement = Arrangement.spacedBy(GravitySpacing.md)) {
        ChoiceOption(
            label = stringResource(R.string.settings_playback_on),
            selected = resumePlayback,
            tag = "settings_playback_on",
            onClick = { onSetResumePlayback(true) }
        )
        ChoiceOption(
            label = stringResource(R.string.settings_playback_off),
            selected = !resumePlayback,
            tag = "settings_playback_off",
            onClick = { onSetResumePlayback(false) }
        )
    }
}

@Composable
private fun LogoutSection(state: SettingsUiState, viewModel: SettingsViewModel) {
    Spacer(Modifier.height(GravitySpacing.lg))
    if (state.confirmingLogout) {
        Text(
            text = stringResource(R.string.settings_logout_confirm_body),
            style = MaterialTheme.typography.bodyMedium,
            color = GravityColors.TextSecondary
        )
        Spacer(Modifier.height(GravitySpacing.sm))
        ConfirmRow(
            confirmLabel = stringResource(R.string.settings_logout_confirm),
            cancelLabel = stringResource(R.string.settings_logout_cancel),
            confirmTag = "settings_logout_confirm",
            cancelTag = "settings_logout_cancel",
            onConfirm = viewModel::confirmLogout,
            onCancel = viewModel::cancelLogout
        )
    } else {
        GravityCard(
            onClick = viewModel::requestLogout,
            modifier = Modifier.testTag("settings_logout")
        ) {
            Text(
                text = stringResource(
                    if (state.loggingOut) R.string.settings_logging_out else R.string.settings_logout
                ),
                style = MaterialTheme.typography.titleMedium,
                color = GravityColors.TextPrimary
            )
        }
    }
}

@Composable
private fun ConfirmRow(
    confirmLabel: String,
    cancelLabel: String,
    confirmTag: String,
    cancelTag: String,
    onConfirm: () -> Unit,
    onCancel: () -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(GravitySpacing.sm)) {
        GravityCard(onClick = onConfirm, modifier = Modifier.testTag(confirmTag)) {
            Text(
                text = confirmLabel,
                style = MaterialTheme.typography.titleMedium,
                color = GravityColors.Error
            )
        }
        GravityCard(onClick = onCancel, modifier = Modifier.testTag(cancelTag)) {
            Text(
                text = cancelLabel,
                style = MaterialTheme.typography.titleMedium,
                color = GravityColors.TextPrimary
            )
        }
    }
}

@Composable
private fun AccountSection(state: SettingsUiState) {
    SectionTitle(stringResource(R.string.settings_account_title))
    Text(
        text = state.account?.displayName ?: stringResource(R.string.settings_account_unknown),
        style = MaterialTheme.typography.titleLarge,
        color = GravityColors.TextPrimary
    )
    state.account?.username?.let { username ->
        Text(
            text = stringResource(R.string.settings_username, username),
            style = MaterialTheme.typography.bodyMedium,
            color = GravityColors.TextSecondary
        )
    }

    SectionTitle(stringResource(R.string.settings_connection_title))
    Text(
        text = connectionText(state.connection),
        style = MaterialTheme.typography.bodyLarge,
        color = GravityColors.TextPrimary
    )
}

/**
 * Account slots on this device. Switching replaces the running TDLib session, so the section
 * is the only place the user can move between accounts; removal is destructive and therefore
 * goes through the same confirmation row as logout and cache clearing.
 */
@Composable
internal fun AccountsSection(
    accounts: AccountsUiState,
    onSwitch: (String) -> Unit,
    onAdd: () -> Unit,
    onRequestRemove: () -> Unit,
    onConfirmRemove: () -> Unit,
    onCancelRemove: () -> Unit
) {
    SectionTitle(stringResource(R.string.settings_accounts_title))
    Text(
        text = stringResource(R.string.settings_accounts_hint),
        style = MaterialTheme.typography.bodyMedium,
        color = GravityColors.TextSecondary
    )
    Spacer(Modifier.height(GravitySpacing.sm))
    Column(verticalArrangement = Arrangement.spacedBy(GravitySpacing.sm)) {
        accounts.slots.forEach { slot ->
            AccountOption(
                label = stringResource(R.string.settings_accounts_slot, slotNumber(slot)),
                active = slot == accounts.activeSlot,
                tag = "settings_accounts_slot_${slotNumber(slot)}",
                onClick = { onSwitch(slot) }
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(GravitySpacing.sm)) {
            GravityCard(onClick = onAdd, modifier = Modifier.testTag("settings_accounts_add")) {
                Text(
                    text = stringResource(
                        if (accounts.adding) R.string.settings_accounts_adding else R.string.settings_accounts_add
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    color = GravityColors.TextPrimary
                )
            }
            if (accounts.slots.size >= MIN_SLOTS_TO_REMOVE) {
                GravityCard(
                    onClick = onRequestRemove,
                    modifier = Modifier.testTag("settings_accounts_remove")
                ) {
                    Text(
                        text = stringResource(
                            if (accounts.removing) {
                                R.string.settings_accounts_removing
                            } else {
                                R.string.settings_accounts_remove
                            }
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        color = GravityColors.Error
                    )
                }
            }
        }
    }
    if (accounts.confirmingRemove) {
        Spacer(Modifier.height(GravitySpacing.sm))
        Text(
            text = stringResource(
                R.string.settings_accounts_remove_confirm_body,
                slotNumber(accounts.removeTarget ?: accounts.activeSlot)
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = GravityColors.TextSecondary
        )
        Spacer(Modifier.height(GravitySpacing.sm))
        ConfirmRow(
            confirmLabel = stringResource(R.string.settings_accounts_remove_confirm),
            cancelLabel = stringResource(R.string.settings_accounts_remove_cancel),
            confirmTag = "settings_accounts_remove_confirm",
            cancelTag = "settings_accounts_remove_cancel",
            onConfirm = onConfirmRemove,
            onCancel = onCancelRemove
        )
    }
    accounts.switchingTo?.let {
        Spacer(Modifier.height(GravitySpacing.xs))
        Text(
            text = stringResource(R.string.settings_accounts_switching),
            modifier = Modifier.testTag("settings_accounts_switching"),
            style = MaterialTheme.typography.bodyMedium,
            color = GravityColors.Accent
        )
    }
}

@Composable
private fun AccountOption(label: String, active: Boolean, tag: String, onClick: () -> Unit) {
    GravityCard(
        onClick = onClick,
        // Colour alone must not carry the active account for TalkBack, so publish it as state.
        modifier = Modifier.testTag(tag).semantics { this.selected = active }
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = if (active) GravityColors.Accent else GravityColors.TextPrimary
        )
        if (active) {
            Text(
                text = stringResource(R.string.settings_accounts_active),
                style = MaterialTheme.typography.bodyMedium,
                color = GravityColors.TextSecondary
            )
        }
    }
}

/** Slots are persisted as `account-N`, so the trailing number is the label users see. */
private fun slotNumber(slotId: String): String = slotId.substringAfterLast('-')

/** One slot must always remain; signing out is the way to leave the last one. */
private const val MIN_SLOTS_TO_REMOVE = 2

@Composable
private fun LanguageSection(language: AppLanguage, viewModel: SettingsViewModel) {
    SectionTitle(stringResource(R.string.settings_language_title))
    Row(horizontalArrangement = Arrangement.spacedBy(GravitySpacing.md)) {
        ChoiceOption(
            label = stringResource(R.string.settings_language_system),
            selected = language == AppLanguage.SYSTEM,
            tag = "settings_language_system",
            onClick = { viewModel.setLanguage(AppLanguage.SYSTEM) }
        )
        ChoiceOption(
            label = stringResource(R.string.settings_language_english),
            selected = language == AppLanguage.ENGLISH,
            tag = "settings_language_english",
            onClick = { viewModel.setLanguage(AppLanguage.ENGLISH) }
        )
        ChoiceOption(
            label = stringResource(R.string.settings_language_russian),
            selected = language == AppLanguage.RUSSIAN,
            tag = "settings_language_russian",
            onClick = { viewModel.setLanguage(AppLanguage.RUSSIAN) }
        )
    }
}

@Composable
internal fun ChoiceOption(label: String, selected: Boolean, tag: String, onClick: () -> Unit) {
    GravityCard(
        onClick = onClick,
        // Colour alone must not carry the selection for TalkBack, so publish it as state.
        modifier = Modifier.testTag(tag).semantics { this.selected = selected }
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = if (selected) GravityColors.Accent else GravityColors.TextPrimary
        )
    }
}

@Composable
internal fun SectionTitle(text: String) {
    Spacer(Modifier.height(GravitySpacing.lg))
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = GravityColors.TextSecondary
    )
    Spacer(Modifier.height(GravitySpacing.xs))
}

@Composable
private fun connectionText(connection: ConnectionState): String = when (connection.state) {
    ConnectionState.State.READY -> stringResource(R.string.settings_connection_ready)
    ConnectionState.State.CONNECTING -> stringResource(R.string.settings_connection_connecting)
    ConnectionState.State.WAITING_FOR_NETWORK -> stringResource(R.string.settings_connection_waiting)
    ConnectionState.State.UPDATING -> stringResource(R.string.settings_connection_updating)
    ConnectionState.State.UNKNOWN -> stringResource(R.string.settings_connection_unknown)
}

private val CACHE_LIMIT_OPTIONS = listOf(256, 512, 1024, 2048)
