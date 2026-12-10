package vn.unipass.dto.response.fraud;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.FieldDefaults;

/** One alert with the rides that are its evidence. Source: docs/database/10-ai.md §4.3, §4.4. */
@Getter
@Setter
@FieldDefaults(level = AccessLevel.PRIVATE)
public class FraudAlertDetailResponse {

    UUID fraudAlertId;
    Integer modelId;
    String alertType;
    String severity;
    BigDecimal riskScore;
    UUID fareMediumId;
    UUID transitAccountId;
    UUID passengerId;
    @Schema(description = "JSON explanation: reasons, features, threshold, model version.")
    String explanation;
    String status;
    UUID reviewedBy;
    OffsetDateTime reviewedAt;
    String resolutionAction;
    OffsetDateTime createdAt;
    @Schema(description = "Transport mode of the alert: 1 BUS, 2 METRO; null for an old alert with no evidence ride.")
    Short modeId;
    @Schema(description = "Operator organization that handles the alert; null means only the REGULATOR sees it.")
    Integer organizationId;
    @Schema(description = "Name of that operator, for the staff detail screen.")
    String organizationName;
    @Schema(description = "APP_QR, NFC_CARD or another medium type of the card. The token itself is never returned.")
    String mediumType;
    @Schema(description = "Evidence rides of this alert, with the boarding and alighting stop so the screen can draw the map.")
    List<EvidenceRide> rides;
    @Schema(description = "Taps of the card in the 24 hours before the alert, oldest first: allowed taps and refused attempts.")
    List<EvidenceTap> taps;

    /**
     * One evidence ride with the route and the two stops. Coordinates come from tblStop and are only for the map.
     * Source: de-xuat-ai-unipass-guard.md §8; docs/database/07-afc-events-rides.md §4.3.
     */
    public record EvidenceRide(
            Long rideId,
            LocalDate rideBusinessDate,
            String roleInAlert,
            String routeCode,
            String routeName,
            Short modeId,
            OffsetDateTime boardedAt,
            OffsetDateTime alightedAt,
            Integer distanceM,
            String originStopCode,
            String originStopName,
            Double originLatitude,
            Double originLongitude,
            String destinationStopCode,
            String destinationStopName,
            Double destinationLatitude,
            Double destinationLongitude) {
    }

    /**
     * One tap on the staff timeline. kind is ALLOW (tblTapEvent) or REFUSED (tblTapAttempt).
     * Source: de-xuat-ai-unipass-guard.md §8; docs/database/07-afc-events-rides.md §4.2, §4.2b.
     */
    public record EvidenceTap(
            OffsetDateTime at,
            String kind,
            String tapType,
            String resultCode,
            Integer deviceId,
            String stopCode,
            String stopName,
            Double latitude,
            Double longitude,
            String routeCode,
            Short modeId) {
    }
}
