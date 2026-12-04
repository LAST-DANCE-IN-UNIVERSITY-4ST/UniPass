package vn.unipass.dto.response.journey;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;
import java.util.List;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;
import vn.unipass.enums.JourneyEmptyReason;
import vn.unipass.enums.JourneyPriority;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Schema(description = "Journeys suggested from the start to the end. Times are estimates; fares are exact integers in VND.")
public class JourneyRecommendResponse {

    @Schema(description = "Departure time the search used.")
    OffsetDateTime departAt;

    @Schema(description = "The start as resolved.")
    JourneyEndpointResponse origin;

    @Schema(description = "The end as resolved.")
    JourneyEndpointResponse destination;

    @Schema(description = "Priority the ranking used.", example = "BALANCED")
    JourneyPriority priority;

    @Schema(description = "True when the logged-in passenger's time pass covers the rides. False for a guest.", example = "false")
    boolean hasPass;

    @Schema(description = "True when the passenger's wallet balance is below the low-wallet limit. False for a guest.",
            example = "false")
    boolean lowWallet;

    @Schema(description = "Why no journey was found, NONE when journeys is not empty.", example = "NONE")
    JourneyEmptyReason emptyReason;

    @Schema(description = "Up to five journeys, best first. Empty when none was found; that is not an error.")
    List<JourneyResponse> journeys;
    @Schema(description = "Who ordered the journeys: the AI model code, or FALLBACK_RULE when the fixed rule did (service down or mode RULE).", example = "JOURNEY_RANK_MNL")
    String rankingModel;
    @Schema(description = "Version of the AI model, empty when the rule ranked.", example = "1.0.0")
    String rankingModelVersion;

    @Schema(description = "Id of this search; null for a guest or when no journey was found.")
    String queryId;

    @Schema(description = "Signed proof of this search, sent back when the passenger opens a journey (POST /journeys/queries/{queryId}/choice). Null for a guest or when no journey was found.")
    String resultToken;
}
