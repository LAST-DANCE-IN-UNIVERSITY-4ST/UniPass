package vn.unipass.dto.request.guard;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;

/** Train a new AI Guard version with a chosen algorithm. Source: SPECS Q13 (c), Q14 (a), Q70. */
@Getter
@Setter
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class TrainGuardModelRequest {

    @Schema(description = "BUS or METRO: the transport mode whose model is trained, on that mode's data only.", example = "BUS")
    @NotBlank
    @Pattern(regexp = "BUS|METRO")
    String mode;

    @Schema(description = "ISOLATION_FOREST (no labels needed) or RANDOM_FOREST (learns from labelled cards).", example = "ISOLATION_FOREST")
    @NotBlank
    @Pattern(regexp = "ISOLATION_FOREST|RANDOM_FOREST")
    String algorithm;
}
