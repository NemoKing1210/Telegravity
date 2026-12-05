package io.github.telegravity.feature.player

import android.view.KeyEvent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.platform.app.InstrumentationRegistry
import io.github.telegravity.core.designsystem.theme.GravityTheme
import io.github.telegravity.core.model.AppError
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalTestApi::class)
class PhotoGalleryContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun rightBrowsesForwardAndDownReachesTheToolbar() {
        val actions = show(LayoutDirection.Ltr)
        val viewport = composeRule.onNodeWithTag("photo_gallery_viewport")
        viewport.performKeyInput { pressKey(Key.DirectionRight) }
        assertEquals(listOf(PlayerAction.BrowsePhoto(forward = true)), actions)
        viewport.performKeyInput { pressKey(Key.DirectionDown) }
        composeRule.onNodeWithTag("player_back").assertIsFocused()
    }

    @Test
    fun okHidesTheToolbarWhileBrowsingAndDownBringsItBack() {
        val actions = show(LayoutDirection.Ltr)
        val viewport = composeRule.onNodeWithTag("photo_gallery_viewport")
        val back = composeRule.onNodeWithTag("player_back")

        viewport.assertIsFocused().performKeyInput { pressKey(Key.DirectionCenter) }
        back.assertDoesNotExist()
        composeRule.onNodeWithTag("photo_gallery_position").assertDoesNotExist()
        viewport.assertIsFocused().performKeyInput { pressKey(Key.DirectionRight) }
        assertEquals(listOf(PlayerAction.BrowsePhoto(forward = true)), actions)
        viewport.performKeyInput { pressKey(Key.DirectionDown) }
        back.assertIsFocused().performKeyInput { pressKey(Key.DirectionUp) }
        viewport.assertIsFocused().performKeyInput { pressKey(Key.DirectionCenter) }
        back.assertDoesNotExist()
        viewport.performKeyInput { pressKey(Key.DirectionCenter) }
        viewport.assertIsFocused()
        composeRule.onNodeWithTag("photo_gallery_position").assertExists()
    }

    @Test
    fun rightBrowsesBackwardInRtl() {
        val actions = show(LayoutDirection.Rtl)
        composeRule.onNodeWithTag("photo_gallery_viewport").performKeyInput { pressKey(Key.DirectionRight) }
        assertEquals(listOf(PlayerAction.BrowsePhoto(forward = false)), actions)
    }

    @Test
    fun pagingStillWorksWhileRetryHasFocus() {
        val actions = show(
            direction = LayoutDirection.Ltr,
            state = PlayerUiState(loading = false, error = AppError.NotFound("Missing photo")),
            focusTag = "player_retry"
        )
        val retry = composeRule.onNodeWithTag("player_retry")
        retry.performKeyInput { pressKey(Key.DirectionRight) }
        assertEquals(listOf(PlayerAction.BrowsePhoto(forward = true)), actions)
        retry.performKeyInput { pressKey(Key.DirectionDown) }
        composeRule.onNodeWithTag("player_back").assertIsFocused()
    }

    private fun show(
        direction: LayoutDirection,
        state: PlayerUiState = PlayerUiState(),
        focusTag: String = "photo_gallery_viewport"
    ): List<PlayerAction> {
        val actions = mutableListOf<PlayerAction>()
        composeRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                GravityTheme {
                    PhotoGalleryContent(
                        position = PhotoGalleryPosition(20, 2, 3, 21, 19),
                        state = state,
                        onAction = { actions += it },
                        onBack = {}
                    )
                }
            }
        }
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_DOWN)
        composeRule.onNodeWithTag(focusTag).performSemanticsAction(SemanticsActions.RequestFocus)
        return actions
    }
}
