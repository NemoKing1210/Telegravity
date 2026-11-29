package io.github.telegravity.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.telegravity.core.designsystem.component.GravityCard
import io.github.telegravity.core.designsystem.theme.GravityColors
import io.github.telegravity.core.designsystem.theme.GravitySpacing
import io.github.telegravity.core.model.ConnectionState

@Composable
internal fun AccountSection(state: SettingsUiState) {
    SectionTitle(stringResource(R.string.settings_account_title))
    Text(
        text = state.account?.displayName ?: stringResource(R.string.settings_account_unknown),
        modifier = Modifier.testTag("settings_account_name"),
        style = MaterialTheme.typography.titleLarge,
        color = GravityColors.TextPrimary
    )
    state.account?.username?.let { username ->
        Text(
            text = stringResource(R.string.settings_username, username),
            style = MaterialTheme.typography.bodyLarge,
            color = GravityColors.TextSecondary
        )
    }
    Text(
        text = connectionText(state.connection),
        modifier = Modifier.testTag("settings_connection_state"),
        style = MaterialTheme.typography.bodyLarge,
        color = GravityColors.TextPrimary
    )
}

/**
 * Account slots on this device. Switching replaces the running TDLib session, so the section
 * is the only place the user can move between accounts; removal is destructive and therefore
 * goes through the shared confirmation before it runs.
 */
@Composable
internal fun AccountsSection(
    accounts: AccountsUiState,
    onSwitch: (String) -> Unit,
    onAdd: () -> Unit,
    onRequestRemove: () -> Unit,
    onConfirmRemove: () -> Unit,
    onCancelRemove: () -> Unit,
    inlineConfirmation: Boolean = true,
    firstFocus: FocusRequester? = null
) {
    SectionTitle(stringResource(R.string.settings_accounts_title))
    Text(
        text = stringResource(R.string.settings_accounts_hint),
        style = MaterialTheme.typography.bodyLarge,
        color = GravityColors.TextSecondary
    )
    Spacer(Modifier.height(GravitySpacing.sm))
    AccountSlots(
        accounts = accounts,
        onSwitch = onSwitch,
        onAdd = onAdd,
        onRequestRemove = onRequestRemove,
        firstFocus = firstFocus
    )
    if (inlineConfirmation && accounts.confirmingRemove) {
        Spacer(Modifier.height(GravitySpacing.sm))
        Text(
            text = stringResource(
                R.string.settings_accounts_remove_confirm_body,
                slotNumber(accounts.removeTarget ?: accounts.activeSlot)
            ),
            style = MaterialTheme.typography.bodyLarge,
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
            style = MaterialTheme.typography.bodyLarge,
            color = GravityColors.Accent
        )
    }
}

/** The switchable slots plus Add and the guarded Remove action. */
@Composable
private fun AccountSlots(
    accounts: AccountsUiState,
    onSwitch: (String) -> Unit,
    onAdd: () -> Unit,
    onRequestRemove: () -> Unit,
    firstFocus: FocusRequester?
) {
    Column(verticalArrangement = Arrangement.spacedBy(GravitySpacing.sm)) {
        accounts.slots.forEachIndexed { index, slot ->
            AccountOption(
                label = stringResource(R.string.settings_accounts_slot, slotNumber(slot)),
                active = slot == accounts.activeSlot,
                tag = "settings_accounts_slot_${slotNumber(slot)}",
                focusRequester = firstFocus.takeIf { index == 0 },
                onClick = { onSwitch(slot) }
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(GravitySpacing.sm)) {
            GravityCard(
                onClick = onAdd,
                modifier = Modifier
                    .testTag("settings_accounts_add")
                    .then(
                        if (accounts.slots.isEmpty() && firstFocus != null) {
                            Modifier.focusRequester(firstFocus)
                        } else {
                            Modifier
                        }
                    )
            ) {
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
private fun AccountOption(
    label: String,
    active: Boolean,
    tag: String,
    onClick: () -> Unit,
    focusRequester: FocusRequester? = null
) {
    GravityCard(
        onClick = onClick,
        // Colour alone must not carry the active account for TalkBack, so publish it as state.
        modifier = Modifier
            .testTag(tag)
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .semantics { this.selected = active }
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = if (active) GravityColors.Accent else GravityColors.TextPrimary
        )
        if (active) {
            Text(
                text = stringResource(R.string.settings_accounts_active),
                style = MaterialTheme.typography.bodyLarge,
                color = GravityColors.TextSecondary
            )
        }
    }
}

/** Signing out keeps the account slots but ends the session. */
@Composable
internal fun LogoutSection(state: SettingsUiState, viewModel: SettingsViewModel) {
    SectionTitle(stringResource(R.string.settings_logout_title))
    Text(
        text = stringResource(R.string.settings_logout_body),
        style = MaterialTheme.typography.bodyLarge,
        color = GravityColors.TextSecondary
    )
    Spacer(Modifier.height(GravitySpacing.sm))
    GravityCard(
        onClick = viewModel::requestLogout,
        enabled = !state.loggingOut && !state.signedOut,
        modifier = Modifier.testTag("settings_logout")
    ) {
        Text(
            text = stringResource(
                if (state.loggingOut) R.string.settings_logging_out else R.string.settings_logout
            ),
            style = MaterialTheme.typography.titleMedium,
            color = GravityColors.Error
        )
    }
}

@Composable
private fun connectionText(connection: ConnectionState): String = when (connection.state) {
    ConnectionState.State.READY -> stringResource(R.string.settings_connection_ready)
    ConnectionState.State.CONNECTING -> stringResource(R.string.settings_connection_connecting)
    ConnectionState.State.WAITING_FOR_NETWORK -> stringResource(R.string.settings_connection_waiting)
    ConnectionState.State.UPDATING -> stringResource(R.string.settings_connection_updating)
    ConnectionState.State.UNKNOWN -> stringResource(R.string.settings_connection_unknown)
}

/** Slots are persisted as `account-N`, so the trailing number is the label users see. */
internal fun slotNumber(slotId: String): String = slotId.substringAfterLast('-')

/** One slot must always remain; signing out is the way to leave the last one. */
private const val MIN_SLOTS_TO_REMOVE = 2
