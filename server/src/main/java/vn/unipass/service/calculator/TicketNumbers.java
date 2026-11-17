package vn.unipass.service.calculator;

import java.time.YearMonth;
import java.time.format.DateTimeFormatter;

/**
 * The readable numbers of orders and tickets: {@code TO-YYYYMM-######} and {@code TK-YYYYMM-#######}. The counter pads to
 * the width and grows past it, never cuts. Pure.
 * Source: docs/database/06-ticket-sales.md §3; UNI-30 Q6.
 */
public final class TicketNumbers {

    private static final DateTimeFormatter YEAR_MONTH = DateTimeFormatter.ofPattern("yyyyMM");

    private TicketNumbers() {}

    /** Builds the order number from the month and the counter (6 digits at least). Source: 06 §3. */
    public static String orderNo(YearMonth month, long sequence) {
        requirePositive(sequence);
        return "TO-" + month.format(YEAR_MONTH) + "-" + String.format("%06d", sequence);
    }

    /** Builds the ticket number from the month and the counter (7 digits at least). Source: UNI-30 Q6. */
    public static String ticketNo(YearMonth month, long sequence) {
        requirePositive(sequence);
        return "TK-" + month.format(YEAR_MONTH) + "-" + String.format("%07d", sequence);
    }

    /** Builds the refund receipt number from the month and the counter (6 digits at least). Source: UNI-90 SPECS 4b R6. */
    public static String refundReceiptNo(YearMonth month, long sequence) {
        requirePositive(sequence);
        return "HT-" + month.format(YEAR_MONTH) + "-" + String.format("%06d", sequence);
    }

    private static void requirePositive(long sequence) {
        if (sequence < 1) {
            throw new IllegalArgumentException("A counter value starts at 1, got " + sequence);
        }
    }
}
