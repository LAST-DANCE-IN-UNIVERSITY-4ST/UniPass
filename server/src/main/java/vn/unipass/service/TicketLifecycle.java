package vn.unipass.service;

import java.time.OffsetDateTime;
import java.util.UUID;
import vn.unipass.dto.response.ticket.TicketActivationResult;

/**
 * The TicketLifecycle interface of module Thu (Tuấn Anh) for module Đo (Bảo): checks a time pass still has a valid window,
 * and moves it from ISSUED to ACTIVE on the first valid tap. Called by the tap logic, so it checks no logged-in user and has
 * no HTTP endpoint, like {@link RideWalletService}. Source: srs-06 UP-SALE-09; docs/specs/architecture/03-giao-dien-module.md
 * (TicketLifecycle); UNI-31 Q1.
 */
public interface TicketLifecycle {

    /**
     * True when the account has a time pass that is still usable at {@code at}: ISSUED (not tapped yet, always usable), or
     * ACTIVE with {@code at} not after its ValidTo. A ticket found ACTIVE past its ValidTo is written EXPIRED as a side effect
     * (UNI-31 Q2 b). No ticket at all, or one only in EXPIRED/CANCELLED/REFUNDED/EXHAUSTED, answers false; this is a normal
     * outcome, not an error (UNI-31 Q3).
     */
    boolean isUsable(UUID transitAccountId, OffsetDateTime at);

    /**
     * Same answer as {@link #isUsable} (ISSUED always usable; ACTIVE usable while {@code at} is not after its ValidTo) but it
     * writes nothing, not even EXPIRED, so a read-only caller such as the journey recommendation leaves every ticket as it
     * was (UP-AI-04; .vibe/UNI-91/SPECS.md Q21).
     */
    boolean hasUsablePassReadOnly(UUID transitAccountId, OffsetDateTime at);

    /**
     * Moves the account's time pass from ISSUED to ACTIVE on the first valid tap: ActivatedAt = at, ValidFrom = at,
     * ValidTo = ValidFrom + the product's ValidityDays. Called again on an already ACTIVE ticket changes nothing and returns
     * the same result (UNI-31 Q1). Refuses with PASSENGER_TICKET_NOT_USABLE when the account has no ISSUED/ACTIVE time pass.
     */
    TicketActivationResult activateOnFirstTap(UUID transitAccountId, OffsetDateTime at);
}
