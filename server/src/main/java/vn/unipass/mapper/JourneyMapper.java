package vn.unipass.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import vn.unipass.domain.journey.JourneyComparison;
import vn.unipass.domain.journey.JourneyEndpoint;
import vn.unipass.domain.journey.JourneyRecommendation;
import vn.unipass.domain.journey.PricedJourney;
import vn.unipass.domain.journey.PricedLeg;
import vn.unipass.domain.journey.PricedLegStop;
import vn.unipass.dto.response.journey.LegStopResponse;
import vn.unipass.dto.response.journey.GuideStepResponse;
import vn.unipass.dto.response.journey.JourneyComparisonResponse;
import vn.unipass.dto.response.journey.JourneyEndpointResponse;
import vn.unipass.dto.response.journey.JourneyLegResponse;
import vn.unipass.dto.response.journey.JourneyRecommendResponse;
import vn.unipass.dto.response.journey.JourneyResponse;
import vn.unipass.service.calculator.journey.GuideStep;

/** Journey results to response DTOs. No logic: every value, fares included, is computed by the service. Source: UNI-91. */
@Mapper(componentModel = "spring")
public interface JourneyMapper {

    JourneyRecommendResponse toResponse(JourneyRecommendation recommendation);

    JourneyEndpointResponse toEndpointResponse(JourneyEndpoint endpoint);

    JourneyResponse toJourneyResponse(PricedJourney journey);

    @Mapping(target = "towards", source = "towardsName")
    JourneyLegResponse toLegResponse(PricedLeg leg);

    LegStopResponse toLegStopResponse(PricedLegStop stop);

    GuideStepResponse toGuideStepResponse(GuideStep step);

    JourneyComparisonResponse toComparisonResponse(JourneyComparison comparison);
}
