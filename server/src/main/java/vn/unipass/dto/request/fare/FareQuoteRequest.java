package vn.unipass.dto.request.fare;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.*;
import lombok.experimental.FieldDefaults;
import vn.unipass.enums.TransportMode;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class FareQuoteRequest {

    @Schema(description = "Transport mode. Selects the flag fall and the price per kilometre.", example = "BUS", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "Phương thức vận tải không được để trống")
    TransportMode transportMode;

    @Schema(description = "Trip distance in metres, an integer greater than or equal to 0.", example = "1000", minimum = "0", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "Khoảng cách (mét) không được để trống")
    @PositiveOrZero(message = "Khoảng cách phải lớn hơn hoặc bằng 0")
    Integer distanceMetres;
}
