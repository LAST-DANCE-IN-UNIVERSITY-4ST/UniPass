package vn.unipass.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.unipass.dto.request.aimodel.SimulateDatasetRequest;
import vn.unipass.dto.request.aimodel.TrainModelRequest;
import vn.unipass.dto.request.aimodel.UpdateVersionRequest;
import vn.unipass.dto.response.aimodel.JourneyDatasetResponse;
import vn.unipass.dto.response.aimodel.JourneyModelCardResponse;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.service.AiModelClient;
import vn.unipass.service.SystemLogService;

/** UNI-91 TEST.md T85, T98: every write on the AI model is logged with what was done, a read is not, a failure is not logged as done. */
class AiModelServiceImplTest {

    private AiModelClient client;
    private final List<String> logs = new ArrayList<>();
    private AiModelServiceImpl service;

    @BeforeEach
    void setUp() {
        client = mock(AiModelClient.class);
        SystemLogService log = (serviceName, method, level, message) -> logs.add(method + ": " + message);
        service = new AiModelServiceImpl(client, log);
    }

    private static JourneyModelCardResponse card(String versionId) {
        return new JourneyModelCardResponse(versionId, 1, "JOURNEY_RANK_MNL", "v1", "LOGIT", "builtin", "Tập gốc", "", "", "2026-11-23T00:00:00Z",
                "SIMULATED_ON_REAL_NETWORK", 792, 633, 159, Map.of(), true, null, true, Map.of(), Map.of(), Map.of(), -1.0, Map.of(), Map.of(),
                "", true);
    }

    @Test
    @DisplayName("T85: training, putting in service, editing and deleting a version each write one log row naming the version")
    void versionWritesAreLogged() {
        when(client.train(any())).thenReturn(card("v003-random-forest"));
        when(client.activateVersion("v003-random-forest")).thenReturn(card("v003-random-forest"));
        when(client.updateVersion(anyString(), any())).thenReturn(card("v003-random-forest"));

        service.trainModel(new TrainModelRequest("builtin", "RANDOM_FOREST"));
        service.activateVersion("v003-random-forest");
        service.updateVersion("v003-random-forest", new UpdateVersionRequest("A", ""));
        service.deleteVersion("v002-decision-tree");

        assertThat(logs).hasSize(4);
        assertThat(logs.get(0)).startsWith("trainModel").contains("v003-random-forest").contains("LOGIT");
        assertThat(logs.get(1)).startsWith("activateVersion").contains("v003-random-forest");
        assertThat(logs.get(2)).startsWith("updateVersion").contains("v003-random-forest");
        assertThat(logs.get(3)).startsWith("deleteVersion").contains("v002-decision-tree");
    }

    @Test
    @DisplayName("T85: a simulated dataset, an upload and a dataset delete are logged; an upload logs its size, not its content")
    void datasetWritesAreLogged() {
        JourneyDatasetResponse dataset = new JourneyDatasetResponse("sim-1", "x", "SIMULATED", 200, 420, Map.of(), false, 42, "2026-11-23T00:00:00Z", "");
        when(client.simulateDataset(any())).thenReturn(dataset);
        when(client.uploadDataset(anyString(), any())).thenReturn(dataset);

        service.simulateDataset(new SimulateDatasetRequest("x", 200, Map.of(), 42));
        service.uploadDataset("x", "secret,rows\n".getBytes());
        service.deleteDataset("sim-1");

        assertThat(logs).hasSize(3);
        assertThat(logs.get(1)).startsWith("uploadDataset").contains("12 bytes").doesNotContain("secret");
        assertThat(logs.get(2)).startsWith("deleteDataset").contains("sim-1");
    }

    @Test
    @DisplayName("reads write no log row")
    void readsAreNotLogged() {
        service.getJourneyRankingCard();
        service.listVersions();
        service.listDatasets();
        service.getDatasetRows("builtin", 0, 20);

        assertThat(logs).isEmpty();
        verify(client).getDatasetRows("builtin", 0, 20);
    }

    @Test
    @DisplayName("T108: when the AI service refuses, the error goes up and nothing is logged as done")
    void aRefusalIsNotLogged() {
        org.mockito.Mockito.doThrow(new AppException(ErrorCode.AI_MODEL_CONFLICT, "Không xóa được phiên bản đang phục vụ.")).when(client).deleteVersion("v001-logit");

        assertThatThrownBy(() -> service.deleteVersion("v001-logit")).isInstanceOf(AppException.class);

        assertThat(logs).isEmpty();
        verify(client, never()).deleteDataset(anyString());
        verify(client, never()).getDatasetRows(anyString(), anyInt(), anyInt());
    }
}
