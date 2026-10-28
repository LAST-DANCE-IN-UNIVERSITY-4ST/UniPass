package vn.unipass.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.web.bind.annotation.*;
import vn.unipass.constant.ResponseMessage;
import vn.unipass.dto.request.wallet.ActivateAppQrRequest;
import vn.unipass.dto.request.wallet.BlockFareMediumRequest;
import vn.unipass.dto.response.ApiResponse;
import vn.unipass.dto.response.wallet.FareMediumResponse;
import vn.unipass.dto.response.wallet.QrCodeResponse;
import vn.unipass.service.PassengerFareMediumService;

@Tag(name = "FareMedium", description = "Thu (Collect): the rider's cards and the 30-second QR of the virtual card.")
@RestController
@RequestMapping("/fare-media")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class FareMediumController {

    PassengerFareMediumService passengerFareMediumService;

    @Operation(summary = "List my cards",
            description = "Returns the cards of the logged-in rider, newest first; an empty list when the rider has no transit account yet. "
                    + "Source: docs/specs/tuan-anh/00-module-thu.md section 6; UNI-28 Q2.")
    @ApiResponses(
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "The rider's cards."))
    @GetMapping("/mine")
    public ApiResponse<List<FareMediumResponse>> listMine() {
        return ApiResponse.success(ResponseMessage.LIST_FARE_MEDIA_SUCCESS, passengerFareMediumService.listMine());
    }

    @Operation(summary = "Activate my virtual card",
            description = "Attaches an ACTIVE virtual card (APP_QR) to a transit account the caller owns. An account has at most one ACTIVE "
                    + "APP_QR or NFC_CARD (srs-05 UP-WAL-02); block the old card first to change the type (UP-WAL-03).")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "The new card."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller does not own this transit account (UNAUTHORIZED)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No such transit account (WALLET_NOT_FOUND)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "The account already has an ACTIVE APP_QR or NFC_CARD (ACTIVE_CARD_ALREADY_EXISTS)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "422", description = "The transit account is not ACTIVE (WALLET_NOT_ACTIVE).")
    })
    @PostMapping("/app-qr")
    public ApiResponse<FareMediumResponse> activateAppQr(@Valid @RequestBody ActivateAppQrRequest request) {
        return ApiResponse.success(ResponseMessage.ACTIVATE_APP_QR_SUCCESS, passengerFareMediumService.activateAppQr(request.getTransitAccountId()));
    }

    @Operation(summary = "Block or report lost one of my cards",
            description = "Sets an ACTIVE card of the caller to BLOCKED, or to LOST when lost is true. A blocked card is not activated again. "
                    + "Source: srs-05 UP-WAL-03.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "The blocked card."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "The reason is missing or longer than 200 characters (BLOCK_REASON_REQUIRED)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The card is not the caller's (UNAUTHORIZED)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No such card (FARE_MEDIUM_NOT_FOUND)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "422", description = "The card is not ACTIVE (FARE_MEDIUM_NOT_ACTIVE).")
    })
    @PostMapping("/{fareMediumId}/block")
    public ApiResponse<FareMediumResponse> block(
            @Parameter(description = "Card to block.") @PathVariable UUID fareMediumId,
            @Valid @RequestBody BlockFareMediumRequest request) {
        return ApiResponse.success(ResponseMessage.BLOCK_FARE_MEDIUM_SUCCESS, passengerFareMediumService.block(fareMediumId, request));
    }

    @Operation(summary = "Get the current QR of my virtual card",
            description = "Returns a signed QR text that is accepted for 30 seconds after expiresAt minus 30 seconds; call again every 30 seconds. "
                    + "Source: docs/database/05-account-wallet.md section 4.3; UNI-28 Q8.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "The QR text and the time it stops being accepted."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The card is not the caller's (UNAUTHORIZED)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No such card, or the card has no QR (FARE_MEDIUM_NOT_FOUND)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "422", description = "The card is blocked, lost, expired or not attached (FARE_MEDIUM_NOT_ACTIVE).")
    })
    @GetMapping("/{fareMediumId}/qr")
    public ApiResponse<QrCodeResponse> currentQr(@Parameter(description = "Virtual card (APP_QR).") @PathVariable UUID fareMediumId) {
        return ApiResponse.success(ResponseMessage.ISSUE_QR_SUCCESS, passengerFareMediumService.currentQr(fareMediumId));
    }
}
