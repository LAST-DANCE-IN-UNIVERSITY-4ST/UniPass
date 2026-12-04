package vn.unipass.service.impl;

import java.util.List;
import java.util.Optional;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import vn.unipass.config.AiRecommendationProperties;
import vn.unipass.domain.journey.RankCandidate;
import vn.unipass.domain.journey.RankOutcome;
import vn.unipass.domain.journey.RankProfile;
import vn.unipass.domain.journey.RankedCandidate;
import vn.unipass.dto.request.journey.JourneyRankRequest;
import vn.unipass.dto.response.journey.JourneyRankResponse;
import vn.unipass.service.JourneyRankingClient;
import vn.unipass.service.SystemLogService;

/**
 * Calls the FastAPI journey-ranking model (ADR-0003 extended by .vibe/UNI-91 Q34). The body carries features only; the answer is an
 * order, never an amount. Any failure (network, timeout, empty body) answers empty so the recommendation uses the rule instead (SPECS 1.24).
 */
@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class HttpJourneyRankingClient implements JourneyRankingClient {

    RestTemplate aiRecommendationRestTemplate;
    AiRecommendationProperties aiRecommendationProperties;
    SystemLogService systemLogService;
    ActiveJourneyModel activeJourneyModel;

    // Sends the candidates' features, the rider profile and the weights of the version in service; maps a valid answer, otherwise empty. Source: SPECS 1.23, 1.24.
    @Override
    public Optional<RankOutcome> rank(List<RankCandidate> candidates, RankProfile profile) {
        String url = aiRecommendationProperties.serviceUrl() + "/journeys/rank";
        JourneyRankRequest body = new JourneyRankRequest(
                candidates.stream().map(c -> new JourneyRankRequest.Candidate(c.id(), c.inVehicleMin(), c.waitMin(), c.walkMin(),
                        c.transfers(), c.fareVnd())).toList(),
                new JourneyRankRequest.Profile(profile.priority().name(), profile.hasPeriodTicket(), profile.walletLow(),
                        profile.entitlements()),
                activeJourneyModel.current().orElse(null));
        log.info("[JourneyRankingClient.rank] POST {} candidates={}", url, candidates.size());
        try {
            JourneyRankResponse response = aiRecommendationRestTemplate.postForObject(url, body, JourneyRankResponse.class);
            if (response == null || response.ranking() == null || response.modelCode() == null) {
                throw new RestClientException("empty response body from " + url);
            }
            List<RankedCandidate> ranking = response.ranking().stream()
                    .map(r -> new RankedCandidate(r.id(), r.score(), r.probability(), r.contrib() == null ? java.util.Map.of() : r.contrib()))
                    .toList();
            return Optional.of(new RankOutcome(response.modelCode(), response.modelVersion(), ranking));
        } catch (RestClientException e) {
            log.warn("[JourneyRankingClient.rank] AI ranking unreachable, the rule ranks instead: {}", e.getMessage());
            systemLogService.log("JourneyRankingClient", "rank", "WARN",
                    "AI ranking unreachable at " + url + ", the rule ranked instead: " + e.getMessage());
            return Optional.empty();
        }
    }
}
