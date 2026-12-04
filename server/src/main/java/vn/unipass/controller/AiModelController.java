package vn.unipass.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import vn.unipass.constant.ResponseMessage;
import vn.unipass.dto.request.aimodel.RenameDatasetRequest;
import vn.unipass.dto.request.aimodel.TrainModelRequest;
import vn.unipass.dto.request.aimodel.UpdateVersionRequest;
import vn.unipass.dto.response.ApiResponse;
import vn.unipass.dto.response.aimodel.JourneyDatasetResponse;
import vn.unipass.dto.response.aimodel.JourneyDatasetRowsResponse;
import vn.unipass.dto.response.aimodel.JourneyModelCardResponse;
import vn.unipass.dto.response.aimodel.TrainingProgressResponse;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.service.AiModelService;

@Tag(name = "AI model", description = "Admin screen of the journey-ranking model: datasets, training, versions and the model in service (UNI-91). Staff only.")
@RestController
@RequestMapping("/ai-models/journey-ranking")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class AiModelController {

    AiModelService aiModelService;

    @Operation(summary = "Card of the version in service",
            description = "Returns the version that ranks journeys now (a trained one, or the base version of the AI image): dataset and date range "
                    + "trained on, weights (common and per entitlement) and the held-out Top-1, MRR and NDCG@3 of four rankers. Requires AI:READ. "
                    + "Read only; never touches money.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "The model card."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller lacks AI:READ."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "503", description = "The AI service is down.")})
    @PreAuthorize("hasAuthority('AI:READ')")
    @GetMapping
    public ApiResponse<JourneyModelCardResponse> card() {
        return ApiResponse.success(ResponseMessage.AI_MODEL_CARD_SUCCESS, aiModelService.getJourneyRankingCard());
    }

    @Operation(summary = "List versions",
            description = "Every trained version newest first, then the base version of the AI image (builtIn = true), with `active` on the one in service. Requires AI:READ.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller lacks AI:READ.")})
    @PreAuthorize("hasAuthority('AI:READ')")
    @GetMapping("/versions")
    public ApiResponse<List<JourneyModelCardResponse>> versions() {
        return ApiResponse.success(ResponseMessage.AI_MODEL_VERSION_LIST_SUCCESS, aiModelService.listVersions());
    }

    @Operation(summary = "Put a version in service",
            description = "Makes the version rank journeys from now on; choosing the base version or an older one goes back to it. Requires AI:MANAGE. "
                    + "Writes a business-log row with who did it. Never touches money.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller lacks AI:MANAGE."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No such version."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "503", description = "The AI service is down (only when the base version is chosen).")})
    @PreAuthorize("hasAuthority('AI:MANAGE')")
    @PostMapping("/versions/{versionId}/activate")
    public ApiResponse<JourneyModelCardResponse> activate(@PathVariable String versionId) {
        return ApiResponse.success(ResponseMessage.AI_MODEL_ACTIVATE_SUCCESS, aiModelService.activateVersion(versionId));
    }

    @Operation(summary = "Rename or annotate a version",
            description = "Changes only the display name (at most 80 characters, unique) and the note (at most 300) of a trained version; the dataset, "
                    + "weights and numbers do not change. The base version cannot be changed. Requires AI:MANAGE. Writes a business-log row with who did it.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller lacks AI:MANAGE."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No such version."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "The name is taken or the version is the base one.")})
    @PreAuthorize("hasAuthority('AI:MANAGE')")
    @PatchMapping("/versions/{versionId}")
    public ApiResponse<JourneyModelCardResponse> updateVersion(@PathVariable String versionId,
                                                               @Valid @RequestBody UpdateVersionRequest request) {
        return ApiResponse.success(ResponseMessage.AI_MODEL_VERSION_UPDATED, aiModelService.updateVersion(versionId, request));
    }

    @Operation(summary = "Delete a version",
            description = "Deletes a trained version. The version in service and the base version cannot be deleted. A deleted version number is "
                    + "not given again. Requires AI:MANAGE. Writes a business-log row with who did it.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller lacks AI:MANAGE."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No such version."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "The version is in service or is the base one.")})
    @PreAuthorize("hasAuthority('AI:MANAGE')")
    @DeleteMapping("/versions/{versionId}")
    public ApiResponse<Void> deleteVersion(@PathVariable String versionId) {
        aiModelService.deleteVersion(versionId);
        return ApiResponse.success(ResponseMessage.AI_MODEL_VERSION_DELETED, null);
    }

    @Operation(summary = "Progress of the training run",
            description = "The step the latest training run is on (LOAD_DATA, TRAIN, SAVE), each with its state and milliseconds, so the screen can show the "
                    + "process while a run is going on. IDLE when no run happened since the server started. Requires AI:READ. Read only.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller lacks AI:READ.")})
    @PreAuthorize("hasAuthority('AI:READ')")
    @GetMapping("/train/status")
    public ApiResponse<TrainingProgressResponse> trainStatus() {
        return ApiResponse.success(ResponseMessage.AI_MODEL_TRAIN_STATUS_SUCCESS, aiModelService.getTrainingProgress());
    }

    @Operation(summary = "Train a new version",
            description = "Trains the LOGIT model (the only algorithm) on the chosen dataset, optionally only on queries searched between two days "
                    + "(Vietnam time, both days included), splits them by query into train and test (trainPercent 50 to 95, default 80), fits for at most "
                    + "maxIterations Newton steps (10 to 100, default 50) and saves a new version. Only queries with a chosen journey count. Fewer than 300 queries "
                    + "give a warning on the card; fewer than 10 are refused. The version in service does not change. Requires AI:MANAGE. "
                    + "Writes a business-log row with who asked. Never touches money.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller lacks AI:MANAGE."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No such dataset."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409",
                    description = "Another training is running, or 20 versions already exist."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "422", description = "The range has too few queries."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "503", description = "The AI service is down.")})
    @PreAuthorize("hasAuthority('AI:MANAGE')")
    @PostMapping("/train")
    public ApiResponse<JourneyModelCardResponse> train(@Valid @RequestBody TrainModelRequest request) {
        return ApiResponse.success(ResponseMessage.AI_MODEL_TRAIN_SUCCESS, aiModelService.trainModel(request));
    }

    @Operation(summary = "List datasets",
            description = "The real data, then the others newest first. The base set of the AI image is not listed. Requires AI:READ.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller lacks AI:READ.")})
    @PreAuthorize("hasAuthority('AI:READ')")
    @GetMapping("/datasets")
    public ApiResponse<List<JourneyDatasetResponse>> datasets() {
        return ApiResponse.success(ResponseMessage.AI_MODEL_DATASET_LIST_SUCCESS, aiModelService.listDatasets());
    }

    @Operation(summary = "Rows of a dataset",
            description = "One page of the journey rows of the dataset (searched time, entitlement codes, minutes, transfers, fare as the server "
                    + "computed it, and whether it was chosen), newest query first, 20 per page by default, at most 100. fromDate and toDate "
                    + "(Vietnam time, both days included) keep only queries searched in that range; query keeps the queries whose id contains the text and entitlement "
                    + "those whose entitlement codes include that code (the total counts only the matching rows). Requires AI:READ.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "fromDate is after toDate."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller lacks AI:READ."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No such dataset.")})
    @PreAuthorize("hasAuthority('AI:READ')")
    @GetMapping("/datasets/{datasetId}/rows")
    public ApiResponse<JourneyDatasetRowsResponse> datasetRows(@PathVariable String datasetId,
                                                              @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
                                                              @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
                                                              @RequestParam(required = false) @Size(max = 100) String query,
                                                              @RequestParam(required = false) @Size(max = 60) String entitlement,
                                                              @RequestParam(defaultValue = "0") @Min(0) int page,
                                                              @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ApiResponse.success(ResponseMessage.AI_MODEL_DATASET_SUCCESS,
                aiModelService.getDatasetRows(datasetId, fromDate, toDate, query, entitlement, page, size));
    }

    @Operation(summary = "Download a dataset (CSV)",
            description = "The dataset, optionally only the queries searched between fromDate and toDate (Vietnam time, both days included), as a "
                    + "UTF-8 CSV that the upload accepts again. Requires AI:MANAGE.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller lacks AI:MANAGE."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No such dataset.")})
    @PreAuthorize("hasAuthority('AI:MANAGE')")
    @GetMapping("/datasets/{datasetId}/download")
    public ResponseEntity<byte[]> download(@PathVariable String datasetId,
                                           @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
                                           @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate) {
        byte[] csv = aiModelService.downloadDataset(datasetId, fromDate, toDate).getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(datasetId + ".csv").build().toString())
                .contentType(MediaType.parseMediaType("text/csv")).body(csv);
    }

    @Operation(summary = "Rename a dataset",
            description = "Changes only the name (at most 80 characters, unique) of a dataset; its rows do not change. The base set and the real data "
                    + "cannot be renamed. Requires AI:MANAGE. Writes a business-log row with who did it.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller lacks AI:MANAGE."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No such dataset."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "The name is taken, or the dataset is the base set or the real data.")})
    @PreAuthorize("hasAuthority('AI:MANAGE')")
    @PatchMapping("/datasets/{datasetId}")
    public ApiResponse<JourneyDatasetResponse> renameDataset(@PathVariable String datasetId, @Valid @RequestBody RenameDatasetRequest request) {
        return ApiResponse.success(ResponseMessage.AI_MODEL_DATASET_UPDATED, aiModelService.renameDataset(datasetId, request));
    }

    @Operation(summary = "Delete a dataset",
            description = "Deletes a dataset and its rows. The base set and the real data cannot be deleted. Versions already trained from the dataset "
                    + "stay. Requires AI:MANAGE. Writes a business-log row with who did it.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller lacks AI:MANAGE."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No such dataset."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "The dataset is the base set or the real data.")})
    @PreAuthorize("hasAuthority('AI:MANAGE')")
    @DeleteMapping("/datasets/{datasetId}")
    public ApiResponse<Void> deleteDataset(@PathVariable String datasetId) {
        aiModelService.deleteDataset(datasetId);
        return ApiResponse.success(ResponseMessage.AI_MODEL_DATASET_DELETED, null);
    }

    @Operation(summary = "Delete one query of a dataset",
            description = "Deletes every journey row of one query (all rows with that QueryId) from a dataset, for example a wrong query of the real data. "
                    + "The base set cannot be changed. Requires AI:MANAGE. Writes a business-log row with who did it.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller lacks AI:MANAGE."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No such dataset or query."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "The dataset is the base set.")})
    @PreAuthorize("hasAuthority('AI:MANAGE')")
    @DeleteMapping("/datasets/{datasetId}/queries/{queryId}")
    public ApiResponse<Void> deleteQuery(@PathVariable String datasetId, @PathVariable String queryId) {
        aiModelService.deleteQuery(datasetId, queryId);
        return ApiResponse.success(ResponseMessage.AI_MODEL_QUERY_DELETED, null);
    }

    @Operation(summary = "Upload a dataset (CSV)",
            description = "Sends a UTF-8 CSV (at most 5 MB and 20,000 rows) with the columns query_id, searched_at (may be empty), entitlements (codes "
                    + "joined by |, may be empty), priority, has_period_ticket, wallet_low, candidate_id, in_vehicle_min, wait_min, walk_min, transfers, "
                    + "fare_vnd, chosen. Every query needs two or more journeys and exactly one chosen row. The id is made by the system. "
                    + "Requires AI:MANAGE. Never touches money.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller lacks AI:MANAGE."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "20 datasets already exist, or the name is taken."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "422",
                    description = "The file is empty, too big or not valid; the message names the first bad line."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "503", description = "The AI service is down.")})
    @PreAuthorize("hasAuthority('AI:MANAGE')")
    @PostMapping(value = "/datasets/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<JourneyDatasetResponse> upload(@RequestPart("file") MultipartFile file,
                                                      @RequestParam(defaultValue = "") String name) {
        if (file.isEmpty()) {
            throw new AppException(ErrorCode.AI_MODEL_DATASET_INVALID, "Tệp tải lên đang trống");
        }
        try {
            return ApiResponse.success(ResponseMessage.AI_MODEL_DATASET_CREATED,
                    aiModelService.uploadDataset(name, file.getBytes()));
        } catch (IOException e) {
            throw new AppException(ErrorCode.AI_MODEL_DATASET_INVALID, "Không đọc được tệp tải lên");
        }
    }
}
