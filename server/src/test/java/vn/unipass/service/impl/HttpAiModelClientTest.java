package vn.unipass.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;
import vn.unipass.config.AiRecommendationProperties;
import vn.unipass.domain.journey.DatasetPayload;
import vn.unipass.domain.journey.QueryRecord;
import vn.unipass.domain.journey.TrainResult;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;

/**
 * UNI-91 TEST.md T99, T109, T116: paths, bodies and error translation of the client of the stateless AI service (SPECS 1.38 to 1.57).
 * No Spring context: a RestTemplate bound to a mock server.
 */
class HttpAiModelClientTest {

    private static final String DATASET = "{\"card\":{\"name\":\"Tập\",\"source\":\"SIMULATED\",\"nQueries\":1,\"nRows\":2,"
            + "\"entitlementCounts\":{\"FREE_POOR\":1},\"enoughData\":false,\"seed\":42,\"note\":\"\"},\"queries\":[{\"queryId\":\"S1\","
            + "\"searchedAt\":null,\"entitlements\":[\"FREE_POOR\"],\"priority\":\"BALANCED\",\"hasPeriodTicket\":false,\"walletLow\":false,"
            + "\"candidates\":[{\"id\":\"J1\",\"inVehicleMin\":30,\"waitMin\":5,\"walkMin\":2,\"transfers\":1,\"fareVnd\":8595},"
            + "{\"id\":\"J2\",\"inVehicleMin\":25,\"waitMin\":9,\"walkMin\":4,\"transfers\":2,\"fareVnd\":18625}],\"chosenIndex\":0}]}";

    private MockRestServiceServer server;
    private HttpAiModelClient client;

    @BeforeEach
    void setUp() {
        RestTemplate rest = new RestTemplate();
        server = MockRestServiceServer.bindTo(rest).build();
        client = new HttpAiModelClient(new ObjectMapper(), rest, rest, new AiRecommendationProperties("http://ai", 500, 500));
    }

    private static ErrorCode codeOf(Throwable error) {
        return ((AppException) error).getErrorCode();
    }

    @Test
    @DisplayName("the base dataset is read from GET /journeys/builtin/dataset")
    void readsBuiltinDataset() {
        server.expect(requestTo("http://ai/journeys/builtin/dataset")).andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(DATASET, MediaType.APPLICATION_JSON));

        DatasetPayload payload = client.builtinDataset();

        assertThat(payload.queries()).hasSize(1);
        assertThat(payload.queries().get(0).candidates().get(0).fareVnd()).isEqualTo(8595L);
        assertThat(payload.card().entitlementCounts()).containsEntry("FREE_POOR", 1);
    }

    @Test
    @DisplayName("the base model is read from GET /journeys/builtin/model as a card and its weights")
    void readsBuiltinModel() {
        server.expect(requestTo("http://ai/journeys/builtin/model")).andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("{\"card\":{\"versionId\":\"v001-logit\"},\"model\":{\"wait\":0.1}}", MediaType.APPLICATION_JSON));

        TrainResult result = client.builtinModel();

        assertThat(result.card().get("versionId").asText()).isEqualTo("v001-logit");
        assertThat(result.model().get("wait").asDouble()).isEqualTo(0.1);
    }

    @Test
    @DisplayName("T99: the CSV goes to the AI service as text/csv, byte for byte")
    void parsesTheCsvBytes() {
        byte[] csv = "query_id,searched_at\nQ1,\n".getBytes(StandardCharsets.UTF_8);
        server.expect(requestTo("http://ai/journeys/datasets/parse")).andExpect(method(HttpMethod.POST))
                .andExpect(header("Content-Type", "text/csv")).andExpect(content().bytes(csv))
                .andRespond(withSuccess(DATASET, MediaType.APPLICATION_JSON));

        assertThat(client.parseCsv(csv).card().source()).isEqualTo("SIMULATED");
        server.verify();
    }

    @Test
    @DisplayName("training sends the queries, the data source and the algorithm LOGIT, and reads the card and weights")
    void trains() {
        QueryRecord query = new QueryRecord("Q1", null, List.of("FREE_POOR"), "BALANCED", false, false,
                List.of(new QueryRecord.Candidate("J1", 30, 5, 2, 1, 8595)), 0);
        server.expect(requestTo("http://ai/journeys/train")).andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.queries[0].queryId").value("Q1")).andExpect(jsonPath("$.queries[0].candidates[0].fareVnd").value(8595))
                .andExpect(jsonPath("$.dataSource").value("REAL")).andExpect(jsonPath("$.trainPercent").value(70))
                .andExpect(jsonPath("$.maxIterations").value(30)).andExpect(jsonPath("$.algorithm").value("LOGIT"))
                .andRespond(withSuccess("{\"card\":{\"nQueries\":1},\"model\":{\"cost\":0.1}}", MediaType.APPLICATION_JSON));

        TrainResult result = client.train(List.of(query), "REAL", vn.unipass.domain.journey.TrainOptions.of(70, 30));

        assertThat(result.card().get("nQueries").asInt()).isEqualTo(1);
        server.verify();
    }

    @Test
    @DisplayName("U70: the start and the two pulls are sent when chosen and left out when not, so the AI service keeps its built-in values")
    void trainSendsTheChosenStartAndPulls() {
        server.expect(requestTo("http://ai/journeys/train")).andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.initialBetas[3]").value(0.5)).andExpect(jsonPath("$.l2Common").value(50.0)).andExpect(jsonPath("$.l2Entitlement").value(3.0))
                .andRespond(withSuccess("{\"card\":{},\"model\":{}}", MediaType.APPLICATION_JSON));
        server.expect(requestTo("http://ai/journeys/train")).andExpect(jsonPath("$.initialBetas").doesNotExist())
                .andExpect(jsonPath("$.l2Common").doesNotExist()).andExpect(jsonPath("$.l2Entitlement").doesNotExist())
                .andRespond(withSuccess("{\"card\":{},\"model\":{}}", MediaType.APPLICATION_JSON));

        client.train(List.of(), "REAL", new vn.unipass.domain.journey.TrainOptions(80, 50, List.of(0.1, 0.2, 0.3, 0.5, 0.4), 50.0, 3.0));
        client.train(List.of(), "REAL", vn.unipass.domain.journey.TrainOptions.of(80, 50));

        server.verify();
    }

    @Test
    @DisplayName("T116 T109: 409 and 422 keep the plain message of the AI service; a list-style 422 gets the default; 500 and an unreachable service are 503")
    void translatesErrors() {
        server.expect(requestTo("http://ai/journeys/train")).andRespond(withStatus(HttpStatus.CONFLICT)
                .contentType(MediaType.APPLICATION_JSON).body("{\"detail\":\"Đang huấn luyện.\"}".getBytes(StandardCharsets.UTF_8)));
        assertThatThrownBy(() -> client.train(List.of(), "REAL", vn.unipass.domain.journey.TrainOptions.of(80, 50))).satisfies(e -> {
            assertThat(codeOf(e)).isEqualTo(ErrorCode.AI_MODEL_CONFLICT);
            assertThat(e.getMessage()).isEqualTo("Đang huấn luyện.");
        });

        server.reset();
        server.expect(requestTo("http://ai/journeys/datasets/parse")).andRespond(withStatus(HttpStatus.UNPROCESSABLE_ENTITY)
                .contentType(MediaType.APPLICATION_JSON).body("{\"detail\":\"dòng 2: cột fare_vnd không được âm\"}".getBytes(StandardCharsets.UTF_8)));
        assertThatThrownBy(() -> client.parseCsv(new byte[] {1})).satisfies(e -> {
            assertThat(codeOf(e)).isEqualTo(ErrorCode.AI_MODEL_DATASET_INVALID);
            assertThat(e.getMessage()).isEqualTo("dòng 2: cột fare_vnd không được âm");
        });

        server.reset();
        server.expect(requestTo("http://ai/journeys/datasets/parse")).andRespond(withStatus(HttpStatus.UNPROCESSABLE_ENTITY)
                .contentType(MediaType.APPLICATION_JSON).body("{\"detail\":[{\"msg\":\"field required\"}]}".getBytes(StandardCharsets.UTF_8)));
        assertThatThrownBy(() -> client.parseCsv(new byte[] {1})).satisfies(e -> {
            assertThat(codeOf(e)).isEqualTo(ErrorCode.AI_MODEL_DATASET_INVALID);
            assertThat(e.getMessage()).isEqualTo(ErrorCode.AI_MODEL_DATASET_INVALID.getMessage());
        });

        server.reset();
        server.expect(requestTo("http://ai/journeys/builtin/dataset")).andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));
        assertThatThrownBy(() -> client.builtinDataset()).satisfies(e -> assertThat(codeOf(e)).isEqualTo(ErrorCode.AI_MODEL_UNAVAILABLE));

        HttpAiModelClient unreachable = new HttpAiModelClient(new ObjectMapper(), new RestTemplate(), new RestTemplate(),
                new AiRecommendationProperties("http://127.0.0.1:1", 500, 500));
        assertThatThrownBy(unreachable::builtinModel).satisfies(e -> assertThat(codeOf(e)).isEqualTo(ErrorCode.AI_MODEL_UNAVAILABLE));
    }
}
