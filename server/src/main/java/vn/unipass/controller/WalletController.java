package vn.unipass.controller;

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

@RestController
@RequestMapping("/api/v1/wallets")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class WalletController {

    WalletService walletService;

    @GetMapping("/{transitAccountId}/balance")
    public ApiResponse<WalletBalanceResponse> getBalance(@PathVariable UUID transitAccountId) {
        return ApiResponse.success(ResponseMessage.GET_WALLET_SUCCESS, walletService.getBalance(transitAccountId));
    }

    @PostMapping("/{transitAccountId}/top-up")
    public ApiResponse<WalletBalanceResponse> topUp(
            @PathVariable UUID transitAccountId,
            @Valid @RequestBody TopUpRequest request) {
        return ApiResponse.success(ResponseMessage.TOPUP_WALLET_SUCCESS, walletService.topUp(transitAccountId, request));
    }
}
