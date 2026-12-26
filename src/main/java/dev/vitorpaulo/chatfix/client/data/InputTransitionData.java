package dev.vitorpaulo.chatfix.client.data;

import java.util.HashSet;
import java.util.Set;

/**
 * Prevents keyboard input that began during gameplay or the previous screen
 * from leaking into a newly opened screen.
 *
 * <p>GLFW character callbacks do not contain the physical key code that
 * produced the character. While any non-modifier key held at the screen
 * transition remains down, character callbacks are therefore suppressed.
 * A short drain window also protects transitions immediately after a key
 * release, when its character callback may still be queued by Linux.</p>
 */
public final class InputTransitionData {
    private static final int GLFW_RELEASE = 0;
    private static final int GLFW_PRESS = 1;
    private static final int GLFW_REPEAT = 2;

    private static final long RELEASE_DRAIN_NANOS = 50_000_000L;

    // GLFW key codes for left/right Shift, Control, Alt and Super.
    private static final Set<Integer> MODIFIER_KEYS = Set.of(
            340, 341, 342, 343,
            344, 345, 346, 347
    );

    private static final Set<Integer> physicallyHeldKeys = new HashSet<>();
    private static final Set<Integer> inheritedHeldKeys = new HashSet<>();

    private static boolean screenActive;
    private static boolean releaseDrainActive;
    private static long releaseDrainUntilNanos;
    private static boolean hasRecentNonModifierKeyActivity;
    private static long lastNonModifierKeyActivityNanos;

    private InputTransitionData() {
    }

    /**
     * Records physical key state from Keyboard#onKey before vanilla dispatches
     * the input to the currently open screen.
     */
    public static synchronized void onKeyEvent(int keyCode, int action, long nowNanos) {
        if (keyCode < 0) {
            return;
        }

        if (action == GLFW_RELEASE) {
            physicallyHeldKeys.remove(keyCode);
            markNonModifierActivity(keyCode, nowNanos);

            if (inheritedHeldKeys.remove(keyCode)
                    && screenActive
                    && inheritedHeldKeys.isEmpty()) {
                releaseDrainUntilNanos = nowNanos + RELEASE_DRAIN_NANOS;
                releaseDrainActive = true;
            }
            return;
        }

        if (action == GLFW_PRESS) {
            physicallyHeldKeys.add(keyCode);
            markNonModifierActivity(keyCode, nowNanos);
        } else if (action == GLFW_REPEAT) {
            physicallyHeldKeys.add(keyCode);
        }
    }

    private static void markNonModifierActivity(int keyCode, long nowNanos) {
        if (!MODIFIER_KEYS.contains(keyCode)) {
            hasRecentNonModifierKeyActivity = true;
            lastNonModifierKeyActivityNanos = nowNanos;
        }
    }

    /**
     * Called whenever Minecraft changes to a non-null screen. Every key that
     * was already down belongs to gameplay/the previous screen and must not
     * be replayed as UI input.
     */
    public static synchronized void onScreenOpened() {
        onScreenOpened(System.nanoTime());
    }

    public static synchronized void onScreenOpened(long nowNanos) {
        screenActive = true;
        inheritedHeldKeys.clear();

        for (int keyCode : physicallyHeldKeys) {
            if (!MODIFIER_KEYS.contains(keyCode)) {
                inheritedHeldKeys.add(keyCode);
            }
        }

        releaseDrainActive = false;

        // Also cover a key released just before the screen transition. Its
        // corresponding character callback may still be waiting in the
        // Linux event queue even though the physical key is no longer down.
        long elapsedSinceRecentKeyActivity = nowNanos - lastNonModifierKeyActivityNanos;
        if (inheritedHeldKeys.isEmpty()
                && hasRecentNonModifierKeyActivity
                && elapsedSinceRecentKeyActivity >= 0L
                && elapsedSinceRecentKeyActivity < RELEASE_DRAIN_NANOS) {
            releaseDrainUntilNanos = nowNanos + RELEASE_DRAIN_NANOS;
            releaseDrainActive = true;
        }
    }

    /**
     * Called when Minecraft returns to gameplay (or otherwise clears its
     * current screen).
     */
    public static synchronized void onScreenClosed() {
        screenActive = false;
        inheritedHeldKeys.clear();
        releaseDrainActive = false;
    }

    /**
     * GLFW sends synthetic releases on focus loss on most platforms, but do
     * not depend on that behavior: clear the tracked state explicitly.
     */
    public static synchronized void onWindowFocusLost() {
        physicallyHeldKeys.clear();
        inheritedHeldKeys.clear();
        releaseDrainActive = false;
        hasRecentNonModifierKeyActivity = false;
    }

    /**
     * Returns true when a key press/repeat belongs to a key that was already
     * held when the current screen opened. Releases are deliberately allowed
     * through so the inherited key can be cleared.
     */
    public static synchronized boolean shouldSuppressKeyEvent(int keyCode, int action) {
        return screenActive
                && keyCode >= 0
                && (action == GLFW_PRESS || action == GLFW_REPEAT)
                && inheritedHeldKeys.contains(keyCode);
    }

    /**
     * GLFW character callbacks have no source-key identifier. Suppress them
     * while inherited keys are physically down, and briefly afterward to
     * drain delayed callbacks from Linux desktop input queues.
     */
    public static synchronized boolean shouldSuppressCharacterInput(long nowNanos) {
        if (!screenActive) {
            return false;
        }

        if (!inheritedHeldKeys.isEmpty()) {
            return true;
        }

        if (!releaseDrainActive) {
            return false;
        }

        if (nowNanos - releaseDrainUntilNanos < 0L) {
            return true;
        }

        releaseDrainActive = false;
        return false;
    }

    static synchronized void resetForTests() {
        physicallyHeldKeys.clear();
        inheritedHeldKeys.clear();
        screenActive = false;
        releaseDrainActive = false;
        releaseDrainUntilNanos = 0L;
        hasRecentNonModifierKeyActivity = false;
        lastNonModifierKeyActivityNanos = 0L;
    }
}
