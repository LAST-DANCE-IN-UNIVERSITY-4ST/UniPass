package vn.unipass;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.emptyOrNullString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

/** Cases T44–T46, T48, T96 of .vibe/UNI-13/TEST.md: the whole application on an empty database with SWAGGER_ENABLED=true. */
@SpringBootTest
@AutoConfigureMockMvc
class SwaggerDocsTest {

    @Autowired
    private MockMvc mvc;

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        TestDatabase.register(registry, "unipass_swagger_on_test", true);
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({
        "/auth/sign-in", "/auth/sign-in/verify", "/auth/password-resets", "/auth/password-resets/verify",
        "/auth/password-resets/confirm", "/auth/registrations", "/auth/registrations/verify", "/auth/me",
        "/auth/me/profile", "/auth/me/contacts", "/auth/me/contacts/verify"
    })
    @DisplayName("T44 /v3/api-docs without a token lists every auth path")
    void t44_apiDocsListEveryPath(String path) throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.openapi").value(containsString("3.")))
                .andExpect(jsonPath("$.paths['" + path + "']").exists()); // SPECS §4.4 B37
    }

    @Test
    @DisplayName("T45 bearerAuth is HTTP bearer JWT; /auth/me requires it, /auth/sign-in does not")
    void t45_bearerSchemeOnlyOnMe() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.type").value("http"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.bearerFormat").value("JWT"))
                .andExpect(jsonPath("$.paths['/auth/me'].get.security[0].bearerAuth").exists()) // B38
                .andExpect(jsonPath("$.paths['/auth/sign-in'].post.security").doesNotExist());
    }

    @Test
    @DisplayName("T96 /auth/password-resets documents no 429; /auth/password-resets/confirm documents 409")
    void t96_resetResponsesMatchB45AndB48() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(jsonPath("$.paths['/auth/password-resets'].post.responses['202']").exists())
                .andExpect(jsonPath("$.paths['/auth/password-resets'].post.responses['429']").doesNotExist()) // B45
                .andExpect(jsonPath("$.paths['/auth/password-resets/confirm'].post.responses['409']").exists()); // B48
    }

    @Test
    @DisplayName("T46 /swagger-ui/index.html without a token is an HTML page")
    void t46_swaggerUiIsServed() throws Exception {
        mvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/html")); // Q-A25
    }

    @ParameterizedTest(name = "{0} {1}")
    @CsvSource({
        "/auth/sign-in, post", "/auth/sign-in/verify, post", "/auth/password-resets, post",
        "/auth/password-resets/verify, post", "/auth/password-resets/confirm, post", "/auth/registrations, post", "/auth/registrations/verify, post",
        "/auth/me, get"
    })
    @DisplayName("T48 every operation has a summary")
    void t48_everyOperationHasSummary(String path, String method) throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(jsonPath("$.paths['" + path + "']." + method + ".summary").value(not(emptyOrNullString()))); // Q-A26
    }

    @ParameterizedTest(name = "{0} {1} documents {2}")
    @CsvSource({
        "/auth/sign-in, post, 200", "/auth/sign-in, post, 400", "/auth/sign-in, post, 401",
        "/auth/sign-in, post, 403", "/auth/sign-in, post, 423", "/auth/sign-in, post, 429",
        "/auth/me, get, 200", "/auth/me, get, 401"
    })
    @DisplayName("T48 documented error codes follow P18")
    void t48_documentedResponseCodes(String path, String method, String code) throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(jsonPath("$.paths['" + path + "']." + method + ".responses['" + code + "']").exists()); // P18
    }
}
