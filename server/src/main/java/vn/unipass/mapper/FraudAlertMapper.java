package vn.unipass.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import vn.unipass.dto.response.fraud.FraudAlertDetailResponse;
import vn.unipass.dto.response.fraud.FraudAlertResponse;
import vn.unipass.entity.FraudAlert;
import vn.unipass.entity.FraudAlertRide;

@Mapper(componentModel = "spring")
public interface FraudAlertMapper {

    FraudAlertResponse toResponse(FraudAlert alert);

    @Mapping(target = "rides", ignore = true)
    FraudAlertDetailResponse toDetailResponse(FraudAlert alert);

    FraudAlertDetailResponse.EvidenceRide toEvidence(FraudAlertRide ride);
}
