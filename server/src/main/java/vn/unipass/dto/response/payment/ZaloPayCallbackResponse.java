package vn.unipass.dto.response.payment;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.experimental.FieldDefaults;

/**
 * The JSON ZaloPay expects from the callback: return_code 1 accepted, 2 already handled, -1 rejected.
 * A 0 asks ZaloPay to call again. Source: https://developer.zalopay.vn/v2/general/overview.html#callback
 */
@Getter
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class ZaloPayCallbackResponse {

    @JsonProperty("return_code")
    @Schema(description = "1 accepted, 2 already handled, 0 retry later, -1 rejected.", example = "1")
    int returnCode;

    @JsonProperty("return_message")
    @Schema(description = "Short English message.", example = "success")
    String returnMessage;
}
