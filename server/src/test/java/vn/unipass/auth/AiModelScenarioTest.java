package vn.unipass.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/**
 * UNI-91 TEST.md T84, T85, T98, T99, T117: who may read and who may change the journey-ranking datasets and versions (Q41). The
 * datasets and versions are kept in the database; the AI service is stateless and is faked. SYS_ADMIN holds AI:READ and AI:MANAGE (V51);
 * a support agent holds neither until AI:READ is granted for the test. No money is touched.
 */
class AiModelScenarioTest extends AuthScenarioSupport {

    private static final String BASE = "/api/v1/ai-models/journey-ranking";
    private static final String[] READS = {BASE, BASE + "/versions", BASE + "/datasets", BASE + "/datasets/builtin/rows"};
    private static final ObjectMapper JSON = new ObjectMapper();

    @TestConfiguration
    static class Fakes {
        @Bean
        @Primary
        FakeAiModelClient fakeAiModelClient() {
            return new FakeAiModelClient();
        }
    }

    @Autowired
    private FakeAiModelClient fake;

    @BeforeEach
    void resetFake() {
        fake.reset();
    }

    @AfterEach
    void revoke() {
        admin().update("delete from tblRolePermission where RoleId = (select RoleId from tblRole where RoleCode = 'SUPPORT_AGENT') "
                + "and PermissionId in (select PermissionId from tblPermission where PermissionCode in ('AI:READ', 'AI:MANAGE'))");
    }

    private void grantToSupportAgent(String permission) {
        admin().update("insert into tblRolePermission (RoleId, PermissionId) select r.RoleId, p.PermissionId from tblRole r, tblPermission p "
                + "where r.RoleCode = 'SUPPORT_AGENT' and p.PermissionCode = ?", permission);
    }

    private static MockHttpServletRequestBuilder withCsrf(MockHttpServletRequestBuilder builder, Cookie session) {
        String token = UUID.randomUUID().toString();
        return builder.cookie(new Cookie("XSRF-TOKEN", token), session).header("X-XSRF-TOKEN", token);
    }

    /** The changes an administrator can make, each as a request; the ids need not exist because a caller without AI:MANAGE never gets that far. */
    private MockHttpServletRequestBuilder[] writes(Cookie session) {
        return new MockHttpServletRequestBuilder[] {
                withCsrf(MockMvcRequestBuilders.post(BASE + "/train").contentType("application/json").content("{\"datasetId\":\"builtin\"}"), session),
                withCsrf(MockMvcRequestBuilders.post(BASE + "/versions/v001-logit/activate"), session),
                withCsrf(MockMvcRequestBuilders.patch(BASE + "/versions/v002-logit").contentType("application/json")
                        .content("{\"label\":\"Bản thử\",\"description\":\"\"}"), session),
                withCsrf(MockMvcRequestBuilders.delete(BASE + "/versions/v002-logit"), session),
                withCsrf(MockMvcRequestBuilders.multipart(BASE + "/datasets/upload")
                        .file(new MockMultipartFile("file", "d.csv", "text/csv", "a,b\n1,2\n".getBytes(StandardCharsets.UTF_8))).param("name", "up"), session),
                withCsrf(MockMvcRequestBuilders.patch(BASE + "/datasets/ds-none").contentType("application/json").content("{\"name\":\"X\"}"), session),
                withCsrf(MockMvcRequestBuilders.delete(BASE + "/datasets/ds-none"), session),
                withCsrf(MockMvcRequestBuilders.delete(BASE + "/datasets/real/queries/q1"), session),
                withCsrf(MockMvcRequestBuilders.post(BASE + "/train").contentType("application/json")
                        .content("{\"datasetId\":\"builtin\",\"trainPercent\":70,\"maxIterations\":30}"), session),
                withCsrf(MockMvcRequestBuilders.get(BASE + "/datasets/builtin/download"), session)};
    }

    @Test
    @DisplayName("T84 T98: reading needs AI:READ: no login 401, a staff account without it 403, with it 200")
    void readsNeedAiRead() throws Exception {
        for (String path : READS) {
            mvc.perform(MockMvcRequestBuilders.get(path)).andExpect(status().isUnauthorized());
        }
        Cookie agent = staffSession(FMC_005);
        for (String path : READS) {
            mvc.perform(MockMvcRequestBuilders.get(path).cookie(agent)).andExpect(status().isForbidden());
        }
        assertThat(fake.reads.get()).isZero();

        grantToSupportAgent("AI:READ");
        for (String path : READS) {
            mvc.perform(MockMvcRequestBuilders.get(path).cookie(agent)).andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200));
        }
        // SPECS Q80: the dataset list no longer reads the base set from the AI service, so one of the four reads stays inside the server.
        assertThat(fake.reads.get()).isEqualTo(READS.length - 1);
    }

    @Test
    @DisplayName("T98 T117: changing needs AI:MANAGE: AI:READ alone gets 403 on every change and nothing reaches the AI service")
    void changesNeedAiManage() throws Exception {
        Cookie agent = staffSession(FMC_005);
        grantToSupportAgent("AI:READ");
        for (MockHttpServletRequestBuilder request : writes(agent)) {
            mvc.perform(request).andExpect(status().isForbidden());
        }
        assertThat(fake.calls.get()).isZero();
        assertThat(fake.reads.get()).isZero();
    }

    @Test
    @DisplayName("T85 T99: each change by SYS_ADMIN is logged, a trained version is saved without being put in service, and no ledger row appears")
    void changesAreLoggedAndKept() throws Exception {
        Long ledgerBefore = admin().queryForObject("select count(*) from tblLedgerEntry", Long.class);
        Cookie sysAdmin = staffSession(FMC_001);

        mvc.perform(withCsrf(MockMvcRequestBuilders.post(BASE + "/train").contentType("application/json").content("{\"datasetId\":\"builtin\"}"), sysAdmin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.versionId").value("v002-logit")).andExpect(jsonPath("$.data.active").value(false));
        mvc.perform(withCsrf(MockMvcRequestBuilders.patch(BASE + "/versions/v002-logit").contentType("application/json")
                .content("{\"label\":\"Bản thử\",\"description\":\"ghi chú\"}"), sysAdmin)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.label").value("Bản thử"));
        mvc.perform(withCsrf(MockMvcRequestBuilders.post(BASE + "/versions/v002-logit/activate"), sysAdmin)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.active").value(true));
        mvc.perform(withCsrf(MockMvcRequestBuilders.delete(BASE + "/versions/v002-logit"), sysAdmin)).andExpect(status().isConflict());
        mvc.perform(withCsrf(MockMvcRequestBuilders.post(BASE + "/versions/v001-logit/activate"), sysAdmin)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.builtIn").value(true));
        mvc.perform(withCsrf(MockMvcRequestBuilders.delete(BASE + "/versions/v002-logit"), sysAdmin)).andExpect(status().isOk());
        String uploaded = mvc.perform(withCsrf(MockMvcRequestBuilders.multipart(BASE + "/datasets/upload")
                .file(new MockMultipartFile("file", "d.csv", "text/csv", "a,b\n1,2\n".getBytes(StandardCharsets.UTF_8))).param("name", "up"), sysAdmin))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        JsonNode created = JSON.readTree(uploaded).path("data");
        assertThat(created.path("nQueries").asInt()).isEqualTo(12);
        mvc.perform(withCsrf(MockMvcRequestBuilders.patch(BASE + "/datasets/" + created.path("datasetId").asText()).contentType("application/json")
                .content("{\"name\":\"Tên mới\"}"), sysAdmin)).andExpect(status().isOk()).andExpect(jsonPath("$.data.name").value("Tên mới"));
        mvc.perform(withCsrf(MockMvcRequestBuilders.patch(BASE + "/datasets/real").contentType("application/json").content("{\"name\":\"Khác\"}"), sysAdmin))
                .andExpect(status().isConflict());
        mvc.perform(withCsrf(MockMvcRequestBuilders.patch(BASE + "/datasets/builtin").contentType("application/json").content("{\"name\":\"Khác\"}"), sysAdmin))
                .andExpect(status().isConflict());
        mvc.perform(withCsrf(MockMvcRequestBuilders.patch(BASE + "/datasets/" + created.path("datasetId").asText()).contentType("application/json")
                .content("{\"name\":\" \"}"), sysAdmin)).andExpect(status().isBadRequest());
        String rowsUrl = BASE + "/datasets/" + created.path("datasetId").asText() + "/rows";
        mvc.perform(MockMvcRequestBuilders.get(rowsUrl).cookie(sysAdmin).param("entitlement", "FREE_POOR")).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(org.hamcrest.Matchers.greaterThan(0)));
        mvc.perform(MockMvcRequestBuilders.get(rowsUrl).cookie(sysAdmin).param("entitlement", "FREE_ELDERLY")).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(0)).andExpect(jsonPath("$.data.items.length()").value(0));
        mvc.perform(MockMvcRequestBuilders.get(rowsUrl).cookie(sysAdmin).param("query", "zzz")).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(0));
        mvc.perform(MockMvcRequestBuilders.get(rowsUrl).cookie(sysAdmin).param("query", "u12")).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].queryId").value("U12"));
        mvc.perform(withCsrf(MockMvcRequestBuilders.delete(BASE + "/datasets/" + created.path("datasetId").asText() + "/queries/U1"), sysAdmin))
                .andExpect(status().isOk());
        mvc.perform(withCsrf(MockMvcRequestBuilders.delete(BASE + "/datasets/" + created.path("datasetId").asText()), sysAdmin)).andExpect(status().isOk());

        for (String method : new String[] {"trainModel", "activateVersion", "updateVersion", "deleteVersion", "uploadDataset", "renameDataset", "deleteQuery",
                "deleteDataset"}) {
            assertThat(admin().queryForObject("select count(*) from tblSystemLog where ServiceName = 'AiModelService' and MethodName = ?", Long.class, method))
                    .as(method).isGreaterThanOrEqualTo(1L);
        }
        assertThat(fake.lastUpload).isEqualTo("a,b\n1,2\n".getBytes(StandardCharsets.UTF_8));
        assertThat(admin().queryForObject("select count(*) from tblLedgerEntry", Long.class)).isEqualTo(ledgerBefore);
    }

    @Test
    @DisplayName("T154 T155 T156: training takes the split and the step limit, the status shows three steps done, and a value outside the choices is a 400")
    void trainingOptionsAndProgress() throws Exception {
        Cookie sysAdmin = staffSession(FMC_001);
        mvc.perform(MockMvcRequestBuilders.get(BASE + "/train/status")).andExpect(status().isUnauthorized());

        String trained = mvc.perform(withCsrf(MockMvcRequestBuilders.post(BASE + "/train").contentType("application/json")
                .content("{\"datasetId\":\"builtin\",\"trainPercent\":70,\"maxIterations\":30}"), sysAdmin)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.config.trainPercent").value(70)).andExpect(jsonPath("$.data.config.maxIterations").value(30))
                .andExpect(jsonPath("$.data.convergence.length()").value(2)).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        String versionId = JSON.readTree(trained).path("data").path("versionId").asText();
        assertThat(fake.lastTrainPercent).isEqualTo(70);
        assertThat(fake.lastMaxIterations).isEqualTo(30);

        mvc.perform(MockMvcRequestBuilders.get(BASE + "/train/status").cookie(sysAdmin)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("DONE")).andExpect(jsonPath("$.data.versionId").value(versionId))
                .andExpect(jsonPath("$.data.steps.length()").value(3)).andExpect(jsonPath("$.data.steps[0].key").value("LOAD_DATA"))
                .andExpect(jsonPath("$.data.steps[1].state").value("DONE")).andExpect(jsonPath("$.data.steps[2].state").value("DONE"));

        mvc.perform(withCsrf(MockMvcRequestBuilders.post(BASE + "/train").contentType("application/json")
                .content("{\"datasetId\":\"builtin\",\"initialBetas\":[0.1,0.2,0.3,0.5,0.4],\"l2Common\":50,\"l2Entitlement\":3}"), sysAdmin))
                .andExpect(status().isOk());
        assertThat(fake.lastOptions.initialBetas()).containsExactly(0.1, 0.2, 0.3, 0.5, 0.4);
        assertThat(fake.lastOptions.l2Common()).isEqualTo(50.0);
        assertThat(fake.lastOptions.l2Entitlement()).isEqualTo(3.0);
        String second = mvc.perform(MockMvcRequestBuilders.get(BASE + "/versions").cookie(sysAdmin)).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(JSON.readTree(second).path("data").size()).isGreaterThanOrEqualTo(2);

        mvc.perform(MockMvcRequestBuilders.get(BASE + "/versions").cookie(sysAdmin)).andExpect(status().isOk());
        int namedCalls = fake.calls.get();
        String named = mvc.perform(withCsrf(MockMvcRequestBuilders.post(BASE + "/train").contentType("application/json")
                .content("{\"datasetId\":\"builtin\",\"versionName\":\"  Bản tháng 12 \"}"), sysAdmin)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.label").value("Bản tháng 12")).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        String namedId = JSON.readTree(named).path("data").path("versionId").asText();
        assertThat(fake.calls.get()).isEqualTo(namedCalls + 1);
        mvc.perform(withCsrf(MockMvcRequestBuilders.post(BASE + "/train").contentType("application/json")
                .content("{\"datasetId\":\"builtin\",\"versionName\":\"bản  THÁNG 12\"}"), sysAdmin)).andExpect(status().isConflict());
        assertThat(fake.calls.get()).isEqualTo(namedCalls + 1);
        mvc.perform(withCsrf(MockMvcRequestBuilders.delete(BASE + "/versions/" + namedId), sysAdmin)).andExpect(status().isOk());

        int callsBefore = fake.calls.get();
        for (String body : new String[] {"{\"datasetId\":\"builtin\",\"trainPercent\":45}", "{\"datasetId\":\"builtin\",\"maxIterations\":5}",
                "{\"datasetId\":\"builtin\",\"maxIterations\":101}", "{\"datasetId\":\"builtin\",\"initialBetas\":[0.1,0.2]}",
                "{\"datasetId\":\"builtin\",\"initialBetas\":[0.1,0.2,0.3,0.4,-1]}", "{\"datasetId\":\"builtin\",\"l2Common\":0}",
                "{\"datasetId\":\"builtin\",\"l2Entitlement\":500}", "{\"datasetId\":\"builtin\",\"trainPercent\":96}"}) {
            mvc.perform(withCsrf(MockMvcRequestBuilders.post(BASE + "/train").contentType("application/json").content(body), sysAdmin))
                    .andExpect(status().isBadRequest());
        }
        assertThat(fake.calls.get()).isEqualTo(callsBefore);

        mvc.perform(withCsrf(MockMvcRequestBuilders.delete(BASE + "/versions/" + versionId), sysAdmin)).andExpect(status().isOk());
    }

    @Test
    @DisplayName("T154: the training status needs AI:READ: a staff account without it gets 403, with it 200")
    void trainingStatusNeedsAiRead() throws Exception {
        Cookie agent = staffSession(FMC_005);
        mvc.perform(MockMvcRequestBuilders.get(BASE + "/train/status").cookie(agent)).andExpect(status().isForbidden());
        grantToSupportAgent("AI:READ");
        mvc.perform(MockMvcRequestBuilders.get(BASE + "/train/status").cookie(agent)).andExpect(status().isOk());
    }

    @Test
    @DisplayName("the base version and the real data cannot be edited or deleted (409), and a body with a name over 80 characters is a 400")
    void protectedItemsAndBadBodiesAreRefused() throws Exception {
        Cookie sysAdmin = staffSession(FMC_001);

        mvc.perform(withCsrf(MockMvcRequestBuilders.patch(BASE + "/versions/v001-logit").contentType("application/json")
                .content("{\"label\":\"x\",\"description\":\"\"}"), sysAdmin)).andExpect(status().isConflict());
        mvc.perform(withCsrf(MockMvcRequestBuilders.delete(BASE + "/versions/v001-logit"), sysAdmin)).andExpect(status().isConflict());
        mvc.perform(withCsrf(MockMvcRequestBuilders.delete(BASE + "/datasets/real"), sysAdmin)).andExpect(status().isConflict());
        mvc.perform(withCsrf(MockMvcRequestBuilders.delete(BASE + "/datasets/builtin"), sysAdmin)).andExpect(status().isConflict());
        mvc.perform(withCsrf(MockMvcRequestBuilders.patch(BASE + "/versions/v002-logit").contentType("application/json")
                .content("{\"label\":\"" + "x".repeat(81) + "\",\"description\":\"\"}"), sysAdmin)).andExpect(status().isBadRequest());

        assertThat(fake.calls.get()).isZero();
    }
}
