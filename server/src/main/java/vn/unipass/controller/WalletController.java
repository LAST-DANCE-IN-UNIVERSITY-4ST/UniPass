package vn.unipass.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.OffsetDateTime;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.web.bind.annotation.*;
import vn.unipass.constant.ResponseMessage;
import vn.unipass.domain.idempotency.IdempotentResult;
import vn.unipass.dto.request.wallet.TopUpRequest;
import vn.unipass.dto.response.ApiResponse;
import vn.unipass.dto.response.PageResponse;
import vn.unipass.dto.response.wallet.LedgerEntryResponse;
import vn.unipass.dto.response.wallet.WalletBalanceResponse;
import vn.unipass.enums.LedgerCategory;
import vn.unipass.enums.LedgerEntryType;
import vn.unipass.security.TopUpReceiptMailer;
import vn.unipass.service.WalletService;

@Tag(name = "Wallet", description = "Thu (Collect): wallet balance and top-up.")
@RestController
@RequestMapping("/wallets")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class WalletController {

    WalletService walletService;
    TopUpReceiptMailer topUpReceiptMailer;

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
            description = "Needs the WALLET:TOPUP permission and an Idempotency-Key header of 1 to 70 characters. Adds a positive VND amount to the "
                    + "balance of an active wallet owned by the caller. One call writes one payment line (WALLET_TOPUP), one TOPUP ledger line and "
                    + "the new balance in a single transaction. The balance row is created on the first top-up. Send the same key again with the "
                    + "same amount to get the first result back; the same key with a different amount is a conflict (UNI-72 Q8). "
                    + "After the money is stored, the first call mails a receipt to the caller's login email. A mail failure does not undo the top-up, "
                    + "and a repeat of the same key does not send a second mail. Source: "
                    + "docs/database/05-account-wallet.md §4.2, §4.5; UNI-26 spec 1.1 to 1.4.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "The new balance and the ledger line the top-up wrote."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed, the amount is not a positive VND integer, the new balance would pass the largest integer (INVALID_MONEY_AMOUNT), or the Idempotency-Key is missing or longer than 70 characters (IDEMPOTENCY_KEY_INVALID)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller lacks the WALLET:TOPUP permission or does not own this transit account (UNAUTHORIZED)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No wallet exists for this transit account (WALLET_NOT_FOUND)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "The key was used with a different amount, or the first call is still running (IDEMPOTENCY_CONFLICT)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "422", description = "The transit account is not ACTIVE (WALLET_NOT_ACTIVE).")
    })
    @PreAuthorize("hasAuthority('WALLET:TOPUP')")
    @PostMapping("/{transitAccountId}/top-up")
    public ApiResponse<WalletBalanceResponse> topUp(
            @Parameter(description = "Transit account that owns the wallet.") @PathVariable UUID transitAccountId,
            @Parameter(in = ParameterIn.HEADER, name = "Idempotency-Key", required = true,
                    description = "A key you make up for this top-up, 1 to 70 characters. Send the same key to retry safely.")
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody TopUpRequest request) {
        IdempotentResult<WalletBalanceResponse> result = walletService.topUp(transitAccountId, request, idempotencyKey);
        if (!result.replayed()) {
            TopUpReceiptMailer.ReceiptDelivery delivery = topUpReceiptMailer.deliver(result.body());
            result.body().setPayerName(delivery.payerName());
            result.body().setReceiptEmail(delivery.email());
            result.body().setReceiptEmailed(delivery.sent());
        }
        return ApiResponse.success(ResponseMessage.TOPUP_WALLET_SUCCESS, result.body());
    }

    @Operation(summary = "Get my wallet statement",
            description = "Returns the owner's own statement, newest first, paged, optionally bounded by from/to on PostedAt and by one entry type. "
                    + "With no entry type, a fare hold and its release on the same ride are one card: held, released, and held minus released. "
                    + "A chosen entry type returns those lines on their own. Each ride line names the route and the stops. No internal source id is exposed. "
                    + "Source: docs/database/05-account-wallet.md §4.5 and §6; UNI-72 Q7.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "One page of the statement."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller does not own this transit account (UNAUTHORIZED)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No transit account exists with this id (WALLET_NOT_FOUND)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "from is after to, or a filter value is unknown (INVALID_KEY).")
    })
    @GetMapping("/{transitAccountId}/ledger")
    public ApiResponse<PageResponse<LedgerEntryResponse>> getLedger(
            @Parameter(description = "Transit account that owns the wallet.") @PathVariable UUID transitAccountId,
            @Parameter(description = "Only lines posted at or after this instant.")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime from,
            @Parameter(description = "Only lines posted at or before this instant.")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime to,
            @Parameter(description = "Only this entry type. Omit it to fold each hold and its release into one card.")
            @RequestParam(required = false) LedgerEntryType entryType,
            @Parameter(description = "Statement chip: TOPUP, SPEND (trips, tickets, charges) or REFUND. Omit it for all lines; adjustments and reversals show only then.")
            @RequestParam(required = false) LedgerCategory category,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.success(ResponseMessage.GET_WALLET_LEDGER_SUCCESS,
                walletService.getLedger(transitAccountId, from, to, entryType, category, page, size));
    }
}
