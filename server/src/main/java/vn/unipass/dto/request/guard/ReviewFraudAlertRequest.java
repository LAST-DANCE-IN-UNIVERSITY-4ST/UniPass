package vn.unipass.dto.request.guard;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;

/** Staff decision on one alert. Source: SPECS Q21 (a), Q41 (a). */
@Getter
@Setter
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ReviewFraudAlertRequest {

    @Schema(description = "New status: UNDER_REVIEW, CONFIRMED, FALSE_POSITIVE or DISMISSED.", example = "CONFIRMED")
    @NotBlank
    @Pattern(regexp = "UNDER_REVIEW|CONFIRMED|FALSE_POSITIVE|DISMISSED")
    String status;
}
