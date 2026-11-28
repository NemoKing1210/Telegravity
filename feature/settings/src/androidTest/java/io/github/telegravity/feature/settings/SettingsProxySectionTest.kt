package io.github.telegravity.feature.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import io.github.telegravity.core.designsystem.theme.GravityTheme
import io.github.telegravity.core.model.ProxyConfig
import io.github.telegravity.core.model.ProxyDraft
import io.github.telegravity.core.model.ProxyMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * The proxy can be changed after sign-in, so the editor must be reachable from the summary,
 * dispatch the edited draft, and refuse a connection test for a direct connection.
 */
class SettingsProxySectionTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun theCollapsedSectionOffersTheEditor() {
        val opened = mutableListOf<Unit>()
        show(ProxyEditorUiState(), onOpen = { opened += Unit })

        composeRule.onNodeWithTag("settings_proxy_edit").assertIsDisplayed().performClick()

        assertEquals(1, opened.size)
        composeRule.onNodeWithTag("settings_proxy_save").assertDoesNotExist()
    }

    @Test
    fun choosingAModeDispatchesAnEditedDraft() {
        val drafts = mutableListOf<ProxyDraft>()
        show(ProxyEditorUiState(editing = true), onEdit = { drafts += it })

        composeRule.onNodeWithTag("settings_proxy_mode_socks5").assertIsDisplayed().performClick()

        assertEquals(ProxyMode.SOCKS5, drafts.last().mode)
    }

    @Test
    fun aDirectConnectionCannotBeTested() {
        val tests = mutableListOf<Unit>()
        show(ProxyEditorUiState(editing = true), onTest = { tests += Unit })

        composeRule.onNodeWithTag("settings_proxy_test").performClick()

        assertTrue(tests.isEmpty())
    }

    @Test
    fun savingDispatchesTheRequestAndShowsTheResult() {
        val saves = mutableListOf<Unit>()
        show(ProxyEditorUiState(editing = true, saved = true), onSave = { saves += Unit })

        composeRule.onNodeWithTag("settings_proxy_save").performClick()

        assertEquals(1, saves.size)
        composeRule.onNodeWithTag("settings_proxy_saved").assertIsDisplayed()
    }

    private fun show(
        editor: ProxyEditorUiState,
        onOpen: () -> Unit = {},
        onClose: () -> Unit = {},
        onEdit: (ProxyDraft) -> Unit = {},
        onSave: () -> Unit = {},
        onTest: () -> Unit = {}
    ) {
        composeRule.setContent {
            GravityTheme {
                // The screen hosts the section in a Column; the bare test root would stack
                // every emission at the same point and steal clicks from the mode cards.
                Column {
                    ProxySection(
                        proxy = ProxyConfig.Direct,
                        editor = editor,
                        onOpen = onOpen,
                        onClose = onClose,
                        onEdit = onEdit,
                        onSave = onSave,
                        onTest = onTest
                    )
                }
            }
        }
    }
}
