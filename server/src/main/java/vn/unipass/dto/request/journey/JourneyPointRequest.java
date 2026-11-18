package vn.unipass.dto.request.journey;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;
import vn.unipass.enums.JourneyPointType;

/** One end of a journey: a stop, a demo place or a coordinate. Source: .vibe/UNI-91/SPECS.md §1.1, Q8, Q10. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class JourneyPointRequest {

    @Schema(description = "How the point is given. STOP needs stopId, COORDINATE needs latitude and longitude.",
            example = "STOP", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "Loại điểm không được để trống")
    JourneyPointType type;

    @Schema(description = "Stop id when type is STOP.", example = "12", nullable = true)
    Integer stopId;

    @Schema(description = "Latitude in degrees when type is COORDINATE. Used only for this request and never stored.",
            example = "21.028511", nullable = true)
    @DecimalMin(value = "-90.0", message = "Vĩ độ không hợp lệ")
    @DecimalMax(value = "90.0", message = "Vĩ độ không hợp lệ")
    Double latitude;

    @Schema(description = "Longitude in degrees when type is COORDINATE. Used only for this request and never stored.",
            example = "105.804817", nullable = true)
    @DecimalMin(value = "-180.0", message = "Kinh độ không hợp lệ")
    @DecimalMax(value = "180.0", message = "Kinh độ không hợp lệ")
    Double longitude;
}
