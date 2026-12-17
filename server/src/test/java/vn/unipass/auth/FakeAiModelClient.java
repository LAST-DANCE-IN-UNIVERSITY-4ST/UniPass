package vn.unipass.auth;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import vn.unipass.domain.journey.DatasetPayload;
import vn.unipass.domain.journey.QueryRecord;
import vn.unipass.domain.journey.TrainOptions;
import vn.unipass.domain.journey.TrainResult;
import vn.unipass.service.AiModelClient;

/**
 * A stateless AI service stand-in for the permission scenarios: it counts what reaches it and keeps what an upload carried. The model
 * versions and datasets live in the database, so the fake only answers reads of the base set and model, and draws, parses and trains
 * from canned data. UNI-91 SPECS 1.43, 1.57.
 */
class FakeAiModelClient implements AiModelClient {

    private static final ObjectMapper JSON = new ObjectMapper();

    final AtomicInteger reads = new AtomicInteger();
    final AtomicInteger calls = new AtomicInteger();
    volatile byte[] lastUpload;
    volatile TrainOptions lastOptions;
    volatile int lastTrainPercent;
    volatile int lastMaxIterations;

    void reset() {
        reads.set(0);
        calls.set(0);
        lastUpload = null;
    }

    /** Twelve queries with two journeys each and the first one chosen, enough for the sizes the scenarios check. */
    static List<QueryRecord> queries(String prefix) {
        List<QueryRecord> queries = new ArrayList<>();
        for (int i = 1; i <= 12; i++) {
            queries.add(new QueryRecord(prefix + i, null, List.of("FREE_POOR"), "BALANCED", false, false,
                    List.of(new QueryRecord.Candidate("J1", 30, 5, 2, 1, 8595), new QueryRecord.Candidate("J2", 25, 9, 4, 2, 18625)), 0));
        }
        return queries;
    }

    static DatasetPayload payload(String name, String source, String prefix) {
        List<QueryRecord> queries = queries(prefix);
        return new DatasetPayload(new DatasetPayload.Card(name, source, queries.size(), queries.size() * 2, Map.of("FREE_POOR", queries.size()),
                false, 42, "note"), queries);
    }

    @Override
    public DatasetPayload builtinDataset() {
        reads.incrementAndGet();
        return payload("Tập gốc", "BUILT_IN", "B");
    }

    @Override
    public TrainResult builtinModel() {
        reads.incrementAndGet();
        return result("v001-logit", 80, 50);
    }

    @Override
    public DatasetPayload parseCsv(byte[] csv) {
        calls.incrementAndGet();
        lastUpload = csv;
        return payload("Tải lên", "UPLOADED", "U");
    }

    @Override
    public TrainResult train(List<QueryRecord> queries, String dataSource, TrainOptions options) {
        calls.incrementAndGet();
        lastTrainPercent = options.trainPercent();
        lastMaxIterations = options.maxIterations();
        lastOptions = options;
        return result("trained", options.trainPercent(), options.maxIterations());
    }

    private static TrainResult result(String versionId, int trainPercent, int maxIterations) {
        try {
            String metrics = "{\"top1\":0.7,\"mrr\":0.8,\"ndcg3\":0.85}";
            JsonNode card = JSON.readTree("{\"versionId\":\"" + versionId + "\",\"datasetName\":\"Tập gốc\",\"trainedAt\":\"2026-12-03T00:00:00Z\","
                    + "\"algorithm\":\"LOGIT\",\"modelCode\":\"JOURNEY_RANK_MNL\",\"dataSource\":\"SIMULATED_ON_REAL_NETWORK\",\"nQueries\":12,"
                    + "\"nTrain\":9,\"nTest\":3,\"entitlementCounts\":{\"FREE_POOR\":12},\"enoughData\":false,\"warning\":\"Dữ liệu chưa đủ\","
                    + "\"betas\":{\"in_vehicle\":0.2,\"wait\":0.15,\"walk\":0.4,\"transfer\":0.7,\"cost\":0.1},\"deltas\":{},"
                    + "\"betaMeaning\":{\"transferInVehicleMin\":3.5},\"testMeanLogLikelihood\":-0.5,\"metrics\":{\"learnedModel\":" + metrics
                    + ",\"handWeights\":" + metrics + ",\"alwaysFastest\":" + metrics + ",\"alwaysCheapest\":" + metrics + "},\"sensitivity\":{},\"note\":\"n\",\"config\":{\"trainPercent\":" + trainPercent + ",\"testPercent\":" + (100 - trainPercent)
                    + ",\"maxIterations\":" + maxIterations + ",\"seed\":42},\"convergence\":[{\"iteration\":0,\"trainLogLikelihood\":-0.7,"
                    + "\"testLogLikelihood\":-0.72,\"maxStep\":0.0},{\"iteration\":1,\"trainLogLikelihood\":-0.6,\"testLogLikelihood\":-0.65,"
                    + "\"maxStep\":0.4}],\"iterations\":1,\"converged\":false,\"fitMillis\":5}");
            JsonNode model = JSON.readTree("{\"in_vehicle\":0.2,\"wait\":0.15,\"walk\":0.4,\"transfer\":0.7,\"cost\":0.1,\"deltas\":{}}");
            return new TrainResult(card, model);
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }
}
