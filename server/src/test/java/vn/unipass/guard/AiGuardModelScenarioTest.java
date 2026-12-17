package vn.unipass.guard;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import vn.unipass.auth.AuthScenarioSupport;
import vn.unipass.domain.guard.GuardMode;
import vn.unipass.dto.request.guard.GuardRowRequest;
import vn.unipass.dto.response.guard.AiGuardModelResponse;
import vn.unipass.dto.response.guard.GateCheckResponse;
import vn.unipass.dto.response.guard.SimulationResponse;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.service.AiGuardModelService;
import vn.unipass.service.CurrentUserService;
import vn.unipass.service.GuardScoringClient;
import vn.unipass.service.GuardSimulationService;

/**
 * UNI-97 TEST.md T11 to T17 and T22: the simulated data, Train, the six gates, Promote by a different person, Rollback.
 * The AI service is replaced by a fake that returns a canned model card; the numbers on the card are the spec's gate numbers
 * (Recall 0.80 passes and 0.79 fails, SPECS Q9). The caller is switched between the seeded trainer and approver accounts.
 */
@TestPropertySource(properties = {"unipass.guard.sim-normal-cards=60", "unipass.guard.sim-fraud-cards=12"})
class AiGuardModelScenarioTest extends AuthScenarioSupport {

    private static final AtomicInteger VERSION = new AtomicInteger(1000);

    @Autowired
    AiGuardModelService modelService;

    @Autowired
    GuardSimulationService simulationService;

    @MockitoBean
    GuardScoringClient scoringClient;

    @MockitoBean
    CurrentUserService currentUserService;

    private UUID trainer;
    private UUID approver;

    private UUID accountOf(String localPart) {
        return admin().queryForObject("select UserAccountId from tblUserAccount where LoginIdentifier = ?", UUID.class, seedEmail(localPart));
    }

    /** A card the fake AI service returns: a probability model with the given Recall; the other numbers sit above the gates. */
    private Map<String, Object> card(double recall) {
        String versionId = "gv-test-" + VERSION.incrementAndGet();
        return Map.of(
                "versionId", versionId,
                "algorithm", "RANDOM_FOREST",
                "scoreType", "PROBABILITY",
                "artifactSha256", "a".repeat(64),
                "metrics", Map.of("tauStar", 0.5, "f2", 0.70, "recall", recall, "precisionAtK", 0.65, "tp", 8, "fp", 2, "fn", 2, "tn", 90));
    }

    @BeforeEach
    void setUp() {
        trainer = accountOf("fmc.ai-trainer");
        approver = accountOf("fmc.ai-approver");
        when(currentUserService.currentUserId()).thenReturn(trainer);
        simulationService.generate();
    }

    private AiGuardModelResponse trainWithRecall(double recall) {
        when(currentUserService.currentUserId()).thenReturn(trainer);
        when(scoringClient.train(eq("RANDOM_FOREST"), any(), any(), anyLong())).thenReturn(card(recall));
        return modelService.train(GuardMode.BUS, "RANDOM_FOREST");
    }

    @Test
    @DisplayName("Simulation is idempotent, part of T22 (scaled down): 60 normal and 12 fraud cards, the second call creates nothing (config 60 and 12 replace the .env values for this test)")
    void t22SimulationIsIdempotent() {
        List<SimulationResponse> again = simulationService.generate();

        assertThat(again).hasSize(2).allSatisfy(r -> assertThat(r.alreadyExisted()).isTrue());
        assertThat(admin().queryForObject("select count(*) from tblAiLabel where LabelSource = 'SIMULATED' and Label = 1 and ModeId = 1", Integer.class)).isEqualTo(12);
        assertThat(admin().queryForObject("select count(*) from tblAiLabel where LabelSource = 'SIMULATED' and Label = 0 and ModeId = 1", Integer.class)).isEqualTo(60);
    }

    @Test
    @DisplayName("T11 Train: the new version is SHADOW, TRAIN, trained by the caller; one row per card goes to the AI service (no card twice)")
    void t11TrainCreatesShadowVersion() {
        AiGuardModelResponse model = trainWithRecall(0.80);

        assertThat(model.getStatus()).isEqualTo("SHADOW");
        assertThat(model.getTrainType()).isEqualTo("TRAIN");
        assertThat(model.getTrainedBy()).isEqualTo(trainer);
        ArgumentCaptor<List<GuardRowRequest>> rows = ArgumentCaptor.forClass(List.class);
        Mockito.verify(scoringClient, Mockito.atLeastOnce()).train(eq("RANDOM_FOREST"), rows.capture(), any(), anyLong());
        List<GuardRowRequest> sent = rows.getValue();
        assertThat(sent).hasSize(72);
        assertThat(new HashSet<>(sent.stream().map(GuardRowRequest::key).toList())).hasSize(72);
    }

    @Test
    @DisplayName("T13 the person who trained cannot promote their own version (QG6)")
    void t13SamePersonCannotPromote() {
        AiGuardModelResponse model = trainWithRecall(0.80);

        assertThatThrownBy(() -> modelService.promote(model.getModelId()))
                .isInstanceOf(AppException.class)
                .extracting(e -> ((AppException) e).getErrorCode()).isEqualTo(ErrorCode.AI_MODEL_SAME_PERSON);
        assertThat(modelService.getModel(model.getModelId()).getStatus()).isEqualTo("SHADOW");
    }

    @Test
    @DisplayName("T14 a different approver promotes a version that passes the gates; the first version skips QG1 and the shadow days (D17)")
    void t14ApproverPromotesFirstVersion() {
        retireEverything();
        AiGuardModelResponse model = trainWithRecall(0.80);
        when(currentUserService.currentUserId()).thenReturn(approver);

        AiGuardModelResponse promoted = modelService.promote(model.getModelId());

        assertThat(promoted.getStatus()).isEqualTo("ACTIVE");
        assertThat(promoted.getApprovedBy()).isEqualTo(approver);
        assertThat(admin().queryForObject("select count(*) from tblAiModelRegistry where ModelCode = ? and Status = 'ACTIVE'", Integer.class, promoted.getModelCode()))
                .isEqualTo(1);
    }

    @Test
    @DisplayName("T15 Recall 0.79 is below the 0.80 gate: 422 and the version stays SHADOW")
    void t15LowRecallFailsTheGate() {
        retireEverything();
        AiGuardModelResponse model = trainWithRecall(0.79);
        when(currentUserService.currentUserId()).thenReturn(approver);

        assertThatThrownBy(() -> modelService.promote(model.getModelId()))
                .isInstanceOf(AppException.class)
                .extracting(e -> ((AppException) e).getErrorCode()).isEqualTo(ErrorCode.AI_MODEL_GATE_FAILED);
        assertThat(modelService.getModel(model.getModelId()).getStatus()).isEqualTo("SHADOW");
        List<GateCheckResponse> gates = modelService.gates(model.getModelId());
        assertThat(gates).hasSize(6);
        assertThat(gates).filteredOn(g -> !g.passed()).extracting(GateCheckResponse::code).containsExactly("QG2");
    }

    @Test
    @DisplayName("T17 Rollback: the old ACTIVE becomes RETIRED, and a RETIRED version made ACTIVE again leaves one ACTIVE only")
    void t17RollbackKeepsOneActive() {
        retireEverything();
        AiGuardModelResponse first = trainWithRecall(0.80);
        when(currentUserService.currentUserId()).thenReturn(approver);
        modelService.promote(first.getModelId());
        // A second version needs 3 shadow days beside the active one (QG5); the fixture writes the days it would have scored.
        AiGuardModelResponse second = trainWithRecall(0.85);
        giveShadowDays(second.getModelId(), 3);
        when(currentUserService.currentUserId()).thenReturn(approver);
        modelService.promote(second.getModelId());

        assertThat(modelService.getModel(first.getModelId()).getStatus()).isEqualTo("RETIRED");
        modelService.rollback(first.getModelId());

        assertThat(modelService.getModel(first.getModelId()).getStatus()).isEqualTo("ACTIVE");
        assertThat(modelService.getModel(second.getModelId()).getStatus()).isEqualTo("RETIRED");
        assertThat(admin().queryForObject("select count(*) from tblAiModelRegistry where ModelCode = ? and Status = 'ACTIVE'", Integer.class, first.getModelCode()))
                .isEqualTo(1);
    }

    // Starts each test with no ACTIVE or SHADOW Guard version, so "first version" rules apply.
    private void retireEverything() {
        admin().update("update tblAiModelRegistry set Status = 'RETIRED', RetiredAt = now() where ModelCode like 'FRAUD_GUARD%' and Status <> 'RETIRED'");
    }

    private void giveShadowDays(int modelId, int days) {
        for (int i = 0; i < days; i++) {
            admin().update("insert into tblAiFeatureSnapshot (BusinessDate, SubjectType, SubjectId, FeatureVector, ModelId, CreatedBy, UpdatedBy) "
                    + "values (current_date - ?, 'FARE_MEDIUM', ?, '{}'::jsonb, ?, ?, ?)", i, "card-" + i, modelId, approver, approver);
        }
    }
}
