package vn.unipass.dto.request.guard;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;

/** Staff label of one random sample card: 1 fraud, 0 normal. Source: SPECS Q35. */
@Getter
@Setter
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class LabelRandomSampleRequest {

    @Schema(description = "1 = fraud, 0 = normal.", example = "0")
    @Min(0)
    @Max(1)
    int label;
}
