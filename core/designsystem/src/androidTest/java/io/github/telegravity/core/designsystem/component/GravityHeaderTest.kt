package io.github.telegravity.core.designsystem.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.telegravity.core.designsystem.R
import io.github.telegravity.core.designsystem.theme.GravityTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class GravityHeaderTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun headerHighlightsTheLeadingEdgeInBothDirections() {
        composeRule.setContent {
            GravityTheme {
                Column {
                    listOf(LayoutDirection.Ltr, LayoutDirection.Rtl).forEach { direction ->
                        CompositionLocalProvider(LocalLayoutDirection provides direction) {
                            GravityHeaderSurface(Modifier.width(256.dp).testTag(direction.name)) {}
                        }
                    }
                }
            }
        }

        val ltr = composeRule.onNodeWithTag(LayoutDirection.Ltr.name).captureToImage().toPixelMap()
        val rtl = composeRule.onNodeWithTag(LayoutDirection.Rtl.name).captureToImage().toPixelMap()
        val x = ltr.width / 10
        val y = ltr.height / 4
        val right = ltr.width - x - 1
        assertTrue(ltr[x, y].luminance() > ltr[right, y].luminance())
        assertTrue(rtl[right, y].luminance() > rtl[x, y].luminance())
    }

    @Test
    fun narrowHeaderMovesActionsBelowTheTitle() {
        composeRule.setContent {
            GravityTheme {
                GravityPageHeader(
                    title = "Documentaries",
                    iconRes = R.drawable.gravity_ic_library,
                    titleModifier = Modifier.testTag("test_header_title"),
                    modifier = Modifier.width(320.dp)
                ) {
                    GravityHeaderAction(
                        label = "Browse recordings",
                        iconRes = R.drawable.gravity_ic_chats,
                        onClick = {},
                        modifier = Modifier.testTag("test_header_action")
                    )
                }
            }
        }

        val title = composeRule.onNodeWithTag("test_header_title").assertIsDisplayed()
        val action = composeRule.onNodeWithTag("test_header_action").assertIsDisplayed()
        assertTrue(action.fetchSemanticsNode().boundsInRoot.top > title.fetchSemanticsNode().boundsInRoot.bottom)
    }
}
