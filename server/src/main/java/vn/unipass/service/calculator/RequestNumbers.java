package vn.unipass.service.calculator;

import java.time.YearMonth;
import java.time.format.DateTimeFormatter;

/**
 * The readable number of a physical card request: {@code PCR-YYYYMM-XXXXXXXX}, the month plus an 8-character unique
 * suffix the caller supplies (no new sequence for this task, UNI-32 — the UX_tblPhysicalCardRequest_No constraint only
 * needs uniqueness, not an ordered counter). Pure.
 */
public final class RequestNumbers {

    private static final DateTimeFormatter YEAR_MONTH = DateTimeFormatter.ofPattern("yyyyMM");

    private RequestNumbers() {}

    /** Builds the request number from the month and an 8-character unique suffix (e.g. the first 8 hex of a UUID). */
    public static String requestNo(YearMonth month, String uniqueSuffix) {
        if (uniqueSuffix == null || uniqueSuffix.length() != 8) {
            throw new IllegalArgumentException("uniqueSuffix must be exactly 8 characters, got " + uniqueSuffix);
        }
        return "PCR-" + month.format(YEAR_MONTH) + "-" + uniqueSuffix.toUpperCase();
    }
}
