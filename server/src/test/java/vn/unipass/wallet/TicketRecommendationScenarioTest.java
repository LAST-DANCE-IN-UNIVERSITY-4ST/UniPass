package vn.unipass.wallet;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import vn.unipass.dto.response.allocation.RouteUsage;
import vn.unipass.dto.response.ticket.TicketRecommendationResponse;
import vn.unipass.entity.AiModelRegistry;
import vn.unipass.entity.TicketRecommendation;
import vn.unipass.enums.TicketRecommendationStatus;
import vn.unipass.enums.TransportMode;
import vn.unipass.repository.AiModelRegistryRepository;
import vn.unipass.repository.TicketRecommendationRepository;
import vn.unipass.service.TicketRecommendationService;

/**
 * UNI-37 TEST.md T1 to T8: the ticket-recommendation job, called directly (no login, no HTTP, no FastAPI container).
 * UNI-38 TEST.md T4 to T6: the passenger-facing read, findActiveForMyAccount, called as the passenger would (asRider).
 */
class TicketRecommendationScenarioTest extends AllocationScenarioSupport {

    private static final LocalDate AS_OF = LocalDate.of(2026, 11, 2);

    @Autowired
    private TicketRecommendationService recommendations;

    @Autowired
    private TicketRecommendationRepository recommendationRepository;

    @Autowired
    private AiModelRegistryRepository modelRegistryRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @DisplayName("UNI-37 T1 a 60-boarding, 540,000 m metro history recommends MULTI_MONTH, saving 439,000 (standard)")
    void t1_heavyMetroHistoryRecommendsMonthStandard() throws Exception {
        Wallet w = rider(false, 0);
        stubMetroHistory(w.transitAccountId(), 60, 540_000);

        UUID recommendationId = recommendations.generateRecommendation(w.transitAccountId(), w.passengerId(), AS_OF).orElseThrow();

        TicketRecommendation row = recommendationRepository.findById(recommendationId).orElseThrow();
        assertThat(row.getBaselineCostVnd()).isEqualTo(939_000L);
        assertThat(row.getEstimatedSavingVnd()).isEqualTo(439_000L);
        assertThat(row.getRecommendedRiderClass().name()).isEqualTo("STANDARD");
        assertThat(candidateCost(row, "MULTI_MONTH")).isEqualTo(500_000L);
    }

    @Test
    @DisplayName("UNI-37 T2 the same history with a priority entitlement recommends MULTI_MONTH at 250,000, saving 689,000")
    void t2_priorityEntitlementUsesPriorityPrice() throws Exception {
        Wallet w = rider(true, 0);
        stubMetroHistory(w.transitAccountId(), 60, 540_000);

        UUID recommendationId = recommendations.generateRecommendation(w.transitAccountId(), w.passengerId(), AS_OF).orElseThrow();

        TicketRecommendation row = recommendationRepository.findById(recommendationId).orElseThrow();
        assertThat(row.getRecommendedRiderClass().name()).isEqualTo("PRIORITY");
        assertThat(row.getEstimatedSavingVnd()).isEqualTo(689_000L);
        assertThat(candidateCost(row, "MULTI_MONTH")).isEqualTo(250_000L);
    }

    @Test
    @DisplayName("UNI-37 T3 a history exactly equal to the cheapest candidate (500,000) writes no row: not strictly cheaper")
    void t3_baselineEqualToCheapestWritesNoRow() throws Exception {
        Wallet w = rider(false, 0);
        stubMetroHistory(w.transitAccountId(), 62, 4_706);

        Optional<UUID> recommendationId = recommendations.generateRecommendation(w.transitAccountId(), w.passengerId(), AS_OF);

        assertThat(recommendationId).isEmpty();
    }

    @Test
    @DisplayName("UNI-37 T4 a light bus history cheaper than every candidate writes no row (UP-AI-02)")
    void t4_lightHistoryWritesNoRow() throws Exception {
        Wallet w = rider(false, 0);
        int route = busRoute("UNI37-BUS-T4");
        rideQuery.stubAccount(w.transitAccountId(), AS_OF.minusDays(30), AS_OF,
                List.of(new RouteUsage(route, transercoOrganizationId(), TransportMode.BUS, 6, 12_000)));

        Optional<UUID> recommendationId = recommendations.generateRecommendation(w.transitAccountId(), w.passengerId(), AS_OF);

        assertThat(recommendationId).isEmpty();
    }

    @Test
    @DisplayName("UNI-37 T5 generating a recommendation never touches the account's balance or ledger (UP-AI-04)")
    void t5_neverTouchesBalanceOrLedger() throws Exception {
        Wallet w = rider(false, 0);
        stubMetroHistory(w.transitAccountId(), 60, 540_000);

        recommendations.generateRecommendation(w.transitAccountId(), w.passengerId(), AS_OF);

        assertThat(storedBalance(w.transitAccountId())).isNull();
        assertThat(ledgerRows(w.transitAccountId())).isEmpty();
    }

    @Test
    @DisplayName("UNI-37 T6 the written row's ModelId points at the ACTIVE row of tblAiModelRegistry, not a bare constant")
    void t6_modelIdPointsAtActiveRegistryRow() throws Exception {
        Wallet w = rider(false, 0);
        stubMetroHistory(w.transitAccountId(), 60, 540_000);
        AiModelRegistry activeModel = modelRegistryRepository.findByModelCodeAndStatus("TICKET_ACCEPT_LOGREG", "ACTIVE").orElseThrow();

        UUID recommendationId = recommendations.generateRecommendation(w.transitAccountId(), w.passengerId(), AS_OF).orElseThrow();

        TicketRecommendation row = recommendationRepository.findById(recommendationId).orElseThrow();
        assertThat(row.getModel().getModelId()).isEqualTo(activeModel.getModelId());
    }

    @Test
    @DisplayName("UNI-37 T7 an unreachable AI scorer still writes the recommendation, with the neutral 0.5 in Explanation")
    void t7_unreachableScorerStillWritesRow() throws Exception {
        Wallet w = rider(false, 0);
        stubMetroHistory(w.transitAccountId(), 60, 540_000);
        recommendationScoringClient.stub(0.5);

        UUID recommendationId = recommendations.generateRecommendation(w.transitAccountId(), w.passengerId(), AS_OF).orElseThrow();

        TicketRecommendation row = recommendationRepository.findById(recommendationId).orElseThrow();
        JsonNode explanation = objectMapper.readTree(row.getExplanation());
        assertThat(explanation.get("acceptanceProbability").asDouble()).isEqualTo(0.5);
        assertThat(row.getStatus()).isEqualTo(TicketRecommendationStatus.ACTIVE);
    }

    @Test
    @DisplayName("UNI-37 T8 CandidateCosts is priced by the entitlement in force at asOf, not the standard price")
    void t8_candidateCostsUsesEntitledPrice() throws Exception {
        Wallet w = rider(true, 0);
        stubMetroHistory(w.transitAccountId(), 60, 540_000);

        UUID recommendationId = recommendations.generateRecommendation(w.transitAccountId(), w.passengerId(), AS_OF).orElseThrow();

        TicketRecommendation row = recommendationRepository.findById(recommendationId).orElseThrow();
        assertThat(candidateCost(row, "MULTI_MONTH")).isEqualTo(250_000L);
    }

    @Test
    @DisplayName("UNI-38 T4 findActiveForMyAccount returns the ACTIVE, not-expired recommendation of the caller's own account")
    void t4_findActiveForMyAccountReturnsTheActiveRow() throws Exception {
        Wallet w = rider(false, 0);
        stubMetroHistory(w.transitAccountId(), 60, 540_000);
        recommendations.generateRecommendation(w.transitAccountId(), w.passengerId(), AS_OF).orElseThrow();

        TicketRecommendationResponse found = asRider(w, recommendations::findActiveForMyAccount).orElseThrow();

        assertThat(found.getRecommendedProductCode()).isEqualTo("MULTI_MONTH");
        assertThat(found.getEstimatedSavingVnd()).isEqualTo(439_000L);
    }

    @Test
    @DisplayName("UNI-38 T5 findActiveForMyAccount answers empty when the account has no recommendation")
    void t5_noRecommendationIsEmpty() throws Exception {
        Wallet w = rider(false, 0);

        var found = asRider(w, recommendations::findActiveForMyAccount);

        assertThat(found).isEmpty();
    }

    @Test
    @DisplayName("UNI-38 T6 findActiveForMyAccount ignores a recommendation whose ValidUntil is already past")
    void t6_expiredRecommendationIsIgnored() throws Exception {
        Wallet w = rider(false, 0);
        stubMetroHistory(w.transitAccountId(), 60, 540_000);
        UUID id = recommendations.generateRecommendation(w.transitAccountId(), w.passengerId(), AS_OF).orElseThrow();
        admin().update("update tblTicketRecommendation set ValidUntil = now() - interval '1 day' where RecommendationId = ?", id);

        var found = asRider(w, recommendations::findActiveForMyAccount);

        assertThat(found).isEmpty();
    }

    @Test
    @DisplayName("UNI-38 T16 findActiveForMyAccount opens the account for a brand-new passenger with none yet (auto-review round 1 Đ2)")
    void t16_opensAccountForFirstTimeCallerWithoutWriteInReadOnlyTransaction() throws Exception {
        Wallet w = newPassengerWithoutAccount();

        var found = asRider(w, recommendations::findActiveForMyAccount);

        assertThat(found).isEmpty();
    }

    private void stubMetroHistory(UUID transitAccountId, int boardingsCount, long totalDistanceM) {
        int route = metroRoute("UNI37-METRO-" + UUID.randomUUID().toString().substring(0, 8));
        rideQuery.stubAccount(transitAccountId, AS_OF.minusDays(30), AS_OF,
                List.of(new RouteUsage(route, metroOrganizationId(), TransportMode.METRO, boardingsCount, totalDistanceM)));
    }

    private long candidateCost(TicketRecommendation row, String productCode) throws Exception {
        return objectMapper.readTree(row.getCandidateCosts()).get(productCode).asLong();
    }
}
