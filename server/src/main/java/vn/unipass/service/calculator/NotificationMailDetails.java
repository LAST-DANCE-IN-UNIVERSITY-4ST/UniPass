package vn.unipass.service.calculator;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The label and value lines a settlement or statement mail shows as a table. The lines are written into the notification
 * payload (key {@link #PAYLOAD_KEY}) when the notification is published, so the mail shows what the bell showed. A value is a
 * stored figure written as text; nothing is computed here. A line with no value is left out.
 * Pure logic, no Spring state, no I/O. Source: .vibe/UNI-98/SPECS.md B9, Q12 A, Q13.
 */
public final class NotificationMailDetails {

    /** The payload key that carries the lines: a list of objects with a label and a value. */
    public static final String PAYLOAD_KEY = "mailDetails";
    /** The key of a line's label. */
    public static final String LABEL = "label";
    /** The key of a line's value. */
    public static final String VALUE = "value";

    private final List<Map<String, String>> lines = new ArrayList<>();

    private NotificationMailDetails() {
    }

    // Starts an empty list of lines.
    public static NotificationMailDetails create() {
        return new NotificationMailDetails();
    }

    // Adds a text line; a null or blank value adds nothing (for example, no reason when the run was not rejected).
    public NotificationMailDetails text(String label, String value) {
        if (value != null && !value.isBlank()) {
            Map<String, String> line = new LinkedHashMap<>();
            line.put(LABEL, label);
            line.put(VALUE, value.strip());
            lines.add(line);
        }
        return this;
    }

    // Adds a money line written as 7.000đ, the same way the notification text writes it (UNI-81 Q11 (3)).
    public NotificationMailDetails money(String label, long amountVnd) {
        return text(label, NotificationRenderer.formatMoney(amountVnd));
    }

    // The payload with the lines added under the key; the given payload is not changed.
    public Map<String, Object> into(Map<String, Object> payload) {
        Map<String, Object> merged = new LinkedHashMap<>(payload);
        merged.put(PAYLOAD_KEY, List.copyOf(lines));
        return merged;
    }
}
