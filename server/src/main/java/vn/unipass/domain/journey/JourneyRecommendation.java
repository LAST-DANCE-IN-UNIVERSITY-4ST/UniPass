package vn.unipass.domain.journey;

import java.time.OffsetDateTime;
import java.util.List;
import vn.unipass.enums.JourneyEmptyReason;
import vn.unipass.enums.JourneyPriority;

/** The result of a recommendation before it is mapped to the response. Source: .vibe/UNI-91/SPECS.md §1. */
public record JourneyRecommendation(OffsetDateTime departAt, JourneyEndpoint origin, JourneyEndpoint destination,
                                    JourneyPriority priority, boolean hasPass, boolean lowWallet,
                                    JourneyEmptyReason emptyReason, List<PricedJourney> journeys,
                                    String rankingModel, String rankingModelVersion, String queryId, String resultToken) {
}
