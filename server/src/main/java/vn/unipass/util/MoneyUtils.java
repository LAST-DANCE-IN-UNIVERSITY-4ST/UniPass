package vn.unipass.util;

import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;

public final class MoneyUtils {

    private MoneyUtils() {}

    public static long requireValidVnd(Long amount) {
        if (amount == null || amount < 0) {
            throw new AppException(ErrorCode.INVALID_MONEY_AMOUNT, "Số tiền VND phải là số nguyên dương");
        }
        return amount;
    }

    public static long roundUpToNextThousand(long amountVnd) {
        if (amountVnd <= 0) return 0L;
        long remainder = amountVnd % 1000L;
        if (remainder == 0) return amountVnd;
        return amountVnd + (1000L - remainder);
    }
}
