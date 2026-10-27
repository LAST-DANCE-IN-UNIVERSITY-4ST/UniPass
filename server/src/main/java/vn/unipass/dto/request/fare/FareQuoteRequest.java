package vn.unipass.dto.request.fare;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.time.LocalDate;
import lombok.*;
import lombok.experimental.FieldDefaults;
import vn.unipass.enums.PaymentClass;
import vn.unipass.enums.TransportMode;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class FareQuoteRequest {

    @Schema(description = "Transport mode. Selects the fare rule. BRT is priced as BUS.", example = "BUS", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "Phương thức vận tải không được để trống")
    TransportMode transportMode;

    @Schema(description = "How the ride is paid. ELECTRONIC is not rounded; CASH is rounded up to the next 1,000 VND.", example = "CASH", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "Cách thanh toán không được để trống")
    PaymentClass paymentClass;

    @Schema(description = "Trip distance in metres, an integer greater than or equal to 0. For CASH on a bus, the distance to the end of the route.", example = "1000", minimum = "0", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "Khoảng cách (mét) không được để trống")
    @PositiveOrZero(message = "Khoảng cách phải lớn hơn hoặc bằng 0")
    Integer distanceMetres;

    @Schema(description = "Day whose fare rule applies, ISO date. Defaults to today in Vietnam time (Asia/Ho_Chi_Minh).", example = "2026-10-27")
    LocalDate onDate;
}
