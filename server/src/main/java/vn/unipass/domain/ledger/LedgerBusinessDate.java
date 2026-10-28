package vn.unipass.domain.ledger;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

/** The business date of a ledger line is the Vietnam date of its posting time (UNI-26 Q9, UNI-24 D5). */
public final class LedgerBusinessDate {

    public static final ZoneId VIETNAM = ZoneId.of("Asia/Ho_Chi_Minh");

    private LedgerBusinessDate() {}

    public static LocalDate of(Instant postedAt) {
        return postedAt.atZone(VIETNAM).toLocalDate();
    }
}
