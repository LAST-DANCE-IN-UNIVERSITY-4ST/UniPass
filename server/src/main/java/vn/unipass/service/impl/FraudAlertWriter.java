package vn.unipass.service.impl;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import vn.unipass.entity.FraudAlert;
import vn.unipass.entity.FraudAlertRide;
import vn.unipass.repository.FraudAlertRepository;
import vn.unipass.repository.FraudAlertRideRepository;

/**
 * Writes one fraud alert with its evidence rides for the two models and the two rules, so they all stamp ModeId and OrganizationId the same way.
 * Source: docs/database/10-ai.md §4.3, §4.4; SPECS Q53, Q55, Q59, Q60.
 */
@Component
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class FraudAlertWriter {

    private static final int MAX_EVIDENCE_RIDES = 5;

    FraudAlertRepository fraudAlertRepository;
    FraudAlertRideRepository fraudAlertRideRepository;
    JdbcTemplate jdbcTemplate;

    /** One evidence ride read from tblRide: id, business date and the operator that ran it. */
    public record EvidenceRow(long rideId, LocalDate businessDate, int organizationId) {
    }

    /** What an alert needs before it is saved; modeId and organizationId may be null (the REGULATOR alone sees an alert with no organization). */
    public record NewAlert(int modelId, String alertType, String severity, java.math.BigDecimal riskScore, UUID fareMediumId,
            String explanationJson, Short modeId, Integer organizationId) {
    }

    // The newest rides of the card in the window, newest first, of one mode or (modeId null) of any mode. Source: docs/database/10-ai.md §4.4; SPECS Q59.
    public List<EvidenceRow> newestRides(UUID card, Short modeId, OffsetDateTime from, OffsetDateTime to) {
        String modeFilter = modeId == null ? "" : " and ModeId = ?";
        List<Object> args = new ArrayList<>(List.of(card, from, to));
        if (modeId != null) {
            args.add(modeId);
        }
        return jdbcTemplate.query(
                "select RideId, BusinessDate, OrganizationId from tblRide where FareMediumId = ? and BoardedAt >= ? and BoardedAt <= ?"
                        + modeFilter + " order by BoardedAt desc limit " + MAX_EVIDENCE_RIDES,
                (rs, n) -> new EvidenceRow(rs.getLong("RideId"), rs.getObject("BusinessDate", LocalDate.class), rs.getInt("OrganizationId")),
                args.toArray());
    }

    // Saves the alert (status NEW) and its evidence rides, the first one PRIMARY.
    public FraudAlert save(NewAlert alert, List<EvidenceRow> rides, UUID actor) {
        FraudAlert saved = fraudAlertRepository.save(FraudAlert.builder()
                .modelId(alert.modelId())
                .alertType(alert.alertType())
                .severity(alert.severity())
                .riskScore(alert.riskScore())
                .fareMediumId(alert.fareMediumId())
                .transitAccountId(accountOf(alert.fareMediumId()))
                .explanation(alert.explanationJson())
                .status("NEW")
                .modeId(alert.modeId())
                .organizationId(alert.organizationId())
                .createdBy(actor)
                .updatedBy(actor)
                .build());
        boolean first = true;
        for (EvidenceRow ride : rides) {
            fraudAlertRideRepository.save(FraudAlertRide.builder()
                    .fraudAlertId(saved.getFraudAlertId())
                    .rideId(ride.rideId())
                    .rideBusinessDate(ride.businessDate())
                    .roleInAlert(first ? "PRIMARY" : "EVIDENCE")
                    .createdBy(actor)
                    .updatedBy(actor)
                    .build());
            first = false;
        }
        return saved;
    }

    // The account behind a card, null for an anonymous ticket (tblFareMedium.TransitAccountId may be null).
    private UUID accountOf(UUID card) {
        List<UUID> accounts = jdbcTemplate.query("select TransitAccountId from tblFareMedium where FareMediumId = ?",
                (rs, n) -> rs.getObject(1, UUID.class), card);
        return accounts.isEmpty() ? null : accounts.get(0);
    }
}
