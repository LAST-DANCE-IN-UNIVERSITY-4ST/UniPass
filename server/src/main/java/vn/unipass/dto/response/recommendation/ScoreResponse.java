package vn.unipass.dto.response.recommendation;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;
import lombok.experimental.FieldDefaults;

/** Body returned by the FastAPI acceptance-probability scorer. Informational only (RecommendationScoringClient). */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@JsonIgnoreProperties(ignoreUnknown = true)
public class ScoreResponse {

    @JsonProperty("acceptance_probability")
    double acceptanceProbability;

    @JsonProperty("model_code")
    String modelCode;

    @JsonProperty("model_version")
    String modelVersion;
}
