package vn.unipass.dashboard;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasItems;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import vn.unipass.auth.AuthScenarioSupport;

class StaffDashboardAccessScenarioTest extends AuthScenarioSupport {

    private static final String DASHBOARD = "/api/v1/dashboard";

    @ParameterizedTest
    @ValueSource(strings = {"transerco.operator-staff", "metro.operator-staff"})
    void gateStaffCannotReadAnyDashboardStatistics(String staff) throws Exception {
        Cookie session = staffSession(staff);
        mvc.perform(get("/me", session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.permissions", hasItems("GATE:TAP", "AI:FRAUD_REVIEW")));
        mvc.perform(get("/api/v1/fraud-alerts", session)).andExpect(status().isOk());

        for (String path : List.of("/overview", "/tap-stats", "/journeys", "/journeys/filter-options", "/journeys/1",
                "/tap-events", "/exceptions", "/exceptions/summary", "/exceptions/filter-options", "/routes",
                "/routes/filter-options", "/stops/top", "/stops/1/tap-trend", "/stops/1/tap-trend/filter-options")) {
            mvc.perform(get(DASHBOARD + path, session)).andExpect(status().isForbidden());
        }
    }

    @ParameterizedTest
    @CsvSource({"transerco.operator-manager, BUS, METRO", "metro.operator-manager, METRO, BUS"})
    void managersReviewAlertsAndSeeTheirOwnModeButCannotUseTheGate(String manager, String ownMode, String otherMode) throws Exception {
        Cookie session = staffSession(manager);
        mvc.perform(get("/me", session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.permissions", containsInAnyOrder("AI:FRAUD_REVIEW", "RIDE:READ")));
        mvc.perform(get("/api/v1/fraud-alerts", session)).andExpect(status().isOk());
        mvc.perform(get("/api/v1/vehicle-shifts/active", session).param("deviceId", "1"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/taps", Map.of("deviceId", 1, "deviceSeq", 1, "qrCode", "test", "direction", "BOARD"), session))
                .andExpect(status().isForbidden());

        for (String path : List.of("/overview", "/tap-stats")) {
            mvc.perform(get(DASHBOARD + path, session).param("mode", otherMode))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.scopeCode").value(ownMode))
                    .andExpect(jsonPath("$.data.modeFilterAllowed").value(false));
        }
        mvc.perform(get(DASHBOARD + "/routes", session)).andExpect(status().isOk());
        mvc.perform(get(DASHBOARD + "/exceptions", session)).andExpect(status().isOk());
    }

    /** System administrators, finance staff and FMC support can read all three statistics tabs (01-iam-rbac.md §7). */
    @ParameterizedTest
    @ValueSource(strings = {FMC_001, "stc.finance-viewer", "stc.finance-approver", FMC_005})
    void canReadNetworkStatisticsAndFilterByMode(String staff) throws Exception {
        Cookie session = staffSession(staff);

        for (String mode : List.of("ALL", "BUS", "METRO")) {
            mvc.perform(get(DASHBOARD + "/overview", session).param("mode", mode))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.scopeCode").value(mode))
                    .andExpect(jsonPath("$.data.modeFilterAllowed").value(true));
        }
        mvc.perform(get(DASHBOARD + "/routes", session)).andExpect(status().isOk());
        mvc.perform(get(DASHBOARD + "/exceptions", session)).andExpect(status().isOk());
    }

    /** Organization membership alone does not grant RIDE:READ (01-iam-rbac.md §7). */
    @ParameterizedTest
    @ValueSource(strings = {"fmc.org-admin", "stc.org-admin"})
    void organizationAdminCannotReadStatistics(String staff) throws Exception {
        mvc.perform(get(DASHBOARD + "/overview", staffSession(staff)))
                .andExpect(status().isForbidden());
    }
}
