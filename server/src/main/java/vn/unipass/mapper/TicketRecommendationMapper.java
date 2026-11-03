package vn.unipass.mapper;

import org.mapstruct.Mapping;
import org.mapstruct.Mapper;
import vn.unipass.dto.response.ticket.TicketRecommendationResponse;
import vn.unipass.entity.TicketRecommendation;

@Mapper(componentModel = "spring")
public interface TicketRecommendationMapper {

    // recommendedProductCode is looked up by the service (TicketProductRepository); the mapper only carries it.
    @Mapping(target = "recommendedProductCode", source = "recommendedProductCode")
    TicketRecommendationResponse toResponse(TicketRecommendation recommendation, String recommendedProductCode);
}
