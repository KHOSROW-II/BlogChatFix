package dev.vitorpaulo.chatfix.client.data;

/**
 * Tracks the single chat input widget that is protected immediately after
 * the chat screen opens.
 */
public final class ChatDelayData {
    private static final long INPUT_GUARD_NANOS = 50_000_000L;

    private static volatile InputGuard activeGuard;

    private ChatDelayData() {
    }

    public static void markChatOpened(Object chatInput) {
        if (chatInput == null) {
            activeGuard = null;
            return;
        }

        activeGuard = new InputGuard(chatInput, System.nanoTime());
    }

    public static void clearChatInput(Object chatInput) {
        InputGuard guard = activeGuard;
        if (guard != null && guard.widget() == chatInput) {
            activeGuard = null;
        }
    }

    public static boolean shouldSuppressInput(Object widget) {
        InputGuard guard = activeGuard;
        return guard != null && shouldSuppressInput(
                widget,
                guard.widget(),
                guard.openedAtNanos(),
                System.nanoTime()
        );
    }

    static boolean shouldSuppressInput(
            Object widget,
            Object guardedWidget,
            long openedAtNanos,
            long nowNanos
    ) {
        if (widget == null || widget != guardedWidget || openedAtNanos == 0L) {
            return false;
        }

        long elapsed = nowNanos - openedAtNanos;
        return elapsed >= 0L && elapsed < INPUT_GUARD_NANOS;
    }

    private record InputGuard(Object widget, long openedAtNanos) {
    }
}
