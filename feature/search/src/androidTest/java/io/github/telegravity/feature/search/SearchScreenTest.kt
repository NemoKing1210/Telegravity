package io.github.telegravity.feature.search

import android.view.KeyEvent
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.pressKey
import androidx.test.platform.app.InstrumentationRegistry
import io.github.telegravity.core.designsystem.theme.GravityTheme
import io.github.telegravity.core.model.ChatId
import io.github.telegravity.core.model.ChatKind
import io.github.telegravity.core.model.ChatSummary
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SearchScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun supersededResultsCannotActivate() {
        val state = mutableStateOf(SearchUiState(query = "old", results = listOf(result(1))))
        show { state.value }

        composeRule.onNodeWithTag("search_field").performSemanticsAction(SemanticsActions.RequestFocus)
        composeRule.onNodeWithTag("search_field").assertIsFocused()
        composeRule.runOnIdle { state.value = state.value.copy(query = "new", searching = true) }

        composeRule.onNodeWithTag("search_result_1").assertDoesNotExist()
        composeRule.onNodeWithTag("search_field").assertIsFocused()
    }

    @Test
    @OptIn(ExperimentalTestApi::class)
    fun okOnClearRemovesTheResultsAndRestoresTheField() {
        val state = mutableStateOf(SearchUiState(query = "show", results = listOf(result(1))))
        val actions = mutableListOf<SearchAction>()
        show(onAction = {
            actions += it
            if (it == SearchAction.Clear) state.value = SearchUiState()
        }) { state.value }

        val clear = composeRule.onNodeWithTag("search_clear")
        clear.performSemanticsAction(SemanticsActions.RequestFocus)
        clear.assertIsFocused().performKeyInput { pressKey(Key.DirectionCenter) }

        composeRule.onNodeWithTag("search_field").assertIsFocused()
        composeRule.onNodeWithTag("search_result_1").assertDoesNotExist()
        clear.assertDoesNotExist()
        composeRule.runOnIdle { assertEquals(1, actions.count { it == SearchAction.Clear }) }
    }

    @Test
    fun refreshPreservesFocusedResultById() {
        val first = result(1)
        val second = result(2)
        val state = mutableStateOf(SearchUiState(query = "show", results = listOf(first, second)))
        show { state.value }

        val focused = composeRule.onNodeWithTag("search_result_2")
        focused.performSemanticsAction(SemanticsActions.RequestFocus)
        focused.assertIsFocused()
        composeRule.runOnIdle { state.value = state.value.copy(results = listOf(second, first)) }

        focused.assertIsFocused()
    }

    @Test
    fun lastResultRemovalReturnsFocusToTheQuery() {
        val state = mutableStateOf(SearchUiState(query = "show", results = listOf(result(1))))
        show { state.value }
        val row = composeRule.onNodeWithTag("search_result_1")
        row.performSemanticsAction(SemanticsActions.RequestFocus)
        row.assertIsFocused()

        composeRule.runOnIdle { state.value = state.value.copy(results = emptyList()) }

        row.assertDoesNotExist()
        composeRule.onNodeWithTag("search_field").assertIsFocused()
    }

    private fun show(onAction: (SearchAction) -> Unit = {}, state: () -> SearchUiState) {
        composeRule.setContent {
            GravityTheme { SearchContent(state(), onAction = onAction, onOpenChat = {}) }
        }
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_DOWN)
        composeRule.waitForIdle()
    }

    private fun result(id: Long) = ChatSummary(ChatId(id), "Show $id", ChatKind.CHANNEL)
}
