package vn.unipass.service;

import java.util.List;
import vn.unipass.dto.request.aimodel.SimulateDatasetRequest;
import vn.unipass.dto.request.aimodel.TrainModelRequest;
import vn.unipass.dto.request.aimodel.UpdateVersionRequest;
import vn.unipass.dto.response.aimodel.JourneyDatasetResponse;
import vn.unipass.dto.response.aimodel.JourneyDatasetRowsResponse;
import vn.unipass.dto.response.aimodel.JourneyModelCardResponse;

/** Datasets, training and versions of the journey-ranking model on the AI service. Failures surface as AppException (SPECS 1.30 to 1.41). */
public interface AiModelClient {

    JourneyModelCardResponse fetchActiveCard();

    List<JourneyModelCardResponse> listVersions();

    JourneyModelCardResponse activateVersion(String versionId);

    JourneyModelCardResponse updateVersion(String versionId, UpdateVersionRequest request);

    void deleteVersion(String versionId);

    JourneyModelCardResponse train(TrainModelRequest request);

    List<JourneyDatasetResponse> listDatasets();

    void deleteDataset(String datasetId);

    JourneyDatasetRowsResponse getDatasetRows(String datasetId, int page, int size);

    JourneyDatasetResponse simulateDataset(SimulateDatasetRequest request);

    JourneyDatasetResponse uploadDataset(String name, byte[] csv);
}
