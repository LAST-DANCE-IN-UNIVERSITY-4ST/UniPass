package vn.unipass.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.dto.request.fare.FareQuoteRequest;
import vn.unipass.dto.response.allocation.RouteUsage;
import vn.unipass.dto.response.fare.FareQuoteResponse;
import vn.unipass.dto.response.ticket.TicketPriceQuote;
import vn.unipass.dto.response.ticket.TicketRecommendationResponse;
import vn.unipass.entity.AiModelRegistry;
import vn.unipass.entity.TicketProduct;
import vn.unipass.entity.TicketRecommendation;
import vn.unipass.entity.UserAccount;
import vn.unipass.enums.FareRoundingMode;
import vn.unipass.enums.PaymentClass;
import vn.unipass.enums.TicketRecommendationStatus;
import vn.unipass.enums.TransportMode;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.mapper.TicketRecommendationMapper;
import vn.unipass.repository.AiModelRegistryRepository;
import vn.unipass.repository.TicketProductRepository;
import vn.unipass.repository.TicketRecommendationRepository;
import vn.unipass.service.FareService;
import vn.unipass.service.PassengerAccountService;
import vn.unipass.service.RecommendationScoringClient;
import vn.unipass.service.RideQuery;
import vn.unipass.service.SystemLogService;
import vn.unipass.service.TicketPriceService;
import vn.unipass.service.TicketRecommendationService;
import vn.unipass.service.calculator.DtiAllocationCalculator;
import vn.unipass.service.calculator.FareCalculator;
import vn.unipass.service.calculator.TicketRecommendationCalculator;

// Ticket-saving suggestions (UNI-37). Source: srs-10a-goi-y-ve.md, docs/database/10-ai.md §4.2, SPECS.md §2.
@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class TicketRecommendationServiceImpl implements TicketRecommendationService {

    // UNI-37 Q2: 30 days, the same as MULTI_MONTH's ValidityDays.
    private static final int OBSERVATION_DAYS = 30;
    // UNI-37 Q3: one week to decide.
    private static final int VALID_UNTIL_DAYS = 7;
    private static final String MODEL_CODE = "TICKET_ACCEPT_LOGREG";
    private static final String MODEL_STATUS_ACTIVE = "ACTIVE";

    ObjectProvider<RideQuery> rideQueryProvider;
    FareService fareService;
    TicketProductRepository ticketProductRepository;
    TicketPriceService ticketPriceService;
    AiModelRegistryRepository aiModelRegistryRepository;
    TicketRecommendationRepository ticketRecommendationRepository;
    RecommendationScoringClient recommendationScoringClient;
    PassengerAccountService passengerAccountService;
    TicketRecommendationMapper ticketRecommendationMapper;
    SystemLogService systemLogService;
    ObjectMapper objectMapper;
    Clock clock;

    // No @Transactional spanning the whole method on purpose (auto-review round 1 F3): there is only one write
    // (the save below), already transactional on its own at the repository layer; an outer transaction would hold a
    // database connection open for no reason while predictAcceptanceProbability makes its HTTP call.
    @Override
    public Optional<UUID> generateRecommendation(UUID transitAccountId, UUID passengerId, LocalDate asOf) {
        log.info("[TicketRecommendationService.generateRecommendation] account={}, passenger={}, asOf={}", transitAccountId,
                passengerId, asOf);
        LocalDate observationStart = asOf.minusDays(OBSERVATION_DAYS);

        List<RouteUsage> usages = rideQuery().ridesOfAccountInWindow(transitAccountId, observationStart, asOf);
        BaselineResult baseline = computeBaseline(usages, asOf);
        CandidateResult candidates = computeCandidates(passengerId, asOf);

        Map.Entry<String, Long> cheapest = TicketRecommendationCalculator.cheapestCandidate(candidates.scaledCosts());
        long estimatedSaving = TicketRecommendationCalculator.estimatedSaving(baseline.baselineVnd(), cheapest.getValue());

        if (estimatedSaving <= 0) {
            log.info("[TicketRecommendationService.generateRecommendation] account={}: no product is cheaper, no row written",
                    transitAccountId);
            return Optional.empty();
        }

        TicketProduct recommendedProduct = candidates.productByCode().get(cheapest.getKey());
        TicketPriceQuote recommendedQuote = candidates.quoteByCode().get(cheapest.getKey());
        double acceptanceProbability = recommendationScoringClient.predictAcceptanceProbability(estimatedSaving, baseline.ridesCount());
        AiModelRegistry model = aiModelRegistryRepository.findByModelCodeAndStatus(MODEL_CODE, MODEL_STATUS_ACTIVE)
                .orElseThrow(() -> new AppException(ErrorCode.RECOMMENDATION_MODEL_NOT_FOUND));

        OffsetDateTime now = OffsetDateTime.now(clock);
        TicketRecommendation recommendation = TicketRecommendation.builder()
                .recommendationId(UUID.randomUUID())
                .transitAccountId(transitAccountId)
                .passengerId(passengerId)
                .model(model)
                .observationStart(observationStart)
                .observationEnd(asOf)
                .baselineCostVnd(baseline.baselineVnd())
                .candidateCosts(toJson(candidates.scaledCosts()))
                .recommendedProductId(recommendedProduct.getTicketProductId())
                .recommendedRiderClass(recommendedQuote.getRiderClass())
                .estimatedSavingVnd(estimatedSaving)
                .explanation(toJson(explanation(baseline, usages, acceptanceProbability, model)))
                .status(TicketRecommendationStatus.ACTIVE)
                .validUntil(now.plusDays(VALID_UNTIL_DAYS))
                .generatedAt(now)
                .createdBy(UserAccount.SYSTEM_ACCOUNT_ID)
                .updatedBy(UserAccount.SYSTEM_ACCOUNT_ID)
                .build();
        ticketRecommendationRepository.save(recommendation);

        systemLogService.log("TicketRecommendationService", "generateRecommendation", "INFO",
                "Account=" + transitAccountId + ", recommended=" + cheapest.getKey() + ", saving=" + estimatedSaving + " VND");
        log.info("[TicketRecommendationService.generateRecommendation] account={}: recommended {} , saving={} VND",
                transitAccountId, cheapest.getKey(), estimatedSaving);
        return Optional.of(recommendation.getRecommendationId());
    }

    // The "xem gợi ý" screen (UNI-38 Q2): the caller's newest still-ACTIVE, not-expired recommendation, or none.
    // No readOnly transaction here (auto-review round 1 Đ2): passengerAccountService.findMine() may open a new
    // tblTransitAccount row on first use, and that write would join this method's transaction (default propagation)
    // and be rejected by PostgreSQL if this one were read-only. Each repository call keeps its own transaction instead.
    @Override
    public Optional<TicketRecommendationResponse> findActiveForMyAccount() {
        UUID transitAccountId = passengerAccountService.findMine().getTransitAccountId();
        OffsetDateTime now = OffsetDateTime.now(clock);
        return ticketRecommendationRepository
                .findFirstByTransitAccountIdAndStatusAndValidUntilAfterOrderByGeneratedAtDesc(transitAccountId,
                        TicketRecommendationStatus.ACTIVE, now)
                .map(recommendation -> {
                    String productCode = ticketProductRepository.findById(recommendation.getRecommendedProductId())
                            .map(TicketProduct::getProductCode)
                            .orElseThrow(() -> new AppException(ErrorCode.TICKET_PRODUCT_NOT_FOUND));
                    return ticketRecommendationMapper.toResponse(recommendation, productCode);
                });
    }

    // The real RideQuery of module Đo when it exists, else the default that refuses (UNI-37 Q1, same pattern as UNI-32).
    private RideQuery rideQuery() {
        return rideQueryProvider.getIfAvailable(NotConnectedRideQuery::new);
    }

    // Sums every route's single-ride cost via FareQuote (03-giao-dien-module.md), milli-VND first, rounded once at the end.
    private BaselineResult computeBaseline(List<RouteUsage> usages, LocalDate asOf) {
        long totalMilli = 0L;
        int ridesCount = 0;
        for (RouteUsage usage : usages) {
            FareQuoteResponse quote = fareService.calculateFare(FareQuoteRequest.builder()
                    .transportMode(usage.transportMode())
                    .paymentClass(PaymentClass.ELECTRONIC)
                    .distanceMetres(Math.toIntExact(usage.totalDistanceM()))
                    .onDate(asOf)
                    .build());
            totalMilli = Math.addExact(totalMilli,
                    DtiAllocationCalculator.weightMilli(usage.boardingsCount(), usage.totalDistanceM(), quote.getBaseFareVnd(),
                            quote.getPerKmVnd()));
            ridesCount += usage.boardingsCount();
        }
        return new BaselineResult(FareCalculator.toVnd(totalMilli, FareRoundingMode.NONE, 1), ridesCount);
    }

    // Every active product's price (TicketPriceService, 03-giao-dien-module.md), scaled to the observation window (SPECS §2.5a).
    private CandidateResult computeCandidates(UUID passengerId, LocalDate asOf) {
        List<TicketProduct> products = ticketProductRepository.findByIsActiveTrue();
        Map<String, Long> scaledCosts = new LinkedHashMap<>();
        Map<String, TicketProduct> productByCode = new LinkedHashMap<>();
        Map<String, TicketPriceQuote> quoteByCode = new LinkedHashMap<>();
        for (TicketProduct product : products) {
            // requestedClass=null: TicketPriceService itself picks PRIORITY when entitled, else STANDARD (UNI-37 Q6).
            TicketPriceQuote quote = ticketPriceService.getTimePassPrice(product.getProductCode(), passengerId, null, asOf);
            long scaled = TicketRecommendationCalculator.scaledCandidateCostVnd(quote.getPriceVnd(), product.getValidityDays(),
                    OBSERVATION_DAYS);
            scaledCosts.put(product.getProductCode(), scaled);
            productByCode.put(product.getProductCode(), product);
            quoteByCode.put(product.getProductCode(), quote);
        }
        return new CandidateResult(scaledCosts, productByCode, quoteByCode);
    }

    // Số chuyến bus/metro, km trung bình, giả định — đúng cột Explanation đã tả ở 10-ai.md §4.2, cộng thông tin model để minh bạch.
    private Map<String, Object> explanation(BaselineResult baseline, List<RouteUsage> usages, double acceptanceProbability,
            AiModelRegistry model) {
        long busRides = usages.stream().filter(u -> u.transportMode() == TransportMode.BUS || u.transportMode() == TransportMode.BRT)
                .mapToLong(RouteUsage::boardingsCount).sum();
        long metroRides = usages.stream().filter(u -> u.transportMode() == TransportMode.METRO)
                .mapToLong(RouteUsage::boardingsCount).sum();
        long totalDistanceM = usages.stream().mapToLong(RouteUsage::totalDistanceM).sum();
        long avgDistanceM = baseline.ridesCount() == 0 ? 0 : totalDistanceM / baseline.ridesCount();

        Map<String, Object> explanation = new LinkedHashMap<>();
        explanation.put("busRides", busRides);
        explanation.put("metroRides", metroRides);
        explanation.put("avgDistanceM", avgDistanceM);
        explanation.put("assumption", "Baseline tính lại cước vé lượt (FareQuote) trên toàn bộ lịch sử, không lấy FareAmountVnd của vé thời gian (luôn 0)");
        explanation.put("acceptanceProbability", acceptanceProbability);
        explanation.put("modelCode", model.getModelCode());
        explanation.put("modelVersion", model.getModelVersion());
        return explanation;
    }

    private String toJson(Object body) {
        try {
            return objectMapper.writeValueAsString(body);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("The recommendation cannot be written as JSON", e);
        }
    }

    private record BaselineResult(long baselineVnd, int ridesCount) {}

    private record CandidateResult(Map<String, Long> scaledCosts, Map<String, TicketProduct> productByCode,
            Map<String, TicketPriceQuote> quoteByCode) {}
}
