package vn.unipass.network;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;
import vn.unipass.domain.journey.RankCandidate;
import vn.unipass.domain.journey.RankOutcome;
import vn.unipass.domain.journey.RankedCandidate;
import vn.unipass.enums.JourneyPriority;
import vn.unipass.repository.StopRepository;

/**
 * UNI-91 TEST.md T71, T72, T73, T75, T76, T87: POST /journeys/recommend in MODEL mode with a programmable AI service. The order follows the
 * service, any failure falls back to the rule, the fares do not change, and the probabilities add up to 1 (SPECS 1.22 to 1.25, 1.34).
 * The pair Cát Linh and KĐT Park City has two journeys on the seeded network (a metro and a bus, with one and two transfers).
 */
@TestPropertySource(properties = "unipass.journey.ranking-mode=MODEL")
class JourneyRankingScenarioTest extends NetworkScenarioSupport {

    @TestConfiguration
    static class Fakes {
        @Bean
        @Primary
        FakeJourneyRankingClient fakeJourneyRankingClient() {
            return new FakeJourneyRankingClient();
        }
    }

    @Autowired
    private FakeJourneyRankingClient fake;

    @Autowired
    private StopRepository stopRepository;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void resetFake() {
        fake.reset();
    }

    private int stopId(String code) {
        return stopRepository.findByStopCode(code).orElseThrow().getStopId();
    }

    private String recommend(String fromCode, String toCode, String priority) throws Exception {
        String body = "{\"origin\":{\"type\":\"STOP\",\"stopId\":" + stopId(fromCode) + "},\"destination\":{\"type\":\"STOP\",\"stopId\":"
                + stopId(toCode) + "},\"priority\":\"" + priority + "\"}";
        return mvc.perform(post(API + "/journeys/recommend").contentType("application/json").cookie(new Cookie("XSRF-TOKEN", "t"))
                        .header("X-XSRF-TOKEN", "t").content(body))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    }

    private String pair() throws Exception {
        return recommend("METRO_2A_cat-linh", "BRT_01_KDT_PARK_CITY", "BALANCED");
    }

    private static int minutes(RankCandidate c) {
        return c.inVehicleMin() + c.waitMin() + c.walkMin();
    }

    /** The service puts the last candidate first and gives probabilities 2n/(n(n+1)), ..., 2/(n(n+1)) that add up to 1. */
    private static Optional<RankOutcome> reversed(List<RankCandidate> candidates) {
        List<RankCandidate> order = new ArrayList<>(candidates);
        Collections.reverse(order);
        int n = order.size();
        List<RankedCandidate> ranking = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            ranking.add(new RankedCandidate(order.get(i).id(), -1.0 - i, (n - i) / (n * (n + 1) / 2.0), Map.of("transfer", -0.9 * (n - i))));
        }
        return Optional.of(new RankOutcome("JOURNEY_RANK_FAKE", "v9", ranking));
    }

    @Test
    @DisplayName("T71 T87: the order follows the AI service, the model is named, the probabilities add up to 1 and the factor shares pass through")
    void orderFollowsTheService() throws Exception {
        fake.answer = (candidates, profile) -> reversed(candidates);

        String json = pair();

        List<RankCandidate> sent = fake.lastCandidates;
        assertThat(sent).hasSizeGreaterThanOrEqualTo(2);
        assertThat(JsonPath.<String>read(json, "$.data.rankingModel")).isEqualTo("JOURNEY_RANK_FAKE");
        assertThat(JsonPath.<String>read(json, "$.data.rankingModelVersion")).isEqualTo("v9");
        List<Integer> shownMinutes = JsonPath.read(json, "$.data.journeys[*].totalMinutes");
        assertThat(shownMinutes.get(0)).isEqualTo(minutes(sent.get(sent.size() - 1)));
        List<Double> probabilities = JsonPath.read(json, "$.data.journeys[*].choiceProbability");
        assertThat(probabilities).allSatisfy(p -> assertThat(p).isBetween(0.0, 1.0));
        assertThat(probabilities.stream().mapToDouble(Double::doubleValue).sum()).isCloseTo(1.0, org.assertj.core.data.Offset.offset(1e-9));
        assertThat(JsonPath.<Double>read(json, "$.data.journeys[0].contrib.transfer")).isNegative();
        assertThat(JsonPath.<Integer>read(json, "$.data.journeys[0].rank")).isEqualTo(1);
        assertThat(JsonPath.<Boolean>read(json, "$.data.journeys[0].recommended")).isTrue();
        assertThat(fake.calls).isEqualTo(1);
    }

    @Test
    @DisplayName("T72: when the AI service cannot answer, the rule orders the journeys, the answer is 200 and says FALLBACK_RULE")
    void failureFallsBackToTheRule() throws Exception {
        String json = pair();

        List<RankCandidate> sent = fake.lastCandidates;
        assertThat(JsonPath.<String>read(json, "$.data.rankingModel")).isEqualTo("FALLBACK_RULE");
        List<Integer> shownMinutes = JsonPath.read(json, "$.data.journeys[*].totalMinutes");
        assertThat(shownMinutes).containsExactlyElementsOf(sent.stream().limit(shownMinutes.size()).map(JourneyRankingScenarioTest::minutes).toList());
        assertThat(JsonPath.<List<Object>>read(json, "$.data.journeys[*].choiceProbability")).isEmpty();
    }

    @Test
    @DisplayName("T73: an answer that misses a candidate, repeats one or names a stranger is not used: FALLBACK_RULE and one WARN row")
    void anAnswerThatDoesNotMatchIsNotUsed() throws Exception {
        List<BadAnswer> bad = List.of(
                new BadAnswer("misses one", c -> c.subList(0, c.size() - 1).stream().map(x -> x.id()).toList()),
                new BadAnswer("repeats one", c -> {
                    List<String> ids = new ArrayList<>(c.stream().map(x -> x.id()).toList());
                    ids.set(ids.size() - 1, ids.get(0));
                    return ids;
                }),
                new BadAnswer("names a stranger", c -> {
                    List<String> ids = new ArrayList<>(c.stream().map(x -> x.id()).toList());
                    ids.set(0, "J99");
                    return ids;
                }));
        for (BadAnswer answer : bad) {
            jdbc.update("delete from tblSystemLog where Message like '%does not match%'");
            fake.answer = (candidates, profile) -> Optional.of(new RankOutcome("JOURNEY_RANK_FAKE", "v9",
                    answer.ids().apply(candidates).stream().map(id -> new RankedCandidate(id, -1.0, 0.5, Map.of())).toList()));

            String json = pair();

            assertThat(JsonPath.<String>read(json, "$.data.rankingModel")).as(answer.label()).isEqualTo("FALLBACK_RULE");
            assertThat(jdbc.queryForObject("select count(*) from tblSystemLog where Message like '%does not match%'", Long.class)).as(answer.label()).isEqualTo(1L);
        }
    }

    private record BadAnswer(String label, java.util.function.Function<List<RankCandidate>, List<String>> ids) {
    }

    @Test
    @DisplayName("T75 U31 00 section 5 test 1: the fares are 8,595 and 18,625 whatever orders them; the AI service gets the fare as a whole number; no ledger row is written")
    void faresDoNotChange() throws Exception {
        fake.answer = (candidates, profile) -> reversed(candidates);
        Long ledgerBefore = jdbc.queryForObject("select count(*) from tblLedgerEntry", Long.class);

        String first = recommend("METRO_2A_cat-linh", "METRO_2A_la-thanh", "BALANCED");
        String second = recommend("METRO_2A_cat-linh", "METRO_2A_yen-nghia", "BALANCED");

        assertThat(JsonPath.<List<Integer>>read(first, "$.data.journeys[*].legs[?(@.mode=='METRO')].fareVnd")).contains(8595);
        assertThat(JsonPath.<List<Integer>>read(second, "$.data.journeys[*].legs[?(@.mode=='METRO')].fareVnd")).contains(18625);
        assertThat(fake.lastCandidates).extracting(RankCandidate::fareVnd).contains(18625L);
        assertThat(jdbc.queryForObject("select count(*) from tblLedgerEntry", Long.class)).isEqualTo(ledgerBefore);
    }

    @Test
    @DisplayName("T76: a guest is sent as a balanced rider without a ticket and with a normal wallet; the chosen priority is passed on")
    void theProfileSentIsTheRiders() throws Exception {
        fake.answer = (candidates, profile) -> reversed(candidates);

        pair();
        assertThat(fake.lastProfile.priority()).isEqualTo(JourneyPriority.BALANCED);
        assertThat(fake.lastProfile.hasPeriodTicket()).isFalse();
        assertThat(fake.lastProfile.walletLow()).isFalse();

        recommend("METRO_2A_cat-linh", "BRT_01_KDT_PARK_CITY", "SAVER");
        assertThat(fake.lastProfile.priority()).isEqualTo(JourneyPriority.SAVER);
    }
}
