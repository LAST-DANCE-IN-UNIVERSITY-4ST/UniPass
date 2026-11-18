package vn.unipass.logging;

/**
 * Stops the debug trace from recording the queries that write the trace itself.
 */
public final class DebugLogGuard {

    private static final ThreadLocal<Boolean> WRITING = ThreadLocal.withInitial(() -> false);

    private DebugLogGuard() {}

    public static boolean writing() {
        return Boolean.TRUE.equals(WRITING.get());
    }

    public static void setWriting(boolean writing) {
        if (writing) {
            WRITING.set(true);
        } else {
            WRITING.remove();
        }
    }
}
