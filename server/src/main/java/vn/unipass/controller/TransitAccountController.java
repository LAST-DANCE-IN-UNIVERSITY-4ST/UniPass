package vn.unipass.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.unipass.constant.ResponseMessage;
import vn.unipass.dto.response.ApiResponse;
import vn.unipass.dto.response.wallet.TransitAccountResponse;
import vn.unipass.service.PassengerAccountService;

@Tag(name = "TransitAccount", description = "Thu (Collect): the logged-in passenger's own transit account.")
@RestController
@RequestMapping("/transit-accounts")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class TransitAccountController {

    PassengerAccountService passengerAccountService;

    @Operation(summary = "Get my transit account",
            description = "Returns the logged-in passenger's own open transit account, opening a new STORED_VALUE, ACTIVE one on "
                    + "first use if the passenger has none yet (UNI-38 Q1, Q6). Source: docs/database/05-account-wallet.md §4.1.")
    @io.swagger.v3.oas.annotations.responses.ApiResponses(
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "The passenger's transit account."))
    @GetMapping("/mine")
    public ApiResponse<TransitAccountResponse> mine() {
        return ApiResponse.success(ResponseMessage.GET_TRANSIT_ACCOUNT_SUCCESS, passengerAccountService.findMine());
    }
}
