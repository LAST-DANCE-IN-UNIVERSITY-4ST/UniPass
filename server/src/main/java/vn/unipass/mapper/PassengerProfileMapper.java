package vn.unipass.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import vn.unipass.dto.response.passenger.PassengerProfileResponse;
import vn.unipass.entity.Passenger;

/** Passenger entity to profile DTO. The masked phone is computed by the service and only carried here. Source: UNI-90 profile screen. */
@Mapper(componentModel = "spring")
public interface PassengerProfileMapper {

    @Mapping(target = "phoneMasked", source = "phoneMasked")
    @Mapping(target = "verificationLevel", expression = "java(passenger.getVerificationLevel().name())")
    PassengerProfileResponse toResponse(Passenger passenger, String phoneMasked);
}
