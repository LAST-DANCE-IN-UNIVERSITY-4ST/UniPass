package vn.unipass.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.unipass.constant.ResponseMessage;
import vn.unipass.dto.request.tap.TapRequest;
import vn.unipass.dto.response.ApiResponse;
import vn.unipass.dto.response.tap.TapResponse;
import vn.unipass.service.TapService;

@Tag(name = "Tap", description = "Module Đo: gate tap-in and tap-out (UNI-100).")
@RestController
@RequestMapping("/taps")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class TapController {

    TapService tapService;

    @Operation(summary = "Process one gate tap",
            description = "Records tblTapEvent and tblRide, calls wallet/ticket interfaces. Requires GATE:TAP (OPERATOR_STAFF; UNI-100 Q5 a / R2).")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Tap processed."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "422", description = "Insufficient balance or invalid ticket.")
    })
    @PreAuthorize("hasAuthority('GATE:TAP')")
    @PostMapping
    public ApiResponse<TapResponse> processTap(@Valid @RequestBody TapRequest request) {
        TapResponse response = tapService.processTap(request);
        ResponseMessage message = request.getDirection() != null && request.getDirection().equalsIgnoreCase("ALIGHT")
                ? ResponseMessage.TAP_OUT_SUCCESS
                : ResponseMessage.TAP_IN_SUCCESS;
        return ApiResponse.success(message, response);
    }
}
