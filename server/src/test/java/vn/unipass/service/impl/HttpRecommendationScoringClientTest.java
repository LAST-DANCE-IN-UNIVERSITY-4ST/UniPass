package vn.unipass.service.impl;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestTemplate;
import vn.unipass.config.AiRecommendationProperties;
import vn.unipass.service.SystemLogService;

/**
 * UNI-37 TEST.md F2 (auto-review round 1): the real network-failure fallback of {@link HttpRecommendationScoringClient},
 * not a fake. No Spring context — a plain RestTemplate pointed at an address nothing listens on refuses the
 * connection immediately, exercising the real catch(RestClientException) branch.
 */
class HttpRecommendationScoringClientTest {

    @Test
    @DisplayName("predictAcceptanceProbability answers the neutral 0.5 and logs a WARN when the AI scorer is unreachable")
    void unreachableScorerFallsBackToNeutralProbabilityAndLogsWarn() {
        List<String> warnLogs = new ArrayList<>();
        SystemLogService capturingLog = (serviceName, methodName, logLevel, message) -> {
            if ("WARN".equals(logLevel)) {
                warnLogs.add(message);
            }
        };
        HttpRecommendationScoringClient client = new HttpRecommendationScoringClient(new RestTemplate(),
                new AiRecommendationProperties("http://127.0.0.1:1", 500, 500), capturingLog);

        double probability = client.predictAcceptanceProbability(439_000, 60);

        assertThat(probability).isEqualTo(0.5);
        assertThat(warnLogs).isNotEmpty();
    }
}
