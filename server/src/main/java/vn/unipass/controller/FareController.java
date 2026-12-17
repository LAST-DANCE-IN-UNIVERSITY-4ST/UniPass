package vn.unipass.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.web.bind.annotation.*;
import vn.unipass.constant.ResponseMessage;
import vn.unipass.dto.request.fare.FareQuoteRequest;
import vn.unipass.dto.response.ApiResponse;
import vn.unipass.dto.response.fare.FareQuoteResponse;
import vn.unipass.service.FareService;

@Tag(name = "Fare", description = "Thu (Collect): fare quotes from transport mode, payment class, distance and day.")
@RestController
@RequestMapping("/fares")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class FareController {

    FareService fareService;

    @Operation(summary = "Quote a single-ride fare",
            description = "Fare = flag fall + price per kilometre x distance, in integer VND, using the ACTIVE fare rule of the mode and payment class on the day "
                    + "(srs-04 UP-FARE-01..04). Electronic fares are not rounded up; cash fares are rounded up to the next 1,000 VND. BRT is priced as BUS. Nothing is charged.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "The fare in VND and the fare rule that priced it."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed, or the distance is not an integer number of metres."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No ACTIVE fare rule covers this mode, payment class and day (FARE_RULE_NOT_FOUND).")
    })
    @SecurityRequirements
    @PostMapping("/quote")
    public ApiResponse<FareQuoteResponse> getFareQuote(@Valid @RequestBody FareQuoteRequest request) {
        return ApiResponse.success(ResponseMessage.FARE_QUOTE_SUCCESS, fareService.calculateFare(request));
    }
}
