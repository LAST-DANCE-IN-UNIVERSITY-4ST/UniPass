package vn.unipass.dto.response.ride;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import lombok.*;
import lombok.experimental.FieldDefaults;

/** One ride, as shown on the passenger's own ride-history screen (UNI-75 Q7). */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class RideHistoryResponse {

    @Schema(description = "Ride identifier.")
    long rideId;

    @Schema(description = "Route code, e.g. '07'.")
    String routeCode;

    @Schema(description = "Route name.")
    String routeName;

    @Schema(description = "BUS, METRO or BRT.")
    String mode;

    @Schema(description = "Origin stop name, when known (BUS boarding may not record one).")
    String originStopName;

    @Schema(description = "Destination stop name, when known.")
    String destinationStopName;

    @Schema(description = "Code of the origin stop, when known.", example = "METRO_2A_CAT_LINH", nullable = true)
    String originStopCode;

    @Schema(description = "Latitude of the origin stop in degrees (WGS84, 6 decimals), when the stop is known.", example = "21.028169", nullable = true)
    BigDecimal originLatitude;

    @Schema(description = "Longitude of the origin stop in degrees (WGS84, 6 decimals), when the stop is known.", example = "105.827364", nullable = true)
    BigDecimal originLongitude;

    @Schema(description = "Code of the destination stop, when known.", example = "METRO_2A_LA_THANH", nullable = true)
    String destinationStopCode;

    @Schema(description = "Latitude of the destination stop in degrees (WGS84, 6 decimals), when the stop is known.", example = "21.020144", nullable = true)
    BigDecimal destinationLatitude;

    @Schema(description = "Longitude of the destination stop in degrees (WGS84, 6 decimals), when the stop is known.", example = "105.825327", nullable = true)
    BigDecimal destinationLongitude;

    @Schema(description = "When the passenger boarded.")
    OffsetDateTime boardedAt;

    @Schema(description = "When the passenger alighted; null while the ride is still open.")
    OffsetDateTime alightedAt;

    @Schema(description = "Distance of the ride in metres, when known.")
    Integer distanceM;

    @Schema(description = "Fare actually charged for this ride, in VND; null when not yet charged.")
    Long fareAmountVnd;

    @Schema(description = "Amount held from the wallet when boarding, in VND (bus fare through the end of the route); null when nothing was held, e.g. a pass or a free ride (UNI-89 Q10 a).", nullable = true)
    Long heldAmountVnd;

    @Schema(description = "ELECTRONIC or CASH.")
    String paymentClass;

    @Schema(description = "STORED_VALUE, TIME_PASS, SINGLE_TICKET, FREE_ENTITLEMENT or UNPAID.")
    String coverageType;

    @Schema(description = "OPEN, COMPLETED, EXIT_INFERRED, CANCELLED, DISPUTED or FARE_FAILED.")
    String status;
}
