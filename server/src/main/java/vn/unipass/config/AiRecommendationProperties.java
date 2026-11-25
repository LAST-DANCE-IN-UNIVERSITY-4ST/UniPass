package vn.unipass.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Keys of the FastAPI ticket-recommendation scorer (ADR-0003 "Sửa đổi 2026-11-02", UNI-37 Q7–Q9): the base URL of the
 * service, the HTTP timeout and the longer timeout of a retraining call (UNI-91 part 3), read from .env without a default.
 */
@ConfigurationProperties(prefix = "unipass.ai-recommendation")
public record AiRecommendationProperties(String serviceUrl, long timeoutMs, long trainTimeoutMs) {
}
