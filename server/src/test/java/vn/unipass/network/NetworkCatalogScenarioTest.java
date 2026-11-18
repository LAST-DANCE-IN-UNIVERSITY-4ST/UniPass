package vn.unipass.network;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import vn.unipass.controller.NetworkCatalogController;

/** UNI-59 T10–T11: read-only catalog HTTP; no CUD mappings. */
class NetworkCatalogScenarioTest extends NetworkScenarioSupport {

    @Test
    @DisplayName("T10 UNI-90 T40, T41, T43, T44: GET /routes /stops /afc-devices return the real seeded network")
    void T10() throws Exception {
        // 7 Transerco routes, BRT_01, Metro 2A and Metro 3.1 (SPECS S3, S6); the two settlement lines are real routes, not extra ones.
        mvc.perform(get(API + "/routes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(10))
                .andExpect(jsonPath("$.data[?(@.routeCode=='01')]").exists())
                .andExpect(jsonPath("$.data[?(@.routeCode=='BRT_01')]").exists())
                .andExpect(jsonPath("$.data[?(@.routeCode=='METRO_2A')]").exists())
                .andExpect(jsonPath("$.data[?(@.routeCode=='METRO_3_1')]").exists())
                .andExpect(jsonPath("$.data[?(@.routeCode=='BUS_01')]").doesNotExist());

        // The whole catalog holds far more stops than the old 8 demo ones.
        mvc.perform(get(API + "/stops"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(org.hamcrest.Matchers.greaterThan(100)));

        mvc.perform(get(API + "/afc-devices"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(org.hamcrest.Matchers.greaterThan(100)))
                .andExpect(jsonPath("$.data[?(@.deviceSerial=='BUS-VAL-DEMO-01')]").doesNotExist());
    }

    @Test
    @DisplayName("T11 NetworkCatalogController has only GET mappings (no CUD)")
    void T11() throws Exception {
        Set<String> mappingAnnotations = Arrays.stream(NetworkCatalogController.class.getDeclaredMethods())
                .flatMap(method -> Arrays.stream(method.getAnnotations()))
                .map(a -> a.annotationType().getSimpleName())
                .collect(Collectors.toSet());
        assertThat(mappingAnnotations)
                .doesNotContain(
                        PostMapping.class.getSimpleName(),
                        PutMapping.class.getSimpleName(),
                        DeleteMapping.class.getSimpleName());
        for (Method method : NetworkCatalogController.class.getDeclaredMethods()) {
            RequestMapping rm = method.getAnnotation(RequestMapping.class);
            if (rm != null) {
                assertThat(rm.method()).isEmpty();
            }
        }

        // No CUD handler: Spring returns 405 Method Not Allowed (or 403 if CSRF rejects first).
        int postStatus = mvc.perform(post(API + "/routes").contentType("application/json").content("{}"))
                .andReturn().getResponse().getStatus();
        int putStatus = mvc.perform(put(API + "/stops").contentType("application/json").content("{}"))
                .andReturn().getResponse().getStatus();
        int deleteStatus = mvc.perform(delete(API + "/afc-devices"))
                .andReturn().getResponse().getStatus();
        assertThat(postStatus).isIn(403, 405);
        assertThat(putStatus).isIn(403, 405);
        assertThat(deleteStatus).isIn(403, 405);
    }
}
