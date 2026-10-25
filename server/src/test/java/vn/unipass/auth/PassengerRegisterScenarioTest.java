package vn.unipass.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import vn.unipass.constant.ResponseMessage;
import vn.unipass.domain.auth.OtpPurpose;
import vn.unipass.exception.ErrorCode;

/** UNI-13 TEST.md slice 5: POST auth/register (T48–T55). */
class PassengerRegisterScenarioTest extends AuthScenarioSupport {

    private static final String NAME = "Nguyễn Thị Mai";

    @Test
    @DisplayName("T48 sign-up creates a PENDING passenger and an EMAIL_OTP factor, mails a REGISTER code, stores no name (UP-IAM-18, 26)")
    void t48_signUp() throws Exception {
        register("  pax1@x.com ", PAX_PASSWORD, NAME)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value(ResponseMessage.REGISTER_OTP_SENT.getMessage()));

        Map<String, Object> account = account("pax1@x.com");
        assertThat(account.get("usertype")).isEqualTo("PASSENGER");
        assertThat(account.get("status")).isEqualTo("PENDING");
        assertThat(String.valueOf(account.get("loginidentifier"))).isEqualTo("pax1@x.com");
        assertThat(factor("pax1@x.com").get("factortype")).isEqualTo("EMAIL_OTP");
        assertThat(factor("pax1@x.com").get("destination")).isEqualTo("pax1@x.com");
        assertThat(otp.lastTo("pax1@x.com").purpose()).isEqualTo(OtpPurpose.REGISTER);
        assertThat(admin().queryForObject("select count(*) from tblPassenger", Integer.class)).isZero();
    }

    @Test
    @DisplayName("T49 email of an ACTIVE passenger: 409 EMAIL_ALREADY_REGISTERED (UP-IAM-26)")
    void t49_activePassengerEmail() throws Exception {
        insertPassenger("pax49@x.com", "ACTIVE", clock.instant(), PAX_PASSWORD);

        register("pax49@x.com", PAX_PASSWORD, NAME)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(ErrorCode.EMAIL_ALREADY_REGISTERED.getMessage()));
    }

    @Test
    @DisplayName("T50 PENDING account created 25 hours ago is reused with the new password and a new code (UP-IAM-26)")
    void t50_stalePendingReused() throws Exception {
        UUID id = insertPassenger("pax50@x.com", "PENDING", clock.instant().minus(Duration.ofHours(25)), PAX_PASSWORD);

        register("pax50@x.com", "Newpass1!", NAME).andExpect(status().isOk());

        assertThat(accountId("pax50@x.com")).isEqualTo(id);
        assertThat(bcrypt.matches("Newpass1!", (String) account("pax50@x.com").get("passwordhash"))).isTrue();
        assertThat(otp.lastTo("pax50@x.com").purpose()).isEqualTo(OtpPurpose.REGISTER);
    }

    @Test
    @DisplayName("T51 PENDING account created 1 hour ago: 409 EMAIL_ALREADY_REGISTERED (UP-IAM-26)")
    void t51_recentPendingKeepsEmail() throws Exception {
        insertPassenger("pax51@x.com", "PENDING", clock.instant().minus(Duration.ofHours(1)), PAX_PASSWORD);

        register("pax51@x.com", PAX_PASSWORD, NAME)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(ErrorCode.EMAIL_ALREADY_REGISTERED.getMessage()));
    }

    @Test
    @DisplayName("T52 'Ab@X.com' when 'ab@x.com' exists: 409 (UP-IAM-26)")
    void t52_caseInsensitiveEmail() throws Exception {
        insertPassenger("ab@x.com", "ACTIVE", clock.instant(), PAX_PASSWORD);

        register("Ab@X.com", PAX_PASSWORD, NAME)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(ErrorCode.EMAIL_ALREADY_REGISTERED.getMessage()));
    }

    @Test
    @DisplayName("T53 staff email: 409 with the same body as a passenger email; no new account (UP-IAM-18, 26 v0.5, Q80)")
    void t53_staffEmailRefused() throws Exception {
        String staffEmail = seedEmail(FMC_004);
        insertPassenger("pax53@x.com", "ACTIVE", clock.instant(), PAX_PASSWORD);
        String passengerTaken = register("pax53@x.com", PAX_PASSWORD, NAME).andReturn().getResponse().getContentAsString();

        String staffTaken = register(staffEmail, PAX_PASSWORD, NAME)
                .andExpect(status().isConflict())
                .andReturn().getResponse().getContentAsString();

        assertThat(staffTaken).isEqualTo(passengerTaken);
        assertThat(account(staffEmail).get("usertype")).isEqualTo("STAFF");
        assertThat(admin().queryForObject("select count(*) from tblUserAccount where LoginIdentifier = ?::citext",
                Integer.class, staffEmail)).isEqualTo(1);
    }

    @Test
    @DisplayName("T54 'Abcdef1!' (8 characters, four kinds) is accepted (UP-IAM-28)")
    void t54_validPasswordAccepted() throws Exception {
        register("pax54-valid@x.com", "Abcdef1!", NAME).andExpect(status().isOk());
    }

    static Stream<Arguments> rejectedPasswords() {
        return Stream.of(
                Arguments.of("seven-chars", "Abcde1!", ErrorCode.PASSWORD_POLICY_VIOLATION),
                Arguments.of("no-uppercase", "abcdef1!", ErrorCode.PASSWORD_POLICY_VIOLATION),
                Arguments.of("no-digit", "Abcdefg!", ErrorCode.PASSWORD_POLICY_VIOLATION),
                Arguments.of("no-special", "Abcdefg1", ErrorCode.PASSWORD_POLICY_VIOLATION),
                // 65 characters with all four kinds (UP-IAM-28: at most 64).
                Arguments.of("sixty-five-chars", "Aa1!" + "b".repeat(61), ErrorCode.PASSWORD_POLICY_VIOLATION),
                // 29 characters, 79 UTF-8 bytes (Q75: at most 72 bytes).
                Arguments.of("seventy-nine-bytes", "Aa1!" + "ế".repeat(25), ErrorCode.PASSWORD_TOO_LONG));
    }

    @ParameterizedTest(name = "T54 {0}")
    @MethodSource("rejectedPasswords")
    @DisplayName("T54 rejected passwords (UP-IAM-28, Q75)")
    void t54_invalidPasswordRejected(String partition, String password, ErrorCode expected) throws Exception {
        register("pax54-" + partition + "@x.com", password, NAME)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(expected.getMessage()));
    }

    @Test
    @DisplayName("T55 email of a DISABLED passenger: 409 (UP-IAM-26, Q42)")
    void t55_disabledKeepsEmail() throws Exception {
        insertPassenger("pax55@x.com", "DISABLED", clock.instant(), PAX_PASSWORD);

        register("pax55@x.com", PAX_PASSWORD, NAME)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(ErrorCode.EMAIL_ALREADY_REGISTERED.getMessage()));
    }
}
