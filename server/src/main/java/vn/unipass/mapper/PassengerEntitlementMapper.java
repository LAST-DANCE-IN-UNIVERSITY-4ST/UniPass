package vn.unipass.mapper;

import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import vn.unipass.dto.response.entitlement.EntitlementApplicationResponse;
import vn.unipass.dto.response.entitlement.EntitlementEvidenceResponse;
import vn.unipass.dto.response.entitlement.EntitlementTypeResponse;
import vn.unipass.entity.EntitlementEvidence;
import vn.unipass.entity.EntitlementType;
import vn.unipass.entity.PassengerEntitlement;

@Mapper(componentModel = "spring")
public interface PassengerEntitlementMapper {

    EntitlementTypeResponse toTypeResponse(EntitlementType type);

    EntitlementEvidenceResponse toEvidenceResponse(EntitlementEvidence evidence);

    @Mapping(target = "entitlementCode", source = "entitlementCode")
    @Mapping(target = "entitlementClass", source = "entitlementClass")
    @Mapping(target = "passengerFullName", source = "passengerFullName")
    @Mapping(target = "evidenceFiles", source = "evidenceFiles")
    @Mapping(target = "passengerDateOfBirth", ignore = true)
    @Mapping(target = "passengerIdentityReviewStatus", ignore = true)
    EntitlementApplicationResponse toApplicationResponse(
            PassengerEntitlement entitlement,
            String entitlementCode,
            String entitlementClass,
            String passengerFullName,
            List<EntitlementEvidenceResponse> evidenceFiles);
}
