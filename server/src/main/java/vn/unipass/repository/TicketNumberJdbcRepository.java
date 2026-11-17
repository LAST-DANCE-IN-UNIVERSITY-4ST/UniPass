package vn.unipass.repository;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * Next value of the two counters behind the order and ticket numbers. A value taken inside a transaction that later rolls
 * back is not given back, so a number may be skipped but never repeated (PostgreSQL sequences).
 * Source: V19; docs/database/06-ticket-sales.md §3; UNI-30 Q6 a.
 */
@Repository
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class TicketNumberJdbcRepository {

    JdbcTemplate jdbcTemplate;

    /** The next order counter value. */
    public long nextOrderSequence() {
        return jdbcTemplate.queryForObject("select nextval('seqTicketOrderNo')", Long.class);
    }

    /** The next refund receipt counter value (V49). Source: UNI-90 SPECS 4b R6. */
    public long nextRefundReceiptSequence() {
        return jdbcTemplate.queryForObject("select nextval('SEQ_ConcessionRefundReceiptNo')", Long.class);
    }

    /** The next ticket counter value. */
    public long nextTicketSequence() {
        return jdbcTemplate.queryForObject("select nextval('seqTicketNo')", Long.class);
    }
}
