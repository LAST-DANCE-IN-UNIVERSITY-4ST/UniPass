package vn.unipass.dto.request.card;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;
import lombok.*;
import lombok.experimental.FieldDefaults;
import vn.unipass.enums.CardDeliveryMethod;
import vn.unipass.enums.RequestedRiderClass;

/**
 * The non-file fields of a physical card request (srs-06 UP-SALE-06, 07). Sent as the "data" part of a multipart request; the
 * three photos are separate parts. DeliveryAddress is required only when deliveryMethod is COURIER (UP-SALE-07).
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class SubmitPhysicalCardRequestRequest {

    @Schema(description = "Phone number of the applicant.")
    @NotBlank(message = "Số điện thoại là bắt buộc")
    String phoneNumber;

    @Schema(description = "CCCD number. Hashed on arrival, never stored as-is.")
    @NotBlank(message = "Số CCCD là bắt buộc")
    String idNumber;

    @Schema(description = "Price class the applicant claims.")
    @NotNull(message = "Đối tượng là bắt buộc")
    RequestedRiderClass requestedClass;

    @Schema(description = "How the card reaches the applicant.")
    @NotNull(message = "Cách nhận thẻ là bắt buộc")
    CardDeliveryMethod deliveryMethod;

    @Schema(description = "Required when deliveryMethod is COURIER; not needed for PICKUP_KIM_MA.")
    String deliveryAddress;

    @Schema(description = "A ticket order already placed through POST /ticket-orders, attached to this registration, if any.")
    UUID ticketOrderId;

    /** DeliveryAddress is required only for COURIER (UP-SALE-07; CK_tblPhysicalCardRequest_Address already enforces this in the DB). */
    @JsonIgnore
    @AssertTrue(message = "DELIVERY_ADDRESS_REQUIRED")
    public boolean isAddressPresentWhenCourier() {
        return deliveryMethod != CardDeliveryMethod.COURIER || (deliveryAddress != null && !deliveryAddress.isBlank());
    }
}
