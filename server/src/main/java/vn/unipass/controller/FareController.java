package vn.unipass.controller;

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

@RestController
@RequestMapping("/api/v1/fares")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class FareController {

    FareService fareService;

    @PostMapping("/quote")
    public ApiResponse<FareQuoteResponse> getFareQuote(@Valid @RequestBody FareQuoteRequest request) {
        return ApiResponse.success(ResponseMessage.FARE_QUOTE_SUCCESS, fareService.calculateFare(request));
    }
}
