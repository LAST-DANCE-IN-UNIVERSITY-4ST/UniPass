package vn.unipass.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.unipass.constant.ResponseMessage;
import vn.unipass.dto.request.journey.JourneyRecommendRequest;
import vn.unipass.dto.response.ApiResponse;
import vn.unipass.dto.response.journey.JourneyRecommendResponse;
import vn.unipass.service.JourneyRecommendationService;

@Tag(name = "Journey", description = "Đo (Measure): bus and metro journey suggestions from a start to an end (UNI-91).")
@RestController
@RequestMapping("/journeys")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class JourneyController {

    JourneyRecommendationService journeyRecommendationService;

    @Operation(summary = "Recommend journeys",
            description = "Takes a start and an end (a stop or a coordinate), finds the stops near each, plans "
                    + "bus and metro journeys with at most two transfers and returns up to three, best first, with exact fares "
                    + "in whole VND from the fare formula, estimated minutes, and step-by-step guidance. Public: a logged-in "
                    + "passenger with a usable time pass sees covered rides at 0 VND and a low wallet raises the weight of the "
                    + "fare in the ranking; a guest gets the general ranking. Read only: it never writes a ledger row, balance, "
                    + "ticket or price, and the coordinates of 'my location' are not stored. Source: UNI-91 SPECS.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
                    description = "Journeys, or an empty list with emptyReason when none was found."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
                    description = "The start equals the end, or a point lacks the field its type needs."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
                    description = "The stop id does not exist.")})
    @SecurityRequirements
    @PostMapping("/recommend")
    public ApiResponse<JourneyRecommendResponse> recommend(@Valid @RequestBody JourneyRecommendRequest request) {
        return ApiResponse.success(ResponseMessage.JOURNEY_RECOMMEND_SUCCESS,
                journeyRecommendationService.recommend(request));
    }
}
