package vn.unipass.auth;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import vn.unipass.dto.request.aimodel.SimulateDatasetRequest;
import vn.unipass.dto.request.aimodel.TrainModelRequest;
import vn.unipass.dto.request.aimodel.UpdateVersionRequest;
import vn.unipass.dto.response.aimodel.JourneyDatasetResponse;
import vn.unipass.dto.response.aimodel.JourneyDatasetRowsResponse;
import vn.unipass.dto.response.aimodel.JourneyModelCardResponse;
import vn.unipass.service.AiModelClient;

/** An AI service stand-in for permission scenarios: it counts reads and writes and keeps what an upload carried. UNI-91 SPECS 1.43. */
class FakeAiModelClient implements AiModelClient {

    final AtomicInteger reads = new AtomicInteger();
    final AtomicInteger writes = new AtomicInteger();
    volatile byte[] lastUpload;
    volatile String lastUploadName;

    void reset() {
        reads.set(0);
        writes.set(0);
        lastUpload = null;
        lastUploadName = null;
    }

    static JourneyModelCardResponse card() {
        return new JourneyModelCardResponse("v001-logit", 1, "JOURNEY_RANK_MNL", "v1", "LOGIT", "builtin", "Tập gốc", "", "", "2026-11-23T00:00:00Z",
                "SIMULATED_ON_REAL_NETWORK", 792, 633, 159, Map.of(), true, null, true, Map.of(), Map.of(), Map.of(), -1.0, Map.of(), Map.of(), "", true);
    }

    static JourneyDatasetResponse dataset() {
        return new JourneyDatasetResponse("sim-1", "x", "SIMULATED", 200, 420, Map.of(), false, 42, "2026-11-23T00:00:00Z", "");
    }

    @Override
    public JourneyModelCardResponse fetchActiveCard() {
        reads.incrementAndGet();
        return card();
    }

    @Override
    public List<JourneyModelCardResponse> listVersions() {
        reads.incrementAndGet();
        return List.of(card());
    }

    @Override
    public JourneyModelCardResponse activateVersion(String versionId) {
        writes.incrementAndGet();
        return card();
    }

    @Override
    public JourneyModelCardResponse updateVersion(String versionId, UpdateVersionRequest request) {
        writes.incrementAndGet();
        return card();
    }

    @Override
    public void deleteVersion(String versionId) {
        writes.incrementAndGet();
    }

    @Override
    public JourneyModelCardResponse train(TrainModelRequest request) {
        writes.incrementAndGet();
        return card();
    }

    @Override
    public List<JourneyDatasetResponse> listDatasets() {
        reads.incrementAndGet();
        return List.of(dataset());
    }

    @Override
    public void deleteDataset(String datasetId) {
        writes.incrementAndGet();
    }

    @Override
    public JourneyDatasetRowsResponse getDatasetRows(String datasetId, int page, int size) {
        reads.incrementAndGet();
        return new JourneyDatasetRowsResponse(List.of(), page, size, 0);
    }

    @Override
    public JourneyDatasetResponse simulateDataset(SimulateDatasetRequest request) {
        writes.incrementAndGet();
        return dataset();
    }

    @Override
    public JourneyDatasetResponse uploadDataset(String name, byte[] csv) {
        writes.incrementAndGet();
        lastUpload = csv;
        lastUploadName = name;
        return dataset();
    }
}
