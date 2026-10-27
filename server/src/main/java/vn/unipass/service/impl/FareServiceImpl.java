package vn.unipass.service.impl;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Locale;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.dto.request.fare.FareQuoteRequest;
import vn.unipass.dto.response.fare.FareQuoteResponse;
import vn.unipass.dto.response.fare.FareWeightRateResponse;
import vn.unipass.entity.FareRule;
import vn.unipass.enums.PaymentClass;
import vn.unipass.enums.TransportMode;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.repository.FareRuleRepository;
import vn.unipass.service.FareService;
import vn.unipass.service.SystemLogService;
import vn.unipass.service.calculator.FareCalculator;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Slf4j
public class FareServiceImpl implements FareService {

    // Fare rules are dated in Vietnam time (UNI-24 Q1, D5).
    private static final ZoneId VIETNAM = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final String DRAFT = "DRAFT";

    FareRuleRepository fareRuleRepository;
    SystemLogService systemLogService;
    Clock clock;

    /** Quotes a single-ride fare from the ACTIVE rule on the day. Source: srs-04 UP-FARE-01..04, 03-giao-dien-module.md FareQuote. */
    @Override
    @Transactional(readOnly = true)
    public FareQuoteResponse calculateFare(FareQuoteRequest request) {
        LocalDate onDate = resolveDate(request.getOnDate());
        log.info("[FareService.calculateFare] mode={}, payment={}, distance={}m, onDate={}",
                request.getTransportMode(), request.getPaymentClass(), request.getDistanceMetres(), onDate);

        FareRule rule = requireActiveRule(request.getTransportMode(), request.getPaymentClass(), onDate);
        FareQuoteResponse response = quote(rule, request.getTransportMode(), request.getDistanceMetres(), onDate);

        log.info("[FareService.calculateFare] fare={} VND by rule {}", response.getFareVnd(), rule.getFareRuleCode());
        systemLogService.log("FareService", "calculateFare", "INFO",
                "Mode=" + request.getTransportMode() + ", payment=" + request.getPaymentClass() + ", distance="
                        + request.getDistanceMetres() + "m, rule=" + rule.getFareRuleCode() + ", fare=" + response.getFareVnd() + " VND");
        return response;
    }

    /** Re-quotes a distance under one stored rule, ACTIVE or closed, never a DRAFT. Source: srs-04 UP-FARE-06, 04 §3. */
    @Override
    @Transactional(readOnly = true)
    public FareQuoteResponse quoteByFareRuleId(Integer fareRuleId, Integer distanceMetres) {
        log.info("[FareService.quoteByFareRuleId] fareRuleId={}, distance={}m", fareRuleId, distanceMetres);
        if (fareRuleId == null || distanceMetres == null || distanceMetres < 0) {
            log.warn("[FareService.quoteByFareRuleId] invalid input: fareRuleId={}, distance={}", fareRuleId, distanceMetres);
            throw new AppException(ErrorCode.INVALID_KEY);
        }
        FareRule rule = fareRuleRepository.findById(fareRuleId)
                .filter(found -> !DRAFT.equals(found.getStatus()))
                .orElseThrow(() -> {
                    log.warn("[FareService.quoteByFareRuleId] no usable rule with id {}", fareRuleId);
                    return new AppException(ErrorCode.FARE_RULE_NOT_FOUND);
                });
        TransportMode mode = fareRuleRepository.findModeCode(rule.getModeId())
                .map(TransportMode::valueOf)
                .orElseThrow(() -> new AppException(ErrorCode.FARE_RULE_NOT_FOUND));

        FareQuoteResponse response = quote(rule, mode, distanceMetres, null);
        log.info("[FareService.quoteByFareRuleId] fare={} VND by rule {}", response.getFareVnd(), rule.getFareRuleCode());
        systemLogService.log("FareService", "quoteByFareRuleId", "INFO",
                "Rule=" + rule.getFareRuleCode() + ", distance=" + distanceMetres + "m, fare=" + response.getFareVnd() + " VND");
        return response;
    }

    /** Flag fall and price per km of a mode on a day; electronic and cash rules must agree. Source: 03-giao-dien-module.md FareWeightRate, 08 §1. */
    @Override
    @Transactional(readOnly = true)
    public FareWeightRateResponse getFareWeightRate(TransportMode transportMode, LocalDate onDate) {
        LocalDate day = resolveDate(onDate);
        log.info("[FareService.getFareWeightRate] mode={}, onDate={}", transportMode, day);

        FareRule electronic = requireActiveRule(transportMode, PaymentClass.ELECTRONIC, day);
        FareRule cash = requireActiveRule(transportMode, PaymentClass.CASH, day);
        if (!electronic.getBaseFareVnd().equals(cash.getBaseFareVnd()) || !electronic.getPerKmVnd().equals(cash.getPerKmVnd())) {
            log.error("[FareService.getFareWeightRate] rules {} and {} price {} differently on {}",
                    electronic.getFareRuleCode(), cash.getFareRuleCode(), transportMode, day);
            systemLogService.log("FareService", "getFareWeightRate", "ERROR",
                    "Rules " + electronic.getFareRuleCode() + " and " + cash.getFareRuleCode() + " differ on " + day);
            throw new AppException(ErrorCode.FARE_RULE_CONFLICT);
        }

        log.info("[FareService.getFareWeightRate] base={}, perKm={}", electronic.getBaseFareVnd(), electronic.getPerKmVnd());
        return FareWeightRateResponse.builder()
                .transportMode(transportMode)
                .onDate(day)
                .baseFareVnd(electronic.getBaseFareVnd())
                .perKmVnd(electronic.getPerKmVnd())
                .build();
    }

    // The day a request means: the given day, else today in Vietnam time. Source: UNI-24 Q1 (a), D5.
    private LocalDate resolveDate(LocalDate onDate) {
        return onDate != null ? onDate : LocalDate.now(clock.withZone(VIETNAM));
    }

    // The ACTIVE rule of a mode and payment class on a day; BRT is priced as BUS (08-revenue-clearing.md BRT example, UNI-24 Q8).
    private FareRule requireActiveRule(TransportMode transportMode, PaymentClass paymentClass, LocalDate onDate) {
        String modeCode = transportMode == TransportMode.METRO ? "METRO" : "BUS";
        return fareRuleRepository.findActive(modeCode, paymentClass.name(), onDate).orElseThrow(() -> {
            log.warn("[FareService] no ACTIVE fare rule for mode={}, payment={}, onDate={}", transportMode, paymentClass, onDate);
            return new AppException(ErrorCode.FARE_RULE_NOT_FOUND);
        });
    }

    // Prices a distance under one rule with the integer formula of 07 §4.4 C.
    private FareQuoteResponse quote(FareRule rule, TransportMode transportMode, int distanceMetres, LocalDate onDate) {
        long fareVnd = FareCalculator.fareVnd(rule.getBaseFareVnd(), rule.getPerKmVnd(), distanceMetres,
                rule.getRoundingMode(), rule.getRoundingUnitVnd());
        return FareQuoteResponse.builder()
                .transportMode(transportMode)
                .paymentClass(rule.getPaymentClass())
                .distanceMetres(distanceMetres)
                .fareVnd(fareVnd)
                .fareRuleCode(rule.getFareRuleCode())
                .fareRuleId(rule.getFareRuleId())
                .baseFareVnd(rule.getBaseFareVnd())
                .perKmVnd(rule.getPerKmVnd())
                .onDate(onDate)
                .formulaDescription(String.format(Locale.ROOT, "%,d + %,dđ/km", rule.getBaseFareVnd(), rule.getPerKmVnd()))
                .build();
    }
}
