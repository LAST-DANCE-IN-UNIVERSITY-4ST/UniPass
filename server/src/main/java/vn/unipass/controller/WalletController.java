package vn.unipass.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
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

    @Operation(summary = "Get a wallet balance",
            description = "Returns the balance and overdraft limit of one transit account. Only the owner of the account may read it "
                    + "(UNI-26 spec 1.7). Source: docs/database/05-account-wallet.md §4.2.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "The balance of the wallet."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller does not own this transit account (UNAUTHORIZED)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No wallet exists for this transit account (WALLET_NOT_FOUND).")
    })
    @GetMapping("/{transitAccountId}/balance")
    public ApiResponse<WalletBalanceResponse> getBalance(@Parameter(description = "Transit account that owns the wallet.") @PathVariable UUID transitAccountId) {
        return ApiResponse.success(ResponseMessage.GET_WALLET_SUCCESS, walletService.getBalance(transitAccountId));
    }

    @Operation(summary = "Top up a wallet",
            description = "Needs the WALLET:TOPUP permission. Adds a positive VND amount to the balance of an active wallet owned by the caller. One call writes one payment line "
                    + "(WALLET_TOPUP), one TOPUP ledger line and the new balance in a single transaction. The balance row is created on the first "
                    + "top-up. Source: docs/database/05-account-wallet.md §4.2, §4.5; UNI-26 spec 1.1 to 1.4.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "The new balance and the ledger line the top-up wrote."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed, the amount is not a positive VND integer, or the new balance would pass the largest integer (INVALID_MONEY_AMOUNT)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller lacks the WALLET:TOPUP permission or does not own this transit account (UNAUTHORIZED)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No wallet exists for this transit account (WALLET_NOT_FOUND)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "422", description = "The transit account is not ACTIVE (WALLET_NOT_ACTIVE).")
    })
    @PreAuthorize("hasAuthority('WALLET:TOPUP')")
    @PostMapping("/{transitAccountId}/top-up")
    public ApiResponse<WalletBalanceResponse> topUp(
            @Parameter(description = "Transit account that owns the wallet.") @PathVariable UUID transitAccountId,
            @Valid @RequestBody TopUpRequest request) {
        return ApiResponse.success(ResponseMessage.TOPUP_WALLET_SUCCESS, walletService.topUp(transitAccountId, request));
    }
}
