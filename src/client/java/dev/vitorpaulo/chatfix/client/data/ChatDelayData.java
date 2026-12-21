package dev.vitorpaulo.chatfix.client.data;

/** Tracks the short input-guard window after the chat screen opens. */
public final class ChatDelayData {
    private static final long INPUT_GUARD_NANOS = 50_000_000L;
    private static volatile long chatOpenedAtNanos;

    private ChatDelayData() {
    }

    public static void markChatOpened() {
        chatOpenedAtNanos = System.nanoTime();
    }

    public static boolean isWithinInputGuard() {
        long openedAt = chatOpenedAtNanos;
        if (openedAt == 0L) {
            return false;
        }

        long elapsed = System.nanoTime() - openedAt;
        return elapsed >= 0L && elapsed < INPUT_GUARD_NANOS;
    }
}
