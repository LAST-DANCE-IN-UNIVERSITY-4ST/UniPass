package vn.unipass.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockCookie;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import vn.unipass.constant.ResponseMessage;
import vn.unipass.exception.ErrorCode;

/** UNI-13 TEST.md slice 3: GET auth/me, POST auth/logout, GET auth/csrf, permission checks (T34–T43). */
class SessionScenarioTest extends AuthScenarioSupport {

    @Test
    @DisplayName("T34 no cookie, or a fake session ID: 401 UNAUTHENTICATED (UP-IAM-14)")
    void t34_noOrFakeSession() throws Exception {
        Cookie fake = new Cookie("SESSION",
                Base64.getEncoder().encodeToString(UUID.randomUUID().toString().getBytes(StandardCharsets.UTF_8)));

        mvc.perform(get("/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value(ErrorCode.UNAUTHENTICATED.getMessage()));
        mvc.perform(get("/me", fake))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value(ErrorCode.UNAUTHENTICATED.getMessage()));
    }

    @Test
    @DisplayName("T35 GET auth/me: id, STAFF, CLEARING_APPROVER, SETTLEMENT:APPROVE, FMC organization (UP-IAM-04, 05, 14)")
    void t35_currentUser() throws Exception {
        String email = seedEmail(FMC_004);
        Cookie session = staffSession(FMC_004);
        Integer fmc = admin().queryForObject("select OrganizationId from tblOrganization where OrganizationCode = 'FMC'",
                Integer.class);

        mvc.perform(get("/me", session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.userAccountId").value(accountId(email).toString()))
                .andExpect(jsonPath("$.data.userType").value("STAFF"))
                .andExpect(jsonPath("$.data.roles").value(org.hamcrest.Matchers.contains("CLEARING_APPROVER")))
                .andExpect(jsonPath("$.data.permissions").value(hasItem("SETTLEMENT:APPROVE")))
                .andExpect(jsonPath("$.data.organizationId").value(fmc));
    }

    @Test
    @DisplayName("T36 logout deletes the session, clears the cookie, logs LOGOUT; the old cookie gets 401 (UP-IAM-25)")
    void t36_logout() throws Exception {
        Cookie session = staffSession(FMC_004);

        MvcResult result = mvc.perform(post("/logout", null, session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value(ResponseMessage.LOGOUT_SUCCESS.getMessage()))
                .andReturn();

        MockCookie cleared = (MockCookie) result.getResponse().getCookie("SESSION");
        assertThat(cleared).isNotNull();
        assertThat(cleared.getMaxAge()).isZero();
        assertThat(admin().queryForObject("select count(*) from tblUserSession where SESSION_ID = ?", Integer.class,
                sessionId(session))).isZero();
        assertThat(systemLogCount("reason=LOGOUT")).isEqualTo(1);
        mvc.perform(get("/me", session)).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("T37 POST without CSRF header is 403; GET auth/csrf gives X-XSRF-TOKEN and a readable XSRF-TOKEN cookie (UP-IAM-14, Q73)")
    void t37_csrf() throws Exception {
        Cookie session = staffSession(FMC_004);

        mvc.perform(MockMvcRequestBuilders.post(API + "/logout").cookie(session)).andExpect(status().isForbidden());
        MvcResult csrf = mvc.perform(get("/csrf"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.headerName").value("X-XSRF-TOKEN"))
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andReturn();

        Cookie cookie = csrf.getResponse().getCookie("XSRF-TOKEN");
        assertThat(cookie).isNotNull();
        assertThat(cookie.isHttpOnly()).isFalse();
    }

    @Test
    @DisplayName("T38 no request for 31 minutes: 401 (UP-IAM-23 (2))")
    void t38_idleTimeout() throws Exception {
        Cookie session = staffSession(FMC_004);
        long thirtyOneMinutesAgo = System.currentTimeMillis() - Duration.ofMinutes(31).toMillis();
        admin().update("update tblUserSession set LAST_ACCESS_TIME = ? where SESSION_ID = ?", thirtyOneMinutesAgo,
                sessionId(session));

        mvc.perform(get("/me", session)).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("T39 session created 8 h 1 min ago, still active: 401 and the row is deleted (UP-IAM-23 (3))")
    void t39_maximumLifetime() throws Exception {
        Cookie session = staffSession(FMC_004);
        long created = clock.millis() - Duration.ofHours(8).plusMinutes(1).toMillis();
        admin().update("update tblUserSession set CREATION_TIME = ?, LAST_ACCESS_TIME = ? where SESSION_ID = ?", created,
                System.currentTimeMillis(), sessionId(session));

        mvc.perform(get("/me", session)).andExpect(status().isUnauthorized());

        assertThat(admin().queryForObject("select count(*) from tblUserSession where SESSION_ID = ?", Integer.class,
                sessionId(session))).isZero();
    }

    @Test
    @DisplayName("T40 MustChangePassword: login says so, GET auth/me 403 PASSWORD_CHANGE_REQUIRED, logout 200 (UP-IAM-23, 27)")
    void t40_mustChangePassword() throws Exception {
        String email = seedEmail(FMC_003);
        admin().update("update tblUserAccount set MustChangePassword = true where LoginIdentifier = ?::citext", email);
        clock.advance(Duration.ofSeconds(61));
        login(email, seedPassword()).andExpect(status().isOk());

        MvcResult verified = verifyLoginOtp(email, otp.lastTo(email).code())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.mustChangePassword").value(true))
                .andReturn();
        Cookie session = sessionCookie(verified);

        mvc.perform(get("/me", session))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(ErrorCode.PASSWORD_CHANGE_REQUIRED.getMessage()));
        mvc.perform(post("/logout", null, session)).andExpect(status().isOk());
    }

    @Test
    @DisplayName("T41 a role whose ValidTo has passed gives no permission (UP-IAM-09)")
    void t41_expiredRoleNotCounted() throws Exception {
        String email = seedEmail(FMC_004);
        admin().update("update tblUserRole set ValidTo = now() - interval '1 day' where UserAccountId = ?", accountId(email));
        Cookie session = staffSession(FMC_004);

        mvc.perform(get("/me", session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.permissions").value(not(hasItem("SETTLEMENT:APPROVE"))));
        mvc.perform(get(PermissionProbeController.PATH, session)).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("T42 SETTLEMENT:APPROVE endpoint: SYS_ADMIN 403, CLEARING_APPROVER 200 (UP-IAM-04, 15)")
    void t42_permissionCheck() throws Exception {
        Cookie sysAdmin = staffSession(FMC_001);
        Cookie approver = staffSession(FMC_004);

        mvc.perform(get(PermissionProbeController.PATH, sysAdmin)).andExpect(status().isForbidden());
        mvc.perform(get(PermissionProbeController.PATH, approver)).andExpect(status().isOk());
    }

    @Test
    @DisplayName("T43 login on a second client: the first gets 401, the second 200 (UP-IAM-23 (4))")
    void t43_oneStaffSession() throws Exception {
        Cookie first = staffSession(FMC_004);
        Cookie second = staffSession(FMC_004);

        mvc.perform(get("/me", first)).andExpect(status().isUnauthorized());
        mvc.perform(get("/me", second)).andExpect(status().isOk());
    }
}
