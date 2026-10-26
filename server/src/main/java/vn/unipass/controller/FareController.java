package vn.unipass.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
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

@Tag(name = "Fare", description = "Thu (Collect): fare quotes from transport mode and distance.")
@RestController
@RequestMapping("/fares")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class FareController {

    FareService fareService;

    @Operation(summary = "Quote a single-ride fare", description = "Fare = flag fall + price per kilometre x distance, in integer VND. Bus: 3,000 + 450 per km. Metro: 8,000 + 850 per km. Nothing is charged.")
    @SecurityRequirements
    @PostMapping("/quote")
    public ApiResponse<FareQuoteResponse> getFareQuote(@Valid @RequestBody FareQuoteRequest request) {
        return ApiResponse.success(ResponseMessage.FARE_QUOTE_SUCCESS, fareService.calculateFare(request));
    }
}
