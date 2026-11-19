package vn.unipass.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withNoContent;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;
import vn.unipass.config.AiRecommendationProperties;
import vn.unipass.dto.request.aimodel.SimulateDatasetRequest;
import vn.unipass.dto.request.aimodel.UpdateVersionRequest;
import vn.unipass.dto.response.aimodel.JourneyDatasetResponse;
import vn.unipass.dto.response.aimodel.JourneyDatasetRowsResponse;
import vn.unipass.dto.response.aimodel.JourneyModelCardResponse;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;

/**
 * UNI-91 TEST.md T99, T109, T116: paths, bodies and error translation of the client of the AI service's datasets and versions
 * (SPECS 1.36 to 1.48). No Spring context: a RestTemplate bound to a mock server.
 */
class HttpAiModelClientTest {

    private MockRestServiceServer server;
    private HttpAiModelClient client;

    @BeforeEach
    void setUp() {
        RestTemplate rest = new RestTemplate();
        server = MockRestServiceServer.bindTo(rest).build();
        client = new HttpAiModelClient(rest, rest, new AiRecommendationProperties("http://ai", 500, 500));
    }

    private static ErrorCode codeOf(Throwable error) {
        return ((AppException) error).getErrorCode();
    }

    @Test
    @DisplayName("the versions list is read from GET /journeys/versions")
    void listsVersions() {
        server.expect(requestTo("http://ai/journeys/versions")).andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("[{\"versionId\":\"v001-logit\",\"versionNo\":1,\"algorithm\":\"LOGIT\",\"active\":true,\"metrics\":{}}]",
                        MediaType.APPLICATION_JSON));

        List<JourneyModelCardResponse> versions = client.listVersions();

        assertThat(versions).extracting(JourneyModelCardResponse::versionId).containsExactly("v001-logit");
        assertThat(versions.get(0).active()).isTrue();
    }

    @Test
    @DisplayName("T90: one page of rows is read with its page and size")
    void readsAPageOfRows() {
        server.expect(requestTo("http://ai/journeys/datasets/builtin/rows?page=1&size=20"))
                .andRespond(withSuccess("{\"items\":[{\"queryId\":\"Q00009\",\"group\":\"STUDENT\",\"inVehicleMin\":39,\"waitMin\":15,\"walkMin\":5,"
                        + "\"transfers\":2,\"fareVnd\":9221,\"chosen\":false}],\"page\":1,\"size\":20,\"total\":1692}", MediaType.APPLICATION_JSON));

        JourneyDatasetRowsResponse rows = client.getDatasetRows("builtin", 1, 20);

        assertThat(rows.total()).isEqualTo(1692);
        assertThat(rows.items().get(0).fareVnd()).isEqualTo(9221L);
    }

    @Test
    @DisplayName("T116 T109: 404 is not found; 409 and 422 keep the plain message of the AI service; a 500 or a list-style 422 is not relayed")
    void translatesErrors() {
        server.expect(requestTo("http://ai/journeys/datasets/nope/rows?page=0&size=20")).andRespond(withStatus(HttpStatus.NOT_FOUND));
        assertThatThrownBy(() -> client.getDatasetRows("nope", 0, 20)).satisfies(e -> assertThat(codeOf(e)).isEqualTo(ErrorCode.AI_MODEL_NOT_FOUND));

        server.reset();
        server.expect(requestTo("http://ai/journeys/versions/v001-logit")).andRespond(withStatus(HttpStatus.CONFLICT)
                .contentType(MediaType.APPLICATION_JSON).body("{\"detail\":\"Đã có phiên bản tên \\\"A\\\". Hãy đặt tên khác.\"}".getBytes(StandardCharsets.UTF_8)));
        assertThatThrownBy(() -> client.updateVersion("v001-logit", new UpdateVersionRequest("A", "")))
                .satisfies(e -> {
                    assertThat(codeOf(e)).isEqualTo(ErrorCode.AI_MODEL_CONFLICT);
                    assertThat(e.getMessage()).isEqualTo("Đã có phiên bản tên \"A\". Hãy đặt tên khác.");
                });

        server.reset();
        server.expect(requestTo("http://ai/journeys/datasets/upload?name=x")).andRespond(withStatus(HttpStatus.UNPROCESSABLE_ENTITY)
                .contentType(MediaType.APPLICATION_JSON).body("{\"detail\":\"dòng 2: cột fare_vnd không được âm\"}".getBytes(StandardCharsets.UTF_8)));
        assertThatThrownBy(() -> client.uploadDataset("x", new byte[] {1})).satisfies(e -> {
            assertThat(codeOf(e)).isEqualTo(ErrorCode.AI_MODEL_DATASET_INVALID);
            assertThat(e.getMessage()).isEqualTo("dòng 2: cột fare_vnd không được âm");
        });

        server.reset();
        server.expect(requestTo("http://ai/journeys/datasets/upload?name=y")).andRespond(withStatus(HttpStatus.UNPROCESSABLE_ENTITY)
                .contentType(MediaType.APPLICATION_JSON).body("{\"detail\":[{\"msg\":\"field required\"}]}".getBytes(StandardCharsets.UTF_8)));
        assertThatThrownBy(() -> client.uploadDataset("y", new byte[] {1})).satisfies(e -> {
            assertThat(codeOf(e)).isEqualTo(ErrorCode.AI_MODEL_DATASET_INVALID);
            assertThat(e.getMessage()).isEqualTo(ErrorCode.AI_MODEL_DATASET_INVALID.getMessage());
        });

        server.reset();
        server.expect(requestTo("http://ai/journeys/versions")).andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));
        assertThatThrownBy(() -> client.listVersions()).satisfies(e -> assertThat(codeOf(e)).isEqualTo(ErrorCode.AI_MODEL_UNAVAILABLE));
    }

    @Test
    @DisplayName("T99: the CSV goes to the AI service as text/csv, byte for byte, with the name in the query")
    void uploadsTheCsvBytes() {
        byte[] csv = "query_id,group\nQ1,STUDENT\n".getBytes(StandardCharsets.UTF_8);
        server.expect(requestTo(startsWith("http://ai/journeys/datasets/upload?name="))).andExpect(method(HttpMethod.POST))
                .andExpect(header("Content-Type", "text/csv")).andExpect(content().bytes(csv))
                .andRespond(withSuccess("{\"datasetId\":\"up-1\",\"name\":\"Tải A\",\"source\":\"UPLOADED\",\"nQueries\":1,\"nRows\":2,"
                        + "\"groupCounts\":{\"STUDENT\":1},\"enoughData\":false,\"createdAt\":\"2026-11-23T00:00:00Z\",\"note\":\"\"}", MediaType.APPLICATION_JSON));

        JourneyDatasetResponse card = client.uploadDataset("Tải A", csv);

        assertThat(card.datasetId()).isEqualTo("up-1");
        assertThat(card.source()).isEqualTo("UPLOADED");
        server.verify();
    }

    @Test
    @DisplayName("a simulated dataset is asked for with the seed 42 when none is given")
    void simulatedDatasetDefaultsTheSeed() {
        server.expect(requestTo("http://ai/journeys/datasets/simulate")).andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.seed").value(42)).andExpect(jsonPath("$.nQueries").value(200)).andExpect(jsonPath("$.shares.STUDENT").value(40))
                .andRespond(withSuccess("{\"datasetId\":\"sim-1\",\"name\":\"x\",\"source\":\"SIMULATED\",\"nQueries\":200,\"nRows\":420,\"groupCounts\":{},"
                        + "\"enoughData\":false,\"createdAt\":\"2026-11-23T00:00:00Z\",\"note\":\"\"}", MediaType.APPLICATION_JSON));

        client.simulateDataset(new SimulateDatasetRequest(null, 200, Map.of("STUDENT", 40.0, "OFFICE", 20.0, "PASS", 20.0, "SENIOR", 20.0), null));

        server.verify();
    }

    @Test
    @DisplayName("T108 T115: a delete answers 204 and does nothing else; a 409 is raised as the conflict it is")
    void deletes() {
        server.expect(requestTo("http://ai/journeys/versions/v002-x")).andExpect(method(HttpMethod.DELETE)).andRespond(withNoContent());
        assertThatCode(() -> client.deleteVersion("v002-x")).doesNotThrowAnyException();

        server.reset();
        server.expect(requestTo("http://ai/journeys/datasets/builtin")).andExpect(method(HttpMethod.DELETE))
                .andRespond(withStatus(HttpStatus.CONFLICT).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"detail\":\"Không xóa được tập gốc của hệ thống.\"}".getBytes(StandardCharsets.UTF_8)));
        assertThatThrownBy(() -> client.deleteDataset("builtin")).satisfies(e -> {
            assertThat(codeOf(e)).isEqualTo(ErrorCode.AI_MODEL_CONFLICT);
            assertThat(e.getMessage()).isEqualTo("Không xóa được tập gốc của hệ thống.");
        });
    }
}
