package vn.unipass.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.unipass.constant.ResponseMessage;
import vn.unipass.domain.guard.GuardMode;
import vn.unipass.dto.request.guard.LabelRandomSampleRequest;
import vn.unipass.dto.request.guard.TrainGuardModelRequest;
import vn.unipass.dto.response.ApiResponse;
import vn.unipass.dto.response.guard.AiGuardModelResponse;
import vn.unipass.dto.response.guard.RandomSampleResponse;
import vn.unipass.dto.response.guard.RetrainSuggestionResponse;
import vn.unipass.dto.response.guard.ScoringRunResponse;
import vn.unipass.dto.response.guard.SimulationResponse;
import vn.unipass.service.AiGuardModelService;
import vn.unipass.service.AiLabelService;
import vn.unipass.service.CurrentUserService;
import vn.unipass.service.GuardScoringService;
import vn.unipass.service.GuardSimulationService;

@Tag(name = "AiGuard", description = "UniPass Guard (UNI-97): batch scoring, simulated data, labels and the life of the model versions "
        + "(train, retrain, promote, rollback). Staff only. The Guard raises alerts only; it never touches money or blocks a card.")
@RestController
@RequestMapping("/ai-guard")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class AiGuardController {

    AiGuardModelService aiGuardModelService;
    GuardScoringService guardScoringService;
    GuardSimulationService guardSimulationService;
    AiLabelService aiLabelService;
    CurrentUserService currentUserService;

    @Operation(summary = "Score now",
            description = "Scores the cards active in the last 24 hours once per mode (BUS, METRO) with that mode's ACTIVE model, raises up to k alerts per mode, "
                    + "picks random cards for labelling, then runs the cross-mode and card rules. Returns one result per part. Requires AI:MODEL_TRAIN. Never changes a ride, a wallet or the ledger.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller lacks AI:MODEL_TRAIN."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "AI_GUARD_NO_ACTIVE_MODEL: promote a version first."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "503", description = "AI_SCORER_UNAVAILABLE: the AI service is down.")})
    @PreAuthorize("hasAuthority('AI:MODEL_TRAIN')")
    @PostMapping("/scoring-runs")
    public ApiResponse<java.util.List<ScoringRunResponse>> scoreNow() {
        return ApiResponse.success(ResponseMessage.AI_GUARD_SCORING_RUN_SUCCESS, guardScoringService.run());
    }

    @Operation(summary = "Create simulated data",
            description = "Creates the simulated cards of the demo for each mode, BUS and METRO, on that mode's own stops (counts per mode and seed from the environment); a mode that already has them is left alone. Requires AI:MODEL_TRAIN.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller lacks AI:MODEL_TRAIN."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "AI_GUARD_NO_NETWORK: there is no seeded network.")})
    @PreAuthorize("hasAuthority('AI:MODEL_TRAIN')")
    @PostMapping("/simulation")
    public ApiResponse<List<SimulationResponse>> simulate() {
        return ApiResponse.success(ResponseMessage.AI_GUARD_SIMULATION_SUCCESS, guardSimulationService.generate());
    }

    @Operation(summary = "Random samples to label", description = "Random cards below the threshold that wait for a staff label. Requires AI:FRAUD_REVIEW.")
    @ApiResponses(@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller lacks AI:FRAUD_REVIEW."))
    @PreAuthorize("hasAuthority('AI:FRAUD_REVIEW')")
    @GetMapping("/random-samples")
    public ApiResponse<List<RandomSampleResponse>> samples(
            @io.swagger.v3.oas.annotations.Parameter(description = "BUS or METRO; both when omitted.") @RequestParam(required = false) String mode) {
        return ApiResponse.success(ResponseMessage.AI_GUARD_SAMPLE_LIST_SUCCESS,
                aiLabelService.listPendingSamples(mode == null || mode.isBlank() ? null : GuardMode.parse(mode)));
    }

    @Operation(summary = "Label a random sample", description = "Sets 1 (fraud) or 0 (normal) on one pending sample. Requires AI:FRAUD_REVIEW.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller lacks AI:FRAUD_REVIEW."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "AI_LABEL_NOT_FOUND: no such pending sample.")})
    @PreAuthorize("hasAuthority('AI:FRAUD_REVIEW')")
    @PutMapping("/random-samples/{labelId}")
    public ApiResponse<Void> labelSample(@PathVariable long labelId, @Valid @RequestBody LabelRandomSampleRequest request) {
        aiLabelService.labelSample(labelId, request.getLabel(), currentUserService.currentUserId());
        return ApiResponse.success(ResponseMessage.AI_GUARD_SAMPLE_LABELED, null);
    }

    @Operation(summary = "List AI Guard versions", description = "Every version of one mode (or of both), newest first, with status, trainer, approver and metrics. Requires AI:READ.")
    @ApiResponses(@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller lacks AI:READ."))
    @PreAuthorize("hasAuthority('AI:READ')")
    @GetMapping("/models")
    public ApiResponse<List<AiGuardModelResponse>> models(
            @io.swagger.v3.oas.annotations.Parameter(description = "BUS or METRO; every version, old FRAUD_GUARD included, when omitted.")
            @RequestParam(required = false) String mode) {
        return ApiResponse.success(ResponseMessage.AI_GUARD_MODEL_LIST_SUCCESS,
                aiGuardModelService.listModels(mode == null || mode.isBlank() ? null : GuardMode.parse(mode)));
    }

    @Operation(summary = "One AI Guard version", description = "The version with its metrics card. Requires AI:READ.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller lacks AI:READ."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "AI_MODEL_NOT_FOUND.")})
    @PreAuthorize("hasAuthority('AI:READ')")
    @GetMapping("/models/{modelId}")
    public ApiResponse<AiGuardModelResponse> model(@PathVariable int modelId) {
        return ApiResponse.success(ResponseMessage.AI_GUARD_MODEL_DETAIL_SUCCESS, aiGuardModelService.getModel(modelId));
    }

    @Operation(summary = "Progress of the running training", description = "Stage code and percent of the Train or Retrain that is running now; IDLE when none. Requires AI:READ.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller lacks AI:READ."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "503", description = "AI_SCORER_UNAVAILABLE: the AI service is down.")})
    @PreAuthorize("hasAuthority('AI:READ')")
    @GetMapping("/models/train-progress")
    public ApiResponse<java.util.Map<String, Object>> trainProgress() {
        return ApiResponse.success(ResponseMessage.AI_GUARD_MODEL_DETAIL_SUCCESS, aiGuardModelService.trainProgress());
    }

    @Operation(summary = "Quality gates of a version", description = "The six gates QG1 to QG6 as the caller would face them now. A preview only. Requires AI:READ.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller lacks AI:READ."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "AI_MODEL_NOT_FOUND.")})
    @PreAuthorize("hasAuthority('AI:READ')")
    @GetMapping("/models/{modelId}/gates")
    public ApiResponse<List<vn.unipass.dto.response.guard.GateCheckResponse>> gates(@PathVariable int modelId) {
        return ApiResponse.success(ResponseMessage.AI_GUARD_MODEL_DETAIL_SUCCESS, aiGuardModelService.gates(modelId));
    }

    @Operation(summary = "Labelled cards available", description = "Simulated normal and fraud cards and staff labels. Requires AI:READ.")
    @ApiResponses(@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller lacks AI:READ."))
    @PreAuthorize("hasAuthority('AI:READ')")
    @GetMapping("/data-summary")
    public ApiResponse<vn.unipass.dto.response.guard.DataSummaryResponse> dataSummary(
            @io.swagger.v3.oas.annotations.Parameter(description = "BUS or METRO.") @RequestParam String mode) {
        return ApiResponse.success(ResponseMessage.AI_GUARD_MODEL_DETAIL_SUCCESS, aiGuardModelService.dataSummary(GuardMode.parse(mode)));
    }

    @Operation(summary = "Whether a Retrain is suggested", description = "True when enough new staff labels exist since the last version. A suggestion only. Requires AI:READ.")
    @ApiResponses(@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller lacks AI:READ."))
    @PreAuthorize("hasAuthority('AI:READ')")
    @GetMapping("/retrain-suggestion")
    public ApiResponse<RetrainSuggestionResponse> retrainSuggestion(
            @io.swagger.v3.oas.annotations.Parameter(description = "BUS or METRO.") @RequestParam String mode) {
        return ApiResponse.success(ResponseMessage.AI_GUARD_MODEL_DETAIL_SUCCESS, aiGuardModelService.retrainSuggestion(GuardMode.parse(mode)));
    }

    @Operation(summary = "Train a version",
            description = "Trains a new version of one mode (BUS or METRO) with the chosen algorithm, on that mode's labels. It is saved as SHADOW and records the caller as the trainer. Requires AI:MODEL_TRAIN.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller lacks AI:MODEL_TRAIN."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "422", description = "AI_GUARD_NO_TRAINING_DATA: not enough labelled cards."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "503", description = "AI_SCORER_UNAVAILABLE: the AI service is down.")})
    @PreAuthorize("hasAuthority('AI:MODEL_TRAIN')")
    @PostMapping("/models/train")
    public ApiResponse<AiGuardModelResponse> train(@Valid @RequestBody TrainGuardModelRequest request) {
        return ApiResponse.success(ResponseMessage.AI_GUARD_MODEL_TRAINED, aiGuardModelService.train(GuardMode.parse(request.getMode()), request.getAlgorithm()));
    }

    @Operation(summary = "Retrain a version",
            description = "Learns again with the algorithm and config of the parent version on the labels that exist now. Saved as SHADOW. Requires AI:MODEL_TRAIN.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller lacks AI:MODEL_TRAIN."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "AI_MODEL_NOT_FOUND: no such parent version."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "422", description = "AI_GUARD_NO_TRAINING_DATA or AI_MODEL_ARTIFACT_MISMATCH.")})
    @PreAuthorize("hasAuthority('AI:MODEL_TRAIN')")
    @PostMapping("/models/{modelId}/retrain")
    public ApiResponse<AiGuardModelResponse> retrain(@PathVariable int modelId) {
        return ApiResponse.success(ResponseMessage.AI_GUARD_MODEL_RETRAINED, aiGuardModelService.retrain(modelId));
    }

    @Operation(summary = "Promote a version",
            description = "Makes a SHADOW version ACTIVE and retires the old ACTIVE one. The caller must not be the trainer and every quality gate "
                    + "QG1 to QG6 must pass. Requires AI:MODEL_PROMOTE.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "AI_MODEL_SAME_PERSON: the caller trained this version, or lacks AI:MODEL_PROMOTE."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "AI_MODEL_NOT_FOUND."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "422", description = "AI_MODEL_NOT_SHADOW, or AI_MODEL_GATE_FAILED with the failed gates in data.")})
    @PreAuthorize("hasAuthority('AI:MODEL_PROMOTE')")
    @PostMapping("/models/{modelId}/promote")
    public ApiResponse<AiGuardModelResponse> promote(@PathVariable int modelId) {
        return ApiResponse.success(ResponseMessage.AI_GUARD_MODEL_PROMOTED, aiGuardModelService.promote(modelId));
    }

    @Operation(summary = "Roll back to a retired version", description = "Puts a RETIRED version back as ACTIVE and retires the current ACTIVE one. Requires AI:MODEL_PROMOTE.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller lacks AI:MODEL_PROMOTE."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "AI_MODEL_NOT_FOUND."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "422", description = "AI_MODEL_NOT_RETIRED.")})
    @PreAuthorize("hasAuthority('AI:MODEL_PROMOTE')")
    @PostMapping("/models/{modelId}/rollback")
    public ApiResponse<AiGuardModelResponse> rollback(@PathVariable int modelId) {
        return ApiResponse.success(ResponseMessage.AI_GUARD_MODEL_ROLLED_BACK, aiGuardModelService.rollback(modelId));
    }
}
