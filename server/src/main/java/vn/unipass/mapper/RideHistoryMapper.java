package vn.unipass.mapper;

import java.math.BigDecimal;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import vn.unipass.domain.ride.RideRecord;
import vn.unipass.dto.response.ride.RideHistoryResponse;

/**
 * One tblRide row to the passenger-facing ride-history shape. Route and stop names are looked up by the service for
 * each ride and handed in as plain parameters, with the stop codes and coordinates for the map (UNI-79 Q20); the mapper
 * only carries them, it never queries.
 * Source: docs/database/07-afc-events-rides.md §4.3; UNI-75 Q7.
 */
@Mapper(componentModel = "spring")
public interface RideHistoryMapper {

    @Mapping(target = "mode", source = "ride.modeId", qualifiedByName = "modeOf")
    RideHistoryResponse toResponse(RideRecord ride, String routeCode, String routeName, String originStopName,
            String originStopCode, BigDecimal originLatitude, BigDecimal originLongitude, String destinationStopName,
            String destinationStopCode, BigDecimal destinationLatitude, BigDecimal destinationLongitude);

    // BUS = 1, METRO = 2 (V18 seed); the same two-way read RideJdbcRepository.modeOf already uses.
    @Named("modeOf")
    default String modeOf(short modeId) {
        return modeId == 2 ? "METRO" : "BUS";
    }
}
