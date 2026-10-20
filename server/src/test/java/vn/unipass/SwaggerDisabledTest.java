package vn.unipass;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

/** Case T47 of .vibe/UNI-13/TEST.md: with SWAGGER_ENABLED=false both pages are 404. */
@SpringBootTest
@AutoConfigureMockMvc
class SwaggerDisabledTest {

    @Autowired
    private MockMvc mvc;

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        TestDatabase.register(registry, "unipass_swagger_off_test", false);
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"/v3/api-docs", "/swagger-ui/index.html"})
    @DisplayName("T47 docs pages are 404 when disabled")
    void t47_pagesAreNotFound(String path) throws Exception {
        mvc.perform(get(path)).andExpect(status().isNotFound()); // Q-A25
    }
}
