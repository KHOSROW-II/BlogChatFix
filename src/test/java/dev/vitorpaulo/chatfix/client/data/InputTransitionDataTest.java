package dev.vitorpaulo.chatfix.client.data;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InputTransitionDataTest {
    private static final int RELEASE = 0;
    private static final int PRESS = 1;
    private static final int REPEAT = 2;
    private static final long DRAIN_NANOS = 50_000_000L;

    @AfterEach
    void resetState() {
        InputTransitionData.resetForTests();
    }

    @Test
    void blocksKeysHeldBeforeOpeningAnyScreenUntilTheyAreReleased() {
        long now = 1_000L;
        int keyW = 87;

        InputTransitionData.onKeyEvent(keyW, PRESS, now);
        InputTransitionData.onScreenOpened();

        assertTrue(InputTransitionData.shouldSuppressKeyEvent(keyW, REPEAT));
        assertTrue(InputTransitionData.shouldSuppressCharacterInput(now));
        assertFalse(InputTransitionData.shouldSuppressKeyEvent(65, PRESS));
    }

    @Test
    void allowsFreshTypingAfterInheritedKeysAreReleasedAndQueueIsDrained() {
        long now = 10_000L;
        int keyW = 87;

        InputTransitionData.onKeyEvent(keyW, PRESS, now);
        InputTransitionData.onScreenOpened();
        InputTransitionData.onKeyEvent(keyW, RELEASE, now + 1L);

        assertFalse(InputTransitionData.shouldSuppressKeyEvent(65, PRESS));
        assertTrue(InputTransitionData.shouldSuppressCharacterInput(now + 2L));
        assertFalse(InputTransitionData.shouldSuppressCharacterInput(now + DRAIN_NANOS + 1L));
    }

    @Test
    void drainsRecentCharacterCallbacksWhenKeyWasReleasedJustBeforeScreenOpen() {
        long now = 15_000L;
        int keyW = 87;

        InputTransitionData.onKeyEvent(keyW, PRESS, now);
        InputTransitionData.onKeyEvent(keyW, RELEASE, now + 1L);
        InputTransitionData.onScreenOpened(now + 2L);

        assertTrue(InputTransitionData.shouldSuppressCharacterInput(now + 3L));
        assertFalse(InputTransitionData.shouldSuppressCharacterInput(now + DRAIN_NANOS + 3L));
    }

    @Test
    void waitsForEveryInheritedKeyToBeReleased() {
        long now = 20_000L;
        int keyW = 87;
        int keyA = 65;

        InputTransitionData.onKeyEvent(keyW, PRESS, now);
        InputTransitionData.onKeyEvent(keyA, PRESS, now + 1L);
        InputTransitionData.onScreenOpened();

        InputTransitionData.onKeyEvent(keyW, RELEASE, now + 2L);

        assertTrue(InputTransitionData.shouldSuppressCharacterInput(now + 3L));

        InputTransitionData.onKeyEvent(keyA, RELEASE, now + 4L);

        assertTrue(InputTransitionData.shouldSuppressCharacterInput(now + 5L));
        assertFalse(InputTransitionData.shouldSuppressCharacterInput(now + DRAIN_NANOS + 5L));
    }

    @Test
    void doesNotTreatModifierKeysAsInheritedTextInput() {
        long now = 30_000L;

        InputTransitionData.onKeyEvent(341, PRESS, now); // Left Control
        InputTransitionData.onScreenOpened();

        assertFalse(InputTransitionData.shouldSuppressCharacterInput(now));
        assertFalse(InputTransitionData.shouldSuppressKeyEvent(65, PRESS));
    }

    @Test
    void resetsInheritedStateWhenScreenClosesOrWindowLosesFocus() {
        long now = 40_000L;

        InputTransitionData.onKeyEvent(87, PRESS, now);
        InputTransitionData.onScreenOpened();
        InputTransitionData.onScreenClosed();

        assertFalse(InputTransitionData.shouldSuppressCharacterInput(now));
        assertFalse(InputTransitionData.shouldSuppressKeyEvent(87, REPEAT));

        InputTransitionData.onScreenOpened();
        InputTransitionData.onWindowFocusLost();

        assertFalse(InputTransitionData.shouldSuppressCharacterInput(now));
        assertFalse(InputTransitionData.shouldSuppressKeyEvent(87, REPEAT));
    }

    @Test
    void tracksNewScreenTransitionsIndependently() {
        long now = 50_000L;

        InputTransitionData.onScreenOpened();
        InputTransitionData.onKeyEvent(65, PRESS, now);
        assertFalse(InputTransitionData.shouldSuppressCharacterInput(now));

        InputTransitionData.onScreenOpened();

        assertTrue(InputTransitionData.shouldSuppressKeyEvent(65, REPEAT));
        assertTrue(InputTransitionData.shouldSuppressCharacterInput(now));
    }
}
