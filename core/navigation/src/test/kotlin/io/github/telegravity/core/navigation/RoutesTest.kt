package io.github.telegravity.core.navigation

import org.junit.Assert.assertEquals
import org.junit.Test

class RoutesTest {
    @Test
    fun conversationRouteCarriesChatId() {
        assertEquals("conversation/42", ConversationRoute.route(42))
        assertEquals("conversation/{chatId}", ConversationRoute.PATTERN)
    }

    @Test
    fun playerRouteCarriesChatAndMessage() {
        assertEquals("player/42/7", PlayerRoute.route(42, 7))
        assertEquals("player/{chatId}/{messageId}", PlayerRoute.PATTERN)
        assertEquals("gallery/42/7", PlayerRoute.gallery(42, 7))
        assertEquals("gallery/{chatId}/{messageId}", PlayerRoute.GALLERY_PATTERN)
    }
}
