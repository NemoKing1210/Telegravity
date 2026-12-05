package io.github.telegravity.feature.library

import android.view.KeyEvent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.pressKey
import androidx.test.platform.app.InstrumentationRegistry
import io.github.telegravity.core.designsystem.theme.GravityTheme
import io.github.telegravity.core.model.MediaKind
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** Library focus contract: the tabs own entry focus, the grid only resumes a known tile. */
@OptIn(ExperimentalTestApi::class)
class LibraryScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun historySortSheetAppliesTheChoiceAndRestoresLauncherFocus() {
        setContent(initial = initialState.copy(tab = LibraryTab.HISTORY))
        leaveTouchMode()

        val launcher = composeRule.onNodeWithTag("library_history_order").assertIsDisplayed()
        launcher.performSemanticsAction(SemanticsActions.RequestFocus)
        launcher.assertIsFocused().performKeyInput { pressKey(Key.DirectionCenter) }
        val selected = composeRule.onNodeWithTag("library_order_recent")
        selected.assertIsFocused().performKeyInput {
            pressKey(Key.DirectionDown)
            pressKey(Key.DirectionDown)
        }
        composeRule.onNodeWithTag("library_order_least_time_left").assertIsFocused().performKeyInput {
            pressKey(Key.DirectionCenter)
        }

        composeRule.onNodeWithTag("gravity_select_sheet").assertDoesNotExist()
        launcher.assertIsFocused().assertTextContains("Least time left")
    }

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

    @Test
    fun photoFilterKeepsFocusAndOnlyShowsPhotos() {
        setContent()
        leaveTouchMode()
        val filter = composeRule.onNodeWithTag("library_filter_photo")
        filter.performSemanticsAction(SemanticsActions.RequestFocus)
        filter.performKeyInput { pressKey(Key.DirectionCenter) }

        filter.assertIsFocused().assertIsSelected()
        composeRule.onNodeWithText("Saved clip").assertDoesNotExist()
        composeRule.onNodeWithText("Saved photo").assertIsDisplayed()
    }

    @Test
    fun theLastPageReturnsFocusToTheSelectedFilter() {
        setContent(
            initial = initialState.copy(favoriteTotal = 3, favoriteScanned = 2, filter = LibraryFilter.PHOTO),
            nextPage = listOf(LibraryEntry(chatId = 3, messageId = 12, title = "More photos", kind = MediaKind.PHOTO))
        )
        leaveTouchMode()
        val more = composeRule.onNodeWithTag("library_load_more")
        more.performSemanticsAction(SemanticsActions.RequestFocus)
        more.performKeyInput { pressKey(Key.DirectionCenter) }

        more.assertDoesNotExist()
        composeRule.onNodeWithTag("library_filter_photo").assertIsFocused()
        composeRule.onNodeWithText("More photos").assertIsDisplayed()
    }

    @Test
    fun completingAPageDoesNotStealFocusFromATile() {
        val finish = setContent(
            initial = initialState.copy(favoriteTotal = 3, favoriteScanned = 2, filter = LibraryFilter.PHOTO),
            nextPage = listOf(LibraryEntry(chatId = 3, messageId = 12, title = "More photos", kind = MediaKind.PHOTO)),
            delayPage = true
        )
        leaveTouchMode()
        val more = composeRule.onNodeWithTag("library_load_more")
        val tile = composeRule.onNodeWithTag("library_item_11")
        more.performSemanticsAction(SemanticsActions.RequestFocus)
        more.performKeyInput { pressKey(Key.DirectionCenter) }
        more.performKeyInput { pressKey(Key.DirectionDown) }
        tile.assertIsFocused()

        finish()

        more.assertDoesNotExist()
        tile.assertIsFocused()
    }

    @Test
    fun removingTheFocusedTileMovesFocusToItsNeighbor() {
        val original = initialState.favorites.first()
        val neighbor = original.copy(messageId = 12)
        val state = mutableStateOf(initialState.copy(favorites = listOf(original, neighbor)))
        composeRule.setContent {
            GravityTheme { LibraryContent(state.value, onAction = {}, onOpenMedia = { _, _ -> }) }
        }
        leaveTouchMode()
        val tile = composeRule.onNodeWithTag("library_item_11")
        tile.performSemanticsAction(SemanticsActions.RequestFocus)
        tile.assertIsFocused()

        composeRule.runOnIdle { state.value = state.value.copy(favorites = listOf(neighbor)) }

        composeRule.onNodeWithTag("library_item_12").assertIsFocused()

        composeRule.runOnIdle { state.value = state.value.copy(favorites = emptyList(), favoriteTotal = 0) }
        composeRule.onNodeWithTag("library_item_12").assertDoesNotExist()
        composeRule.onNodeWithTag("library_tab_favorites").assertIsFocused()
    }

    @Test
    fun returningFromTheViewerRestoresTheScrolledHistoryTile() {
        val history = (1L..40L).map { id ->
            LibraryEntry(chatId = 2L, messageId = id, title = "Watched clip $id", progressPercent = 40)
        }
        val state = initialState.copy(tab = LibraryTab.HISTORY, history = history)
        val opened = mutableStateOf<Pair<Long, Long>?>(null)
        composeRule.setContent {
            GravityTheme {
                val holder = rememberSaveableStateHolder()
                if (opened.value == null) {
                    holder.SaveableStateProvider("library") {
                        LibraryContent(
                            state,
                            onAction = {},
                            onOpenMedia = { chatId, messageId -> opened.value = chatId to messageId }
                        )
                    }
                }
            }
        }
        leaveTouchMode()
        composeRule.onNodeWithTag("library_grid").performScrollToIndex(30)
        val tile = composeRule.onNodeWithTag("library_item_31")
        tile.performSemanticsAction(SemanticsActions.RequestFocus)
        tile.assertIsFocused().performKeyInput { pressKey(Key.DirectionCenter) }
        composeRule.runOnIdle {
            assertEquals(2L to 31L, opened.value)
            opened.value = null
        }

        tile.assertIsDisplayed().assertIsFocused()
    }

    /**
     * A phone emulator starts in touch mode, where Compose does not focus nodes. A real key
     * event takes the window out of touch mode, which is the state a TV is always in.
     */
    private fun leaveTouchMode() {
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_DOWN)
        composeRule.waitForIdle()
    }

    private fun setContent(
        initial: LibraryUiState = initialState,
        nextPage: List<LibraryEntry> = emptyList(),
        delayPage: Boolean = false,
        onOpenMedia: (Long, Long) -> Unit = { _, _ -> }
    ): () -> Unit {
        var finish = {}
        composeRule.setContent {
            GravityTheme {
                var state by remember { mutableStateOf(initial) }
                fun appendPage(current: LibraryUiState): LibraryUiState = current.copy(
                    favorites = current.favorites + nextPage,
                    favoriteScanned = current.favoriteTotal,
                    loadingFavorites = false
                )
                finish = { state = appendPage(state) }
                LibraryContent(
                    state = state,
                    onAction = { action ->
                        state = when (action) {
                            is LibraryAction.SelectTab -> state.copy(tab = action.tab, filter = LibraryFilter.ALL)
                            is LibraryAction.SelectFilter -> state.copy(filter = action.filter)
                            is LibraryAction.SelectHistoryOrder -> state.copy(historyOrder = action.order)
                            LibraryAction.LoadMoreFavorites -> if (delayPage) {
                                state.copy(loadingFavorites = true)
                            } else {
                                appendPage(state)
                            }
                            else -> state
                        }
                    },
                    onOpenMedia = onOpenMedia
                )
            }
        }
        return { composeRule.runOnIdle(finish) }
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
