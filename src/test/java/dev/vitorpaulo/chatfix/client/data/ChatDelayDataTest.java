package dev.vitorpaulo.chatfix.client.data;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChatDelayDataTest {
    private static final long GUARD_NANOS = 50_000_000L;

    @Test
    void suppressesInputForTheTrackedChatWidgetOnly() {
        Object chatInput = new Object();
        Object unrelatedInput = new Object();

        assertTrue(ChatDelayData.shouldSuppressInput(
                chatInput, chatInput, 100L, 100L
        ));
        assertFalse(ChatDelayData.shouldSuppressInput(
                unrelatedInput, chatInput, 100L, 100L
        ));
    }

    @Test
    void guardExpiresAtFiftyMilliseconds() {
        Object chatInput = new Object();

        assertTrue(ChatDelayData.shouldSuppressInput(
                chatInput, chatInput, 1_000L, 1_000L + GUARD_NANOS - 1L
        ));
        assertFalse(ChatDelayData.shouldSuppressInput(
                chatInput, chatInput, 1_000L, 1_000L + GUARD_NANOS
        ));
    }

    @Test
    void rejectsMissingOrInvalidGuardState() {
        Object chatInput = new Object();

        assertFalse(ChatDelayData.shouldSuppressInput(
                chatInput, null, 100L, 100L
        ));
        assertFalse(ChatDelayData.shouldSuppressInput(
                chatInput, chatInput, 0L, 100L
        ));
        assertFalse(ChatDelayData.shouldSuppressInput(
                chatInput, chatInput, 200L, 100L
        ));
    }
}
