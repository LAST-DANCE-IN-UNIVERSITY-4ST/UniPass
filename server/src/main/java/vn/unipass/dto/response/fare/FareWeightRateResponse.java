package vn.unipass.dto.response.fare;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import lombok.*;
import lombok.experimental.FieldDefaults;
import vn.unipass.enums.TransportMode;

/** Flag fall and price per kilometre of one mode on one day, for the DTi weight (docs/database/08-revenue-clearing.md §1). */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class FareWeightRateResponse {

    @Schema(description = "Transport mode that was asked for.", example = "BUS")
    TransportMode transportMode;
    @Schema(description = "Day the rates apply to.", example = "2026-10-27")
    LocalDate onDate;
    @Schema(description = "Flag fall in VND, an integer.", example = "3000")
    Integer baseFareVnd;
    @Schema(description = "Price per kilometre in VND, an integer.", example = "450")
    Integer perKmVnd;
}
