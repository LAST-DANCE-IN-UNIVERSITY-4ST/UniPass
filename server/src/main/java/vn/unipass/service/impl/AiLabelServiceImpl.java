package vn.unipass.service.impl;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import vn.unipass.dto.response.guard.RandomSampleResponse;
import vn.unipass.entity.AiLabel;
import vn.unipass.entity.FraudAlert;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.repository.AiFeatureSnapshotJdbcRepository;
import vn.unipass.repository.AiLabelRepository;
import vn.unipass.service.AiLabelService;
import vn.unipass.service.SystemLogService;

/** Writes and reads tblAiLabel. Source: .vibe/UNI-97/SPECS.md Q33 (a), Q35, Q20 (a); docs/database/10-ai.md (V52). */
@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class AiLabelServiceImpl implements AiLabelService {

    private static final String SUBJECT = "FARE_MEDIUM";

    AiLabelRepository aiLabelRepository;
    AiFeatureSnapshotJdbcRepository snapshotRepository;
    SystemLogService systemLogService;
    ObjectMapper objectMapper;
    Clock clock;

    // One ALERT_REVIEW label per alert: 1 fraud, 0 normal. Source: SPECS Q33 (a), de-xuat §7.5.
    @Override
    @Transactional
    public void recordAlertReview(FraudAlert alert, int label, UUID reviewer) {
        log.info("[AiLabelService.recordAlertReview] alert={} label={}", alert.getFraudAlertId(), label);
        if (aiLabelRepository.findByFraudAlertIdAndLabelSource(alert.getFraudAlertId(), "ALERT_REVIEW").isPresent()) {
            return;
        }
        aiLabelRepository.save(AiLabel.builder()
                .subjectType(SUBJECT)
                .subjectId(String.valueOf(alert.getFareMediumId()))
                .label((short) label)
                .labelSource("ALERT_REVIEW")
                .fraudAlertId(alert.getFraudAlertId())
                .labeledBy(reviewer)
                .labeledAt(OffsetDateTime.now(clock))
                .createdBy(reviewer)
                .updatedBy(reviewer)
                .build());
        systemLogService.log("AiLabelService", "recordAlertReview", "INFO",
                "label " + label + " for alert " + alert.getFraudAlertId() + " by " + reviewer);
    }

    // A random card below the threshold waits for staff with no label value. Source: SPECS Q35.
    @Override
    @Transactional
    public int createPendingSamples(Collection<UUID> fareMediumIds, UUID createdBy) {
        Collection<String> pending = aiLabelRepository.findByLabelSourceAndLabelIsNullOrderByCreatedAtAsc("RANDOM_SAMPLE").stream()
                .map(AiLabel::getSubjectId).toList();
        int created = 0;
        for (UUID card : fareMediumIds) {
            if (pending.contains(card.toString())) {
                continue;
            }
            aiLabelRepository.save(AiLabel.builder()
                    .subjectType(SUBJECT)
                    .subjectId(card.toString())
                    .labelSource("RANDOM_SAMPLE")
                    .createdBy(createdBy)
                    .updatedBy(createdBy)
                    .build());
            created++;
        }
        log.info("[AiLabelService.createPendingSamples] created {} pending samples", created);
        return created;
    }

    // Pending samples with the features they were scored on, from the snapshot written by the scoring run. Source: SPECS Q35.
    @Override
    @Transactional(readOnly = true)
    public List<RandomSampleResponse> listPendingSamples() {
        return aiLabelRepository.findByLabelSourceAndLabelIsNullOrderByCreatedAtAsc("RANDOM_SAMPLE").stream()
                .map(label -> new RandomSampleResponse(label.getLabelId(), label.getSubjectId(), label.getCreatedAt(),
                        featuresOf(label.getSubjectId())))
                .toList();
    }

    // Staff give the label of one pending sample; a sample that already has a label cannot be changed. Source: SPECS Q35, Q41 (a).
    @Override
    @Transactional
    public void labelSample(long labelId, int label, UUID reviewer) {
        AiLabel sample = aiLabelRepository.findById(labelId)
                .filter(row -> "RANDOM_SAMPLE".equals(row.getLabelSource()) && row.getLabel() == null)
                .orElseThrow(() -> new AppException(ErrorCode.AI_LABEL_NOT_FOUND));
        sample.setLabel((short) label);
        sample.setLabeledBy(reviewer);
        sample.setLabeledAt(OffsetDateTime.now(clock));
        sample.setUpdatedBy(reviewer);
        aiLabelRepository.save(sample);
        systemLogService.log("AiLabelService", "labelSample", "INFO", "sample " + labelId + " labelled " + label + " by " + reviewer);
    }

    @Override
    @Transactional(readOnly = true)
    public long countStaffLabelsSince(OffsetDateTime since) {
        return aiLabelRepository.countStaffLabelsSince(since);
    }

    private Map<String, Object> featuresOf(String subjectId) {
        return snapshotRepository.latestFeatureVector(subjectId).map(json -> {
            try {
                return objectMapper.readValue(json, new TypeReference<Map<String, Object>>() { });
            } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
                return Map.<String, Object>of();
            }
        }).orElse(Map.of());
    }
}
