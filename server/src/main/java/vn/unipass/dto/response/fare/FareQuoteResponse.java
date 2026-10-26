package vn.unipass.dto.response.fare;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.FieldDefaults;
import vn.unipass.enums.TransportMode;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class FareQuoteResponse {

    @Schema(description = "Transport mode that was quoted.", example = "BUS")
    TransportMode transportMode;
    @Schema(description = "Distance used for the quote, in metres.", example = "1000")
    Integer distanceMetres;
    @Schema(description = "Fare in VND, an integer. Flag fall plus price per kilometre times distance, no rounding.", example = "3450")
    Long fareVnd;
    @Schema(description = "Human-readable formula that produced the fare.", example = "3,000 + 450đ/km")
    String formulaDescription;
}
