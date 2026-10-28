package vn.unipass.service.calculator;

import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;

/** Pure rules of hold, release and charge on integer VND. No Spring, no I/O. Source: srs-05 UP-WAL-05..07; UNI-27 Q3, Q5, Q6. */
public final class RideFareCalculator {

    private RideFareCalculator() {}

    /** Part of the hold to give back: hold minus the real fare; a real fare above the hold is refused (UP-WAL-06, Q6 (2)). */
    public static long releaseAmount(long heldVnd, long actualVnd) {
        if (actualVnd > heldVnd) {
            throw new AppException(ErrorCode.FARE_EXCEEDS_HOLD);
        }
        return heldVnd - actualVnd;
    }

    /** True when the balance is at least the amount; the overdraft limit does not count for a hold (UP-WAL-05, Q3 a). */
    public static boolean covers(long balanceVnd, long amountVnd) {
        return balanceVnd >= amountVnd;
    }

    /** Refuses a hold or charge the balance does not cover (UP-WAL-05, Q3 a). */
    public static void requireCovers(long balanceVnd, long amountVnd) {
        if (!covers(balanceVnd, amountVnd)) {
            throw new AppException(ErrorCode.INSUFFICIENT_BALANCE);
        }
    }

    /** A repeated call may only repeat the amount already written; another amount is a conflict (Q5 a). */
    public static void requireSameAmount(long writtenVnd, long requestedVnd) {
        if (writtenVnd != requestedVnd) {
            throw new AppException(ErrorCode.IDEMPOTENCY_CONFLICT);
        }
    }
}
