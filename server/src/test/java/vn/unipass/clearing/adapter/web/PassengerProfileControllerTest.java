package vn.unipass.clearing.adapter.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.OptionalInt;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import vn.unipass.clearing.adapter.web.controller.PassengerContactController;
import vn.unipass.clearing.adapter.web.controller.PassengerProfileController;
import vn.unipass.clearing.application.usecase.AuthZService;
import vn.unipass.clearing.application.usecase.AuthenticateSession;
import vn.unipass.clearing.application.usecase.GetPassengerProfile;
import vn.unipass.clearing.application.usecase.SavePassengerProfile;
import vn.unipass.clearing.application.usecase.SavePassengerProfile.ProfileForm;
import vn.unipass.clearing.application.usecase.SessionUser;
import vn.unipass.clearing.application.usecase.StartContactLink;
import vn.unipass.clearing.application.usecase.VerifyContactLink;
import vn.unipass.clearing.config.IamConfig;
import vn.unipass.clearing.config.ProblemAuthenticationEntryPoint;
import vn.unipass.clearing.config.SecurityConfig;
import vn.unipass.clearing.config.SecurityContextCurrentSession;
import vn.unipass.clearing.config.SessionJwtConverter;
import vn.unipass.clearing.domain.error.NotAPassenger;
import vn.unipass.clearing.domain.error.ProfileNotFound;
import vn.unipass.clearing.domain.model.PassengerProfile;
import vn.unipass.clearing.domain.model.UserType;
import vn.unipass.clearing.domain.model.VerificationLevel;
import vn.unipass.config.ClockConfig;
import vn.unipass.config.ProblemDetailAdvice;

/** HTTP cases T75, T84, T85, T98c of .vibe/UNI-13/TEST.md: real security chain and error mapping, use cases mocked. */
@WebMvcTest({PassengerProfileController.class, PassengerContactController.class})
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
class PassengerProfileControllerTest {

    private static final UUID ACCOUNT = UUID.fromString("0192f0a0-0000-7000-8000-000000000042");

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JwtEncoder encoder;

    @MockitoBean
    private GetPassengerProfile getProfile;
    @MockitoBean
    private SavePassengerProfile saveProfile;
    @MockitoBean
    private StartContactLink startLink;
    @MockitoBean
    private VerifyContactLink verifyLink;
    @MockitoBean
    private AuthenticateSession authenticateSession;

    @Test
    @DisplayName("T75a GET /auth/me/profile without a token: 401")
    void t75_noTokenIs401() throws Exception {
        mvc.perform(get("/auth/me/profile")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("T75b staff token: 403 NOT_A_PASSENGER")
    void t75_staffIs403() throws Exception {
        signedInAs(UserType.STAFF);
        given(getProfile.get(ACCOUNT)).willThrow(new NotAPassenger());

        mvc.perform(get("/auth/me/profile").header("Authorization", bearer()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("NOT_A_PASSENGER")); // Q-A44
    }

    @Test
    @DisplayName("T75c passenger without a profile: 404 PROFILE_NOT_FOUND")
    void t75_missingProfileIs404() throws Exception {
        signedInAs(UserType.PASSENGER);
        given(getProfile.get(ACCOUNT)).willThrow(new ProfileNotFound());

        mvc.perform(get("/auth/me/profile").header("Authorization", bearer()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PROFILE_NOT_FOUND")); // Q-A44
    }

    @Test
    @DisplayName("T84 PUT /auth/me/profile with an extra email field: 200, the email is not passed on")
    void t84_extraEmailFieldIsIgnored() throws Exception {
        signedInAs(UserType.PASSENGER);
        PassengerProfile saved = new PassengerProfile(UUID.randomUUID(), ACCOUNT, "Nguyễn Văn A",
                LocalDate.parse("2000-01-15"), null, "vi", "khach@example.com", null, VerificationLevel.NONE);
        given(saveProfile.save(eq(ACCOUNT), any())).willReturn(saved);

        mvc.perform(put("/auth/me/profile").header("Authorization", bearer()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Nguyễn Văn A\",\"dateOfBirth\":\"2000-01-15\",\"email\":\"x@example.com\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("khach@example.com")); // Q-A49

        ArgumentCaptor<ProfileForm> form = ArgumentCaptor.forClass(ProfileForm.class);
        verify(saveProfile).save(eq(ACCOUNT), form.capture());
        assertThat(form.getValue()).isEqualTo(new ProfileForm("Nguyễn Văn A", LocalDate.parse("2000-01-15"), null, null));
    }

    @Test
    @DisplayName("T85a POST /auth/me/contacts without a token: 401")
    void t85_noTokenIs401() throws Exception {
        mvc.perform(post("/auth/me/contacts").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"method\":\"PHONE\",\"identifier\":\"0987654321\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("T85b POST /auth/me/contacts with a staff token: 403 NOT_A_PASSENGER")
    void t85_staffIs403() throws Exception {
        signedInAs(UserType.STAFF);
        given(startLink.start(eq(ACCOUNT), any(), anyString())).willThrow(new NotAPassenger());

        mvc.perform(post("/auth/me/contacts").header("Authorization", bearer()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"method\":\"PHONE\",\"identifier\":\"0987654321\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("NOT_A_PASSENGER")); // Q-A47
    }

    @Test
    @DisplayName("T98c contact verify hitting the verified-address index: 409 CONTACT_TAKEN")
    void t98_contactVerifyRaceIs409() throws Exception {
        signedInAs(UserType.PASSENGER);
        given(verifyLink.verify(eq(ACCOUNT), any(), anyString()))
                .willThrow(AuthControllerTest.uniqueViolation("ux_tblmfafactor_verifieddestination"));

        mvc.perform(post("/auth/me/contacts/verify").header("Authorization", bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"method\":\"PHONE\",\"code\":\"123456\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONTACT_TAKEN")); // B47
    }

    /** The session use case answers with a user of this kind. */
    private void signedInAs(UserType type) {
        given(authenticateSession.authenticate(any(), any()))
                .willReturn(new SessionUser(ACCOUNT, type, List.of(), OptionalInt.empty()));
    }

    /** A valid token signed with the application key. */
    private String bearer() {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(ACCOUNT.toString())
                .issuedAt(now)
                .expiresAt(now.plus(Duration.ofMinutes(15)))
                .claim("roles", List.of())
                .claim("login_at", now.toEpochMilli())
                .build();
        return "Bearer " + encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
    }
}
