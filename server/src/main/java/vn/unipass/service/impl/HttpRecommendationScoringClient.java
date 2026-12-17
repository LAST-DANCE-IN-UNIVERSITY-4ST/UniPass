package vn.unipass.service.impl;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import vn.unipass.config.AiRecommendationProperties;
import vn.unipass.dto.request.recommendation.ScoreRequest;
import vn.unipass.dto.response.recommendation.ScoreResponse;
import vn.unipass.service.RecommendationScoringClient;
import vn.unipass.service.SystemLogService;

/**
 * Calls the FastAPI acceptance-probability scorer (ADR-0003 "Sửa đổi 2026-11-02"). Never sends or reads a money table;
 * the body carries only an already-computed saving amount and a ride count. A connection failure or timeout does not
 * fail the recommendation job — it logs and answers a neutral 0.5, because this probability is informational only.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class HttpRecommendationScoringClient implements RecommendationScoringClient {

    private static final double FALLBACK_PROBABILITY = 0.5;

    RestTemplate aiRecommendationRestTemplate;
    AiRecommendationProperties aiRecommendationProperties;
    SystemLogService systemLogService;

    @Override
    public double predictAcceptanceProbability(long estimatedSavingVnd, int ridesCount) {
        ScoreRequest request = ScoreRequest.builder().estimatedSavingVnd(estimatedSavingVnd).ridesCount(ridesCount).build();
        String url = aiRecommendationProperties.serviceUrl() + "/score";
        log.info("[RecommendationScoringClient.predictAcceptanceProbability] POST {} saving={} rides={}", url, estimatedSavingVnd,
                ridesCount);
        try {
            ScoreResponse response = aiRecommendationRestTemplate.postForObject(url, request, ScoreResponse.class);
            if (response == null) {
                throw new RestClientException("empty response body from " + url);
            }
            return response.getAcceptanceProbability();
        } catch (RestClientException e) {
            log.warn("[RecommendationScoringClient.predictAcceptanceProbability] AI scorer unreachable, falling back to {}: {}",
                    FALLBACK_PROBABILITY, e.getMessage());
            systemLogService.log("RecommendationScoringClient", "predictAcceptanceProbability", "WARN",
                    "AI scorer unreachable at " + url + ", fell back to " + FALLBACK_PROBABILITY + ": " + e.getMessage());
            return FALLBACK_PROBABILITY;
        }
    }
}
