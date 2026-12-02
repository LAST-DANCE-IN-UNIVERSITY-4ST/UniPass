package vn.unipass.guard;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import vn.unipass.auth.AuthScenarioSupport;
import vn.unipass.dto.request.guard.GuardRowRequest;
import vn.unipass.dto.response.fraud.FraudAlertResponse;
import vn.unipass.dto.response.guard.AiGuardModelResponse;
import vn.unipass.dto.response.guard.GuardScoreRemoteResponse;
import vn.unipass.dto.response.guard.GuardScoreRemoteResponse.GuardScoreResult;
import vn.unipass.dto.response.guard.ScoringRunResponse;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.service.AiGuardModelService;
import vn.unipass.service.CurrentUserService;
import vn.unipass.service.FraudAlertReviewService;
import vn.unipass.service.GuardScoringClient;
import vn.unipass.service.GuardScoringService;
import vn.unipass.service.GuardSimulationService;

/**
 * UNI-97 TEST.md T1, T5, T7 to T9: the batch run with a fake AI service (threshold from the review capacity, at most k alerts, nothing
 * written to a money table) and the staff decisions on an alert (moves, labels, final states). k is set to 5 for this class so the cap
 * shows with 72 simulated cards; the formula is tau = 1 - k / N (SPECS Q9, Q27 b).
 */
@TestPropertySource(properties = {"unipass.guard.sim-normal-cards=60", "unipass.guard.sim-fraud-cards=12", "unipass.guard.alerts-per-run=5"})
class GuardScoringScenarioTest extends AuthScenarioSupport {

    private static final java.util.concurrent.atomic.AtomicInteger VERSION = new java.util.concurrent.atomic.AtomicInteger(5000);

    @Autowired
    GuardSimulationService simulationService;

    @Autowired
    AiGuardModelService modelService;

    @Autowired
    GuardScoringService scoringService;

    @Autowired
    FraudAlertReviewService reviewService;

    @MockitoBean
    GuardScoringClient scoringClient;

    @MockitoBean
    CurrentUserService currentUserService;

    private UUID reviewer;

    private UUID accountOf(String localPart) {
        return admin().queryForObject("select UserAccountId from tblUserAccount where LoginIdentifier = ?", UUID.class, seedEmail(localPart));
    }

    @BeforeEach
    void setUp() {
        UUID trainer = accountOf("fmc.ai-trainer");
        UUID approver = accountOf("fmc.ai-approver");
        reviewer = trainer;
        when(currentUserService.currentUserId()).thenReturn(trainer);
        simulationService.generate();
        admin().update("update tblAiModelRegistry set Status = 'RETIRED', RetiredAt = now() where ModelCode = 'FRAUD_GUARD' and Status <> 'RETIRED'");
        when(scoringClient.train(eq("ISOLATION_FOREST"), any(), any(), anyLong())).thenReturn(Map.of(
                "versionId", "gv-sc-" + VERSION.incrementAndGet(), "algorithm", "ISOLATION_FOREST", "scoreType", "PERCENTILE",
                "artifactSha256", "b".repeat(64),
                "metrics", Map.of("tauStar", 0.5, "f2", 0.7, "recall", 0.8, "precisionAtK", 0.65)));
        AiGuardModelResponse model = modelService.train("ISOLATION_FOREST");
        when(currentUserService.currentUserId()).thenReturn(approver);
        modelService.promote(model.getModelId());
        // The fake AI service gives the first 30 cards a very high score and every other card a low one.
        when(scoringClient.score(any(), any(), any())).thenAnswer(call -> {
            List<GuardRowRequest> rows = call.getArgument(2);
            List<GuardScoreResult> results = new ArrayList<>();
            for (int i = 0; i < rows.size(); i++) {
                results.add(new GuardScoreResult(rows.get(i).key(), i < 30 ? 0.9995 : 0.10, null, List.of()));
            }
            return new GuardScoreRemoteResponse("v", "ISOLATION_FOREST", "PERCENTILE", results);
        });
        when(currentUserService.currentUserId()).thenReturn(trainer);
    }

    private long count(String sql) {
        Long value = admin().queryForObject(sql, Long.class);
        return value == null ? 0 : value;
    }

    @Test
    @DisplayName("Cap of alerts, scenario scale of T5 (k = 20 in the spec): with 30 cards above the threshold only k = 5 alerts are raised, and no money table gets a new row (UP-AI-04)")
    void t5AtMostKAlertsAndNoMoneyRow() {
        long alertsBefore = count("select count(*) from tblFraudAlert");
        long ledgerBefore = count("select count(*) from tblLedgerEntry");
        long walletsBefore = count("select coalesce(sum(BalanceVnd), 0) from tblAccountBalance");

        ScoringRunResponse run = scoringService.run();

        assertThat(run.alertsRaised()).isEqualTo(5);
        assertThat(count("select count(*) from tblFraudAlert") - alertsBefore).isEqualTo(5);
        assertThat(count("select count(*) from tblLedgerEntry")).isEqualTo(ledgerBefore);
        assertThat(count("select coalesce(sum(BalanceVnd), 0) from tblAccountBalance")).isEqualTo(walletsBefore);
    }

    @Test
    @DisplayName("Threshold of a run, scenario scale of T1 (the 0.9935 case is U5): a PERCENTILE model run is 1 - k / N with k = 5 and N the number of scored cards (a PROBABILITY model uses its stored threshold)")
    void t1ThresholdFollowsTheReviewCapacity() {
        ScoringRunResponse run = scoringService.run();

        BigDecimal expected = BigDecimal.ONE.subtract(BigDecimal.valueOf(5).divide(BigDecimal.valueOf(run.scoredCards()), 12, java.math.RoundingMode.HALF_UP));
        assertThat(run.threshold()).isEqualByComparingTo(expected.setScale(6, java.math.RoundingMode.HALF_UP));
    }

    private FraudAlertResponse firstNewAlert() {
        scoringService.run();
        UUID id = admin().queryForObject("select FraudAlertId from tblFraudAlert where Status = 'NEW' order by CreatedAt desc limit 1", UUID.class);
        return FraudAlertResponseStub.of(id);
    }

    @Test
    @DisplayName("T7 NEW to CONFIRMED stamps the reviewer, keeps ResolutionAction NONE and makes a label 1; a final alert cannot move again (Q41 a)")
    void t7ConfirmMakesLabelAndIsFinal() {
        UUID id = firstNewAlert().getFraudAlertId();
        long labelsBefore = count("select count(*) from tblAiLabel where LabelSource = 'ALERT_REVIEW' and Label = 1");

        FraudAlertResponse response = reviewService.review(id, "CONFIRMED");

        assertThat(response.getStatus()).isEqualTo("CONFIRMED");
        assertThat(response.getReviewedBy()).isEqualTo(reviewer);
        assertThat(response.getResolutionAction()).isEqualTo("NONE");
        assertThat(count("select count(*) from tblAiLabel where LabelSource = 'ALERT_REVIEW' and Label = 1")).isEqualTo(labelsBefore + 1);
        assertThatThrownBy(() -> reviewService.review(id, "DISMISSED"))
                .isInstanceOf(AppException.class)
                .extracting(e -> ((AppException) e).getErrorCode()).isEqualTo(ErrorCode.FRAUD_ALERT_STATUS_INVALID);
    }

    @Test
    @DisplayName("T8 FALSE_POSITIVE makes a label 0; DISMISSED makes no label")
    void t8FalsePositiveLabelsAndDismissDoesNot() {
        scoringService.run();
        List<UUID> ids = admin().queryForList("select FraudAlertId from tblFraudAlert where Status = 'NEW' order by CreatedAt desc limit 2", UUID.class);
        long zeroBefore = count("select count(*) from tblAiLabel where LabelSource = 'ALERT_REVIEW' and Label = 0");

        reviewService.review(ids.get(0), "FALSE_POSITIVE");
        assertThat(count("select count(*) from tblAiLabel where LabelSource = 'ALERT_REVIEW' and Label = 0")).isEqualTo(zeroBefore + 1);
        reviewService.review(ids.get(1), "DISMISSED");
        assertThat(count("select count(*) from tblAiLabel where LabelSource = 'ALERT_REVIEW' and Label = 0")).isEqualTo(zeroBefore + 1);
    }

    @Test
    @DisplayName("T9 batch dismiss turns all NEW alerts into DISMISSED and makes no label")
    void t9BatchDismiss() {
        scoringService.run();
        List<UUID> ids = admin().queryForList("select FraudAlertId from tblFraudAlert where Status = 'NEW' order by CreatedAt desc limit 3", UUID.class);
        long labelsBefore = count("select count(*) from tblAiLabel where LabelSource = 'ALERT_REVIEW'");

        List<FraudAlertResponse> out = reviewService.dismissBatch(ids);

        assertThat(out).hasSize(3).allSatisfy(a -> assertThat(a.getStatus()).isEqualTo("DISMISSED"));
        assertThat(count("select count(*) from tblAiLabel where LabelSource = 'ALERT_REVIEW'")).isEqualTo(labelsBefore);
    }

    /** A holder that returns only the id of an alert read from the database. */
    private static final class FraudAlertResponseStub {
        static FraudAlertResponse of(UUID id) {
            FraudAlertResponse response = new FraudAlertResponse();
            response.setFraudAlertId(id);
            return response;
        }
    }
}
