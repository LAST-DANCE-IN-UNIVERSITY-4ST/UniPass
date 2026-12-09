package vn.unipass.network;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import vn.unipass.repository.StopRepository;

/** UNI-91 TEST.md T74: with the mode RULE the AI service is never asked and the answer says FALLBACK_RULE (SPECS 1.24). */
class JourneyRankingRuleModeScenarioTest extends NetworkScenarioSupport {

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

    @Test
    @DisplayName("T74: mode RULE: the client is not called and no AI field is added")
    void ruleModeNeverAsksTheService() throws Exception {
        int from = stopRepository.findByStopCode("METRO_2A_cat-linh").orElseThrow().getStopId();
        int to = stopRepository.findByStopCode("BRT_01_KDT_PARK_CITY").orElseThrow().getStopId();

        mvc.perform(post(API + "/journeys/recommend").contentType("application/json").cookie(new Cookie("XSRF-TOKEN", "t"))
                        .header("X-XSRF-TOKEN", "t")
                        .content("{\"origin\":{\"type\":\"STOP\",\"stopId\":" + from + "},\"destination\":{\"type\":\"STOP\",\"stopId\":" + to + "}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.rankingModel").value("FALLBACK_RULE"))
                .andExpect(jsonPath("$.data.journeys[0].choiceProbability").doesNotExist());

        assertThat(fake.calls).isZero();
    }
}
