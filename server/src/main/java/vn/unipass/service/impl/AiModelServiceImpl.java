package vn.unipass.service.impl;

import java.util.List;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import vn.unipass.dto.request.aimodel.SimulateDatasetRequest;
import vn.unipass.dto.request.aimodel.TrainModelRequest;
import vn.unipass.dto.request.aimodel.UpdateVersionRequest;
import vn.unipass.dto.response.aimodel.JourneyDatasetResponse;
import vn.unipass.dto.response.aimodel.JourneyDatasetRowsResponse;
import vn.unipass.dto.response.aimodel.JourneyModelCardResponse;
import vn.unipass.service.AiModelClient;
import vn.unipass.service.AiModelService;
import vn.unipass.service.SystemLogService;

/** Datasets, training and versions of the journey-ranking model for the admin screen. Source: .vibe/UNI-91 SPECS 1.30 to 1.43. */
@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class AiModelServiceImpl implements AiModelService {

    AiModelClient aiModelClient;
    SystemLogService systemLogService;

    // Returns the card of the version now in service. Source: SPECS 1.30.
    @Override
    public JourneyModelCardResponse getJourneyRankingCard() {
        log.info("[AiModelService.getJourneyRankingCard] reading the card of the version in service");
        return aiModelClient.fetchActiveCard();
    }

    // Lists every trained version. Source: SPECS 1.41.
    @Override
    public List<JourneyModelCardResponse> listVersions() {
        log.info("[AiModelService.listVersions] listing versions");
        return aiModelClient.listVersions();
    }

    // Puts a version in service and writes who did it to the business log. Source: SPECS 1.41, 1.43, Q47.
    @Override
    public JourneyModelCardResponse activateVersion(String versionId) {
        log.info("[AiModelService.activateVersion] version={}", versionId);
        JourneyModelCardResponse card = aiModelClient.activateVersion(versionId);
        systemLogService.log("AiModelService", "activateVersion", "INFO",
                "put " + card.versionId() + " (" + card.algorithm() + ", dataset " + card.datasetId() + ") in service");
        return card;
    }

    // Changes the display name and note of a version and writes who did it to the business log. Source: SPECS 1.45, 1.43.
    @Override
    public JourneyModelCardResponse updateVersion(String versionId, UpdateVersionRequest request) {
        log.info("[AiModelService.updateVersion] version={}", versionId);
        JourneyModelCardResponse card = aiModelClient.updateVersion(versionId, request);
        systemLogService.log("AiModelService", "updateVersion", "INFO", "renamed or annotated " + card.versionId());
        return card;
    }

    // Deletes a version that is not in service and writes who did it to the business log. Source: SPECS 1.46, 1.43.
    @Override
    public void deleteVersion(String versionId) {
        log.info("[AiModelService.deleteVersion] version={}", versionId);
        aiModelClient.deleteVersion(versionId);
        systemLogService.log("AiModelService", "deleteVersion", "INFO", "deleted " + versionId);
    }

    // Trains into a new version and writes who asked to the business log. Source: SPECS 1.40, 1.43.
    @Override
    public JourneyModelCardResponse trainModel(TrainModelRequest request) {
        log.info("[AiModelService.trainModel] algorithm={}, dataset={}", request.algorithm(), request.datasetId());
        JourneyModelCardResponse card = aiModelClient.train(request);
        systemLogService.log("AiModelService", "trainModel", "INFO",
                "trained " + card.versionId() + " (" + card.algorithm() + ") on dataset " + card.datasetId() + ", "
                        + card.nQueries() + " queries, in service: " + card.active());
        return card;
    }

    // Lists the datasets. Source: SPECS 1.36.
    @Override
    public List<JourneyDatasetResponse> listDatasets() {
        log.info("[AiModelService.listDatasets] listing datasets");
        return aiModelClient.listDatasets();
    }

    // Deletes a dataset and writes who did it to the business log. Source: SPECS 1.48, 1.43.
    @Override
    public void deleteDataset(String datasetId) {
        log.info("[AiModelService.deleteDataset] dataset={}", datasetId);
        aiModelClient.deleteDataset(datasetId);
        systemLogService.log("AiModelService", "deleteDataset", "INFO", "deleted dataset " + datasetId);
    }

    // Reads one page of the rows of a dataset. Source: SPECS 1.37.
    @Override
    public JourneyDatasetRowsResponse getDatasetRows(String datasetId, int page, int size) {
        log.info("[AiModelService.getDatasetRows] dataset={}, page={}, size={}", datasetId, page, size);
        return aiModelClient.getDatasetRows(datasetId, page, size);
    }

    // Creates a simulated dataset and writes who asked to the business log. Source: SPECS 1.38, 1.43.
    @Override
    public JourneyDatasetResponse simulateDataset(SimulateDatasetRequest request) {
        log.info("[AiModelService.simulateDataset] queries={}", request.nQueries());
        JourneyDatasetResponse card = aiModelClient.simulateDataset(request);
        systemLogService.log("AiModelService", "simulateDataset", "INFO",
                "created simulated dataset " + card.datasetId() + " with " + card.nQueries() + " queries");
        return card;
    }

    // Creates a dataset from an uploaded CSV and writes who sent it to the business log. Source: SPECS 1.39, 1.43, Q45.
    @Override
    public JourneyDatasetResponse uploadDataset(String name, byte[] csv) {
        log.info("[AiModelService.uploadDataset] bytes={}", csv.length);
        JourneyDatasetResponse card = aiModelClient.uploadDataset(name, csv);
        systemLogService.log("AiModelService", "uploadDataset", "INFO",
                "uploaded dataset " + card.datasetId() + " with " + card.nQueries() + " queries, " + csv.length + " bytes");
        return card;
    }
}
