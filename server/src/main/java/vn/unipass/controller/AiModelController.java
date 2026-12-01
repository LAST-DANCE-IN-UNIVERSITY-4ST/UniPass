package vn.unipass.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.io.IOException;
import java.util.List;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.http.MediaType;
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
import vn.unipass.dto.request.aimodel.SimulateDatasetRequest;
import vn.unipass.dto.request.aimodel.TrainModelRequest;
import vn.unipass.dto.request.aimodel.UpdateVersionRequest;
import vn.unipass.dto.response.ApiResponse;
import vn.unipass.dto.response.aimodel.JourneyDatasetResponse;
import vn.unipass.dto.response.aimodel.JourneyDatasetRowsResponse;
import vn.unipass.dto.response.aimodel.JourneyModelCardResponse;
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
            description = "Returns the version that answers /journeys/rank now: algorithm, dataset, weights or feature importance, and the "
                    + "held-out Top-1, MRR and NDCG@3 of four rankers. Requires AI:READ. Read only; never touches money.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "The model card."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller lacks AI:READ."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "503",
                    description = "The AI service is down or no version has been trained.")})
    @PreAuthorize("hasAuthority('AI:READ')")
    @GetMapping
    public ApiResponse<JourneyModelCardResponse> card() {
        return ApiResponse.success(ResponseMessage.AI_MODEL_CARD_SUCCESS, aiModelService.getJourneyRankingCard());
    }

    @Operation(summary = "List versions", description = "Every trained version, newest first, with `active` on the one in service. Requires AI:READ.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller lacks AI:READ."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "503", description = "The AI service is down.")})
    @PreAuthorize("hasAuthority('AI:READ')")
    @GetMapping("/versions")
    public ApiResponse<List<JourneyModelCardResponse>> versions() {
        return ApiResponse.success(ResponseMessage.AI_MODEL_VERSION_LIST_SUCCESS, aiModelService.listVersions());
    }

    @Operation(summary = "Put a version in service",
            description = "Makes the version answer /journeys/rank from now on; choosing an older version goes back to it. Requires AI:MANAGE. "
                    + "Writes a business-log row with who did it. Never touches money.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller lacks AI:MANAGE."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No such version."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "503", description = "The AI service is down.")})
    @PreAuthorize("hasAuthority('AI:MANAGE')")
    @PostMapping("/versions/{versionId}/activate")
    public ApiResponse<JourneyModelCardResponse> activate(@PathVariable String versionId) {
        return ApiResponse.success(ResponseMessage.AI_MODEL_ACTIVATE_SUCCESS, aiModelService.activateVersion(versionId));
    }

    @Operation(summary = "Rename or annotate a version",
            description = "Changes only the display name (at most 80 characters) and the note (at most 300) of a version; the algorithm, dataset, "
                    + "weights and numbers do not change. Requires AI:MANAGE. Writes a business-log row with who did it.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller lacks AI:MANAGE."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No such version."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "503", description = "The AI service is down.")})
    @PreAuthorize("hasAuthority('AI:MANAGE')")
    @PatchMapping("/versions/{versionId}")
    public ApiResponse<JourneyModelCardResponse> updateVersion(@PathVariable String versionId,
                                                               @Valid @RequestBody UpdateVersionRequest request) {
        return ApiResponse.success(ResponseMessage.AI_MODEL_VERSION_UPDATED, aiModelService.updateVersion(versionId, request));
    }

    @Operation(summary = "Delete a version",
            description = "Deletes a version and its files. The version in service cannot be deleted: put another version in service first. "
                    + "A deleted version number is not given again. Requires AI:MANAGE. Writes a business-log row with who did it.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller lacks AI:MANAGE."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No such version."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "The version is in service."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "503", description = "The AI service is down.")})
    @PreAuthorize("hasAuthority('AI:MANAGE')")
    @DeleteMapping("/versions/{versionId}")
    public ApiResponse<Void> deleteVersion(@PathVariable String versionId) {
        aiModelService.deleteVersion(versionId);
        return ApiResponse.success(ResponseMessage.AI_MODEL_VERSION_DELETED, null);
    }

    @Operation(summary = "Train a new version",
            description = "Trains the chosen algorithm (LOGIT, DECISION_TREE, RANDOM_FOREST or GRADIENT_BOOSTING) on the chosen dataset and saves "
                    + "a new version. The version in service does not change (the first version ever trained is put in service by itself). "
                    + "Requires AI:MANAGE. Writes a business-log row with who asked. Never touches money.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller lacks AI:MANAGE."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No such dataset."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409",
                    description = "Another training or change is running, or 20 versions already exist."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "422", description = "The dataset has too few queries."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "503", description = "The AI service is down.")})
    @PreAuthorize("hasAuthority('AI:MANAGE')")
    @PostMapping("/train")
    public ApiResponse<JourneyModelCardResponse> train(@Valid @RequestBody TrainModelRequest request) {
        return ApiResponse.success(ResponseMessage.AI_MODEL_TRAIN_SUCCESS, aiModelService.trainModel(request));
    }

    @Operation(summary = "List datasets", description = "The built-in dataset first, then the newest. Requires AI:READ.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller lacks AI:READ."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "503", description = "The AI service is down.")})
    @PreAuthorize("hasAuthority('AI:READ')")
    @GetMapping("/datasets")
    public ApiResponse<List<JourneyDatasetResponse>> datasets() {
        return ApiResponse.success(ResponseMessage.AI_MODEL_DATASET_LIST_SUCCESS, aiModelService.listDatasets());
    }

    @Operation(summary = "Rows of a dataset",
            description = "One page of the candidate rows of the dataset (minutes on the vehicle, waiting, walking, transfers, fare as the server "
                    + "computed it, and whether the passenger chose it), 20 per page by default, at most 100. Requires AI:READ.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller lacks AI:READ."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No such dataset."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "503", description = "The AI service is down.")})
    @PreAuthorize("hasAuthority('AI:READ')")
    @GetMapping("/datasets/{datasetId}/rows")
    public ApiResponse<JourneyDatasetRowsResponse> datasetRows(@PathVariable String datasetId,
                                                              @RequestParam(defaultValue = "0") @Min(0) int page,
                                                              @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ApiResponse.success(ResponseMessage.AI_MODEL_DATASET_SUCCESS, aiModelService.getDatasetRows(datasetId, page, size));
    }

    @Operation(summary = "Delete a dataset",
            description = "Deletes a dataset and its files. The built-in dataset cannot be deleted. Versions already trained from the dataset are "
                    + "not changed. Requires AI:MANAGE. Writes a business-log row with who did it.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller lacks AI:MANAGE."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No such dataset."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "The dataset is the built-in one."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "503", description = "The AI service is down.")})
    @PreAuthorize("hasAuthority('AI:MANAGE')")
    @DeleteMapping("/datasets/{datasetId}")
    public ApiResponse<Void> deleteDataset(@PathVariable String datasetId) {
        aiModelService.deleteDataset(datasetId);
        return ApiResponse.success(ResponseMessage.AI_MODEL_DATASET_DELETED, null);
    }

    @Operation(summary = "Create a simulated dataset",
            description = "Draws the chosen number of queries from the real candidates and lets four simulated passenger groups with the chosen "
                    + "shares pick one. The same seed gives the same dataset. Requires AI:MANAGE. At most 20 extra datasets. Never touches money.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller lacks AI:MANAGE."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "20 extra datasets already exist."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "422",
                    description = "More queries than are available, or the shares do not add up to 100."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "503", description = "The AI service is down.")})
    @PreAuthorize("hasAuthority('AI:MANAGE')")
    @PostMapping("/datasets/simulate")
    public ApiResponse<JourneyDatasetResponse> simulate(@Valid @RequestBody SimulateDatasetRequest request) {
        return ApiResponse.success(ResponseMessage.AI_MODEL_DATASET_CREATED, aiModelService.simulateDataset(request));
    }

    @Operation(summary = "Upload a dataset (CSV)",
            description = "Sends a UTF-8 CSV (at most 5 MB and 20,000 rows) with the columns query_id, group, priority, has_period_ticket, "
                    + "wallet_low, candidate_id, in_vehicle_min, wait_min, walk_min, transfers, fare_vnd, chosen. Every query needs two or more "
                    + "candidates and exactly one chosen row. The id is made by the system. Requires AI:MANAGE. Never touches money.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller lacks AI:MANAGE."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "20 extra datasets already exist."),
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
