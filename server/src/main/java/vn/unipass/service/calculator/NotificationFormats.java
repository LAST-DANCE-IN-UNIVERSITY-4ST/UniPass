package vn.unipass.service.calculator;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * Writes dates, periods, distances and ID masks the same way in every notification text, in Vietnam time. Money goes
 * through {@link NotificationRenderer#formatMoney}. Integer arithmetic only. Pure logic, no Spring state, no I/O.
 * Source: .vibe/UNI-81 Q11 (3); docs/database/11-system-audit.md DEFAULT_TZ.
 */
public final class NotificationFormats {

    private static final ZoneId VIETNAM = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final String UNKNOWN = "không rõ";

    private NotificationFormats() {
    }

    /** A moment as "14:05 11/11/2026" in Vietnam time; "không rõ" when the moment is not known, so a notification never breaks the business action. */
    public static String dateTime(OffsetDateTime moment) {
        return moment == null ? UNKNOWN : moment.atZoneSameInstant(VIETNAM).format(DATE_TIME);
    }

    /** A calendar day as "11/11/2026"; "không rõ" when the day is not known. */
    public static String date(LocalDate day) {
        return day == null ? UNKNOWN : day.format(DATE);
    }

    /** A settlement period as "01/11/2026 – 30/11/2026". */
    public static String period(LocalDate start, LocalDate end) {
        return date(start) + " – " + date(end);
    }

    /** Metres as kilometres with one decimal and a comma, by integer arithmetic: 6400 gives "6,4". */
    public static String kilometres(int metres) {
        int whole = metres / 1000;
        int tenth = (metres % 1000) / 100;
        return whole + "," + tenth;
    }

    /** The last four digits of an ID number behind stars, "****1234"; "không rõ" when the number is not kept. */
    public static String maskedId(String last4) {
        return last4 == null || last4.isBlank() ? "không rõ" : "****" + last4.strip();
    }

    /** The name a rider reads for a time pass instead of its product code (Vé ngày, tuần, tháng liên thông; UNI-90). */
    public static String productName(String productCode) {
        return switch (productCode) {
            case "MULTI_DAY" -> "Vé ngày liên thông";
            case "MULTI_WEEK" -> "Vé tuần liên thông";
            case "MULTI_MONTH" -> "Vé tháng liên thông";
            default -> productCode;
        };
    }

    /** The same name without the word "Vé", for a sentence that already says "Vé {name}" (the activation notice). */
    public static String passName(String productCode) {
        String name = productName(productCode);
        return name.startsWith("Vé ") ? name.substring(3) : name;
    }
}
