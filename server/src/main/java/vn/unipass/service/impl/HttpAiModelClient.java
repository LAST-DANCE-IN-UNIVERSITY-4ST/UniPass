package vn.unipass.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import vn.unipass.config.AiRecommendationProperties;
import vn.unipass.dto.request.aimodel.SimulateDatasetRequest;
import vn.unipass.dto.request.aimodel.TrainModelRequest;
import vn.unipass.dto.request.aimodel.UpdateVersionRequest;
import vn.unipass.dto.response.aimodel.JourneyDatasetResponse;
import vn.unipass.dto.response.aimodel.JourneyDatasetRowsResponse;
import vn.unipass.dto.response.aimodel.JourneyModelCardResponse;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.service.AiModelClient;

/**
 * Calls the FastAPI endpoints for the journey-ranking datasets, training and versions (ADR-0003 extended by .vibe/UNI-91 Q34).
 * Writes use the long timeout. The AI service being down is a 503 to the caller; a refusal of the service (busy or at a limit: 409,
 * bad data: 422) keeps the plain message the service gave, a missing dataset or version is a 404 (SPECS 1.36 to 1.41).
 */
@Slf4j
@Service
public class HttpAiModelClient implements AiModelClient {

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final int DEFAULT_SEED = 42;

    private final RestTemplate readRestTemplate;
    private final RestTemplate writeRestTemplate;
    private final AiRecommendationProperties properties;

    public HttpAiModelClient(@Qualifier("aiRecommendationRestTemplate") RestTemplate readRestTemplate,
                             @Qualifier("aiTrainRestTemplate") RestTemplate writeRestTemplate,
                             AiRecommendationProperties properties) {
        this.readRestTemplate = readRestTemplate;
        this.writeRestTemplate = writeRestTemplate;
        this.properties = properties;
    }

    // Reads the card of the version in service from GET /journeys/model. Source: SPECS 1.30.
    @Override
    public JourneyModelCardResponse fetchActiveCard() {
        return call("GET /journeys/model", () -> required(readRestTemplate.getForObject(url("/journeys/model"),
                JourneyModelCardResponse.class)));
    }

    // Lists every version from GET /journeys/versions. Source: SPECS 1.41.
    @Override
    public List<JourneyModelCardResponse> listVersions() {
        return call("GET /journeys/versions", () -> required(readRestTemplate.exchange(url("/journeys/versions"), HttpMethod.GET,
                null, new ParameterizedTypeReference<List<JourneyModelCardResponse>>() { }).getBody()));
    }

    // Puts a version in service with POST /journeys/versions/{id}/activate. Source: SPECS 1.41, Q47.
    @Override
    public JourneyModelCardResponse activateVersion(String versionId) {
        return call("POST /journeys/versions/{id}/activate", () -> required(writeRestTemplate.postForObject(
                url("/journeys/versions/{id}/activate"), null, JourneyModelCardResponse.class, versionId)));
    }

    // Changes the display name and note with PUT /journeys/versions/{id}. Source: SPECS 1.45.
    @Override
    public JourneyModelCardResponse updateVersion(String versionId, UpdateVersionRequest request) {
        UpdateVersionRequest body = new UpdateVersionRequest(request.label() == null ? "" : request.label(),
                request.description() == null ? "" : request.description());
        return call("PUT /journeys/versions/{id}", () -> required(writeRestTemplate.exchange(url("/journeys/versions/{id}"),
                HttpMethod.PUT, new HttpEntity<>(body), JourneyModelCardResponse.class, versionId).getBody()));
    }

    // Deletes a version with DELETE /journeys/versions/{id}; the service refuses the one in service with 409. Source: SPECS 1.46.
    @Override
    public void deleteVersion(String versionId) {
        call("DELETE /journeys/versions/{id}", () -> {
            writeRestTemplate.delete(url("/journeys/versions/{id}"), versionId);
            return Boolean.TRUE;
        });
    }

    // Trains with POST /journeys/train and returns the new version's card. Source: SPECS 1.40.
    @Override
    public JourneyModelCardResponse train(TrainModelRequest request) {
        return call("POST /journeys/train", () -> required(writeRestTemplate.postForObject(url("/journeys/train"), request,
                JourneyModelCardResponse.class)));
    }

    // Lists datasets from GET /journeys/datasets. Source: SPECS 1.36.
    @Override
    public List<JourneyDatasetResponse> listDatasets() {
        return call("GET /journeys/datasets", () -> required(readRestTemplate.exchange(url("/journeys/datasets"), HttpMethod.GET,
                null, new ParameterizedTypeReference<List<JourneyDatasetResponse>>() { }).getBody()));
    }

    // Deletes a dataset with DELETE /journeys/datasets/{id}; the service refuses the built-in one with 409. Source: SPECS 1.48.
    @Override
    public void deleteDataset(String datasetId) {
        call("DELETE /journeys/datasets/{id}", () -> {
            writeRestTemplate.delete(url("/journeys/datasets/{id}"), datasetId);
            return Boolean.TRUE;
        });
    }

    // Reads one page of the rows of a dataset from GET /journeys/datasets/{id}/rows. Source: SPECS 1.37.
    @Override
    public JourneyDatasetRowsResponse getDatasetRows(String datasetId, int page, int size) {
        return call("GET /journeys/datasets/{id}/rows", () -> required(readRestTemplate.getForObject(
                url("/journeys/datasets/{id}/rows?page={page}&size={size}"), JourneyDatasetRowsResponse.class, datasetId, page, size)));
    }

    // Creates a simulated dataset with POST /journeys/datasets/simulate; the seed defaults to 42. Source: SPECS 1.38.
    @Override
    public JourneyDatasetResponse simulateDataset(SimulateDatasetRequest request) {
        SimulateDatasetRequest body = new SimulateDatasetRequest(request.name() == null ? "" : request.name(), request.nQueries(),
                request.shares(), request.seed() == null ? DEFAULT_SEED : request.seed());
        return call("POST /journeys/datasets/simulate", () -> required(writeRestTemplate.postForObject(
                url("/journeys/datasets/simulate"), body, JourneyDatasetResponse.class)));
    }

    // Sends a CSV as the request body (text/csv) to POST /journeys/datasets/upload. Source: SPECS 1.39, Q45.
    @Override
    public JourneyDatasetResponse uploadDataset(String name, byte[] csv) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("text/csv"));
        return call("POST /journeys/datasets/upload", () -> required(writeRestTemplate.exchange(
                url("/journeys/datasets/upload?name={name}"), HttpMethod.POST, new HttpEntity<>(csv, headers),
                JourneyDatasetResponse.class, name == null ? "" : name).getBody()));
    }

    private String url(String path) {
        return properties.serviceUrl() + path;
    }

    private <T> T required(T body) {
        if (body == null) {
            throw new RestClientException("empty response body");
        }
        return body;
    }

    private <T> T call(String what, java.util.function.Supplier<T> request) {
        log.info("[AiModelClient] {}", what);
        try {
            return request.get();
        } catch (RestClientException e) {
            throw translate(what, e);
        }
    }

    private AppException translate(String what, RestClientException e) {
        log.warn("[AiModelClient] {} failed: {}", what, e.getMessage());
        if (e instanceof HttpStatusCodeException status) {
            String detail = detail(status);
            if (status.getStatusCode() == HttpStatus.NOT_FOUND) {
                return new AppException(ErrorCode.AI_MODEL_NOT_FOUND);
            }
            if (status.getStatusCode() == HttpStatus.CONFLICT) {
                return detail == null ? new AppException(ErrorCode.AI_MODEL_CONFLICT)
                        : new AppException(ErrorCode.AI_MODEL_CONFLICT, detail);
            }
            if (status.getStatusCode() == HttpStatus.UNPROCESSABLE_ENTITY) {
                return detail == null ? new AppException(ErrorCode.AI_MODEL_DATASET_INVALID)
                        : new AppException(ErrorCode.AI_MODEL_DATASET_INVALID, detail);
            }
        }
        return new AppException(ErrorCode.AI_MODEL_UNAVAILABLE);
    }

    // The plain message of the AI service, when it sent one as text; its own validation errors are lists and are not relayed.
    private String detail(HttpStatusCodeException e) {
        try {
            JsonNode detail = JSON.readTree(e.getResponseBodyAsString()).get("detail");
            return detail != null && detail.isTextual() ? detail.asText() : null;
        } catch (Exception ignored) {
            return null;
        }
    }
}
