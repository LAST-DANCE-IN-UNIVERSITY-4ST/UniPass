package vn.unipass.service.calculator;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import vn.unipass.enums.AllocationStatus;
import vn.unipass.enums.PaymentMethod;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;

/**
 * The money and bookkeeping rules of an order that need no database: line amount, order total, the fingerprint of a command,
 * and where a new ticket starts in allocation. Integer VND only. Pure.
 * Source: docs/database/06-ticket-sales.md §4.2 to §4.4; UNI-30 Q7, Q9; UNI-29 Q7.
 */
public final class TicketOrderCalculator {

    private TicketOrderCalculator() {}

    /** One requested line, as the fingerprint sees it. */
    public record Line(String productCode, int quantity) {}

    /** Quantity times unit price. A product past the long range is INVALID_MONEY_AMOUNT, never a wrong number. Source: 06 §4.3. */
    public static long lineAmount(int quantity, long unitPriceVnd) {
        if (quantity < 1) {
            throw new IllegalArgumentException("A line needs a quantity of at least 1, got " + quantity);
        }
        try {
            return Math.multiplyExact((long) quantity, unitPriceVnd);
        } catch (ArithmeticException e) {
            throw new AppException(ErrorCode.INVALID_MONEY_AMOUNT);
        }
    }

    /** Sum of the line amounts; past the long range is INVALID_MONEY_AMOUNT. Source: 06 §4.2. */
    public static long subtotal(List<Long> lineAmounts) {
        long sum = 0;
        for (long amount : lineAmounts) {
            try {
                sum = Math.addExact(sum, amount);
            } catch (ArithmeticException e) {
                throw new AppException(ErrorCode.INVALID_MONEY_AMOUNT);
            }
        }
        return sum;
    }

    /** Subtotal minus discount. A discount above the subtotal is INVALID_MONEY_AMOUNT. Source: 06 §4.2 (CK Total). */
    public static long total(long subtotalVnd, long discountVnd) {
        if (discountVnd < 0 || discountVnd > subtotalVnd) {
            throw new AppException(ErrorCode.INVALID_MONEY_AMOUNT);
        }
        return subtotalVnd - discountVnd;
    }

    /** The fingerprint of a create-order command: account, then lines sorted by product code, so line order does not matter. Source: UNI-29 Q7 a. */
    public static String createFingerprint(UUID transitAccountId, List<Line> lines) {
        String joined = lines.stream()
                .sorted(Comparator.comparing(Line::productCode))
                .map(line -> line.productCode() + ":" + line.quantity())
                .collect(Collectors.joining(","));
        return transitAccountId + "|" + joined;
    }

    /** The fingerprint of a pay-order command: the order and the payment method. Source: UNI-29 Q7 a. */
    public static String payFingerprint(UUID ticketOrderId, PaymentMethod method) {
        return ticketOrderId + "|" + method.name();
    }

    /** The fingerprint of a cancel-ticket command: the ticket id alone (one ticket, one refund). Source: UNI-75 Q1. */
    public static String cancelFingerprint(UUID passengerTicketId) {
        return passengerTicketId.toString();
    }

    /** NOT_REQUIRED when the product is not allocated, PENDING otherwise. Source: UNI-30 Q9 a; 06 §4.4. */
    public static AllocationStatus initialAllocationStatus(String allocationMethod) {
        return "NONE".equals(allocationMethod) ? AllocationStatus.NOT_REQUIRED : AllocationStatus.PENDING;
    }
}
