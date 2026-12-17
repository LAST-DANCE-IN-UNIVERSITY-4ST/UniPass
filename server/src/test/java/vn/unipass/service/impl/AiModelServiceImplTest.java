package vn.unipass.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.unipass.dto.request.aimodel.RenameDatasetRequest;
import vn.unipass.dto.request.aimodel.TrainModelRequest;
import vn.unipass.dto.request.aimodel.UpdateVersionRequest;
import vn.unipass.entity.JourneyDataset;
import vn.unipass.entity.JourneyModelVersion;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.mapper.JourneyModelMapperImpl;
import vn.unipass.repository.JourneyChoiceRecordRepository;
import vn.unipass.repository.JourneyDatasetRepository;
import vn.unipass.repository.JourneyModelVersionRepository;
import vn.unipass.service.AiModelClient;
import vn.unipass.service.CurrentUserService;
import vn.unipass.service.SystemLogService;

/**
 * UNI-91 TEST.md T85, T98, U53 to U57: every write on the model is logged with what was done, a read is not, the base version, the base
 * set and the real data are protected, and a refusal is not logged as done. Plain JUnit with mocked repositories.
 */
class AiModelServiceImplTest {

    private static final UUID ADMIN = UUID.fromString("00000000-0000-7000-8000-0000000000aa");

    private AiModelClient client;
    private JourneyDatasetRepository datasets;
    private JourneyModelVersionRepository versions;
    private JourneyChoiceRecordRepository records;
    private ActiveJourneyModel activeModel;
    private final List<String> logs = new ArrayList<>();
    private AiModelServiceImpl service;

    @BeforeEach
    void setUp() {
        client = mock(AiModelClient.class);
        datasets = mock(JourneyDatasetRepository.class);
        versions = mock(JourneyModelVersionRepository.class);
        records = mock(JourneyChoiceRecordRepository.class);
        activeModel = mock(ActiveJourneyModel.class);
        CurrentUserService currentUser = mock(CurrentUserService.class);
        when(currentUser.currentUserId()).thenReturn(ADMIN);
        SystemLogService log = (serviceName, method, level, message) -> logs.add(method + ": " + message);
        service = new AiModelServiceImpl(client, datasets, versions, records, new JourneyModelMapperImpl(), activeModel, currentUser, log,
                new ObjectMapper().findAndRegisterModules(), Clock.fixed(Instant.parse("2026-12-03T05:00:00Z"), ZoneOffset.UTC),
                new TrainingProgressTracker(Clock.fixed(Instant.parse("2026-12-03T05:00:00Z"), ZoneOffset.UTC)));
    }

    private static JourneyModelVersion version(String id, int no, boolean active) {
        String card = "{\"algorithm\":\"LOGIT\",\"modelCode\":\"JOURNEY_RANK_MNL\",\"nQueries\":12,\"metrics\":{},\"sensitivity\":{}}";
        return JourneyModelVersion.builder().versionId(id).versionNo(no).algorithm("LOGIT").displayName("Phiên bản " + no).cardJson(card)
                .modelJson("{}").active(active).build();
    }

    @Test
    @DisplayName("T85: putting in service, editing and deleting a version each write one log row naming the version, and activation clears the cache")
    void versionWritesAreLogged() {
        JourneyModelVersion v3 = version("v003-logit", 3, false);
        when(versions.findById("v003-logit")).thenReturn(Optional.of(v3));
        when(versions.saveAndFlush(any())).thenAnswer(call -> call.getArgument(0));
        when(versions.save(any())).thenAnswer(call -> call.getArgument(0));
        when(versions.findAllByOrderByVersionNoDesc()).thenReturn(List.of(v3));

        service.activateVersion("v003-logit");
        service.updateVersion("v003-logit", new UpdateVersionRequest("Bản A", "ghi chú"));
        v3.setActive(false);
        service.deleteVersion("v003-logit");

        assertThat(logs).hasSize(3);
        assertThat(logs.get(0)).startsWith("activateVersion").contains("v003-logit");
        assertThat(logs.get(1)).startsWith("updateVersion").contains("v003-logit");
        assertThat(logs.get(2)).startsWith("deleteVersion").contains("v003-logit");
        verify(activeModel, org.mockito.Mockito.times(2)).evict();
    }

    @Test
    @DisplayName("U54: the base version cannot be edited or deleted (409) and nothing is logged")
    void baseVersionIsProtected() {
        assertThatThrownBy(() -> service.updateVersion("v001-logit", new UpdateVersionRequest("x", "")))
                .isInstanceOfSatisfying(AppException.class, e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.AI_MODEL_CONFLICT));
        assertThatThrownBy(() -> service.deleteVersion("v001-logit"))
                .isInstanceOfSatisfying(AppException.class, e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.AI_MODEL_CONFLICT));

        assertThat(logs).isEmpty();
        verify(versions, never()).delete(any());
    }

    @Test
    @DisplayName("U55: the version in service cannot be deleted (409)")
    void activeVersionCannotBeDeleted() {
        when(versions.findById("v002-logit")).thenReturn(Optional.of(version("v002-logit", 2, true)));

        assertThatThrownBy(() -> service.deleteVersion("v002-logit"))
                .isInstanceOfSatisfying(AppException.class, e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.AI_MODEL_CONFLICT));

        assertThat(logs).isEmpty();
    }

    @Test
    @DisplayName("U56: the base set and the real data cannot be deleted (409); a missing query is a 404; a deleted query is logged")
    void datasetProtectionsAndQueryDelete() {
        assertThatThrownBy(() -> service.deleteDataset("builtin")).isInstanceOf(AppException.class);
        assertThatThrownBy(() -> service.deleteDataset("real")).isInstanceOf(AppException.class);
        verify(datasets, never()).delete(any());

        when(datasets.findById("real")).thenReturn(Optional.of(JourneyDataset.builder().datasetId("real").datasetName("Dữ liệu thật").source("REAL").build()));
        when(records.deleteQuery("real", "missing")).thenReturn(0);
        when(records.deleteQuery("real", "q1")).thenReturn(3);

        assertThatThrownBy(() -> service.deleteQuery("real", "missing"))
                .isInstanceOfSatisfying(AppException.class, e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.AI_MODEL_NOT_FOUND));
        service.deleteQuery("real", "q1");

        assertThat(logs).hasSize(1);
        assertThat(logs.get(0)).startsWith("deleteQuery").contains("q1");
        assertThatThrownBy(() -> service.deleteQuery("builtin", "q1")).isInstanceOf(AppException.class);
    }

    @Test
    @DisplayName("U57: training with no query that has a chosen journey in the range is a 422 and does not call the AI service")
    void trainingNeedsQueries() {
        when(versions.count()).thenReturn(1L);
        when(datasets.findById("real")).thenReturn(Optional.of(JourneyDataset.builder().datasetId("real").datasetName("Dữ liệu thật").source("REAL").build()));
        when(records.loadRows(anyString(), any(), any())).thenReturn(List.of());

        assertThatThrownBy(() -> service.trainModel(new TrainModelRequest("real", null, null, null, null, null, null, null, null)))
                .isInstanceOfSatisfying(AppException.class, e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.AI_MODEL_DATASET_INVALID));

        verify(client, never()).train(any(), anyString(), any());
        assertThat(logs).isEmpty();
    }

    @Test
    @DisplayName("Q46: at 20 versions a new training is refused with 409")
    void versionLimit() {
        when(versions.count()).thenReturn(20L);

        assertThatThrownBy(() -> service.trainModel(new TrainModelRequest("real", null, null, null, null, null, null, null, null)))
                .isInstanceOfSatisfying(AppException.class, e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.AI_MODEL_CONFLICT));
    }

    @Test
    @DisplayName("U68: renaming a dataset to a free name changes only the name and writes one log row naming it")
    void renameDatasetToAFreeName() {
        JourneyDataset mine = JourneyDataset.builder().datasetId("ds-1").datasetName("Cũ").source("UPLOADED").build();
        when(datasets.findById("ds-1")).thenReturn(Optional.of(mine));
        when(datasets.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(mine));
        when(datasets.saveAndFlush(any())).thenAnswer(call -> call.getArgument(0));
        when(records.stats(anyString(), any(), any())).thenReturn(new vn.unipass.domain.journey.DatasetStats(0, 0, java.util.Map.of()));

        assertThat(service.renameDataset("ds-1", new RenameDatasetRequest("  Tháng 12 ")).name()).isEqualTo("Tháng 12");

        assertThat(logs).hasSize(1);
        assertThat(logs.get(0)).startsWith("renameDataset").contains("ds-1");
    }

    @Test
    @DisplayName("U68: a name another dataset already uses, written in other case or spacing, is a conflict and is not logged")
    void renameDatasetToATakenName() {
        JourneyDataset mine = JourneyDataset.builder().datasetId("ds-1").datasetName("Cũ").source("UPLOADED").build();
        JourneyDataset other = JourneyDataset.builder().datasetId("ds-2").datasetName("Tháng 12").source("UPLOADED").build();
        when(datasets.findById("ds-1")).thenReturn(Optional.of(mine));
        when(datasets.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(mine, other));

        assertThatThrownBy(() -> service.renameDataset("ds-1", new RenameDatasetRequest(" tháng  12 ")))
                .isInstanceOfSatisfying(AppException.class, e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.AI_MODEL_CONFLICT));

        assertThat(logs).isEmpty();
        verify(datasets, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("U68: the base set and the real data cannot be renamed")
    void renameProtectedDatasets() {
        assertThatThrownBy(() -> service.renameDataset("builtin", new RenameDatasetRequest("X")))
                .isInstanceOfSatisfying(AppException.class, e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.AI_MODEL_CONFLICT));
        assertThatThrownBy(() -> service.renameDataset("real", new RenameDatasetRequest("X")))
                .isInstanceOfSatisfying(AppException.class, e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.AI_MODEL_CONFLICT));

        assertThat(logs).isEmpty();
    }

    @Test
    @DisplayName("U65: a train percent outside 50 to 95 is a 400 and nothing is logged or sent")
    void trainPercentMustBeOneOfTheChoices() {
        assertThatThrownBy(() -> service.trainModel(new TrainModelRequest("real", null, null, 96, null, null, null, null, null)))
                .isInstanceOfSatisfying(AppException.class, e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.INVALID_KEY));

        verify(client, never()).train(any(), anyString(), any());
        assertThat(logs).isEmpty();
        assertThat(service.getTrainingProgress().status()).isEqualTo("IDLE");
    }

    @Test
    @DisplayName("U71: a version name that matches another one ignoring case and extra spaces is a 409 and the AI service is not called")
    void versionNameTakenIsRefused() {
        when(versions.count()).thenReturn(1L);
        when(versions.findAllByOrderByVersionNoDesc()).thenReturn(List.of(version("v002-logit", 2, false)));

        assertThatThrownBy(() -> service.trainModel(new TrainModelRequest("real", null, null, null, null, null, null, null, "  PHIÊN   bản 2 ")))
                .isInstanceOfSatisfying(AppException.class, e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.AI_MODEL_CONFLICT));

        verify(client, never()).train(any(), anyString(), any());
        assertThat(logs).isEmpty();
        assertThat(service.getTrainingProgress().status()).isEqualTo("IDLE");
    }

    @Test
    @DisplayName("U67: a refused run is shown as FAILED with the message, and the next run may start")
    void aRefusedRunIsShownAsFailed() {
        when(versions.count()).thenReturn(1L);
        when(datasets.findById("real")).thenReturn(Optional.of(JourneyDataset.builder().datasetId("real").datasetName("Dữ liệu thật").source("REAL").build()));
        when(records.loadRows(anyString(), any(), any())).thenReturn(List.of());

        assertThatThrownBy(() -> service.trainModel(new TrainModelRequest("real", null, null, null, null, null, null, null, null))).isInstanceOf(AppException.class);

        assertThat(service.getTrainingProgress().status()).isEqualTo("FAILED");
        assertThat(service.getTrainingProgress().steps().get(0).state()).isEqualTo("FAILED");
        assertThat(service.getTrainingProgress().steps().get(2).state()).isEqualTo("PENDING");
        assertThatThrownBy(() -> service.trainModel(new TrainModelRequest("real", null, null, null, null, null, null, null, null))).isInstanceOf(AppException.class);
        assertThat(service.getTrainingProgress().status()).isEqualTo("FAILED");
    }

    @Test
    @DisplayName("a date range that ends before it starts is refused before anything is read")
    void rangeMustBeOrdered() {
        when(datasets.findById("real")).thenReturn(Optional.of(JourneyDataset.builder().datasetId("real").datasetName("Dữ liệu thật").source("REAL").build()));

        assertThatThrownBy(() -> service.getDatasetRows("real", java.time.LocalDate.parse("2026-12-05"), java.time.LocalDate.parse("2026-12-01"), null, null, 0, 20))
                .isInstanceOfSatisfying(AppException.class, e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.INVALID_KEY));
    }
}
