package vn.unipass.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import vn.unipass.domain.ride.RideRecord;
import vn.unipass.dto.response.ride.RideHistoryResponse;
import vn.unipass.enums.CoverageType;
import vn.unipass.enums.PaymentClass;
import vn.unipass.enums.RideFareStatus;
import vn.unipass.enums.RideStatus;

/** UNI-75 TEST.md U2: RideHistoryMapper only carries what the service hands in, never recomputes the fare, without a Spring context. */
class RideHistoryMapperTest {

    private final RideHistoryMapper mapper = Mappers.getMapper(RideHistoryMapper.class);

    private RideRecord busRide(long rideId, short modeId) {
        OffsetDateTime boardedAt = OffsetDateTime.parse("2026-11-05T07:00:00+07:00");
        return new RideRecord(
                rideId, LocalDate.of(2026, 11, 5), null, null, null, null,
                UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), null,
                CoverageType.STORED_VALUE, 1, null, 1, modeId, 10, 20,
                boardedAt, boardedAt.plusMinutes(20), 6000, "TAP_PAIR", false,
                1, 3000, 450, PaymentClass.ELECTRONIC, 5700L, 0L, 5700L, 5700000L,
                RideStatus.COMPLETED, RideFareStatus.CHARGED);
    }

    @Test
    @DisplayName("UNI-75 U2 copies the ride's own fields and the names handed in, without recomputing the fare")
    void u2_copiesEveryFieldFromTheRecordAndItsParameters() {
        RideRecord ride = busRide(42L, (short) 1);

        RideHistoryResponse response = mapper.toResponse(ride, "BUS_01", "Bus 01", "Origin stop", "METRO_2A_CAT_LINH",
                new java.math.BigDecimal("21.028169"), new java.math.BigDecimal("105.827364"), "Destination stop",
                "METRO_2A_LA_THANH", new java.math.BigDecimal("21.020144"), new java.math.BigDecimal("105.825327"));

        assertThat(response.getRideId()).isEqualTo(42L);
        assertThat(response.getRouteCode()).isEqualTo("BUS_01");
        assertThat(response.getRouteName()).isEqualTo("Bus 01");
        assertThat(response.getOriginStopName()).isEqualTo("Origin stop");
        assertThat(response.getDestinationStopName()).isEqualTo("Destination stop");
        // UNI-79 Q20: the stop codes and coordinates for the map are carried as given (values from the OSM seed file).
        assertThat(response.getOriginStopCode()).isEqualTo("METRO_2A_CAT_LINH");
        assertThat(response.getOriginLatitude()).isEqualByComparingTo("21.028169");
        assertThat(response.getOriginLongitude()).isEqualByComparingTo("105.827364");
        assertThat(response.getDestinationStopCode()).isEqualTo("METRO_2A_LA_THANH");
        assertThat(response.getDestinationLatitude()).isEqualByComparingTo("21.020144");
        assertThat(response.getDestinationLongitude()).isEqualByComparingTo("105.825327");
        assertThat(response.getBoardedAt()).isEqualTo(ride.boardedAt());
        assertThat(response.getAlightedAt()).isEqualTo(ride.alightedAt());
        assertThat(response.getDistanceM()).isEqualTo(6000);
        assertThat(response.getFareAmountVnd()).isEqualTo(5700L);
        assertThat(response.getPaymentClass()).isEqualTo("ELECTRONIC");
        assertThat(response.getCoverageType()).isEqualTo("STORED_VALUE");
        assertThat(response.getStatus()).isEqualTo("COMPLETED");
    }

    @Test
    @DisplayName("UNI-75 U2 modeId 2 maps to METRO, any other modeId maps to BUS (same two-way read as RideJdbcRepository.modeOf)")
    void u2_modeIdTwoIsMetroOtherwiseBus() {
        assertThat(mapper.toResponse(busRide(1L, (short) 2), null, null, null, null, null, null, null, null, null, null).getMode()).isEqualTo("METRO");
        assertThat(mapper.toResponse(busRide(2L, (short) 1), null, null, null, null, null, null, null, null, null, null).getMode()).isEqualTo("BUS");
    }
}
