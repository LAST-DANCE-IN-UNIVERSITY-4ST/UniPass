package vn.unipass.dashboard;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import java.util.List;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import vn.unipass.auth.AuthScenarioSupport;

class StaffDashboardAccessScenarioTest extends AuthScenarioSupport {

    private static final String DASHBOARD = "/api/v1/dashboard";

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
