package vn.unipass.network;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import vn.unipass.repository.StopRepository;
import vn.unipass.service.PassengerAccountService;

/**
 * UNI-91 TEST.md T119 to T123 (SPECS 1.49 to 1.52, Q56, Q70): a search nobody opens writes nothing; opening a journey writes every shown
 * journey with exactly that one chosen; the last click replaces the earlier one; a changed token or a missing login writes nothing.
 * The pair Cát Linh and KĐT Park City has a metro journey and a bus journey on the seeded network.
 */
class JourneyChoiceScenarioTest extends NetworkScenarioSupport {

    @MockitoBean
    private PassengerAccountService passengerAccountService;

    @Autowired
    private StopRepository stopRepository;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private ObjectMapper objectMapper;

    private static final UUID SYSTEM_ID = UUID.fromString("00000000-0000-7000-8000-000000000001");
    private static final String PASSWORD = "Abcdef1!";

    private Cookie session;

    @BeforeEach
    void cleanAndLogin() throws Exception {
        when(passengerAccountService.findMyOpenAccountId()).thenReturn(Optional.empty());
        jdbc.update("delete from tblJourneyChoiceRecord where DatasetId = 'real'");
        UUID userId = UUID.randomUUID();
        String email = "choice-" + userId + "@journey.test";
        jdbc.update("insert into tblUserAccount (UserAccountId, UserType, LoginIdentifier, PasswordHash, Status, CreatedBy, UpdatedBy) "
                + "values (?, 'PASSENGER', ?, ?, 'ACTIVE', ?, ?)", userId, email, passwordEncoder.encode(PASSWORD), SYSTEM_ID, SYSTEM_ID);
        jdbc.update("insert into tblUserRole (UserAccountId, RoleId, ValidFrom, GrantedBy, CreatedBy, UpdatedBy) "
                + "select ?, RoleId, timestamptz '2020-01-01', ?, ?, ? from tblRole where RoleCode = 'PASSENGER'", userId, SYSTEM_ID, SYSTEM_ID, SYSTEM_ID);
        String token = UUID.randomUUID().toString();
        Cookie issued = mvc.perform(post(API + "/auth/login").contentType("application/json")
                        .content(objectMapper.writeValueAsString(Map.of("email", email, "password", PASSWORD)))
                        .cookie(new Cookie("XSRF-TOKEN", token)).header("X-XSRF-TOKEN", token))
                .andExpect(status().isOk()).andReturn().getResponse().getCookie("SESSION");
        session = new Cookie("SESSION", issued.getValue());
    }

    private MockHttpServletRequestBuilder asPassenger(MockHttpServletRequestBuilder request) {
        return request.cookie(session);
    }

    private MockHttpServletRequestBuilder withCsrf(MockHttpServletRequestBuilder request) {
        return request.contentType("application/json").cookie(new Cookie("XSRF-TOKEN", "t")).header("X-XSRF-TOKEN", "t");
    }

    private String recommend(boolean loggedIn) throws Exception {
        int from = stopRepository.findByStopCode("METRO_2A_cat-linh").orElseThrow().getStopId();
        int to = stopRepository.findByStopCode("BRT_01_KDT_PARK_CITY").orElseThrow().getStopId();
        String body = "{\"origin\":{\"type\":\"STOP\",\"stopId\":" + from + "},\"destination\":{\"type\":\"STOP\",\"stopId\":" + to + "}}";
        MockHttpServletRequestBuilder request = withCsrf(post(API + "/journeys/recommend")).content(body);
        return mvc.perform(loggedIn ? asPassenger(request) : request).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    }

    private int choose(String queryId, String token, int candidateNo, boolean loggedIn) throws Exception {
        MockHttpServletRequestBuilder request = withCsrf(post(API + "/journeys/queries/" + queryId + "/choice"))
                .content("{\"resultToken\":\"" + token + "\",\"candidateNo\":" + candidateNo + "}");
        return mvc.perform(loggedIn ? asPassenger(request) : request).andReturn().getResponse().getStatus();
    }

    private long rows() {
        return jdbc.queryForObject("select count(*) from tblJourneyChoiceRecord where DatasetId = 'real'", Long.class);
    }

    @Test
    @DisplayName("T119: a logged-in search that nobody opens writes no row")
    void unopenedSearchWritesNothing() throws Exception {
        String json = recommend(true);

        assertThat(JsonPath.<String>read(json, "$.data.resultToken")).isNotBlank();
        assertThat(rows()).isZero();
    }

    @Test
    @DisplayName("T120: opening journey 2 writes every shown journey under one QueryId with exactly journey 2 chosen")
    void openingAJourneyWritesAllShownWithOneChoice() throws Exception {
        String json = recommend(true);
        String queryId = JsonPath.read(json, "$.data.queryId");
        int shown = JsonPath.<List<Object>>read(json, "$.data.journeys").size();
        assertThat(shown).isGreaterThanOrEqualTo(2);

        assertThat(choose(queryId, JsonPath.read(json, "$.data.resultToken"), 2, true)).isEqualTo(200);

        assertThat(rows()).isEqualTo(shown);
        assertThat(jdbc.queryForObject("select count(distinct QueryId) from tblJourneyChoiceRecord where DatasetId = 'real'", Long.class)).isEqualTo(1L);
        assertThat(jdbc.queryForList("select CandidateNo from tblJourneyChoiceRecord where DatasetId = 'real' and Chosen", Integer.class)).containsExactly(2);
    }

    @Test
    @DisplayName("T121: a changed token or a token of another search is refused with 400 and nothing is written")
    void changedTokenIsRefused() throws Exception {
        String json = recommend(true);
        String queryId = JsonPath.read(json, "$.data.queryId");
        String token = JsonPath.read(json, "$.data.resultToken");
        String forged = token.substring(0, token.length() - 2) + (token.endsWith("AA") ? "BB" : "AA");

        assertThat(choose(queryId, forged, 1, true)).isEqualTo(400);
        assertThat(choose(UUID.randomUUID().toString(), token, 1, true)).isEqualTo(400);
        assertThat(rows()).isZero();
    }

    @Test
    @DisplayName("T122: opening journey 1 and then journey 2 of the same search keeps the same rows and only journey 2 chosen")
    void lastClickReplacesTheEarlierOne() throws Exception {
        String json = recommend(true);
        String queryId = JsonPath.read(json, "$.data.queryId");
        String token = JsonPath.read(json, "$.data.resultToken");
        int shown = JsonPath.<List<Object>>read(json, "$.data.journeys").size();

        assertThat(choose(queryId, token, 1, true)).isEqualTo(200);
        assertThat(choose(queryId, token, 2, true)).isEqualTo(200);

        assertThat(rows()).isEqualTo(shown);
        assertThat(jdbc.queryForList("select CandidateNo from tblJourneyChoiceRecord where DatasetId = 'real' and Chosen", Integer.class)).containsExactly(2);
    }

    @Test
    @DisplayName("T123: without a login the click is refused with 401 and a guest search carries no token")
    void guestCannotRecordAChoice() throws Exception {
        String guest = recommend(false);
        String json = recommend(true);

        assertThat(JsonPath.<String>read(guest, "$.data.resultToken")).isNull();
        assertThat(choose(JsonPath.read(json, "$.data.queryId"), JsonPath.read(json, "$.data.resultToken"), 1, false)).isEqualTo(401);
        assertThat(rows()).isZero();
    }
}
