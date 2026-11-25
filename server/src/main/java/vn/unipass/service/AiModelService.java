package vn.unipass.service;

import java.util.List;
import vn.unipass.dto.request.aimodel.SimulateDatasetRequest;
import vn.unipass.dto.request.aimodel.TrainModelRequest;
import vn.unipass.dto.request.aimodel.UpdateVersionRequest;
import vn.unipass.dto.response.aimodel.JourneyDatasetResponse;
import vn.unipass.dto.response.aimodel.JourneyDatasetRowsResponse;
import vn.unipass.dto.response.aimodel.JourneyModelCardResponse;

/** The "Mô hình AI" screen: datasets, training, versions and the model in service. Never reads or writes money. */
public interface AiModelService {

    /** The card of the version in service (SPECS 1.30, 1.43). */
    JourneyModelCardResponse getJourneyRankingCard();

    /** Every trained version, newest first (SPECS 1.41). */
    List<JourneyModelCardResponse> listVersions();

    /** Puts a version in service; choosing an older one goes back to it. Logs who did it (SPECS 1.41, 1.43, Q47). */
    JourneyModelCardResponse activateVersion(String versionId);

    /** Changes only the display name and the note of a version; logs who did it (SPECS 1.45). */
    JourneyModelCardResponse updateVersion(String versionId, UpdateVersionRequest request);

    /** Deletes a version that is not in service; logs who did it (SPECS 1.46). */
    void deleteVersion(String versionId);

    /** Trains the chosen algorithm on the chosen dataset into a new version; the version in service does not change (SPECS 1.40). */
    JourneyModelCardResponse trainModel(TrainModelRequest request);

    /** The datasets a model can be trained on (SPECS 1.36). */
    List<JourneyDatasetResponse> listDatasets();

    /** Deletes a dataset that is not the built-in one; logs who did it (SPECS 1.48). */
    void deleteDataset(String datasetId);

    /** One page of the rows of a dataset, so every row can be read (SPECS 1.37). */
    JourneyDatasetRowsResponse getDatasetRows(String datasetId, int page, int size);

    /** A new simulated dataset from the real candidates (SPECS 1.38). */
    JourneyDatasetResponse simulateDataset(SimulateDatasetRequest request);

    /** A new dataset from a CSV the administrator sends (SPECS 1.39, Q45). */
    JourneyDatasetResponse uploadDataset(String name, byte[] csv);
}
