package vn.unipass.service;

import java.util.List;
import vn.unipass.dto.response.guard.AiGuardModelResponse;
import vn.unipass.dto.response.guard.RetrainSuggestionResponse;

/**
 * Life of the AI Guard model versions in tblAiModelRegistry: train, retrain, promote and rollback. A new version always starts SHADOW; only a
 * different person with AI:MODEL_PROMOTE can make it ACTIVE, after the quality gates QG1 to QG6 (SPECS Q9, Q13 c, Q14 a, Q37 b, Q39 a).
 */
public interface AiGuardModelService {

    /** Every AI Guard version, newest first. */
    List<AiGuardModelResponse> listModels();

    /** One version with its metrics card. */
    AiGuardModelResponse getModel(int modelId);

    /** Trains a new version from scratch (TRAIN); it is SHADOW and trained by the caller. */
    AiGuardModelResponse train(String algorithm);

    /** Learns again from a parent version on the labels that exist now (RETRAIN); same algorithm and config as the parent. */
    AiGuardModelResponse retrain(int parentModelId);

    /** Makes a SHADOW version ACTIVE and the old ACTIVE one RETIRED, if the caller is not the trainer and every gate passes. */
    AiGuardModelResponse promote(int modelId);

    /** Puts a RETIRED version back as ACTIVE and retires the current ACTIVE one. */
    AiGuardModelResponse rollback(int modelId);

    /** Stage and percent of the training running now (stage IDLE and percent 0 when none). */
    java.util.Map<String, Object> trainProgress();

    /** The six quality gates for a version as the caller would face them now (a preview; nothing changes). */
    java.util.List<vn.unipass.dto.response.guard.GateCheckResponse> gates(int modelId);

    /** How many labelled cards exist: simulated normal, simulated fraud, and staff labels. */
    vn.unipass.dto.response.guard.DataSummaryResponse dataSummary();

    /** Whether at least M new staff labels were given since the last version was trained (a suggestion only). */
    RetrainSuggestionResponse retrainSuggestion();
}
