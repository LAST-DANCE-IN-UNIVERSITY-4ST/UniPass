package vn.unipass.service.impl;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;
import vn.unipass.config.AiRecommendationProperties;
import vn.unipass.dto.request.guard.GuardConfigRequest;
import vn.unipass.dto.request.guard.GuardRetrainRemoteRequest;
import vn.unipass.dto.request.guard.GuardRowRequest;
import vn.unipass.dto.request.guard.GuardScoreRemoteRequest;
import vn.unipass.dto.request.guard.GuardTrainRemoteRequest;
import vn.unipass.dto.response.guard.GuardScoreRemoteResponse;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.service.GuardScoringClient;
import vn.unipass.service.SystemLogService;

/**
 * Calls the FastAPI /fraud endpoints with the long (training) timeout, on the same service URL as the other AI calls. The AI service being
 * down is a 503 AI_SCORER_UNAVAILABLE and never blocks a tap (srs-10b §3.2); a refused hash is AI_MODEL_ARTIFACT_MISMATCH (de-xuat T-B5).
 */
@Slf4j
@Service
public class HttpGuardScoringClient implements GuardScoringClient {

    private final RestTemplate restTemplate;
    private final AiRecommendationProperties properties;
    private final SystemLogService systemLogService;

    public HttpGuardScoringClient(@Qualifier("aiTrainRestTemplate") RestTemplate restTemplate, AiRecommendationProperties properties,
            SystemLogService systemLogService) {
        this.restTemplate = restTemplate;
        this.properties = properties;
        this.systemLogService = systemLogService;
    }

    // Scores rows with POST /fraud/score. Source: SPECS Q7, Q16.
    @Override
    public GuardScoreRemoteResponse score(String versionId, String expectedSha256, List<GuardRowRequest> rows) {
        GuardScoreRemoteRequest body = new GuardScoreRemoteRequest(versionId, expectedSha256, rows);
        return call("POST /fraud/score", () -> restTemplate.postForObject(url("/fraud/score"), body, GuardScoreRemoteResponse.class));
    }

    // Trains with POST /fraud/models/train. Source: SPECS Q13 (c), Q14 (a).
    @Override
    public Map<String, Object> train(String algorithm, List<GuardRowRequest> rows, GuardConfigRequest config, long seed) {
        GuardTrainRemoteRequest body = new GuardTrainRemoteRequest(algorithm, rows, config, seed);
        return call("POST /fraud/models/train", () -> restTemplate.exchange(url("/fraud/models/train"), HttpMethod.POST,
                new HttpEntity<>(body), new ParameterizedTypeReference<Map<String, Object>>() { }).getBody());
    }

    // Retrains with POST /fraud/models/retrain. Source: SPECS Q14 (a).
    @Override
    public Map<String, Object> retrain(String parentVersionId, List<GuardRowRequest> rows, long seed) {
        GuardRetrainRemoteRequest body = new GuardRetrainRemoteRequest(parentVersionId, rows, seed);
        return call("POST /fraud/models/retrain", () -> restTemplate.exchange(url("/fraud/models/retrain"), HttpMethod.POST,
                new HttpEntity<>(body), new ParameterizedTypeReference<Map<String, Object>>() { }).getBody());
    }

    // Reads GET /fraud/train-progress. Source: UNI-97 screen progress bar.
    @Override
    public Map<String, Object> trainProgress() {
        return call("GET /fraud/train-progress", () -> restTemplate.exchange(url("/fraud/train-progress"), HttpMethod.GET, null,
                new ParameterizedTypeReference<Map<String, Object>>() { }).getBody());
    }

    private String url(String path) {
        return properties.serviceUrl() + path;
    }

    // Runs one call and maps the service's refusals to domain errors; a null body is the same as the service being down.
    private <T> T call(String what, Supplier<T> action) {
        log.info("[GuardScoringClient] {}", what);
        try {
            T result = action.get();
            if (result == null) {
                throw new AppException(ErrorCode.AI_SCORER_UNAVAILABLE);
            }
            return result;
        } catch (HttpStatusCodeException e) {
            String body = e.getResponseBodyAsString();
            log.warn("[GuardScoringClient] {} answered {}: {}", what, e.getStatusCode(), body);
            systemLogService.log("GuardScoringClient", what, "WARN", "AI service answered " + e.getStatusCode() + " for " + what);
            if (e.getStatusCode().value() == HttpStatus.NOT_FOUND.value()) {
                throw new AppException(ErrorCode.AI_MODEL_NOT_FOUND);
            }
            if (e.getStatusCode().value() == HttpStatus.UNPROCESSABLE_ENTITY.value() && body != null && body.contains("ARTIFACT_MISMATCH")) {
                throw new AppException(ErrorCode.AI_MODEL_ARTIFACT_MISMATCH);
            }
            if (e.getStatusCode().is4xxClientError()) {
                throw new AppException(ErrorCode.AI_GUARD_NO_TRAINING_DATA);
            }
            throw new AppException(ErrorCode.AI_SCORER_UNAVAILABLE);
        } catch (ResourceAccessException e) {
            log.warn("[GuardScoringClient] {} unreachable: {}", what, e.getMessage());
            systemLogService.log("GuardScoringClient", what, "ERROR", "AI service unreachable for " + what + ": " + e.getMessage());
            throw new AppException(ErrorCode.AI_SCORER_UNAVAILABLE);
        }
    }
}
