package vn.unipass.service;

import java.util.List;
import java.util.Optional;
import vn.unipass.domain.journey.RankCandidate;
import vn.unipass.domain.journey.RankOutcome;
import vn.unipass.domain.journey.RankProfile;

/** Asks the AI service to order priced journeys. Empty when the service cannot answer, so the caller falls back to the rule (SPECS 1.24). */
public interface JourneyRankingClient {

    Optional<RankOutcome> rank(List<RankCandidate> candidates, RankProfile profile);
}
