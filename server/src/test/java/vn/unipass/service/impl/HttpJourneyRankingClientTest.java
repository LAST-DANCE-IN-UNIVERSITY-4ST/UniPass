package vn.unipass.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.mockito.Mockito.mock;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;
import vn.unipass.config.AiRecommendationProperties;
import vn.unipass.domain.journey.RankCandidate;
import vn.unipass.domain.journey.RankOutcome;
import vn.unipass.domain.journey.RankProfile;
import vn.unipass.enums.JourneyPriority;
import vn.unipass.service.SystemLogService;

/**
 * UNI-91 TEST.md T72, T73, T76, U31: the client of POST /journeys/rank sends the features (the fare as a whole number, never rounded),
 * reads the order, and answers empty with a WARN when the AI service cannot (SPECS 1.23, 1.24). No Spring context.
 */
class HttpJourneyRankingClientTest {

    private static final List<RankCandidate> CANDIDATES = List.of(new RankCandidate("J1", 33, 8, 1, 1, 18625),
            new RankCandidate("J2", 21, 13, 2, 2, 23044));
    private static final RankProfile SAVER = new RankProfile(JourneyPriority.SAVER, false, true);

    private final List<String> warnLogs = new ArrayList<>();
    private final SystemLogService log = (service, method, level, message) -> {
        if ("WARN".equals(level)) {
            warnLogs.add(message);
        }
    };
    private RestTemplate rest;
    private MockRestServiceServer server;
    private HttpJourneyRankingClient client;

    @BeforeEach
    void setUp() {
        rest = new RestTemplate();
        server = MockRestServiceServer.bindTo(rest).build();
        client = new HttpJourneyRankingClient(rest, new AiRecommendationProperties("http://ai", 500, 500), log, mock(ActiveJourneyModel.class));
    }

    @Test
    @DisplayName("U31 T76: the request carries the fare as the whole number 18625 and the profile; the answer gives the order and the model")
    void sendsWholeNumberFareAndReadsTheOrder() {
        server.expect(requestTo("http://ai/journeys/rank")).andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.candidates[0].fareVnd").value(18625))
                .andExpect(jsonPath("$.candidates[0].inVehicleMin").value(33))
                .andExpect(jsonPath("$.candidates[1].transfers").value(2))
                .andExpect(jsonPath("$.profile.priority").value("SAVER"))
                .andExpect(jsonPath("$.profile.walletLow").value(true))
                .andExpect(jsonPath("$.profile.hasPeriodTicket").value(false))
                .andRespond(withSuccess("{\"ranking\":[{\"id\":\"J2\",\"score\":-1.5,\"probability\":0.7,\"contrib\":{\"transfer\":-1.8}},"
                        + "{\"id\":\"J1\",\"score\":-2.1,\"probability\":0.3,\"contrib\":{}}],\"modelCode\":\"JOURNEY_RANK_MNL\","
                        + "\"modelVersion\":\"v1\"}", MediaType.APPLICATION_JSON));

        Optional<RankOutcome> outcome = client.rank(CANDIDATES, SAVER);

        assertThat(outcome).isPresent();
        assertThat(outcome.get().modelCode()).isEqualTo("JOURNEY_RANK_MNL");
        assertThat(outcome.get().ranking()).extracting("id").containsExactly("J2", "J1");
        assertThat(outcome.get().ranking().get(0).probability()).isEqualTo(0.7);
        assertThat(warnLogs).isEmpty();
        server.verify();
    }

    @Test
    @DisplayName("the request carries the entitlement codes of the rider (SPECS 1.49)")
    void sendsEntitlements() {
        RankProfile poor = new RankProfile(JourneyPriority.BALANCED, false, false, List.of("FREE_POOR"));
        server.expect(requestTo("http://ai/journeys/rank")).andExpect(jsonPath("$.profile.entitlements[0]").value("FREE_POOR"))
                .andRespond(withSuccess("{\"ranking\":[],\"modelCode\":\"JOURNEY_RANK_MNL\",\"modelVersion\":\"v001-logit\"}",
                        MediaType.APPLICATION_JSON));

        assertThat(client.rank(CANDIDATES, poor)).isPresent();
        server.verify();
    }

    @Test
    @DisplayName("T73: a 503 from the AI service gives an empty answer and one WARN row")
    void serviceUnavailableGivesEmptyAndWarns() {
        server.expect(requestTo("http://ai/journeys/rank")).andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));

        assertThat(client.rank(CANDIDATES, SAVER)).isEmpty();
        assertThat(warnLogs).hasSize(1);
    }

    @Test
    @DisplayName("T73: an empty body gives an empty answer and a WARN")
    void emptyBodyGivesEmpty() {
        server.expect(requestTo("http://ai/journeys/rank")).andRespond(withSuccess("", MediaType.APPLICATION_JSON));

        assertThat(client.rank(CANDIDATES, SAVER)).isEmpty();
        assertThat(warnLogs).isNotEmpty();
    }

    @Test
    @DisplayName("T72: nobody listening gives an empty answer and a WARN, not an exception")
    void unreachableGivesEmpty() {
        HttpJourneyRankingClient unreachable = new HttpJourneyRankingClient(new RestTemplate(),
                new AiRecommendationProperties("http://127.0.0.1:1", 500, 500), log, mock(ActiveJourneyModel.class));

        assertThat(unreachable.rank(CANDIDATES, SAVER)).isEmpty();
        assertThat(warnLogs).isNotEmpty();
    }
}
