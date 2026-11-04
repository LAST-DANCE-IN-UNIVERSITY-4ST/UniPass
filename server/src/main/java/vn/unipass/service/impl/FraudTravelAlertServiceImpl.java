package vn.unipass.service.impl;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.config.RideProperties;
import vn.unipass.domain.ride.TapRecord;
import vn.unipass.entity.FraudAlert;
import vn.unipass.entity.UserAccount;
import vn.unipass.repository.AiModelRegistryRepository;
import vn.unipass.repository.FraudAlertRepository;
import vn.unipass.service.FraudTravelAlertService;
import vn.unipass.service.SystemLogService;
import vn.unipass.service.calculator.FraudTravelTimeCalculator;
import vn.unipass.dto.response.wallet.FareMediumLookup;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

/** Writes tblFraudAlert when taps are too close in time. Source: srs-10b UP-AI-03. */
@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class FraudTravelAlertServiceImpl implements FraudTravelAlertService {

    static final String MODEL_CODE = "IMPOSSIBLE_TRAVEL_RULE";
    static final String MODEL_STATUS = "ACTIVE";

    FraudAlertRepository fraudAlertRepository;
    AiModelRegistryRepository aiModelRegistryRepository;
    RideProperties rideProperties;
    SystemLogService systemLogService;
    ObjectMapper objectMapper;

    @Override
    @Transactional
    public void checkAfterTap(FareMediumLookup medium, OffsetDateTime tappedAt, Optional<TapRecord> priorAllowTap) {
        if (rideProperties.fraudMinTravelSeconds() <= 0) {
            return;
        }
        if (priorAllowTap.isEmpty()) {
            return;
        }
        TapRecord last = priorAllowTap.get();
        if (!FraudTravelTimeCalculator.isImpossibleTravel(last.tappedAt(), tappedAt, rideProperties.fraudMinTravelSeconds())) {
            return;
        }
        int modelId = aiModelRegistryRepository.findByModelCodeAndStatus(MODEL_CODE, MODEL_STATUS)
                .orElseThrow(() -> new IllegalStateException("Missing fraud model " + MODEL_CODE))
                .getModelId();
        String explanation;
        try {
            explanation = objectMapper.writeValueAsString(Map.of(
                    "previousTapEventId", last.tapEventId(),
                    "minTravelSeconds", rideProperties.fraudMinTravelSeconds()));
        } catch (JsonProcessingException e) {
            explanation = "{}";
        }
        FraudAlert alert = FraudAlert.builder()
                .modelId(modelId)
                .alertType("IMPOSSIBLE_TRAVEL")
                .severity("MEDIUM")
                .riskScore(new BigDecimal("0.75000"))
                .fareMediumId(medium.fareMediumId())
                .transitAccountId(medium.transitAccountId())
                .explanation(explanation)
                .status("NEW")
                .createdBy(UserAccount.SYSTEM_ACCOUNT_ID)
                .updatedBy(UserAccount.SYSTEM_ACCOUNT_ID)
                .build();
        fraudAlertRepository.save(alert);
        log.warn("[FraudTravelAlertService.checkAfterTap] Alert {} for medium {}", alert.getFraudAlertId(), medium.fareMediumId());
        systemLogService.log("FraudTravelAlertService", "checkAfterTap", "WARN",
                "IMPOSSIBLE_TRAVEL alert " + alert.getFraudAlertId());
    }
}
