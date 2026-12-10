package vn.unipass.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.unipass.constant.ResponseMessage;
import vn.unipass.dto.request.journey.ChooseJourneyRequest;
import vn.unipass.dto.request.journey.JourneyRecommendRequest;
import vn.unipass.dto.response.ApiResponse;
import vn.unipass.dto.response.journey.JourneyRecommendResponse;
import vn.unipass.service.JourneyChoiceService;
import vn.unipass.service.JourneyRecommendationService;

@Tag(name = "Journey", description = "Đo (Measure): bus and metro journey suggestions from a start to an end (UNI-91).")
@RestController
@RequestMapping("/journeys")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class JourneyController {

    JourneyRecommendationService journeyRecommendationService;
    JourneyChoiceService journeyChoiceService;

    @Operation(summary = "Recommend journeys",
            description = "Takes a start and an end (a stop or a coordinate), finds the stops near each, plans "
                    + "bus and metro journeys with at most two transfers and returns up to five, best first, with exact fares "
                    + "in whole VND from the fare formula, estimated minutes, and step-by-step guidance. Public: a logged-in "
                    + "passenger with a usable time pass sees covered rides at 0 VND and a low wallet raises the weight of the "
                    + "fare in the ranking; a guest gets the general ranking. Read only: it never writes a ledger row, balance, "
                    + "ticket or price, and the coordinates of 'my location' are not stored. For a logged-in passenger the answer also carries a queryId and a signed resultToken; nothing about the search is saved until the passenger opens a journey. Source: UNI-91 SPECS.")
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

    @Operation(summary = "Save the journey a passenger opened",
            description = "Called when a logged-in passenger opens a journey of a search. Checks the signed resultToken of "
                    + "POST /journeys/recommend, then saves every journey shown (at most five) with its features, the passenger's "
                    + "entitlement codes and the model that ranked, marking the opened one as chosen, into the dataset 'Dữ liệu thật'. "
                    + "No passenger id and no coordinates are saved. Opening another journey of the same search replaces the first choice. "
                    + "A search nobody opens is never saved. Never touches money. Source: UNI-91 SPECS 1.49 to 1.52.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "The choice was saved."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
                    description = "The result is not signed by the server, was changed, belongs to another search, or the journey number was not shown."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Nobody is logged in.")})
    @PostMapping("/queries/{queryId}/choice")
    public ApiResponse<Void> choose(@PathVariable String queryId, @Valid @RequestBody ChooseJourneyRequest request) {
        journeyChoiceService.recordChoice(queryId, request);
        return ApiResponse.success(ResponseMessage.JOURNEY_CHOICE_RECORDED, null);
    }
}
