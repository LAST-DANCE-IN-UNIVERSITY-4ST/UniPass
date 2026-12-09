package vn.unipass.dto.response.journey;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "One suggested journey with its legs, totals and guide")
public class JourneyResponse {

    @Schema(description = "Position after ranking, 1 is best.", example = "1")
    int rank;

    @Schema(description = "True for the journey marked 'recommended for you' (rank 1).", example = "true")
    boolean recommended;

    @Schema(description = "Estimated total minutes: walking, waiting and riding. An estimate, an integer.", example = "24")
    int totalMinutes;

    @Schema(description = "Number of transfers between vehicles.", example = "0")
    int transfers;

    @Schema(description = "Total VND the rider pays, an integer: the sum of the ride legs' fareVnd.", example = "18625")
    long totalFareVnd;

    @Schema(description = "Total VND the fare formula gives before waivers and passes, an integer.", example = "18625")
    long standardFareVnd;

    @Schema(description = "Total metres of the journey, walking and riding, an integer.", example = "5300")
    int totalDistanceM;

    @Schema(description = "Total metres walked, an integer.", example = "0")
    int walkMetres;

    @Schema(description = "True when any walk is longer than the far-walk limit (500 m).", example = "false")
    boolean farWalk;

    @Schema(description = "True when the logged-in passenger's wallet balance is below totalFareVnd. A warning only; nothing is blocked. False for a guest.",
            example = "false")
    boolean insufficientBalance;

    @Schema(description = "Legs in travel order.")
    List<JourneyLegResponse> legs;

    @Schema(description = "Turn-by-turn steps in travel order.")
    List<GuideStepResponse> guide;

    @Schema(description = "Difference from the next journey. Present only on the recommended journey when there are two or more.")
    JourneyComparisonResponse comparison;
    @Schema(description = "Share of each factor in the AI score (in_vehicle, wait, walk, transfer, cost), not positive; their sum is the score. Empty when the rule ranked. Not money.")
    Map<String, Double> contrib;
    @Schema(description = "Probability the AI model gives to this journey among the suggested ones, between 0 and 1; they add up to 1. Absent when the rule ranked. Not money.", example = "0.55")
    Double choiceProbability;
}
