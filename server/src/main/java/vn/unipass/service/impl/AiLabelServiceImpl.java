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
import vn.unipass.domain.guard.GuardMode;
import vn.unipass.domain.guard.GuardModel;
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
                .modeId(alert.getModeId())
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
    public int createPendingSamples(GuardMode mode, Collection<UUID> fareMediumIds, UUID createdBy) {
        Collection<String> pending = aiLabelRepository.findByLabelSourceAndModeIdAndLabelIsNullOrderByCreatedAtAsc("RANDOM_SAMPLE", mode.modeId()).stream()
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
                    .modeId(mode.modeId())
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
    public List<RandomSampleResponse> listPendingSamples(GuardMode mode) {
        List<GuardMode> modes = mode == null ? List.of(GuardMode.values()) : List.of(mode);
        return modes.stream()
                .flatMap(m -> aiLabelRepository.findByLabelSourceAndModeIdAndLabelIsNullOrderByCreatedAtAsc("RANDOM_SAMPLE", m.modeId()).stream())
                .sorted(java.util.Comparator.comparing(AiLabel::getCreatedAt))
                .map(label -> new RandomSampleResponse(label.getLabelId(), label.getSubjectId(), label.getCreatedAt(),
                        featuresOf(label.getSubjectId(), label.getModeId())))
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
    public long countStaffLabelsSince(GuardMode mode, OffsetDateTime since) {
        return aiLabelRepository.countStaffLabelsSince(mode.modeId(), since);
    }

    private Map<String, Object> featuresOf(String subjectId, Short modeId) {
        String modelCode = GuardModel.codeOf(GuardMode.fromModeId(modeId));
        return snapshotRepository.latestFeatureVector(subjectId, modelCode).map(json -> {
            try {
                return objectMapper.readValue(json, new TypeReference<Map<String, Object>>() { });
            } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
                return Map.<String, Object>of();
            }
        }).orElse(Map.of());
    }
}
