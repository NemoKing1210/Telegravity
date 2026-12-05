package io.github.telegravity.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.telegravity.core.designsystem.theme.GravityTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class GravityMediaTileTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun shortAndLongCaptionsReserveTheSameSpace() {
        composeRule.setContent {
            GravityTheme {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    GravityMediaTile(
                        title = "Short",
                        onClick = {},
                        modifier = Modifier.width(144.dp).testTag("short"),
                        titleMaxLines = 2
                    )
                    GravityMediaTile(
                        title = "A much longer title that wraps across multiple lines",
                        supportingText = "Channel",
                        onClick = {},
                        modifier = Modifier.width(144.dp).testTag("long"),
                        titleMaxLines = 2
                    )
                }
            }
        }

        val short = composeRule.onNodeWithTag("short").fetchSemanticsNode().boundsInRoot
        val long = composeRule.onNodeWithTag("long").fetchSemanticsNode().boundsInRoot
        assertEquals(long.height, short.height, 0.5f)
    }

    @Test
    fun atLargeTextArtworkAndFallbackHaveEqualHeightAndOneNamedActionEach() {
        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale = 1.3f)) {
                GravityTheme {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        GravityMediaTile("Short", {}, Modifier.width(180.dp).testTag("fallback"))
                        GravityMediaTile(
                            title = "A longer caption with an artwork preview",
                            onClick = {},
                            modifier = Modifier.width(180.dp).testTag("preview"),
                            artwork = { Box(Modifier.fillMaxSize().background(Color.DarkGray)) }
                        )
                    }
                }
            }
        }

        val fallback = composeRule.onNodeWithTag("fallback").fetchSemanticsNode().boundsInRoot
        val preview = composeRule.onNodeWithTag("preview").fetchSemanticsNode().boundsInRoot
        assertEquals(fallback.height, preview.height, 0.5f)
        composeRule.onAllNodes(hasClickAction()).assertCountEquals(2)
        composeRule.onAllNodes(hasClickAction() and hasText("Short")).assertCountEquals(1)
        composeRule.onAllNodes(hasClickAction() and hasText("A longer caption with an artwork preview"))
            .assertCountEquals(1)
    }

    @Test
    fun aSingleWideGridSlotDoesNotStretchThePreviewAcrossTheScreen() {
        composeRule.setContent {
            GravityTheme {
                Box(modifier = Modifier.width(520.dp), propagateMinConstraints = true) {
                    GravityMediaTile(title = "Single wide card", onClick = {}, modifier = Modifier.testTag("tile"))
                }
            }
        }

        composeRule.onNodeWithTag("tile").assertWidthIsEqualTo(420.dp)
    }

    @Test
    fun brightArtworkLeavesRoomForFocusAndProgressHasItsOwnTrack() {
        composeRule.setContent {
            GravityTheme {
                Row {
                    GravityMediaTile(
                        title = "Resume",
                        onClick = {},
                        modifier = Modifier.width(144.dp).testTag("resume"),
                        progress = 0.4f,
                        artwork = { Box(Modifier.fillMaxSize().background(Color.White).testTag("artwork")) }
                    )
                    GravityMediaTile("Recent", {}, Modifier.width(144.dp).testTag("recent"))
                }
            }
        }

        val resume = composeRule.onNodeWithTag("resume").fetchSemanticsNode().boundsInRoot
        val recent = composeRule.onNodeWithTag("recent").fetchSemanticsNode().boundsInRoot
        val artwork = composeRule.onNodeWithTag("artwork", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val progress = composeRule.onNode(
            SemanticsMatcher.expectValue(SemanticsProperties.ProgressBarRangeInfo, ProgressBarRangeInfo(0.4f, 0f..1f)),
            useUnmergedTree = true
        ).fetchSemanticsNode().boundsInRoot

        assertTrue(artwork.left > resume.left)
        assertTrue(artwork.right < resume.right)
        assertTrue(progress.top > artwork.bottom)
        assertEquals(artwork.width, progress.width, 0.5f)
        assertEquals(recent.height, resume.height, 0.5f)
    }
}
