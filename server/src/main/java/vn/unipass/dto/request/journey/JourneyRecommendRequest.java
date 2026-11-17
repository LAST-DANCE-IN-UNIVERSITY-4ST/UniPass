package vn.unipass.dto.request.journey;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.time.OffsetDateTime;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;
import vn.unipass.enums.JourneyPriority;

/** Where from, where to, when and how the passenger weighs the fare. Source: .vibe/UNI-91/SPECS.md §1.1, §1.10, Q13. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class JourneyRecommendRequest {

    @Schema(description = "Where the journey starts.", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "Điểm đi không được để trống")
    @Valid
    JourneyPointRequest origin;

    @Schema(description = "Where the journey ends.", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "Điểm đến không được để trống")
    @Valid
    JourneyPointRequest destination;

    @Schema(description = "Departure time, ISO 8601 with offset. Defaults to now. Its date picks the Ring 1 waiver and the fare rule.",
            example = "2026-11-16T07:30:00+07:00", nullable = true)
    OffsetDateTime departAt;

    @Schema(description = "How the passenger weighs the fare against time. Defaults to BALANCED.", example = "BALANCED",
            nullable = true)
    JourneyPriority priority;
}
