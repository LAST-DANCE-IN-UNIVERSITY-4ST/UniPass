package vn.unipass.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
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
import vn.unipass.domain.journey.DatasetPayload;
import vn.unipass.domain.journey.QueryRecord;
import vn.unipass.domain.journey.TrainOptions;
import vn.unipass.domain.journey.TrainResult;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.service.AiModelClient;

/**
 * Calls the stateless FastAPI endpoints of the journey-ranking model: the built-in dataset and model, CSV parsing and
 * training (ADR-0003 extended by .vibe/UNI-91 Q34, Q65). Writes use the long timeout. The AI service being down is a 503 to the caller; a
 * refusal of the service (busy: 409, bad data: 422) keeps the plain message the service gave (SPECS 1.39, 1.54).
 */
@Slf4j
@Service
public class HttpAiModelClient implements AiModelClient {

    private static final MediaType TEXT_CSV = MediaType.parseMediaType("text/csv");

    private final ObjectMapper json;
    private final RestTemplate readRestTemplate;
    private final RestTemplate writeRestTemplate;
    private final AiRecommendationProperties properties;

    public HttpAiModelClient(ObjectMapper json, @Qualifier("aiRecommendationRestTemplate") RestTemplate readRestTemplate,
                             @Qualifier("aiTrainRestTemplate") RestTemplate writeRestTemplate,
                             AiRecommendationProperties properties) {
        this.json = json;
        this.readRestTemplate = readRestTemplate;
        this.writeRestTemplate = writeRestTemplate;
        this.properties = properties;
    }

    // Reads the built-in dataset from GET /journeys/builtin/dataset. Source: SPECS 1.53, Q67.
    @Override
    public DatasetPayload builtinDataset() {
        return call("GET /journeys/builtin/dataset", () -> required(readRestTemplate.getForObject(
                url("/journeys/builtin/dataset"), DatasetPayload.class)));
    }

    // Reads the base model from GET /journeys/builtin/model. Source: SPECS 1.55, Q67.
    @Override
    public TrainResult builtinModel() {
        return call("GET /journeys/builtin/model", () -> {
            JsonNode body = required(readRestTemplate.getForObject(url("/journeys/builtin/model"), JsonNode.class));
            return new TrainResult(body.get("card"), body.get("model"));
        });
    }

    // Sends a CSV as the request body (text/csv) to POST /journeys/datasets/parse. Source: SPECS 1.39, Q45.
    @Override
    public DatasetPayload parseCsv(byte[] csv) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(TEXT_CSV);
        return call("POST /journeys/datasets/parse", () -> required(writeRestTemplate.exchange(url("/journeys/datasets/parse"),
                HttpMethod.POST, new HttpEntity<>(csv, headers), DatasetPayload.class).getBody()));
    }

    // Trains with POST /journeys/train on the queries sent, with the options chosen. Source: SPECS 1.54, 1.57, 1.60, 1.63.
    @Override
    public TrainResult train(List<QueryRecord> queries, String dataSource, TrainOptions options) {
        Map<String, Object> body = new java.util.LinkedHashMap<>();
        body.put("queries", queries);
        body.put("dataSource", dataSource);
        body.put("algorithm", "LOGIT");
        body.put("trainPercent", options.trainPercent());
        body.put("maxIterations", options.maxIterations());
        if (options.initialBetas() != null) {
            body.put("initialBetas", options.initialBetas());
        }
        if (options.l2Common() != null) {
            body.put("l2Common", options.l2Common());
        }
        if (options.l2Entitlement() != null) {
            body.put("l2Entitlement", options.l2Entitlement());
        }
        return call("POST /journeys/train", () -> {
            JsonNode answer = required(writeRestTemplate.postForObject(url("/journeys/train"), body, JsonNode.class));
            return new TrainResult(answer.get("card"), answer.get("model"));
        });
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
            JsonNode detail = json.readTree(e.getResponseBodyAsString()).get("detail");
            return detail != null && detail.isTextual() ? detail.asText() : null;
        } catch (Exception ignored) {
            return null;
        }
    }
}
