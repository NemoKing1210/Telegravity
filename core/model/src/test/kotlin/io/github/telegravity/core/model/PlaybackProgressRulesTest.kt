package io.github.telegravity.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackProgressRulesTest {

    @Test
    fun missingProgressStartsAtZero() {
        assertEquals(0L, PlaybackProgressRules.resumePositionMs(null))
        assertEquals(0L, PlaybackProgressRules.resumePositionMs(progress(position = 0, duration = 100_000)))
    }

    @Test
    fun partialProgressResumesExactly() {
        assertEquals(42_000L, PlaybackProgressRules.resumePositionMs(progress(42_000, 100_000)))
    }

    @Test
    fun progressNearTheEndRestartsFromTheBeginning() {
        assertEquals(0L, PlaybackProgressRules.resumePositionMs(progress(96_000, 100_000)))
        assertEquals(0L, PlaybackProgressRules.resumePositionMs(progress(100_000, 100_000)))
    }

    @Test
    fun completionThresholdIsInclusive() {
        assertFalse(PlaybackProgressRules.isCompleted(94_999, 100_000))
        assertTrue(PlaybackProgressRules.isCompleted(95_000, 100_000))
    }

    @Test
    fun unknownDurationIsNeverCompleted() {
        assertFalse(PlaybackProgressRules.isCompleted(10_000, 0))
    }

    private fun progress(position: Long, duration: Long) = PlaybackProgress(
        accountId = AccountId(1),
        chatId = ChatId(2),
        messageId = MessageId(3),
        positionMs = position,
        durationMs = duration,
        updatedAtEpochMs = 0
    )
}
