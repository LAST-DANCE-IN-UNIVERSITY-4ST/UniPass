package vn.unipass.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.unipass.constant.ResponseMessage;
import vn.unipass.dto.request.wallet.SetWalletPinRequest;
import vn.unipass.dto.response.ApiResponse;
import vn.unipass.dto.response.wallet.WalletPinStatusResponse;
import vn.unipass.service.WalletPinService;

@Tag(name = "Wallet", description = "Thu (Collect): wallet balance and top-up.")
@RestController
@RequestMapping("/wallets")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class WalletPinController {

    WalletPinService walletPinService;

    @Operation(summary = "Get my wallet PIN status",
            description = "Needs the WALLET:TOPUP permission. Only the owner of the account may read it. Returns whether a PIN has "
                    + "been set yet, and a lockout time if wrong attempts have locked it (UNI-75 Q8, Q9).")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "The PIN status."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller does not own this transit account (UNAUTHORIZED)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No such transit account (WALLET_NOT_FOUND).")
    })
    @PreAuthorize("hasAuthority('WALLET:TOPUP')")
    @GetMapping("/{transitAccountId}/pin")
    public ApiResponse<WalletPinStatusResponse> getStatus(
            @Parameter(description = "Transit account that owns the wallet.") @PathVariable UUID transitAccountId) {
        return ApiResponse.success(ResponseMessage.GET_WALLET_PIN_STATUS_SUCCESS, walletPinService.getStatus(transitAccountId));
    }

    @Operation(summary = "Set or change my wallet PIN",
            description = "Needs the WALLET:TOPUP permission. Sets the PIN the first time with newPin alone; changing an existing PIN "
                    + "also needs the correct currentPin. Only the owner of the account may call this (UNI-75 Q8).")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "The PIN is now set."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "newPin is not exactly 6 digits (PIN_FORMAT_INVALID), or currentPin is wrong (CURRENT_PIN_INCORRECT)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller does not own this transit account (UNAUTHORIZED)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No such transit account (WALLET_NOT_FOUND).")
    })
    @PreAuthorize("hasAuthority('WALLET:TOPUP')")
    @PostMapping("/{transitAccountId}/pin")
    public ApiResponse<WalletPinStatusResponse> setPin(
            @Parameter(description = "Transit account that owns the wallet.") @PathVariable UUID transitAccountId,
            @Valid @RequestBody SetWalletPinRequest request) {
        return ApiResponse.success(ResponseMessage.WALLET_PIN_SET_SUCCESS, walletPinService.setPin(transitAccountId, request));
    }
}
