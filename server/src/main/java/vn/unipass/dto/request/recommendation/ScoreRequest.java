package vn.unipass.dto.request.recommendation;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;
import lombok.experimental.FieldDefaults;

/** Body sent to the FastAPI acceptance-probability scorer (ADR-0003 "Sửa đổi 2026-11-02"). No money is read back from it. */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ScoreRequest {

    @JsonProperty("estimated_saving_vnd")
    long estimatedSavingVnd;

    @JsonProperty("rides_count")
    int ridesCount;
}
