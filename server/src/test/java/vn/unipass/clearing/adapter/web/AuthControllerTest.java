package vn.unipass.clearing.adapter.web;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import vn.unipass.clearing.adapter.web.controller.AuthController;
import vn.unipass.clearing.application.port.AccessTokenIssuer.AccessToken;
import vn.unipass.clearing.application.usecase.AuthZService;
import vn.unipass.clearing.application.usecase.AuthenticateSession;
import vn.unipass.clearing.application.usecase.CompleteStaffSignIn;
import vn.unipass.clearing.application.usecase.RegisterPassenger;
import vn.unipass.clearing.application.usecase.RequestPasswordReset;
import vn.unipass.clearing.application.usecase.ResetPassword;
import vn.unipass.clearing.application.usecase.SessionUser;
import vn.unipass.clearing.application.usecase.StartSignIn;
import vn.unipass.clearing.application.usecase.VerifyPassengerRegistration;
import vn.unipass.clearing.application.usecase.VerifyPasswordReset;
import vn.unipass.clearing.application.port.ResetTokenService.ResetToken;
import vn.unipass.clearing.domain.error.ResetTokenInvalid;
import vn.unipass.clearing.config.IamConfig;
import vn.unipass.clearing.config.ProblemAuthenticationEntryPoint;
import vn.unipass.clearing.config.SecurityConfig;
import vn.unipass.clearing.config.SecurityContextCurrentSession;
import vn.unipass.clearing.config.SessionJwtConverter;
import vn.unipass.clearing.domain.error.AccountLocked;
import vn.unipass.clearing.domain.error.SessionReplaced;
import vn.unipass.clearing.domain.error.WrongPassword;
import vn.unipass.clearing.domain.model.DataScope;
import vn.unipass.clearing.domain.model.RoleDefinition;
import vn.unipass.clearing.domain.model.RoleGrant;
import vn.unipass.clearing.domain.model.RoleScopeType;
import vn.unipass.clearing.domain.model.UserType;
import vn.unipass.config.ClockConfig;
import vn.unipass.config.ProblemDetailAdvice;

/** HTTP cases T31, T38–T41, T76, T93, T95, T98, T99 of .vibe/UNI-13/TEST.md: real security chain and error mapping, use cases mocked. */
@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, IamConfig.class, ClockConfig.class, SessionJwtConverter.class,
        ProblemAuthenticationEntryPoint.class, ProblemDetailAdvice.class, AuthZService.class,
        SecurityContextCurrentSession.class})
@TestPropertySource(properties = {
        "unipass.auth.jwt-secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
        "unipass.auth.access-token-ttl=15m",
        "unipass.auth.password-reset-ttl=10m",
        "unipass.otp.hash-secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
        "unipass.otp.dev-mailbox=dev-box@unipass.test",
        "unipass.otp.from=noreply@unipass.test",
        "unipass.seed.staff-password=Password@123"
})
class AuthControllerTest {

    private static final UUID ACCOUNT = UUID.fromString("0192f0a0-0000-7000-8000-000000000042");
    private static final int TRANSERCO = 4;

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JwtEncoder encoder;

    @MockitoBean
    private StartSignIn startSignIn;
    @MockitoBean
    private CompleteStaffSignIn completeStaffSignIn;
    @MockitoBean
    private RequestPasswordReset requestPasswordReset;
    @MockitoBean
    private VerifyPasswordReset verifyPasswordReset;
    @MockitoBean
    private ResetPassword resetPassword;
    @MockitoBean
    private RegisterPassenger registerPassenger;
    @MockitoBean
    private VerifyPassengerRegistration verifyPassengerRegistration;
    @MockitoBean
    private AuthenticateSession authenticateSession;

    @Test
    @DisplayName("T31a locked account: 423 with lockedUntil and the 5-wrong-passwords reason")
    void t31_lockedAccountIs423() throws Exception {
        Instant lockedUntil = Instant.parse("2026-10-20T01:15:00Z");
        given(startSignIn.signIn(anyString(), anyString())).willThrow(new AccountLocked(lockedUntil));

        mvc.perform(post("/auth/sign-in").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifier\":\"clearing.approver.fmc@unipass.test\",\"password\":\"Password@123\"}"))
                .andExpect(status().isLocked())
                .andExpect(jsonPath("$.code").value("ACCOUNT_LOCKED"))
                .andExpect(jsonPath("$.lockedUntil").value("2026-10-20T08:15+07:00"))
                .andExpect(jsonPath("$.detail").value(
                        "Tài khoản bị khóa do nhập sai mật khẩu 5 lần liên tiếp. Mở khóa lúc 08:15 20/10/2026."));
    }

    @Test
    @DisplayName("T31b wrong password: 401 with remainingAttempts = 4")
    void t31_wrongPasswordIs401WithAttempts() throws Exception {
        given(startSignIn.signIn(anyString(), anyString())).willThrow(WrongPassword.forKnownAccount(4));

        mvc.perform(post("/auth/sign-in").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifier\":\"clearing.approver.fmc@unipass.test\",\"password\":\"WrongPass@1\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("WRONG_PASSWORD"))
                .andExpect(jsonPath("$.remainingAttempts").value(4));
    }

    @Test
    @DisplayName("T38 token whose exp was 1 second ago: 401")
    void t38_expiredTokenIs401() throws Exception {
        Instant now = Instant.now();
        String token = token(now.minus(Duration.ofMinutes(16)), now.minusSeconds(1));

        mvc.perform(get("/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("T39 token of a replaced session: 401 SESSION_REPLACED")
    void t39_replacedSessionIs401() throws Exception {
        given(authenticateSession.authenticate(any(), any())).willThrow(new SessionReplaced());
        Instant now = Instant.now();

        mvc.perform(get("/auth/me").header("Authorization", "Bearer " + token(now, now.plus(Duration.ofMinutes(15)))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("SESSION_REPLACED"))
                .andExpect(jsonPath("$.detail").value("Tài khoản đã đăng nhập ở thiết bị khác"));
    }

    @Test
    @DisplayName("T40 valid token of the Transerco accountant: 200 with OPERATOR_ACCOUNTANT and Transerco")
    void t40_meReturnsRolesAndOrganization() throws Exception {
        RoleDefinition accountant = new RoleDefinition((short) 4, "OPERATOR_ACCOUNTANT", RoleScopeType.ORGANIZATION,
                DataScope.OWN_ORGANIZATION, Set.of("RIDE:READ", "SETTLEMENT:READ", "STATEMENT:CONFIRM"));
        SessionUser user = new SessionUser(ACCOUNT, UserType.STAFF,
                List.of(new RoleGrant(accountant, TRANSERCO, Instant.parse("2026-10-01T00:00:00Z"), null)),
                OptionalInt.of(TRANSERCO));
        given(authenticateSession.authenticate(any(), any())).willReturn(user);
        Instant now = Instant.now();

        mvc.perform(get("/auth/me").header("Authorization", "Bearer " + token(now, now.plus(Duration.ofMinutes(15)))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roles[0]").value("OPERATOR_ACCOUNTANT"))
                .andExpect(jsonPath("$.organizationId").value(TRANSERCO));
    }

    @Test
    @DisplayName("T76a registration with an unknown method is 400")
    void t76_unknownMethodIs400() throws Exception {
        mvc.perform(post("/auth/registrations").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"method\":\"FAX\",\"identifier\":\"0912345678\",\"password\":\"Password@123\"}"))
                .andExpect(status().isBadRequest()); // PLAN §13.1
    }

    @Test
    @DisplayName("T76b registration verify returns 200 with the access token")
    void t76_verifyReturnsToken() throws Exception {
        given(verifyPassengerRegistration.verify(any(), anyString(), anyString()))
                .willReturn(new AccessToken("signed.jwt.value", Instant.parse("2026-10-20T01:15:00Z")));

        mvc.perform(post("/auth/registrations/verify").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"method\":\"PHONE\",\"identifier\":\"0912345678\",\"code\":\"123456\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("signed.jwt.value")); // Q-A44
    }

    @Test
    @DisplayName("T93a reset verify with a correct code: 200 with resetToken and expiresAt")
    void t93_verifyReturnsResetToken() throws Exception {
        given(verifyPasswordReset.verify(anyString(), anyString()))
                .willReturn(new ResetToken("reset.jwt.value", Instant.parse("2026-10-20T01:10:00Z")));

        mvc.perform(post("/auth/password-resets/verify").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifier\":\"clearing.approver.fmc@unipass.test\",\"code\":\"123456\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resetToken").value("reset.jwt.value")) // B42
                .andExpect(jsonPath("$.expiresAt").value("2026-10-20T01:10:00Z"));
    }

    @Test
    @DisplayName("T93b reset confirm with a rejected token: 401 RESET_TOKEN_INVALID")
    void t93_invalidResetTokenIs401() throws Exception {
        willThrow(new ResetTokenInvalid()).given(resetPassword).reset(anyString(), anyString());

        mvc.perform(post("/auth/password-resets/confirm").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"resetToken\":\"reset.jwt.value\",\"newPassword\":\"NewPass@2026\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("RESET_TOKEN_INVALID")); // Q-A52
    }

    @Test
    @DisplayName("T93c reset confirm with the old body (identifier, code, newPassword): 400")
    void t93_oldConfirmBodyIs400() throws Exception {
        mvc.perform(post("/auth/password-resets/confirm").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifier\":\"clearing.approver.fmc@unipass.test\",\"code\":\"123456\",\"newPassword\":\"NewPass@2026\"}"))
                .andExpect(status().isBadRequest()); // B43
    }

    @Test
    @DisplayName("T93d a reset token used as Bearer on GET /auth/me: 401")
    void t93_resetTokenIsNotASession() throws Exception {
        given(authenticateSession.authenticate(any(), any())).willReturn(
                new SessionUser(ACCOUNT, UserType.PASSENGER, List.of(), OptionalInt.empty()));
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(ACCOUNT.toString())
                .issuedAt(now)
                .expiresAt(now.plus(Duration.ofMinutes(10)))
                .claim("purpose", "PASSWORD_RESET")
                .claim("pca", 0L)
                .claim("login_at", now.toEpochMilli())
                .build();
        String resetToken = encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();

        mvc.perform(get("/auth/me").header("Authorization", "Bearer " + resetToken))
                .andExpect(status().isUnauthorized()); // B44
    }

    @Test
    @DisplayName("T95 password reset request: 202 for a repeat and for an unknown identifier alike")
    void t95_resetRequestIsAlways202() throws Exception {
        for (String identifier : List.of("clearing.approver.fmc@unipass.test", "clearing.approver.fmc@unipass.test",
                "khongco@unipass.test")) {
            mvc.perform(post("/auth/password-resets").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"identifier\":\"" + identifier + "\"}"))
                    .andExpect(status().isAccepted())
                    .andExpect(content().string("")); // B45
        }
    }

    @Test
    @DisplayName("T98a registration verify hitting the verified-address index: 409 IDENTIFIER_TAKEN")
    void t98_registrationVerifyRaceIs409() throws Exception {
        given(verifyPassengerRegistration.verify(any(), anyString(), anyString()))
                .willThrow(uniqueViolation("ux_tblmfafactor_verifieddestination"));

        mvc.perform(post("/auth/registrations/verify").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"method\":\"PHONE\",\"identifier\":\"0912345678\",\"code\":\"123456\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("IDENTIFIER_TAKEN")); // B47
    }

    @Test
    @DisplayName("T98b registration hitting the login-identifier index: 409 IDENTIFIER_TAKEN")
    void t98_registrationRaceIs409() throws Exception {
        given(registerPassenger.register(any(), anyString(), anyString()))
                .willThrow(uniqueViolation("ux_tbluseraccount_loginidentifier"));

        mvc.perform(post("/auth/registrations").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"method\":\"PHONE\",\"identifier\":\"0912345678\",\"password\":\"Password@123\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("IDENTIFIER_TAKEN")); // B47
    }

    @Test
    @DisplayName("T98d another constraint is not turned into 409; the original failure goes on")
    void t98_otherConstraintIsNotTranslated() {
        given(verifyPassengerRegistration.verify(any(), anyString(), anyString())).willThrow(uniqueViolation("fk_x"));

        assertThatThrownBy(() -> mvc.perform(post("/auth/registrations/verify").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"method\":\"PHONE\",\"identifier\":\"0912345678\",\"code\":\"123456\"}")))
                .hasCauseInstanceOf(DataIntegrityViolationException.class); // B47: only the two address indexes
    }

    @Test
    @DisplayName("T99 concurrent confirm of one reset token: 409 CONCURRENT_UPDATE without a stack trace")
    void t99_concurrentUpdateIs409() throws Exception {
        willThrow(new ObjectOptimisticLockingFailureException("UserAccount", ACCOUNT))
                .given(resetPassword).reset(anyString(), anyString());

        mvc.perform(post("/auth/password-resets/confirm").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"resetToken\":\"reset.jwt.value\",\"newPassword\":\"NewPass@2026\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONCURRENT_UPDATE")) // B48, Q-A58
                .andExpect(jsonPath("$.detail").value("Yêu cầu bị xử lý trùng, hãy thử lại"))
                .andExpect(content().string(not(containsString("Exception"))));
    }

    @Test
    @DisplayName("T41 no Authorization header: 401")
    void t41_missingTokenIs401() throws Exception {
        mvc.perform(get("/auth/me"))
                .andExpect(status().isUnauthorized());
    }

    /** What Spring raises at commit when PostgreSQL reports a unique violation on this constraint. */
    static DataIntegrityViolationException uniqueViolation(String constraint) {
        return new DataIntegrityViolationException("could not execute statement",
                new ConstraintViolationException("duplicate key value violates unique constraint",
                        new SQLException("duplicate key", "23505"), constraint));
    }

    /** Signs a token with the application key and the given times. */
    private String token(Instant issuedAt, Instant expiresAt) {
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(ACCOUNT.toString())
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .claim("roles", List.of("OPERATOR_ACCOUNTANT"))
                .claim("login_at", issuedAt.toEpochMilli())
                .build();
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
    }
}
