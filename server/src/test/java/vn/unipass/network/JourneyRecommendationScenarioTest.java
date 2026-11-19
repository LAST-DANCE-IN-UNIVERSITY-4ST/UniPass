package vn.unipass.network;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.lessThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;
import vn.unipass.repository.StopRepository;

/**
 * UNI-91 TEST.md T1, T2, T5, T7, T10, T16, T17, T20, T22, T40, T66: POST /journeys/recommend on the real seeded network
 * (RealNetworkSeeder: METRO_2A with the locked 700 m and 12,500 m between its stations, SPECS 1.5 to 1.14, Q8, Q19).
 * The fares are the locked figures of docs/database/00-danh-gia-va-pham-vi.md section 5: 8,595 and 18,625 VND.
 */
class JourneyRecommendationScenarioTest extends NetworkScenarioSupport {

    @Autowired
    private StopRepository stopRepository;

    @Autowired
    private JdbcTemplate jdbc;

    private int stopId(String code) {
        return stopRepository.findByStopCode(code).orElseThrow().getStopId();
    }

    // A public POST still carries the double-submit CSRF pair (cookie and header), like the browser sends it.
    private ResultActions recommend(String body) throws Exception {
        return mvc.perform(post(API + "/journeys/recommend")
                .contentType("application/json")
                .cookie(new Cookie("XSRF-TOKEN", "t"))
                .header("X-XSRF-TOKEN", "t")
                .content(body));
    }

    private ResultActions recommendStops(String fromCode, String toCode) throws Exception {
        return recommend("{\"origin\":{\"type\":\"STOP\",\"stopId\":" + stopId(fromCode) + "},"
                + "\"destination\":{\"type\":\"STOP\",\"stopId\":" + stopId(toCode) + "},\"priority\":\"BALANCED\"}");
    }

    @Test
    @DisplayName("T1 00 section 5 test 1: Metro 2A station 1 to station 2 prices the ride leg at 8,595 VND, 4 minutes (wait 3 + ride 1), no transfer, 700 m")
    void T1() throws Exception {
        recommendStops("METRO_2A_cat-linh", "METRO_2A_la-thanh")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.journeys[*].legs[?(@.mode=='METRO' && @.routeCode=='METRO_2A' && @.fareVnd==8595 && @.standardFareVnd==8595)]").exists())
                .andExpect(jsonPath("$.data.journeys[?(@.transfers==0 && @.totalMinutes==4 && @.totalFareVnd==8595)].totalDistanceM").value(hasItem(700)));
    }

    @Test
    @DisplayName("T2 00 section 5 test 1: Metro 2A station 1 to station 12 prices the ride leg at 18,625 VND, 24 minutes (wait 3 + ride 21); T66 the leg says it runs towards Yên Nghĩa")
    void T2() throws Exception {
        recommendStops("METRO_2A_cat-linh", "METRO_2A_yen-nghia")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.journeys[*].legs[?(@.mode=='METRO' && @.fareVnd==18625)]").exists())
                .andExpect(jsonPath("$.data.journeys[?(@.transfers==0 && @.totalMinutes==24 && @.totalFareVnd==18625)].totalDistanceM").value(hasItem(12500)))
                .andExpect(jsonPath("$.data.journeys[*].legs[?(@.mode=='METRO')].towards").value(hasItem(containsString("Yên Nghĩa"))));
    }

    @Test
    @DisplayName("T7 D4: the same stop as start and end is a 400, not a journey")
    void T7() throws Exception {
        recommendStops("METRO_2A_cat-linh", "METRO_2A_cat-linh")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    @DisplayName("T5 D4: a start far from every stop (Sài Gòn) answers 200 with no journey and the reason NO_NEARBY_ORIGIN_STOP")
    void T5() throws Exception {
        recommend("{\"origin\":{\"type\":\"COORDINATE\",\"latitude\":10.7769,\"longitude\":106.7009},"
                + "\"destination\":{\"type\":\"STOP\",\"stopId\":" + stopId("METRO_2A_la-thanh") + "}}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.journeys", hasSize(0)))
                .andExpect(jsonPath("$.data.emptyReason").value("NO_NEARBY_ORIGIN_STOP"));
    }

    @Test
    @DisplayName("T20 Q19: a guest (no session) gets 200, no pass and a normal wallet; T17 at most three journeys, at least one")
    void T20() throws Exception {
        recommendStops("METRO_2A_cat-linh", "METRO_2A_yen-nghia")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.hasPass").value(false))
                .andExpect(jsonPath("$.data.lowWallet").value(false))
                .andExpect(jsonPath("$.data.journeys.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.data.journeys.length()").value(lessThanOrEqualTo(3)))
                .andExpect(jsonPath("$.data.journeys[0].recommended").value(true))
                .andExpect(jsonPath("$.data.journeys[0].rank").value(1));
    }

    @Test
    @DisplayName("T16 UP-AI-04: a recommendation writes no ledger row; T22 Q8: the coordinates of the start are not written to the system log")
    void T16AndT22() throws Exception {
        Long ledgerBefore = jdbc.queryForObject("select count(*) from tblLedgerEntry", Long.class);
        recommend("{\"origin\":{\"type\":\"COORDINATE\",\"latitude\":21.02851,\"longitude\":105.82737},"
                + "\"destination\":{\"type\":\"STOP\",\"stopId\":" + stopId("METRO_2A_yen-nghia") + "}}")
                .andExpect(status().isOk());
        assertThat(jdbc.queryForObject("select count(*) from tblLedgerEntry", Long.class)).isEqualTo(ledgerBefore);
        assertThat(jdbc.queryForObject("select count(*) from tblSystemLog where Message like '%21.02851%' or Message like '%105.82737%'", Long.class))
                .isZero();
    }

    private String body(String fromCode, String toCode, String priority) throws Exception {
        String json = "{\"origin\":{\"type\":\"STOP\",\"stopId\":" + stopId(fromCode) + "},\"destination\":{\"type\":\"STOP\",\"stopId\":"
                + stopId(toCode) + "},\"priority\":\"" + priority + "\"}";
        return recommend(json).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    }

    @Test
    @DisplayName("T8 D4: two ends the network does not connect answer 200 with no journey and the reason NOT_CONNECTED")
    void T8() throws Exception {
        recommendStops("BUS_15_B_07", "BUS_12_A_22")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.journeys", hasSize(0)))
                .andExpect(jsonPath("$.data.emptyReason").value("NOT_CONNECTED"));
    }

    @Test
    @DisplayName("T10 T40: a metro and a bus ride: the total is the sum of the leg fares, every number is a whole number, the distance is the sum of the legs, every ride lists its stops")
    void T10AndT40() throws Exception {
        String json = body("METRO_2A_cat-linh", "BRT_01_KDT_PARK_CITY", "BALANCED");

        int journeys = JsonPath.<List<Object>>read(json, "$.data.journeys").size();
        assertThat(journeys).isGreaterThanOrEqualTo(2);
        for (int i = 0; i < journeys; i++) {
            String at = "$.data.journeys[" + i + "]";
            List<Object> fares = JsonPath.read(json, at + ".legs[*].fareVnd");
            assertThat(fares).allSatisfy(fare -> assertThat(fare).isInstanceOf(Integer.class));
            assertThat(fares.stream().mapToLong(f -> ((Number) f).longValue()).sum()).isEqualTo(JsonPath.<Number>read(json, at + ".totalFareVnd").longValue());
            List<Integer> distances = JsonPath.read(json, at + ".legs[*].distanceM");
            assertThat(distances.stream().mapToInt(Integer::intValue).sum()).isEqualTo(JsonPath.<Integer>read(json, at + ".totalDistanceM"));
            List<List<Object>> rideStops = JsonPath.read(json, at + ".legs[?(@.mode!='WALK')].stops");
            assertThat(rideStops).isNotEmpty().allSatisfy(stops -> assertThat(stops).isNotEmpty());
        }
        assertThat(JsonPath.<List<String>>read(json, "$.data.journeys[*].legs[*].mode")).contains("METRO", "BUS");
    }

    @Test
    @DisplayName("T18 Q13: the fastest priority never puts a slower journey first than the saver priority does, and the saver one never a dearer one")
    void T18() throws Exception {
        String fastest = body("METRO_2A_cat-linh", "BRT_01_KDT_PARK_CITY", "FASTEST");
        String saver = body("METRO_2A_cat-linh", "BRT_01_KDT_PARK_CITY", "SAVER");

        assertThat(JsonPath.<Integer>read(fastest, "$.data.journeys[0].totalMinutes")).isLessThanOrEqualTo(JsonPath.<Integer>read(saver, "$.data.journeys[0].totalMinutes"));
        assertThat(JsonPath.<Number>read(saver, "$.data.journeys[0].totalFareVnd").longValue()).isLessThanOrEqualTo(JsonPath.<Number>read(fastest, "$.data.journeys[0].totalFareVnd").longValue());
        assertThat(JsonPath.<String>read(fastest, "$.data.priority")).isEqualTo("FASTEST");
    }
}
