package io.github.telegravity.core.designsystem.component

import android.view.KeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import io.github.telegravity.core.designsystem.theme.GravityTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalTestApi::class)
class GravityPaginationActionTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun paginationAndChatCardShareTheSameCorners() {
        val backdrop = Color.Magenta
        composeRule.setContent {
            GravityTheme(focusAnimation = false) {
                Column(Modifier.width(256.dp).background(backdrop)) {
                    GravityListRow(
                        title = "Documentaries",
                        onClick = {},
                        modifier = Modifier.testTag("chat_card"),
                        style = GravityListRowStyle.CHAT_CARD
                    )
                    GravityPaginationAction(
                        label = "Load more",
                        onClick = {},
                        modifier = Modifier.fillMaxWidth().testTag("page_action")
                    )
                }
            }
        }

        val corner = with(composeRule.density) { 4.dp.roundToPx() }
        val chatCard = composeRule.onNodeWithTag("chat_card").captureToImage().toPixelMap()
        val pagination = composeRule.onNodeWithTag("page_action").captureToImage().toPixelMap()
        assertEquals(backdrop, chatCard[corner, corner])
        assertEquals(chatCard[corner, corner], pagination[corner, corner])
    }

    @Test
    fun pagingKeepsFocusAndIgnoresAnotherOkWhileLoading() {
        val loading = mutableStateOf(false)
        var requests = 0
        composeRule.setContent {
            GravityTheme(focusAnimation = false) {
                GravityPaginationAction(
                    label = if (loading.value) "Loading" else "Load more",
                    loading = loading.value,
                    onClick = {
                        requests++
                        loading.value = true
                    },
                    modifier = Modifier.testTag("page_action")
                )
            }
        }
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_DOWN)

        val action = composeRule.onNodeWithTag("page_action")
        action.performSemanticsAction(SemanticsActions.RequestFocus)
        action.performKeyInput { pressKey(Key.DirectionCenter) }
        action.assertIsFocused().assertTextContains("Loading")
        action.performKeyInput { pressKey(Key.DirectionCenter) }

        composeRule.runOnIdle { assertEquals(1, requests) }
    }
}
