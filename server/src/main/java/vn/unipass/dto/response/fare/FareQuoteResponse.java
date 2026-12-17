package vn.unipass.dto.response.fare;

import io.swagger.v3.oas.annotations.media.Schema;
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
public class FareQuoteResponse {

    @Schema(description = "Transport mode that was quoted.", example = "BUS")
    TransportMode transportMode;
    @Schema(description = "How the ride is paid under the rule that was used.", example = "ELECTRONIC")
    PaymentClass paymentClass;
    @Schema(description = "Distance used for the quote, in metres.", example = "1000")
    Integer distanceMetres;
    @Schema(description = "Fare in VND, an integer. Flag fall plus price per kilometre times distance, rounded by the rule.", example = "3450")
    Long fareVnd;
    @Schema(description = "Code of the fare rule that priced the ride.", example = "BUS_ELECTRONIC_2025")
    String fareRuleCode;
    @Schema(description = "Id of the fare rule that priced the ride; a ride stores it as its price snapshot.", example = "1")
    Integer fareRuleId;
    @Schema(description = "Flag fall of the rule, in VND, an integer.", example = "3000")
    Integer baseFareVnd;
    @Schema(description = "Price per kilometre of the rule, in VND, an integer.", example = "450")
    Integer perKmVnd;
    @Schema(description = "Day the rule was looked up for. Empty when the quote was made from a stored rule id.", example = "2026-10-27")
    LocalDate onDate;
    @Schema(description = "Human-readable formula of the rule.", example = "3,000 + 450đ/km")
    String formulaDescription;
}
