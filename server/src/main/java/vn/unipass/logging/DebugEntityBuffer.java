package vn.unipass.logging;

import java.util.ArrayList;
import java.util.List;

/**
 * Lines collected while one HTTP request runs. The filter writes them as one system-log row.
 */
public final class DebugEntityBuffer {

    static final int MAX_LINES = 300;

    private static final ThreadLocal<List<String>> LINES = new ThreadLocal<>();

    private DebugEntityBuffer() {}

    public static void start() {
        LINES.set(new ArrayList<>());
    }

    public static boolean active() {
        return LINES.get() != null && !DebugLogGuard.writing();
    }

    public static void add(String line) {
        List<String> lines = LINES.get();
        if (lines == null || DebugLogGuard.writing() || line == null || line.isBlank()) {
            return;
        }
        if (lines.size() < MAX_LINES) {
            lines.add(line);
        }
    }

    /** Joins the lines and clears the buffer. An empty buffer returns an empty string. */
    public static String drain() {
        List<String> lines = LINES.get();
        LINES.remove();
        if (lines == null || lines.isEmpty()) {
            return "";
        }
        String text = String.join("\n", lines);
        if (lines.size() >= MAX_LINES) {
            text = text + "\n… đã cắt bớt, tối đa " + MAX_LINES + " dòng trong một request";
        }
        return text;
    }
}
