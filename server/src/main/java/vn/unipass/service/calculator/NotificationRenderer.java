package vn.unipass.service.calculator;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import vn.unipass.domain.notification.RenderedNotification;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;

/**
 * Fills the {{name}} placeholders of a template. Money arrives as a long VND amount and is written as 7.000đ.
 * A placeholder with no value is an error, never an empty string. Pure logic, no Spring state, no I/O.
 * Source: docs/database/09-dispute-notification-report.md §4.4, §4.5; .vibe/UNI-81/SPECS.md Q11.
 */
public final class NotificationRenderer {

    private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\{(\\w+)}}");

    private NotificationRenderer() {
    }

    /** Renders title and body from the template text; throws NOTIFICATION_TEMPLATE_VARIABLE_MISSING for an unfilled name. Source: UNI-81 Q11 (2). */
    public static RenderedNotification render(String titleTemplate, String bodyTemplate, Map<String, String> text, Map<String, Long> money) {
        return new RenderedNotification(fill(titleTemplate, text, money), fill(bodyTemplate, text, money));
    }

    /** Writes a VND amount with a dot between thousands and the đ sign, for example 8.595đ. Source: UNI-81 Q11 (3); CLAUDE.md figure 8,595. */
    public static String formatMoney(long amountVnd) {
        if (amountVnd < 0) {
            throw new AppException(ErrorCode.INVALID_MONEY_AMOUNT);
        }
        String digits = Long.toString(amountVnd);
        StringBuilder grouped = new StringBuilder();
        int lead = digits.length() % 3;
        if (lead > 0) {
            grouped.append(digits, 0, lead);
        }
        for (int i = lead; i < digits.length(); i += 3) {
            if (grouped.length() > 0) {
                grouped.append('.');
            }
            grouped.append(digits, i, i + 3);
        }
        return grouped + "đ";
    }

    // Replaces each {{name}} from the text map first, then the money map; an unknown name is an error.
    private static String fill(String template, Map<String, String> text, Map<String, Long> money) {
        Matcher matcher = PLACEHOLDER.matcher(template);
        StringBuilder result = new StringBuilder();
        while (matcher.find()) {
            String name = matcher.group(1);
            String value;
            if (text != null && text.containsKey(name)) {
                value = text.get(name);
            } else if (money != null && money.containsKey(name)) {
                value = formatMoney(money.get(name));
            } else {
                throw new AppException(ErrorCode.NOTIFICATION_TEMPLATE_VARIABLE_MISSING);
            }
            matcher.appendReplacement(result, Matcher.quoteReplacement(value));
        }
        matcher.appendTail(result);
        return result.toString();
    }
}
