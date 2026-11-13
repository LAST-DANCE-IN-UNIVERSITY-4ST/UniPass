package vn.unipass.repository;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** Writes refused taps to tblTapAttempt (UNI-89 R5 b). Source: docs/database/07-afc-events-rides.md §4.2b. */
@Repository
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class TapAttemptJdbcRepository {

    JdbcTemplate jdbcTemplate;

    /** Stores one refused tap. {@code tapType} is IN or OUT; the medium and account are null when the QR could not be read. */
    public void insert(LocalDate businessDate, OffsetDateTime attemptedAt, int deviceId, long deviceSeq, String tapType, Integer routeId,
            Integer stopId, UUID fareMediumId, UUID transitAccountId, String resultCode, String denyReason) {
        jdbcTemplate.update(
                "insert into tblTapAttempt (BusinessDate, AttemptedAt, DeviceId, DeviceSeq, TapType, RouteId, StopId, FareMediumId, "
                        + "TransitAccountId, ResultCode, DenyReason) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                businessDate, attemptedAt, deviceId, deviceSeq, tapType, routeId, stopId, fareMediumId, transitAccountId, resultCode, denyReason);
    }
}
