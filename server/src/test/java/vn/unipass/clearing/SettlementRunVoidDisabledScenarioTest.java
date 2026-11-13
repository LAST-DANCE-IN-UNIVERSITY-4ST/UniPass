package vn.unipass.clearing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.servlet.http.Cookie;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.TestPropertySource;
import vn.unipass.auth.AuthScenarioSupport;
import vn.unipass.exception.ErrorCode;

/**
 * Scenario tests for the demo switch of voiding a settlement run, with the switch off (TEST.md UNI-88 T09, T14 off case).
 * Source: .vibe/UNI-88/SPECS.md B7, Q6, Q9.
 */
@Import(SettlementRunVoidScenarioTest.ClearingTestBeans.class)
@TestPropertySource(properties = "unipass.clearing.void-enabled=false")
class SettlementRunVoidDisabledScenarioTest extends AuthScenarioSupport {

    private static final String RUNS = SettlementRunVoidScenarioTest.RUNS;

    private Cookie makerCookie;

    @BeforeEach
    void setUp() throws Exception {
        admin().update("truncate tblSettlementRun, tblPassAllocation cascade");
        clock.set(SettlementRunVoidScenarioTest.OCTOBER_31);
        admin().update("update tblUserRole set ValidFrom = timestamptz '2020-01-01' where UserAccountId in "
                + "(select UserAccountId from tblUserAccount where UserType = 'STAFF')");
        makerCookie = staffSession(FMC_003);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
        JdbcTemplate db = admin();
        db.update("truncate tblSettlementRun, tblPassAllocation cascade");
    }

    @Test
    @DisplayName("UNI-88 T09 with the switch off a holder of SETTLEMENT:VOID gets 403 SETTLEMENT_RUN_VOID_DISABLED and the run is unchanged (B7, Q6)")
    void uni88_t09_switchOffRefuses() throws Exception {
        UUID runId = openRun();

        mvc.perform(post(RUNS + "/" + runId + "/void", null, makerCookie))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(ErrorCode.SETTLEMENT_RUN_VOID_DISABLED.getMessage()));

        assertThat(admin().queryForObject("select Status from tblSettlementRun where SettlementRunId = ?", String.class, runId))
                .isEqualTo("DRAFT");
    }

    @Test
    @DisplayName("UNI-88 T14 with the switch off the run is not voidable even for the holder (Q9)")
    void uni88_t14_switchOffVoidableFalse() throws Exception {
        UUID runId = openRun();

        mvc.perform(get(RUNS + "/" + runId, makerCookie)).andExpect(jsonPath("$.data.voidable").value(false));
    }

    @Test
    @DisplayName("UNI-88 U5 with the switch off, every run of the list carries voidEnabled false (follow-up, Q6)")
    void uni88_u5_listCarriesSwitchOff() throws Exception {
        openRun();

        mvc.perform(get(RUNS + "?page=0&size=20", makerCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].voidEnabled").value(false));
    }

    private UUID openRun() throws Exception {
        String body = mvc.perform(post(RUNS, Map.of("periodMonth", "2026-10"), makerCookie)).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        JsonNode json = objectMapper.readTree(body);
        return UUID.fromString(json.at("/data/run/settlementRunId").asText());
    }
}
