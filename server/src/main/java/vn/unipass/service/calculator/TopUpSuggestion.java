package vn.unipass.service.calculator;

/**
 * The smallest wallet top-up that covers a shortfall. Top-up is an integer number of VND, a multiple of 1,000, and at
 * least 10,000 (the same bounds as {@code TopUpRequest}). 9,765 rounds up to 10,000. The fare hold itself stays exact.
 */
public final class TopUpSuggestion {

    public static final long STEP_VND = 1_000L;
    public static final long MIN_VND = 10_000L;
    public static final long MAX_VND = 20_000_000L;

    private TopUpSuggestion() {
    }

    /** Round the missing amount up to the next 1,000 VND, then into the range a top-up accepts. Zero when nothing is missing. */
    public static long coverShortfall(long shortfallVnd) {
        if (shortfallVnd <= 0) {
            return 0L;
        }
        long remainder = shortfallVnd % STEP_VND;
        long rounded = remainder == 0 ? shortfallVnd : shortfallVnd + (STEP_VND - remainder);
        if (rounded < MIN_VND) {
            return MIN_VND;
        }
        if (rounded > MAX_VND) {
            return MAX_VND;
        }
        return rounded;
    }
}
