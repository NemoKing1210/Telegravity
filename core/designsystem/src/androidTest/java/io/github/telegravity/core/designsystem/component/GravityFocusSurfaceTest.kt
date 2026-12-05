package io.github.telegravity.core.designsystem.component

import android.view.KeyEvent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import io.github.telegravity.core.designsystem.theme.GravityColors
import io.github.telegravity.core.designsystem.theme.GravityTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class GravityFocusSurfaceTest {
    @get:Rule
    val composeRule = createComposeRule()

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun reducedMotionKeepsTheFocusRingAndLeavesTheCardUnscaled() {
        var focusRing = Color.Unspecified
        composeRule.setContent {
            GravityTheme(focusAnimation = false) {
                val ring = GravityColors.FocusRing
                SideEffect { focusRing = ring }
                Column {
                    GravityCard(onClick = {}, modifier = Modifier.testTag("first_card")) {}
                    GravityCard(onClick = {}, modifier = Modifier.testTag("focus_card")) {
                        Box(Modifier.size(48.dp).testTag("card_content"))
                    }
                }
            }
        }
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_DOWN)
        composeRule.onNodeWithTag("first_card").performSemanticsAction(SemanticsActions.RequestFocus)
        val card = composeRule.onNodeWithTag("focus_card").assertIsNotFocused()
        val content = composeRule.onNodeWithTag("card_content", useUnmergedTree = true)
        val originalBounds = content.fetchSemanticsNode().boundsInRoot

        card.performSemanticsAction(SemanticsActions.RequestFocus)
        card.assertIsFocused()
        assertEquals(originalBounds, content.fetchSemanticsNode().boundsInRoot)
        val pixels = card.captureToImage().toPixelMap()
        assertEquals(focusRing.toArgb(), pixels[pixels.width / 2, 1].toArgb())
    }
}
