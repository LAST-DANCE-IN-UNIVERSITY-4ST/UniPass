package vn.unipass.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.domain.ledger.LedgerBusinessDate;
import vn.unipass.domain.journey.DatasetPayload;
import vn.unipass.domain.journey.DatasetStats;
import vn.unipass.domain.journey.JourneyRecordRow;
import vn.unipass.domain.journey.ModelCardBody;
import vn.unipass.domain.journey.QueryRecord;
import vn.unipass.domain.journey.TrainOptions;
import vn.unipass.domain.journey.TrainResult;
import vn.unipass.dto.request.aimodel.RenameDatasetRequest;
import vn.unipass.dto.request.aimodel.TrainModelRequest;
import vn.unipass.dto.request.aimodel.UpdateVersionRequest;
import vn.unipass.dto.response.aimodel.JourneyDatasetResponse;
import vn.unipass.dto.response.aimodel.JourneyDatasetRowsResponse;
import vn.unipass.dto.response.aimodel.JourneyModelCardResponse;
import vn.unipass.dto.response.aimodel.TrainingProgressResponse;
import vn.unipass.entity.JourneyDataset;
import vn.unipass.entity.JourneyModelVersion;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.mapper.JourneyModelMapper;
import vn.unipass.repository.JourneyChoiceRecordRepository;
import vn.unipass.repository.JourneyDatasetRepository;
import vn.unipass.repository.JourneyModelVersionRepository;
import vn.unipass.service.AiModelClient;
import vn.unipass.service.AiModelService;
import vn.unipass.service.CurrentUserService;
import vn.unipass.service.SystemLogService;
import vn.unipass.service.calculator.JourneyDatasetConverter;

/**
 * Datasets, training and versions of the journey-ranking model for the admin screen. The database holds every dataset and version; the
 * AI service is stateless. The base set and the base version that ship in the AI image are shown labelled built-in and are read only.
 * Source: .vibe/UNI-91 SPECS 1.53 to 1.62, Q46, Q47, Q65 to Q68.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class AiModelServiceImpl implements AiModelService {

    static final String REAL_DATASET_ID = JourneyChoiceServiceImpl.REAL_DATASET_ID;
    static final String BUILTIN_DATASET_ID = "builtin";
    static final String BASE_VERSION_ID = "v001-logit";
    private static final int MAX_DATASETS = 20;
    private static final int MAX_VERSIONS = 20;
    private static final int ENOUGH_QUERIES = 300;
    private static final int DEFAULT_TRAIN_PERCENT = 80;
    private static final int DEFAULT_MAX_ITERATIONS = 50;

    AiModelClient aiModelClient;
    JourneyDatasetRepository journeyDatasetRepository;
    JourneyModelVersionRepository journeyModelVersionRepository;
    JourneyChoiceRecordRepository journeyChoiceRecordRepository;
    JourneyModelMapper journeyModelMapper;
    ActiveJourneyModel activeJourneyModel;
    CurrentUserService currentUserService;
    SystemLogService systemLogService;
    ObjectMapper objectMapper;
    Clock clock;
    TrainingProgressTracker trainingProgressTracker;

    // Returns the card of the version now in service, trained or base. Source: SPECS 1.55.
    @Override
    @Transactional(readOnly = true)
    public JourneyModelCardResponse getJourneyRankingCard() {
        log.info("[AiModelService.getJourneyRankingCard] reading the card of the version in service");
        Optional<JourneyModelVersion> active = journeyModelVersionRepository.findFirstByActiveTrue();
        return active.isPresent() ? card(active.get(), false) : card(baseVersion(true), true);
    }

    // Lists the trained versions newest first, then the base version of the image; the base one is left out when the AI service is down. Source: SPECS 1.55.
    @Override
    @Transactional(readOnly = true)
    public List<JourneyModelCardResponse> listVersions() {
        log.info("[AiModelService.listVersions] listing versions");
        List<JourneyModelVersion> versions = journeyModelVersionRepository.findAllByOrderByVersionNoDesc();
        boolean baseActive = versions.stream().noneMatch(JourneyModelVersion::isActive);
        List<JourneyModelCardResponse> cards = new ArrayList<>(versions.stream().map(v -> card(v, false)).toList());
        try {
            cards.add(card(baseVersion(baseActive), true));
        } catch (AppException e) {
            log.warn("[AiModelService.listVersions] the base version cannot be read: {}", e.getMessage());
        }
        return cards;
    }

    // Puts a version in service (the base version means no trained version is active) and logs who did it. Source: SPECS 1.55, 1.59, Q47.
    @Override
    @Transactional
    public JourneyModelCardResponse activateVersion(String versionId) {
        log.info("[AiModelService.activateVersion] version={}", versionId);
        journeyModelVersionRepository.findFirstByActiveTrue().ifPresent(current -> {
            current.setActive(false);
            current.setUpdatedBy(currentUserService.currentUserId());
            journeyModelVersionRepository.saveAndFlush(current);
        });
        JourneyModelCardResponse response;
        if (BASE_VERSION_ID.equals(versionId)) {
            response = card(baseVersion(true), true);
        } else {
            JourneyModelVersion version = findVersion(versionId);
            version.setActive(true);
            version.setUpdatedBy(currentUserService.currentUserId());
            response = card(journeyModelVersionRepository.saveAndFlush(version), false);
        }
        activeJourneyModel.evict();
        systemLogService.log("AiModelService", "activateVersion", "INFO", "put " + versionId + " in service");
        return response;
    }

    // Changes the display name and note of a trained version and logs who did it. Source: SPECS 1.47, 1.55, 1.59.
    @Override
    @Transactional
    public JourneyModelCardResponse updateVersion(String versionId, UpdateVersionRequest request) {
        log.info("[AiModelService.updateVersion] version={}", versionId);
        rejectBase(versionId);
        JourneyModelVersion version = findVersion(versionId);
        String name = request.label() == null || request.label().isBlank() ? "Phiên bản " + version.getVersionNo()
                : request.label().trim();
        if (versionNameTaken(name, versionId)) {
            throw new AppException(ErrorCode.AI_MODEL_CONFLICT, "Tên phiên bản đã tồn tại");
        }
        version.setDisplayName(name);
        version.setNote(request.description() == null || request.description().isBlank() ? null : request.description().trim());
        version.setUpdatedBy(currentUserService.currentUserId());
        JourneyModelCardResponse response = card(journeyModelVersionRepository.save(version), false);
        systemLogService.log("AiModelService", "updateVersion", "INFO", "renamed or annotated " + versionId);
        return response;
    }

    // Deletes a trained version that is not in service and logs who did it. Source: SPECS 1.55, 1.59.
    @Override
    @Transactional
    public void deleteVersion(String versionId) {
        log.info("[AiModelService.deleteVersion] version={}", versionId);
        rejectBase(versionId);
        JourneyModelVersion version = findVersion(versionId);
        if (version.isActive()) {
            throw new AppException(ErrorCode.AI_MODEL_CONFLICT, "Không xóa được phiên bản đang phục vụ: hãy chọn phiên bản khác trước");
        }
        journeyModelVersionRepository.delete(version);
        activeJourneyModel.evict();
        systemLogService.log("AiModelService", "deleteVersion", "INFO", "deleted " + versionId);
    }

    // Trains LOGIT on the dataset and date range into a new version, reporting each step; a first-time run does not change what ranks. Source: SPECS 1.54, 1.55, 1.60, 1.61, Q46, Q64.
    @Override
    @Transactional
    public JourneyModelCardResponse trainModel(TrainModelRequest request) {
        int trainPercent = request.trainPercent() == null ? DEFAULT_TRAIN_PERCENT : request.trainPercent();
        int maxIterations = request.maxIterations() == null ? DEFAULT_MAX_ITERATIONS : request.maxIterations();
        log.info("[AiModelService.trainModel] dataset={}, from={}, to={}, trainPercent={}, maxIterations={}", request.datasetId(),
                request.fromDate(), request.toDate(), trainPercent, maxIterations);
        if (trainPercent < 50 || trainPercent > 95) {
            throw new AppException(ErrorCode.INVALID_KEY, "Tỉ lệ huấn luyện phải từ 50 đến 95");
        }
        if (journeyModelVersionRepository.count() >= MAX_VERSIONS) {
            throw new AppException(ErrorCode.AI_MODEL_CONFLICT, "Đã đủ " + MAX_VERSIONS + " phiên bản: hãy xóa bớt trước khi huấn luyện");
        }
        String requestedName = request.versionName() == null ? "" : request.versionName().trim();
        if (!requestedName.isEmpty() && versionNameTaken(requestedName, null)) {
            throw new AppException(ErrorCode.AI_MODEL_CONFLICT, "Tên phiên bản đã tồn tại");
        }
        if (!trainingProgressTracker.begin(trainPercent, maxIterations)) {
            throw new AppException(ErrorCode.AI_MODEL_CONFLICT, "Đang có một lần huấn luyện khác, hãy đợi nó xong");
        }
        try {
            JourneyModelCardResponse saved = trainAndSave(request, trainPercent, maxIterations);
            trainingProgressTracker.done(saved.versionId());
            return saved;
        } catch (DataIntegrityViolationException e) {
            // Two administrators saved the same name or number at the same moment (SPECS 1.47, 1.46): answer 409, not 500.
            log.warn("[AiModelService.trainModel] a version with the same name or number was saved at the same time");
            trainingProgressTracker.fail("Tên hoặc số phiên bản đã bị dùng, hãy huấn luyện lại");
            throw new AppException(ErrorCode.AI_MODEL_CONFLICT, "Tên hoặc số phiên bản đã bị dùng, hãy huấn luyện lại");
        } catch (AppException e) {
            trainingProgressTracker.fail(e.getMessage());
            throw e;
        } catch (RuntimeException e) {
            // Only the plain message reaches the progress panel; the cause stays in the server log (a SQL or JSON error is internal).
            log.error("[AiModelService.trainModel] training failed", e);
            trainingProgressTracker.fail("Không huấn luyện được, xem nhật ký máy chủ");
            throw e;
        }
    }

    // Reads the rows, asks the AI service to split, fit and evaluate, then stores the version; the base set lives in the image, so a version trained on it keeps its name but no dataset link. Source: SPECS 1.54, 1.60.
    private JourneyModelCardResponse trainAndSave(TrainModelRequest request, int trainPercent, int maxIterations) {
        trainingProgressTracker.step(TrainingProgressTracker.LOAD_DATA);
        String datasetName;
        String dataSource;
        List<QueryRecord> queries;
        if (BUILTIN_DATASET_ID.equals(request.datasetId())) {
            DatasetPayload builtin = aiModelClient.builtinDataset();
            datasetName = builtin.card().name();
            dataSource = "BUILT_IN";
            queries = builtin.queries();
        } else {
            JourneyDataset dataset = findDataset(request.datasetId());
            datasetName = dataset.getDatasetName();
            dataSource = dataset.getSource();
            queries = JourneyDatasetConverter.toQueries(journeyChoiceRecordRepository.loadRows(dataset.getDatasetId(),
                    start(request.fromDate(), request.toDate()), endExclusive(request.toDate())));
        }
        if (queries.isEmpty()) {
            throw new AppException(ErrorCode.AI_MODEL_DATASET_INVALID, "Không có truy vấn nào có lượt chọn trong khoảng đã chọn");
        }
        trainingProgressTracker.step(TrainingProgressTracker.TRAIN);
        TrainResult result = aiModelClient.train(queries, dataSource,
                new TrainOptions(trainPercent, maxIterations, request.initialBetas(), request.l2Common(), request.l2Entitlement()));
        trainingProgressTracker.step(TrainingProgressTracker.SAVE);
        int versionNo = Math.max(journeyModelVersionRepository.maxVersionNo(), 1) + 1;
        UUID actor = currentUserService.currentUserId();
        JourneyModelVersion saved = journeyModelVersionRepository.save(JourneyModelVersion.builder()
                .versionId(String.format("v%03d-logit", versionNo)).versionNo(versionNo).algorithm("LOGIT")
                .displayName(versionNameOf(request, versionNo)).datasetId(BUILTIN_DATASET_ID.equals(request.datasetId()) ? null : request.datasetId())
                .datasetName(datasetName)
                .fromDate(BUILTIN_DATASET_ID.equals(request.datasetId()) ? null : request.fromDate())
                .toDate(BUILTIN_DATASET_ID.equals(request.datasetId()) ? null : request.toDate()).cardJson(result.card().toString())
                .modelJson(result.model().toString()).trainedAt(OffsetDateTime.now(clock)).trainedBy(actor).active(false)
                .createdBy(actor).updatedBy(actor).build());
        systemLogService.log("AiModelService", "trainModel", "INFO", "trained " + saved.getVersionId() + " on dataset "
                + request.datasetId() + ", " + queries.size() + " queries, train " + trainPercent + " percent, at most " + maxIterations
                + " steps");
        return card(saved, false);
    }

    // The step the latest training run is on. Source: SPECS 1.60.
    @Override
    public TrainingProgressResponse getTrainingProgress() {
        return trainingProgressTracker.snapshot();
    }

    // Lists the real data, then the others newest first; the base set of the image is not listed (user 03/12/2026, Q80). Source: SPECS 1.53.
    @Override
    @Transactional(readOnly = true)
    public List<JourneyDatasetResponse> listDatasets() {
        log.info("[AiModelService.listDatasets] listing datasets");
        List<JourneyDatasetResponse> cards = new ArrayList<>();
        List<JourneyDataset> datasets = journeyDatasetRepository.findAllByOrderByCreatedAtDesc();
        datasets.stream().filter(d -> REAL_DATASET_ID.equals(d.getDatasetId())).forEach(d -> cards.add(datasetCard(d)));
        datasets.stream().filter(d -> !REAL_DATASET_ID.equals(d.getDatasetId())).forEach(d -> cards.add(datasetCard(d)));
        return cards;
    }

    // Deletes a dataset and its rows; trained versions keep their numbers and lose only the link. Source: SPECS 1.53.
    @Override
    @Transactional
    public void deleteDataset(String datasetId) {
        log.info("[AiModelService.deleteDataset] dataset={}", datasetId);
        if (BUILTIN_DATASET_ID.equals(datasetId) || REAL_DATASET_ID.equals(datasetId)) {
            throw new AppException(ErrorCode.AI_MODEL_CONFLICT, "Không xóa được tập gốc hoặc tập dữ liệu thật");
        }
        journeyDatasetRepository.delete(findDataset(datasetId));
        systemLogService.log("AiModelService", "deleteDataset", "INFO", "deleted dataset " + datasetId);
    }

    // Renames a dataset (not the base set or the real data) to a name no other dataset uses, and logs who did it. Source: SPECS 1.47, Q81.
    @Override
    @Transactional
    public JourneyDatasetResponse renameDataset(String datasetId, RenameDatasetRequest request) {
        log.info("[AiModelService.renameDataset] dataset={}", datasetId);
        if (BUILTIN_DATASET_ID.equals(datasetId) || REAL_DATASET_ID.equals(datasetId)) {
            throw new AppException(ErrorCode.AI_MODEL_CONFLICT, "Không đổi tên được tập gốc hoặc tập dữ liệu thật");
        }
        JourneyDataset dataset = findDataset(datasetId);
        String name = request.name().trim();
        if (datasetNameTaken(name, datasetId)) {
            throw new AppException(ErrorCode.AI_MODEL_CONFLICT, "Tên tập dữ liệu đã tồn tại");
        }
        dataset.setDatasetName(name);
        dataset.setUpdatedBy(currentUserService.currentUserId());
        JourneyDatasetResponse response = datasetCard(journeyDatasetRepository.saveAndFlush(dataset));
        systemLogService.log("AiModelService", "renameDataset", "INFO", "renamed dataset " + datasetId);
        return response;
    }

    // Deletes every row of one query of a dataset. Source: SPECS 1.53.
    @Override
    @Transactional
    public void deleteQuery(String datasetId, String queryId) {
        log.info("[AiModelService.deleteQuery] dataset={}, query={}", datasetId, queryId);
        if (BUILTIN_DATASET_ID.equals(datasetId)) {
            throw new AppException(ErrorCode.AI_MODEL_CONFLICT, "Không sửa được tập gốc");
        }
        findDataset(datasetId);
        if (journeyChoiceRecordRepository.deleteQuery(datasetId, queryId) == 0) {
            throw new AppException(ErrorCode.AI_MODEL_NOT_FOUND);
        }
        systemLogService.log("AiModelService", "deleteQuery", "INFO", "deleted query " + queryId + " from " + datasetId);
    }

    // Reads one page of rows; the base set has no date, so its range is ignored. Source: SPECS 1.53.
    @Override
    @Transactional(readOnly = true)
    public JourneyDatasetRowsResponse getDatasetRows(String datasetId, LocalDate fromDate, LocalDate toDate, String queryText, String entitlement,
                                                     int page, int size) {
        log.info("[AiModelService.getDatasetRows] dataset={}, page={}, size={}", datasetId, page, size);
        if (BUILTIN_DATASET_ID.equals(datasetId)) {
            return builtinRows(page, size);
        }
        findDataset(datasetId);
        OffsetDateTime from = start(fromDate, toDate);
        OffsetDateTime to = endExclusive(toDate);
        int total = journeyChoiceRecordRepository.countRows(datasetId, from, to, queryText, entitlement);
        List<JourneyRecordRow> pageRows = journeyChoiceRecordRepository.pageRows(datasetId, from, to, queryText, entitlement, page * size, size);
        List<JourneyDatasetRowsResponse.Row> items = pageRows.stream().map(row -> journeyModelMapper.toRowResponse(row)).toList();
        return new JourneyDatasetRowsResponse(items, page, size, total);
    }

    // Writes the dataset in the date range as the CSV the upload accepts. Source: SPECS 1.53.
    @Override
    @Transactional(readOnly = true)
    public String downloadDataset(String datasetId, LocalDate fromDate, LocalDate toDate) {
        log.info("[AiModelService.downloadDataset] dataset={}", datasetId);
        if (BUILTIN_DATASET_ID.equals(datasetId)) {
            return JourneyDatasetConverter.toCsv(aiModelClient.builtinDataset().queries());
        }
        findDataset(datasetId);
        return JourneyDatasetConverter.toCsv(JourneyDatasetConverter.toQueries(journeyChoiceRecordRepository.loadRows(datasetId,
                start(fromDate, toDate), endExclusive(toDate))));
    }

    // Parses an uploaded CSV and stores it with its rows; logs who sent it. Source: SPECS 1.39, 1.43, 1.57, Q45, Q46.
    @Override
    @Transactional
    public JourneyDatasetResponse uploadDataset(String name, byte[] csv) {
        log.info("[AiModelService.uploadDataset] bytes={}", csv.length);
        rejectWhenFull();
        DatasetPayload payload = aiModelClient.parseCsv(csv);
        JourneyDatasetResponse response = store(payload, "UPLOADED", name, "Tải lên " + payload.card().nQueries() + " truy vấn");
        systemLogService.log("AiModelService", "uploadDataset", "INFO",
                "uploaded dataset " + response.datasetId() + " with " + response.nQueries() + " queries, " + csv.length + " bytes");
        return response;
    }

    // Saves a new dataset row and every row of its queries, then reads its size back. Source: SPECS 1.57.
    private JourneyDatasetResponse store(DatasetPayload payload, String source, String requestedName, String defaultName) {
        String name = requestedName == null || requestedName.isBlank() ? uniqueDatasetName(defaultName) : requestedName.trim();
        if (datasetNameTaken(name, null)) {
            throw new AppException(ErrorCode.AI_MODEL_CONFLICT, "Tên tập dữ liệu đã tồn tại");
        }
        UUID actor = currentUserService.currentUserId();
        String datasetId = "ds-" + UUID.randomUUID().toString().substring(0, 8);
        JourneyDataset dataset = journeyDatasetRepository.saveAndFlush(JourneyDataset.builder().datasetId(datasetId).datasetName(name)
                .source(source).note(payload.card().note()).cardJson(toJson(payload.card())).createdBy(actor).updatedBy(actor).build());
        List<JourneyRecordRow> rows = JourneyDatasetConverter.toRows(payload.queries(), OffsetDateTime.now(clock));
        journeyChoiceRecordRepository.insertAll(datasetId, rows, actor);
        return datasetCard(dataset);
    }

    // True when another dataset already has this name, ignoring case and extra spaces. Source: SPECS 1.47.
    private boolean datasetNameTaken(String name, String exceptDatasetId) {
        String wanted = JourneyDatasetConverter.nameKey(name);
        return journeyDatasetRepository.findAllByOrderByCreatedAtDesc().stream()
                .anyMatch(other -> !other.getDatasetId().equals(exceptDatasetId) && JourneyDatasetConverter.nameKey(other.getDatasetName()).equals(wanted));
    }

    // True when another version already shows this name, ignoring case and extra spaces. Source: SPECS 1.47.
    private boolean versionNameTaken(String name, String exceptVersionId) {
        String wanted = JourneyDatasetConverter.nameKey(name);
        return journeyModelVersionRepository.findAllByOrderByVersionNoDesc().stream()
                .anyMatch(other -> !other.getVersionId().equals(exceptVersionId) && JourneyDatasetConverter.nameKey(other.getDisplayName()).equals(wanted));
    }

    // The name the administrator typed for the new version, or "Phiên bản N" (with (2), (3)... when taken). Source: SPECS 1.47, Q85.
    private String versionNameOf(TrainModelRequest request, int versionNo) {
        String typed = request.versionName() == null ? "" : request.versionName().trim();
        return typed.isEmpty() ? uniqueVersionName("Phiên bản " + versionNo) : typed;
    }

    private JourneyDatasetResponse datasetCard(JourneyDataset dataset) {
        DatasetStats stats = journeyChoiceRecordRepository.stats(dataset.getDatasetId(), null, null);
        return journeyModelMapper.toDatasetResponse(dataset, stats, stats.nQueries() >= ENOUGH_QUERIES, seedOf(dataset));
    }

    private Integer seedOf(JourneyDataset dataset) {
        if (dataset.getCardJson() == null) {
            return null;
        }
        try {
            return objectMapper.readValue(dataset.getCardJson(), DatasetPayload.Card.class).seed();
        } catch (JsonProcessingException e) {
            return null;
        }
    }

    private JourneyDatasetRowsResponse builtinRows(int page, int size) {
        List<JourneyRecordRow> rows = new ArrayList<>();
        for (QueryRecord q : aiModelClient.builtinDataset().queries()) {
            for (int i = 0; i < q.candidates().size(); i++) {
                QueryRecord.Candidate c = q.candidates().get(i);
                rows.add(new JourneyRecordRow(q.queryId(), null, q.entitlements(), q.priority(), q.hasPeriodTicket(), q.walletLow(),
                        i + 1, i + 1, c.inVehicleMin(), c.waitMin(), c.walkMin(), c.transfers(), c.fareVnd(), null, null, null,
                        i == q.chosenIndex()));
            }
        }
        int from = Math.min(page * size, rows.size());
        int to = Math.min(from + size, rows.size());
        return new JourneyDatasetRowsResponse(rows.subList(from, to).stream().map(row -> journeyModelMapper.toRowResponse(row)).toList(), page,
                size, rows.size());
    }

    private JourneyModelCardResponse card(JourneyModelVersion version, boolean builtIn) {
        try {
            ModelCardBody body = objectMapper.readValue(version.getCardJson(), ModelCardBody.class);
            return journeyModelMapper.toCardResponse(version, body, "v" + version.getVersionNo(), builtIn);
        } catch (JsonProcessingException e) {
            throw new AppException(ErrorCode.AI_MODEL_UNAVAILABLE);
        }
    }

    // The base version of the AI image as a version that is never saved. Source: SPECS 1.55, Q67.
    private JourneyModelVersion baseVersion(boolean active) {
        TrainResult base = aiModelClient.builtinModel();
        return JourneyModelVersion.builder().versionId(BASE_VERSION_ID).versionNo(1).algorithm("LOGIT")
                .displayName("Bản gốc " + BASE_VERSION_ID).datasetId(BUILTIN_DATASET_ID)
                .datasetName(base.card().path("datasetName").asText(null)).cardJson(base.card().toString())
                .modelJson(base.model().toString()).trainedAt(parseTime(base.card().path("trainedAt").asText(null))).active(active)
                .build();
    }

    private OffsetDateTime parseTime(String text) {
        return text == null ? null : OffsetDateTime.parse(text);
    }

    private void rejectBase(String versionId) {
        if (BASE_VERSION_ID.equals(versionId)) {
            throw new AppException(ErrorCode.AI_MODEL_CONFLICT, "Không sửa hoặc xóa được phiên bản gốc");
        }
    }

    private void rejectWhenFull() {
        if (journeyDatasetRepository.countBySourceNot("REAL") >= MAX_DATASETS) {
            throw new AppException(ErrorCode.AI_MODEL_CONFLICT, "Đã đủ " + MAX_DATASETS + " tập dữ liệu: hãy xóa bớt trước khi thêm");
        }
    }

    private JourneyDataset findDataset(String datasetId) {
        return journeyDatasetRepository.findById(datasetId).orElseThrow(() -> new AppException(ErrorCode.AI_MODEL_NOT_FOUND));
    }

    private JourneyModelVersion findVersion(String versionId) {
        return journeyModelVersionRepository.findById(versionId).orElseThrow(() -> new AppException(ErrorCode.AI_MODEL_NOT_FOUND));
    }

    private String uniqueDatasetName(String base) {
        String name = base;
        for (int n = 2; journeyDatasetRepository.existsByDatasetNameIgnoreCase(name); n++) {
            name = base + " (" + n + ")";
        }
        return name;
    }

    private String uniqueVersionName(String base) {
        String name = base;
        for (int n = 2; journeyModelVersionRepository.existsByDisplayNameIgnoreCase(name); n++) {
            name = base + " (" + n + ")";
        }
        return name;
    }

    // First instant of the first day, Vietnam time; the range must not end before it starts. Source: PLAN 12.8.
    private OffsetDateTime start(LocalDate from, LocalDate to) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new AppException(ErrorCode.INVALID_KEY, "Từ ngày phải trước hoặc bằng đến ngày");
        }
        return from == null ? null : from.atStartOfDay(LedgerBusinessDate.VIETNAM).toOffsetDateTime();
    }

    // First instant after the last day, so the last day counts whole. Source: PLAN 12.8.
    private OffsetDateTime endExclusive(LocalDate to) {
        return to == null ? null : to.plusDays(1).atStartOfDay(LedgerBusinessDate.VIETNAM).toOffsetDateTime();
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("cannot serialize the dataset card", e);
        }
    }
}
