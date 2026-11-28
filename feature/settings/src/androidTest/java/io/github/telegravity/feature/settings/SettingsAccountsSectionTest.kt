package io.github.telegravity.feature.settings

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import io.github.telegravity.core.designsystem.theme.GravityTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/**
 * The accounts section is the only place a remote can move between accounts, so the active slot
 * must reach TalkBack as state and removal must never happen on a single press.
 */
class SettingsAccountsSectionTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun theActiveAccountIsExposedAsSelectedState() {
        show(AccountsUiState(slots = listOf("account-1", "account-2"), activeSlot = "account-2"))

        composeRule.onNodeWithTag("settings_accounts_slot_2").assertIsSelected()
        composeRule.onNodeWithTag("settings_accounts_slot_1").assertIsNotSelected()
    }

    @Test
    fun choosingAnAccountDispatchesTheSwitch() {
        val switched = mutableListOf<String>()
        show(
            AccountsUiState(slots = listOf("account-1", "account-2"), activeSlot = "account-1"),
            onSwitch = { switched += it }
        )

        composeRule.onNodeWithTag("settings_accounts_slot_2").performClick()

        assertEquals(listOf("account-2"), switched)
    }

    @Test
    fun theOnlyAccountCannotBeRemoved() {
        show(AccountsUiState(slots = listOf("account-1"), activeSlot = "account-1"))

        composeRule.onNodeWithTag("settings_accounts_remove").assertDoesNotExist()
        composeRule.onNodeWithTag("settings_accounts_add").assertIsDisplayed()
    }

    @Test
    fun removingAnAccountAsksForConfirmationFirst() {
        val requests = mutableListOf<Unit>()
        show(
            AccountsUiState(slots = listOf("account-1", "account-2"), activeSlot = "account-1"),
            onRequestRemove = { requests += Unit }
        )

        composeRule.onNodeWithTag("settings_accounts_remove").performClick()

        assertEquals(1, requests.size)
        composeRule.onNodeWithTag("settings_accounts_remove_confirm").assertDoesNotExist()
    }

    @Test
    fun theConfirmationRowOffersRemoveAndCancel() {
        val confirmed = mutableListOf<Unit>()
        val cancelled = mutableListOf<Unit>()
        show(
            AccountsUiState(
                slots = listOf("account-1", "account-2"),
                activeSlot = "account-1",
                confirmingRemove = true
            ),
            onConfirmRemove = { confirmed += Unit },
            onCancelRemove = { cancelled += Unit }
        )

        composeRule.onNodeWithTag("settings_accounts_remove_confirm").performClick()
        composeRule.onNodeWithTag("settings_accounts_remove_cancel").performClick()

        assertEquals(1, confirmed.size)
        assertEquals(1, cancelled.size)
    }

    private fun show(
        accounts: AccountsUiState,
        onSwitch: (String) -> Unit = {},
        onAdd: () -> Unit = {},
        onRequestRemove: () -> Unit = {},
        onConfirmRemove: () -> Unit = {},
        onCancelRemove: () -> Unit = {}
    ) {
        composeRule.setContent {
            GravityTheme {
                AccountsSection(
                    accounts = accounts,
                    onSwitch = onSwitch,
                    onAdd = onAdd,
                    onRequestRemove = onRequestRemove,
                    onConfirmRemove = onConfirmRemove,
                    onCancelRemove = onCancelRemove
                )
            }
        }
    }
}
