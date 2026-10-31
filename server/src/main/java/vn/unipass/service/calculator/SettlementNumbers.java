package vn.unipass.service.calculator;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * The readable numbers of a settlement run and its statements: {@code CLR-yyyyMMdd-NNN} and {@code <RunNo>-<OrganizationCode>-V<RunVersion>}.
 * The counter pads to three digits and grows past it, never cuts. Pure.
 * Source: srs-08 UP-CLR-23, Q85; docs/database/08-revenue-clearing.md §4.8, §4.10; UNI-66 Q7 (d).
 */
public final class SettlementNumbers {

    private static final DateTimeFormatter PERIOD_START = DateTimeFormatter.ofPattern("yyyyMMdd");

    private SettlementNumbers() {}

    /** Builds the run number from the first day of the period and the counter of runs of that day. Source: UP-CLR-23. */
    public static String runNo(LocalDate periodStart, long sequence) {
        if (sequence < 1) {
            throw new IllegalArgumentException("A counter value starts at 1, got " + sequence);
        }
        return "CLR-" + periodStart.format(PERIOD_START) + "-" + String.format("%03d", sequence);
    }

    /** Builds the statement number of one organization in one run version. Source: UP-CLR-23, Q85b. */
    public static String statementNo(String runNo, String organizationCode, int runVersion) {
        return runNo + "-" + organizationCode + "-V" + runVersion;
    }
}
