package vn.unipass.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.unipass.constant.ResponseMessage;
import vn.unipass.dto.response.ApiResponse;
import vn.unipass.dto.response.refund.ConcessionRefundReceiptResponse;
import vn.unipass.service.ConcessionRefundService;

@Tag(name = "ConcessionRefundReceipt", description = "Thu (Collect): the refund bill of a concession approved after month passes were bought.")
@RestController
@RequestMapping("/refund-receipts")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class ConcessionRefundReceiptController {

    ConcessionRefundService concessionRefundService;

    @Operation(summary = "Read my refund bill",
            description = "Returns the refund bill the logged-in passenger opens from the refund notification: bill number, the "
                    + "concession, each refunded month pass with the standard price, the concession price, the days covered and the "
                    + "amount refunded (rounded down), the total and the wallet balance after. A bill of another passenger answers "
                    + "404. No permission gate, the same 'mine' convention as GET /passenger-tickets/mine. "
                    + "Source: .vibe/UNI-90/SPECS.md 4b R6 to R9, 4c.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "The refund bill."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No such bill, or it is not the caller's own (REFUND_RECEIPT_NOT_FOUND).")
    })
    @GetMapping("/{receiptId}")
    public ApiResponse<ConcessionRefundReceiptResponse> get(
            @Parameter(description = "Refund bill id, carried in the notification payload as refundReceiptId.") @PathVariable UUID receiptId) {
        return ApiResponse.success(ResponseMessage.REFUND_RECEIPT_SUCCESS, concessionRefundService.getMyReceipt(receiptId));
    }
}
