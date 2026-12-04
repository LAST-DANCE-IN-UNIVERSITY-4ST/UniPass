package vn.unipass.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import vn.unipass.dto.request.journey.JourneyRankRequest;
import vn.unipass.entity.JourneyModelVersion;
import vn.unipass.repository.JourneyModelVersionRepository;

/**
 * The weights of the model version in service, read from the database and kept for a short time so a search does not read the table
 * every time. Activating or deleting a version clears the cache. Empty means no version of the database is in service, so the base
 * model of the AI image ranks (SPECS 1.55, 1.57, Q68).
 */
@Slf4j
@Component
public class ActiveJourneyModel {

    private static final Duration TTL = Duration.ofSeconds(30);
    private static final TypeReference<Map<String, Object>> MAP = new TypeReference<>() { };

    private final JourneyModelVersionRepository repository;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    private volatile Optional<JourneyRankRequest.Model> cached = Optional.empty();
    private volatile Instant loadedAt = Instant.MIN;

    public ActiveJourneyModel(JourneyModelVersionRepository repository, ObjectMapper objectMapper, Clock clock) {
        this.repository = repository;
        this.objectMapper = objectMapper;
        this.clock = clock;
    }

    /** The weights to send with a rank request, or empty when the base model of the AI image is in service. Source: SPECS 1.57. */
    public Optional<JourneyRankRequest.Model> current() {
        Instant now = clock.instant();
        if (loadedAt.plus(TTL).isBefore(now)) {
            cached = repository.findFirstByActiveTrue().map(this::toRankModel);
            loadedAt = now;
        }
        return cached;
    }

    /** Forgets the cached weights; called when a version is activated or deleted. Source: SPECS 1.55. */
    public void evict() {
        loadedAt = Instant.MIN;
    }

    // Turns the stored weights {in_vehicle, wait, walk, transfer, cost, deltas} into the shape the AI service takes.
    @SuppressWarnings("unchecked")
    private JourneyRankRequest.Model toRankModel(JourneyModelVersion version) {
        try {
            Map<String, Object> weights = objectMapper.readValue(version.getModelJson(), MAP);
            Map<String, Double> betas = new HashMap<>();
            Map<String, Map<String, Double>> deltas = new HashMap<>();
            for (Map.Entry<String, Object> entry : weights.entrySet()) {
                if ("deltas".equals(entry.getKey())) {
                    ((Map<String, Map<String, Number>>) entry.getValue()).forEach((code, factors) -> {
                        Map<String, Double> row = new HashMap<>();
                        factors.forEach((factor, value) -> row.put(factor, value.doubleValue()));
                        deltas.put(code, row);
                    });
                } else {
                    betas.put(entry.getKey(), ((Number) entry.getValue()).doubleValue());
                }
            }
            return new JourneyRankRequest.Model("JOURNEY_RANK_MNL", "v" + version.getVersionNo(), betas, deltas);
        } catch (java.io.IOException e) {
            throw new IllegalStateException("the weights of version " + version.getVersionId() + " cannot be read", e);
        }
    }
}
