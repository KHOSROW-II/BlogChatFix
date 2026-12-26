package dev.vitorpaulo.chatfix.client.data;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.function.IntPredicate;

/**
 * Prevents keyboard input that began during gameplay or the previous screen
 * from leaking into a newly opened screen.
 *
 * <p>GLFW character callbacks do not contain the physical key code that
 * produced the character. While any non-modifier key held at the screen
 * transition remains down, character callbacks are therefore suppressed.
 * Physical key state is reconciled with GLFW so a missed release callback
 * cannot leave the text-input guard active indefinitely.</p>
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
    private static final Map<Integer, Long> lastDownEventNanos = new HashMap<>();

    private static boolean screenActive;
    private static boolean releaseDrainActive;
    private static long releaseDrainUntilNanos;
    private static long mostRecentInheritedActivityNanos;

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
            lastDownEventNanos.remove(keyCode);

            if (inheritedHeldKeys.remove(keyCode)
                    && screenActive
                    && inheritedHeldKeys.isEmpty()) {
                startReleaseDrain(nowNanos);
            }
            return;
        }

        if (action == GLFW_PRESS || action == GLFW_REPEAT) {
            physicallyHeldKeys.add(keyCode);
            lastDownEventNanos.put(keyCode, nowNanos);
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
        mostRecentInheritedActivityNanos = nowNanos;

        for (int keyCode : physicallyHeldKeys) {
            if (!MODIFIER_KEYS.contains(keyCode)) {
                inheritedHeldKeys.add(keyCode);
                long lastEvent = lastDownEventNanos.getOrDefault(keyCode, nowNanos);
                mostRecentInheritedActivityNanos = Math.max(
                        mostRecentInheritedActivityNanos,
                        lastEvent
                );
            }
        }

        releaseDrainActive = false;
    }

    /**
     * Reconciles callback-based state with GLFW's current physical key state.
     *
     * <p>Some Linux input paths and compatibility mods can cause a release
     * callback to be missed or consumed. Without reconciliation, a key can
     * remain in inheritedHeldKeys forever and block all later typing. The
     * caller supplies GLFW's state query from the client-only input mixin.</p>
     */
    public static synchronized void reconcileInheritedKeys(
            IntPredicate isKeyPhysicallyDown,
            long nowNanos
    ) {
        if (!screenActive || inheritedHeldKeys.isEmpty()) {
            return;
        }

        boolean removedAny = false;
        Iterator<Integer> iterator = inheritedHeldKeys.iterator();
        while (iterator.hasNext()) {
            int keyCode = iterator.next();
            boolean physicallyDown;

            try {
                physicallyDown = isKeyPhysicallyDown.test(keyCode);
            } catch (RuntimeException | LinkageError exception) {
                // Fail open if GLFW cannot query this key: a stale guard must
                // never make text input unavailable indefinitely.
                physicallyDown = false;
            }

            if (!physicallyDown) {
                iterator.remove();
                physicallyHeldKeys.remove(keyCode);

                long lastEvent = lastDownEventNanos.getOrDefault(
                        keyCode,
                        mostRecentInheritedActivityNanos
                );
                mostRecentInheritedActivityNanos = Math.max(
                        mostRecentInheritedActivityNanos,
                        lastEvent
                );
                lastDownEventNanos.remove(keyCode);
                removedAny = true;
            }
        }

        if (removedAny && inheritedHeldKeys.isEmpty()) {
            long elapsedSinceLastKeyActivity = nowNanos - mostRecentInheritedActivityNanos;

            // If the key was released only moments ago, briefly drain a
            // possibly queued Linux character callback. If the callback was
            // missed for seconds, do not impose another delay on fresh typing.
            if (elapsedSinceLastKeyActivity >= 0L
                    && elapsedSinceLastKeyActivity < RELEASE_DRAIN_NANOS) {
                startReleaseDrain(nowNanos);
            } else {
                releaseDrainActive = false;
            }
        }
    }

    private static void startReleaseDrain(long nowNanos) {
        releaseDrainUntilNanos = nowNanos + RELEASE_DRAIN_NANOS;
        releaseDrainActive = true;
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
        lastDownEventNanos.clear();
        releaseDrainActive = false;
        mostRecentInheritedActivityNanos = 0L;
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
        lastDownEventNanos.clear();
        screenActive = false;
        releaseDrainActive = false;
        releaseDrainUntilNanos = 0L;
        mostRecentInheritedActivityNanos = 0L;
    }
}
