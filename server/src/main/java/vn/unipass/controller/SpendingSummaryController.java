package vn.unipass.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.unipass.constant.ResponseMessage;
import vn.unipass.dto.response.ApiResponse;
import vn.unipass.dto.response.wallet.SpendingSummaryResponse;
import vn.unipass.enums.TransportMode;
import vn.unipass.service.SpendingSummaryService;

@Tag(name = "Wallet", description = "Thu (Collect): wallet balance, top-up and spending statistics.")
@RestController
@RequestMapping("/wallets")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class SpendingSummaryController {

    SpendingSummaryService spendingSummaryService;

    @Operation(summary = "Get spending statistics of a wallet",
            description = "Returns, for the days from..to (Vietnam business dates), the totals of the passenger's own wallet, the totals of the previous "
                    + "period of the same length, a chart series (per day for a period of 31 days or shorter, per month otherwise) and the spending per route. "
                    + "Spending is the fares of finished rides paid from the wallet plus ticket purchases; refunds are shown on their own and are not subtracted. "
                    + "A mode or route filter leaves ticket purchases and refunds out. Only the owner of the account may read it. "
                    + "Source: .vibe/UNI-89 SPECS Q12 b, Q14 to Q16; docs/database/05-account-wallet.md §4.5, 07-afc-events-rides.md §4.3.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "The statistics of the period."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "from is after to, or the period is longer than 366 days (INVALID_KEY)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller does not own this transit account (UNAUTHORIZED)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No wallet exists for this transit account (WALLET_NOT_FOUND).")
    })
    @GetMapping("/{transitAccountId}/spending-summary")
    public ApiResponse<SpendingSummaryResponse> summarize(
            @Parameter(description = "Transit account that owns the wallet.") @PathVariable UUID transitAccountId,
            @Parameter(description = "First day of the period.", required = true)
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @Parameter(description = "Last day of the period, included.", required = true)
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @Parameter(description = "METRO keeps metro rides; BUS keeps the other modes. Leaves tickets out.")
            @RequestParam(required = false) TransportMode mode,
            @Parameter(description = "Only rides on this route. Leaves tickets out.")
            @RequestParam(required = false) Integer routeId) {
        return ApiResponse.success(ResponseMessage.GET_SPENDING_SUMMARY_SUCCESS,
                spendingSummaryService.summarize(transitAccountId, from, to, mode, routeId));
    }
}
