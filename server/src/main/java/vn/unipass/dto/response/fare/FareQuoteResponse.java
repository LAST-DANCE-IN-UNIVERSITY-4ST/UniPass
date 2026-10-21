package vn.unipass.dto.response.fare;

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

    TransportMode transportMode;
    Integer distanceMetres;
    Long fareVnd;
    String formulaDescription;
}
