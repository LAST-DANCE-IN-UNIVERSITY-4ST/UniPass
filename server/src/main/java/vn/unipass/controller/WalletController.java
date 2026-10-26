package vn.unipass.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.web.bind.annotation.*;
import vn.unipass.constant.ResponseMessage;
import vn.unipass.dto.request.wallet.TopUpRequest;
import vn.unipass.dto.response.ApiResponse;
import vn.unipass.dto.response.wallet.WalletBalanceResponse;
import vn.unipass.service.WalletService;

@Tag(name = "Wallet", description = "Thu (Collect): wallet balance and top-up.")
@RestController
@RequestMapping("/wallets")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class WalletController {

    WalletService walletService;

    @Operation(summary = "Get a wallet balance", description = "Returns the balance and overdraft limit of one transit account.")
    @ApiResponses(
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No wallet exists for this transit account (WALLET_NOT_FOUND).")
    )
    @GetMapping("/{transitAccountId}/balance")
    public ApiResponse<WalletBalanceResponse> getBalance(@Parameter(description = "Transit account that owns the wallet.") @PathVariable UUID transitAccountId) {
        return ApiResponse.success(ResponseMessage.GET_WALLET_SUCCESS, walletService.getBalance(transitAccountId));
    }

    @Operation(summary = "Top up a wallet", description = "Adds a positive VND amount to the balance. The wallet row is created on the first top-up.")
    @ApiResponses(
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed, or the amount is not a valid VND integer (INVALID_MONEY_AMOUNT).")
    )
    @PostMapping("/{transitAccountId}/top-up")
    public ApiResponse<WalletBalanceResponse> topUp(
            @Parameter(description = "Transit account that owns the wallet.") @PathVariable UUID transitAccountId,
            @Valid @RequestBody TopUpRequest request) {
        return ApiResponse.success(ResponseMessage.TOPUP_WALLET_SUCCESS, walletService.topUp(transitAccountId, request));
    }
}
