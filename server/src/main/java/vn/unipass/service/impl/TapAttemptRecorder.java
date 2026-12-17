package vn.unipass.service.impl;

import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.dto.request.tap.TapRequest;
import vn.unipass.exception.AppException;
import vn.unipass.repository.TapAttemptJdbcRepository;
import vn.unipass.domain.ledger.LedgerBusinessDate;

/**
 * Keeps a record of every tap the system refuses (UNI-89 R5 b). It runs in its own transaction (REQUIRES_NEW) because the refused
 * tap rolls back, and the record must survive that rollback. It writes only tblTapAttempt: no ride, no hold, no ledger line. A
 * failure here never hides the refusal. Source: docs/database/07-afc-events-rides.md §4.2b.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class TapAttemptRecorder {

    private static final int REASON_MAX = 200;

    TapAttemptJdbcRepository repository;
    Clock clock;

    // Writes one refused tap with the error code and its message; the medium is null when the QR was not valid.
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(TapRequest request, AppException refusal, UUID fareMediumId, UUID transitAccountId) {
        try {
            OffsetDateTime attemptedAt = request.getTappedAt() != null ? request.getTappedAt() : OffsetDateTime.now(clock);
            LocalDate businessDate = LedgerBusinessDate.of(attemptedAt.toInstant());
            String message = refusal.getMessage();
            String reason = message == null ? null : (message.length() > REASON_MAX ? message.substring(0, REASON_MAX) : message);
            String tapType = "ALIGHT".equalsIgnoreCase(request.getDirection()) ? "OUT" : "IN";
            repository.insert(businessDate, attemptedAt, request.getDeviceId() == null ? 0 : request.getDeviceId(), request.getDeviceSeq() == null ? 0L : request.getDeviceSeq(), tapType, request.getRouteId(),
                    request.getStopId(), fareMediumId, transitAccountId, refusal.getErrorCode().name(), reason);
            log.info("[TapAttemptRecorder.record] device={} seq={} code={}", request.getDeviceId(), request.getDeviceSeq(), refusal.getErrorCode());
        } catch (RuntimeException ex) {
            log.warn("[TapAttemptRecorder.record] refusal not saved: {}", ex.getMessage());
        }
    }
}
