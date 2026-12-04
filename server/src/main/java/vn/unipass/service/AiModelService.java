package vn.unipass.service;

import java.time.LocalDate;
import java.util.List;
import vn.unipass.dto.request.aimodel.RenameDatasetRequest;
import vn.unipass.dto.request.aimodel.TrainModelRequest;
import vn.unipass.dto.request.aimodel.UpdateVersionRequest;
import vn.unipass.dto.response.aimodel.JourneyDatasetResponse;
import vn.unipass.dto.response.aimodel.JourneyDatasetRowsResponse;
import vn.unipass.dto.response.aimodel.JourneyModelCardResponse;
import vn.unipass.dto.response.aimodel.TrainingProgressResponse;

/**
 * The "Mô hình AI" screen: datasets, training, versions and the model in service. Datasets and versions live in the database; the
 * AI service only draws, parses and trains. Never reads or writes money. Source: .vibe/UNI-91 SPECS 1.53 to 1.59.
 */
public interface AiModelService {

    /** The card of the version in service: a trained one, or the base version of the AI image (SPECS 1.55). */
    JourneyModelCardResponse getJourneyRankingCard();

    /** Every version, newest first, with the base version of the image labelled built-in (SPECS 1.55, Q68). */
    List<JourneyModelCardResponse> listVersions();

    /** Puts a version in service; choosing the base version or an older one goes back to it. Logs who did it (SPECS 1.55, 1.59, Q47). */
    JourneyModelCardResponse activateVersion(String versionId);

    /** Changes only the display name and the note of a trained version; the base version is refused (SPECS 1.55, 1.47). */
    JourneyModelCardResponse updateVersion(String versionId, UpdateVersionRequest request);

    /** Deletes a trained version that is not in service; the base version is refused (SPECS 1.55). */
    void deleteVersion(String versionId);

    /** Trains LOGIT on the chosen dataset and date range into a new version; the version in service does not change (SPECS 1.54). */
    JourneyModelCardResponse trainModel(TrainModelRequest request);

    /** The step the latest training run is on, for the admin screen to show while it runs (SPECS 1.60). */
    TrainingProgressResponse getTrainingProgress();

    /** The datasets: the base set of the image, the real data, then the others newest first (SPECS 1.53). */
    List<JourneyDatasetResponse> listDatasets();

    /** Deletes a dataset that is neither the base set nor the real data; versions trained from it stay (SPECS 1.53). */
    void deleteDataset(String datasetId);

    /** Renames a dataset other than the base set and the real data (SPECS 1.47, Q81). */
    JourneyDatasetResponse renameDataset(String datasetId, RenameDatasetRequest request);

    /** Deletes one query (all its rows) from a dataset that is not the base set (SPECS 1.53). */
    void deleteQuery(String datasetId, String queryId);

    /** One page of the rows of a dataset inside an optional date range, Vietnam time, both end days inclusive (SPECS 1.53). */
    JourneyDatasetRowsResponse getDatasetRows(String datasetId, LocalDate fromDate, LocalDate toDate, String queryText, String entitlement, int page,
                                              int size);

    /** The dataset inside an optional date range as a CSV that can be uploaded again (SPECS 1.53). */
    String downloadDataset(String datasetId, LocalDate fromDate, LocalDate toDate);

    /** A new dataset from a CSV the administrator sends (SPECS 1.39, Q45). */
    JourneyDatasetResponse uploadDataset(String name, byte[] csv);
}
