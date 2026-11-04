package vn.unipass.mapper;

import org.mapstruct.Mapper;
import vn.unipass.dto.response.fraud.FraudAlertResponse;
import vn.unipass.entity.FraudAlert;

@Mapper(componentModel = "spring")
public interface FraudAlertMapper {

    FraudAlertResponse toResponse(FraudAlert alert);
}
