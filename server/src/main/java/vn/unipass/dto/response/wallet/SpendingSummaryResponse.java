package vn.unipass.dto.response.wallet;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.List;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;

/**
 * Passenger spending statistics for one period (UNI-89 C4, Q12 b). Every amount is an integer in VND and every distance
 * an integer in metres; the app only displays these numbers and never adds money itself.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class SpendingSummaryResponse {

    @Schema(description = "First day of the period (Vietnam business date).")
    LocalDate from;

    @Schema(description = "Last day of the period, included.")
    LocalDate to;

    @Schema(description = "DAY when the period is 31 days or shorter, otherwise MONTH. Decides how the series is bucketed.")
    String granularity;

    @Schema(description = "True when a mode or route filter is set: ticket purchases and refunds are then left out because a ticket is not tied to a route.")
    boolean ticketExcludedByFilter;

    @Schema(description = "Totals of the period.")
    Totals totals;

    @Schema(description = "First day of the previous period of the same length, right before this one.")
    LocalDate previousFrom;

    @Schema(description = "Last day of the previous period.")
    LocalDate previousTo;

    @Schema(description = "Totals of the previous period, so the app can show the difference.")
    Totals previous;

    @Schema(description = "Spending per day or per month, only the buckets that have a line, oldest first.")
    List<Bucket> series;

    @Schema(description = "Spending per route, largest first. Ticket purchases are not in it.")
    List<RouteLine> byRoute;

    /** Totals of one period. */
    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @FieldDefaults(level = AccessLevel.PRIVATE)
    public static class Totals {

        @Schema(description = "busVnd + metroVnd + ticketVnd. Refunds are not subtracted (UNI-89 Q15 a).")
        long totalVnd;

        @Schema(description = "Fares of finished bus rides paid from the wallet, in VND.")
        long busVnd;

        @Schema(description = "Fares of finished metro rides paid from the wallet, in VND.")
        long metroVnd;

        @Schema(description = "Ticket purchases, in VND.")
        long ticketVnd;

        @Schema(description = "Refund lines of the period, shown on their own, in VND.")
        long refundVnd;

        @Schema(description = "Number of rides counted in busVnd and metroVnd.")
        long rideCount;

        @Schema(description = "Distance of those rides, in metres.")
        long distanceM;
    }

    /** One day or one month. */
    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @FieldDefaults(level = AccessLevel.PRIVATE)
    public static class Bucket {

        @Schema(description = "The day, or the first day of the month when granularity is MONTH.")
        LocalDate bucketStart;

        @Schema(description = "Bus ride fares in this bucket, in VND.")
        long busVnd;

        @Schema(description = "Metro ride fares in this bucket, in VND.")
        long metroVnd;

        @Schema(description = "Ticket purchases in this bucket, in VND.")
        long ticketVnd;
    }

    /** One route. */
    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @FieldDefaults(level = AccessLevel.PRIVATE)
    public static class RouteLine {

        @Schema(description = "Route identifier.")
        int routeId;

        @Schema(description = "Route code, e.g. '07'.")
        String routeCode;

        @Schema(description = "Route name.")
        String routeName;

        @Schema(description = "BUS or METRO.")
        String mode;

        @Schema(description = "Number of finished rides on this route.")
        long rideCount;

        @Schema(description = "Fares of those rides, in VND.")
        long amountVnd;
    }
}
