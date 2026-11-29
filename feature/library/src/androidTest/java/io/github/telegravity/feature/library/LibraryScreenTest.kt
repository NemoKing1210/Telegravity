package io.github.telegravity.feature.library

import android.view.KeyEvent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import io.github.telegravity.core.designsystem.theme.GravityTheme
import io.github.telegravity.core.model.MediaKind
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** Library focus contract: the tabs own entry focus, the grid only resumes a known tile. */
class LibraryScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun theSelectedTabOwnsTheEntryFocus() {
        setContent()
        leaveTouchMode()

        composeRule.onNodeWithTag("library_tab_favorites").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("library_tab_favorites").assertIsFocused()
    }

    @Test
    fun switchingTabsLeavesFocusOnTheTabThatWasChosen() {
        setContent()
        leaveTouchMode()

        composeRule.onNodeWithTag("library_tab_history").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("library_tab_history").assertIsFocused()
        composeRule.onNodeWithTag("library_grid").assertIsDisplayed()
    }

    @Test
    fun favoritesWithTheSameMessageIdInDifferentChatsOpenIndependently() {
        val opened = mutableListOf<Pair<Long, Long>>()
        setContent { chatId, messageId -> opened += chatId to messageId }

        composeRule.onNodeWithText("Saved clip").performClick()
        composeRule.onNodeWithText("Saved photo").performClick()

        assertEquals(listOf(1L to 11L, 2L to 11L), opened)
    }

    /**
     * A phone emulator starts in touch mode, where Compose does not focus nodes. A real key
     * event takes the window out of touch mode, which is the state a TV is always in.
     */
    private fun leaveTouchMode() {
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_DOWN)
        composeRule.waitForIdle()
    }

    @OptIn(ExperimentalTestApi::class)
    private fun setContent(onOpenMedia: (Long, Long) -> Unit = { _, _ -> }) {
        composeRule.setContent {
            GravityTheme {
                var state by remember { mutableStateOf(initialState) }
                LibraryContent(
                    state = state,
                    onAction = { action ->
                        if (action is LibraryAction.SelectTab) {
                            state = state.copy(tab = action.tab)
                        }
                    },
                    onOpenMedia = onOpenMedia
                )
            }
        }
    }

    private companion object {
        val initialState = LibraryUiState(
            loading = false,
            favorites = listOf(
                LibraryEntry(chatId = 1, messageId = 11, title = "Saved clip", kind = MediaKind.VIDEO),
                LibraryEntry(chatId = 2, messageId = 11, title = "Saved photo", kind = MediaKind.PHOTO)
            ),
            history = listOf(
                LibraryEntry(
                    chatId = 2,
                    messageId = 21,
                    title = "Watched clip",
                    progressPercent = 40,
                    kind = MediaKind.VIDEO
                )
            )
        )
    }
}
