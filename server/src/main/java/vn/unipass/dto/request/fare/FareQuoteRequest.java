package vn.unipass.dto.request.fare;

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

    @NotNull(message = "Phương thức vận tải không được để trống")
    TransportMode transportMode;

    @NotNull(message = "Khoảng cách (mét) không được để trống")
    @PositiveOrZero(message = "Khoảng cách phải lớn hơn hoặc bằng 0")
    Integer distanceMetres;
}
