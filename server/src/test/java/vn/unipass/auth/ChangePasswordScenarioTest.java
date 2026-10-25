package vn.unipass.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import java.time.Duration;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.unipass.constant.ResponseMessage;
import vn.unipass.exception.ErrorCode;

/** UNI-13 TEST.md slice 4: POST auth/change-password (T44–T47). T69 covers two passenger sessions. */
class ChangePasswordScenarioTest extends AuthScenarioSupport {

    @Test
    @DisplayName("T44 first change clears MustChangePassword, sets PasswordChangedAt; the new password logs in (UP-IAM-27)")
    void t44_changeClearsMustChange() throws Exception {
        String email = seedEmail(FMC_003);
        admin().update("update tblUserAccount set MustChangePassword = true where LoginIdentifier = ?::citext", email);
        Cookie session = staffSession(FMC_003);

        mvc.perform(post("/change-password", Map.of("currentPassword", seedPassword(), "newPassword", PAX_PASSWORD), session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value(ResponseMessage.PASSWORD_CHANGED.getMessage()));

        assertThat(account(email).get("mustchangepassword")).isEqualTo(false);
        assertThat(account(email).get("passwordchangedat")).isNotNull();
        mvc.perform(get("/me", session)).andExpect(status().isOk());
        mvc.perform(post("/logout", null, session)).andExpect(status().isOk());
        clock.advance(Duration.ofSeconds(61));
        login(email, PAX_PASSWORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value(ResponseMessage.LOGIN_OTP_SENT.getMessage()));
    }

    @Test
    @DisplayName("T45 wrong current password: 400 CURRENT_PASSWORD_INCORRECT, password unchanged (UP-IAM-27)")
    void t45_wrongCurrentPassword() throws Exception {
        String email = seedEmail(FMC_006);
        Object hashBefore = account(email).get("passwordhash");
        Cookie session = staffSession(FMC_006);

        mvc.perform(post("/change-password", Map.of("currentPassword", "Wrong-pass1!", "newPassword", PAX_PASSWORD), session))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(ErrorCode.CURRENT_PASSWORD_INCORRECT.getMessage()));

        assertThat(account(email).get("passwordhash")).isEqualTo(hashBefore);
    }

    @Test
    @DisplayName("T46 new password equal to the current one: 400 NEW_PASSWORD_SAME_AS_CURRENT (UP-IAM-27)")
    void t46_sameAsCurrent() throws Exception {
        Cookie session = staffSession(FMC_006);

        mvc.perform(post("/change-password", Map.of("currentPassword", seedPassword(), "newPassword", seedPassword()), session))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(ErrorCode.NEW_PASSWORD_SAME_AS_CURRENT.getMessage()));
    }

    @Test
    @DisplayName("T47 new password 'Abcde1!': 400 PASSWORD_POLICY_VIOLATION (UP-IAM-28)")
    void t47_weakNewPassword() throws Exception {
        Cookie session = staffSession(FMC_006);

        mvc.perform(post("/change-password", Map.of("currentPassword", seedPassword(), "newPassword", "Abcde1!"), session))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(ErrorCode.PASSWORD_POLICY_VIOLATION.getMessage()));
    }
}
