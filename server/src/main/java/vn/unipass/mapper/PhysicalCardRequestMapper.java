package vn.unipass.mapper;

import org.mapstruct.Mapper;
import vn.unipass.dto.response.card.PhysicalCardRequestResponse;
import vn.unipass.entity.PhysicalCardRequest;

/** Entity to DTO for physical card requests. No logic, no repository. Source: UNI-32 §2 (A). */
@Mapper(componentModel = "spring")
public interface PhysicalCardRequestMapper {

    /** Copies physicalCardRequestId, requestNo, status, deliveryMethod and submittedAt. */
    PhysicalCardRequestResponse toResponse(PhysicalCardRequest request);
}
