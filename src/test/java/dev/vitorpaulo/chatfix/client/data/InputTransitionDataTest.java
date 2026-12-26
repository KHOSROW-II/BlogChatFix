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
        InputTransitionData.onScreenOpened(now + 1L);

        assertTrue(InputTransitionData.shouldSuppressKeyEvent(keyW, REPEAT));
        assertTrue(InputTransitionData.shouldSuppressCharacterInput(now + 2L));
        assertFalse(InputTransitionData.shouldSuppressKeyEvent(65, PRESS));
    }

    @Test
    void allowsFreshTypingAfterInheritedKeysAreReleasedAndQueueIsDrained() {
        long now = 10_000L;
        int keyW = 87;

        InputTransitionData.onKeyEvent(keyW, PRESS, now);
        InputTransitionData.onScreenOpened(now + 1L);
        InputTransitionData.onKeyEvent(keyW, RELEASE, now + 2L);

        assertFalse(InputTransitionData.shouldSuppressKeyEvent(65, PRESS));
        assertTrue(InputTransitionData.shouldSuppressCharacterInput(now + 3L));
        assertFalse(InputTransitionData.shouldSuppressCharacterInput(now + DRAIN_NANOS + 2L));
    }

    @Test
    void drainsRecentCharacterCallbacksWhenKeyWasReleasedJustBeforeScreenOpen() {
        long now = 15_000L;
        int keyW = 87;

        InputTransitionData.onKeyEvent(keyW, PRESS, now);
        InputTransitionData.onKeyEvent(keyW, RELEASE, now + 1L);
        InputTransitionData.onScreenOpened(now + 2L);

        // A release immediately before opening is represented by the recent
        // physical-key activity window only when the key was actually held
        // across the transition. A key already up is not inherited.
        assertFalse(InputTransitionData.shouldSuppressCharacterInput(now + 3L));
    }

    @Test
    void waitsForEveryInheritedKeyToBeReleased() {
        long now = 20_000L;
        int keyW = 87;
        int keyA = 65;

        InputTransitionData.onKeyEvent(keyW, PRESS, now);
        InputTransitionData.onKeyEvent(keyA, PRESS, now + 1L);
        InputTransitionData.onScreenOpened(now + 2L);

        InputTransitionData.onKeyEvent(keyW, RELEASE, now + 3L);

        assertTrue(InputTransitionData.shouldSuppressCharacterInput(now + 4L));

        InputTransitionData.onKeyEvent(keyA, RELEASE, now + 5L);

        assertTrue(InputTransitionData.shouldSuppressCharacterInput(now + 6L));
        assertFalse(InputTransitionData.shouldSuppressCharacterInput(now + DRAIN_NANOS + 5L));
    }

    @Test
    void doesNotTreatModifierKeysAsInheritedTextInput() {
        long now = 30_000L;

        InputTransitionData.onKeyEvent(341, PRESS, now); // Left Control
        InputTransitionData.onScreenOpened(now + 1L);

        assertFalse(InputTransitionData.shouldSuppressCharacterInput(now + 2L));
        assertFalse(InputTransitionData.shouldSuppressKeyEvent(65, PRESS));
    }

    @Test
    void resetsInheritedStateWhenScreenClosesOrWindowLosesFocus() {
        long now = 40_000L;

        InputTransitionData.onKeyEvent(87, PRESS, now);
        InputTransitionData.onScreenOpened(now + 1L);
        InputTransitionData.onScreenClosed();

        assertFalse(InputTransitionData.shouldSuppressCharacterInput(now + 2L));
        assertFalse(InputTransitionData.shouldSuppressKeyEvent(87, REPEAT));

        InputTransitionData.onScreenOpened(now + 3L);
        InputTransitionData.onWindowFocusLost();

        assertFalse(InputTransitionData.shouldSuppressCharacterInput(now + 4L));
        assertFalse(InputTransitionData.shouldSuppressKeyEvent(87, REPEAT));
    }

    @Test
    void tracksNewScreenTransitionsIndependently() {
        long now = 50_000L;

        InputTransitionData.onScreenOpened(now);
        InputTransitionData.onKeyEvent(65, PRESS, now + 1L);
        assertFalse(InputTransitionData.shouldSuppressCharacterInput(now + 2L));

        InputTransitionData.onScreenOpened(now + 3L);

        assertTrue(InputTransitionData.shouldSuppressKeyEvent(65, REPEAT));
        assertTrue(InputTransitionData.shouldSuppressCharacterInput(now + 4L));
    }

    @Test
    void reconcilesMissedReleaseCallbackSoTypingCannotRemainBlockedForSeconds() {
        long now = 100_000L;
        int keyW = 87;

        InputTransitionData.onKeyEvent(keyW, PRESS, now);
        InputTransitionData.onScreenOpened(now + 1L);

        // GLFW reports that W is up even though its release callback was
        // missed by the input callback path.
        InputTransitionData.reconcileInheritedKeys(keyCode -> false, now + 5_000_000_000L);

        assertFalse(InputTransitionData.shouldSuppressKeyEvent(keyW, REPEAT));
        assertFalse(InputTransitionData.shouldSuppressCharacterInput(now + 5_000_000_001L));
    }

    @Test
    void keepsGuardActiveWhileGlfwReportsInheritedKeyIsStillPhysicallyDown() {
        long now = 200_000L;
        int keyW = 87;

        InputTransitionData.onKeyEvent(keyW, PRESS, now);
        InputTransitionData.onScreenOpened(now + 1L);

        InputTransitionData.reconcileInheritedKeys(keyCode -> true, now + 10_000L);

        assertTrue(InputTransitionData.shouldSuppressKeyEvent(keyW, REPEAT));
        assertTrue(InputTransitionData.shouldSuppressCharacterInput(now + 10_001L));
    }

    @Test
    void drainsOnlyBrieflyWhenPolledReleaseWasRecent() {
        long now = 300_000L;
        int keyW = 87;

        InputTransitionData.onKeyEvent(keyW, PRESS, now);
        InputTransitionData.onScreenOpened(now + 1L);
        InputTransitionData.onKeyEvent(keyW, REPEAT, now + 2L);

        InputTransitionData.reconcileInheritedKeys(keyCode -> false, now + 10L);

        assertTrue(InputTransitionData.shouldSuppressCharacterInput(now + 11L));
        assertFalse(InputTransitionData.shouldSuppressCharacterInput(now + 10L + DRAIN_NANOS));
    }

    @Test
    void waitsUntilAllPolledKeysArePhysicallyReleased() {
        long now = 400_000L;
        int keyW = 87;
        int keyA = 65;

        InputTransitionData.onKeyEvent(keyW, PRESS, now);
        InputTransitionData.onKeyEvent(keyA, PRESS, now + 1L);
        InputTransitionData.onScreenOpened(now + 2L);

        InputTransitionData.reconcileInheritedKeys(keyCode -> keyCode == keyA, now + 3L);
        assertTrue(InputTransitionData.shouldSuppressCharacterInput(now + 4L));

        InputTransitionData.reconcileInheritedKeys(keyCode -> false, now + DRAIN_NANOS + 10L);
        assertFalse(InputTransitionData.shouldSuppressCharacterInput(now + DRAIN_NANOS + 11L));
    }
}
