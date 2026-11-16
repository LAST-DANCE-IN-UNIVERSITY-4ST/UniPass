package vn.unipass.mapper;

import org.mapstruct.Context;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import vn.unipass.dto.response.shift.VehicleShiftResponse;
import vn.unipass.entity.Route;
import vn.unipass.entity.RouteVariant;
import vn.unipass.entity.Vehicle;
import vn.unipass.entity.VehicleAssignment;

/** Entity to DTO for the vehicle shift. The trip key is computed by the calculator and only carried here. Source: UNI-90 U1. */
@Mapper(componentModel = "spring")
public interface VehicleShiftMapper {

    @Mapping(target = "shiftId", source = "assignment.vehicleAssignmentId")
    @Mapping(target = "tripKey", source = "tripKey")
    @Mapping(target = "vehicleId", source = "vehicle.vehicleId")
    @Mapping(target = "plateNo", source = "vehicle.plateNo")
    @Mapping(target = "routeId", source = "route.routeId")
    @Mapping(target = "routeCode", source = "route.routeCode")
    @Mapping(target = "routeName", source = "route.routeName")
    @Mapping(target = "routeVariantId", source = "variant.routeVariantId")
    @Mapping(target = "variantName", source = "variant.variantName")
    @Mapping(target = "directionCode", source = "variant.directionCode")
    @Mapping(target = "departTime", source = "assignment.departTime", dateFormat = "HH:mm")
    @Mapping(target = "startAt", source = "assignment.startAt")
    @Mapping(target = "endAt", source = "assignment.endAt")
    @Mapping(target = "endReason", source = "assignment.endReason")
    @Mapping(target = "active", expression = "java(assignment.getEndAt() == null)")
    VehicleShiftResponse toResponse(VehicleAssignment assignment, Vehicle vehicle, Route route, RouteVariant variant, String tripKey);
}
