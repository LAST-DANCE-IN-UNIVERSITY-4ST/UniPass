package vn.unipass.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import vn.unipass.dto.response.identity.IdentityReviewResponse;
import vn.unipass.dto.response.identity.PassengerIdentityApplicationResponse;
import vn.unipass.dto.response.identity.PassengerIdentityStatusResponse;
import vn.unipass.entity.PassengerIdentity;
import vn.unipass.enums.PassengerVerificationLevel;

@Mapper(componentModel = "spring")
public interface PassengerIdentityMapper {

    @Mapping(target = "verificationLevel", source = "verificationLevel")
    @Mapping(target = "verifiedEnoughForEntitlement", source = "verifiedEnoughForEntitlement")
    @Mapping(target = "passengerIdentityId", source = "identity.passengerIdentityId")
    @Mapping(target = "identityType", source = "identity.identityType")
    @Mapping(target = "idNumberLast4", source = "identity.idNumberLast4")
    @Mapping(target = "reviewStatus", source = "identity.reviewStatus")
    @Mapping(target = "rejectReason", source = "identity.rejectReason")
    PassengerIdentityStatusResponse toStatusResponse(
            PassengerIdentity identity,
            PassengerVerificationLevel verificationLevel,
            boolean verifiedEnoughForEntitlement);

    @Mapping(target = "passengerFullName", source = "passengerFullName")
    @Mapping(target = "verificationLevel", source = "verificationLevel")
    @Mapping(
            target = "hasPhotoFront",
            expression = "java(identity.getPhotoStorageKey() != null && !identity.getPhotoStorageKey().isBlank())")
    @Mapping(
            target = "hasPhotoBack",
            expression =
                    "java(identity.getPhotoBackStorageKey() != null && !identity.getPhotoBackStorageKey().isBlank())")
    @Mapping(target = "createdAt", source = "identity.createdAt")
    IdentityReviewResponse toReviewResponse(
            PassengerIdentity identity, String passengerFullName, PassengerVerificationLevel verificationLevel);

    @Mapping(
            target = "hasPhotoFront",
            expression = "java(identity.getPhotoStorageKey() != null && !identity.getPhotoStorageKey().isBlank())")
    @Mapping(
            target = "hasPhotoBack",
            expression =
                    "java(identity.getPhotoBackStorageKey() != null && !identity.getPhotoBackStorageKey().isBlank())")
    @Mapping(target = "createdAt", source = "identity.createdAt")
    PassengerIdentityApplicationResponse toApplicationResponse(PassengerIdentity identity);
}
