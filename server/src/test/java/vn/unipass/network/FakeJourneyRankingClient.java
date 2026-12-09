package vn.unipass.network;

import java.util.List;
import java.util.Optional;
import java.util.function.BiFunction;
import vn.unipass.domain.journey.RankCandidate;
import vn.unipass.domain.journey.RankOutcome;
import vn.unipass.domain.journey.RankProfile;
import vn.unipass.service.JourneyRankingClient;

/** A programmable AI ranking client for scenario tests: records what the server sent and answers what the test says (UNI-91 SPECS 1.23, 1.24). */
public class FakeJourneyRankingClient implements JourneyRankingClient {

    /** What to answer; defaults to "the service cannot answer". */
    public volatile BiFunction<List<RankCandidate>, RankProfile, Optional<RankOutcome>> answer = (candidates, profile) -> Optional.empty();
    public volatile List<RankCandidate> lastCandidates = List.of();
    public volatile RankProfile lastProfile;
    public volatile int calls;

    public void reset() {
        answer = (candidates, profile) -> Optional.empty();
        lastCandidates = List.of();
        lastProfile = null;
        calls = 0;
    }

    @Override
    public Optional<RankOutcome> rank(List<RankCandidate> candidates, RankProfile profile) {
        calls++;
        lastCandidates = List.copyOf(candidates);
        lastProfile = profile;
        return answer.apply(candidates, profile);
    }
}
