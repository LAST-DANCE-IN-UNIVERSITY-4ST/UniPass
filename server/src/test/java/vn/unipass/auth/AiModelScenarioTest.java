package vn.unipass.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
 * UNI-91 TEST.md T84, T85, T98, T99, T117: who may read and who may change the journey-ranking model, datasets and versions (Q41).
 * SYS_ADMIN holds AI:READ and AI:MANAGE (V51); a support agent holds neither until AI:READ is granted for the test. No money is touched.
 */
class AiModelScenarioTest extends AuthScenarioSupport {

    private static final String BASE = "/api/v1/ai-models/journey-ranking";
    private static final String[] READS = {BASE, BASE + "/versions", BASE + "/datasets", BASE + "/datasets/builtin/rows"};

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

    /** The seven changes an administrator can make, each as a request. */
    private MockHttpServletRequestBuilder[] writes(Cookie session) {
        return new MockHttpServletRequestBuilder[] {
                withCsrf(MockMvcRequestBuilders.post(BASE + "/train").contentType("application/json")
                        .content("{\"datasetId\":\"builtin\",\"algorithm\":\"RANDOM_FOREST\"}"), session),
                withCsrf(MockMvcRequestBuilders.post(BASE + "/versions/v001-logit/activate"), session),
                withCsrf(MockMvcRequestBuilders.patch(BASE + "/versions/v001-logit").contentType("application/json")
                        .content("{\"label\":\"Bản thử\",\"description\":\"\"}"), session),
                withCsrf(MockMvcRequestBuilders.delete(BASE + "/versions/v002-decision-tree"), session),
                withCsrf(MockMvcRequestBuilders.post(BASE + "/datasets/simulate").contentType("application/json")
                        .content("{\"name\":\"x\",\"nQueries\":200,\"shares\":{\"STUDENT\":40,\"OFFICE\":20,\"PASS\":20,\"SENIOR\":20},\"seed\":1}"), session),
                withCsrf(MockMvcRequestBuilders.multipart(BASE + "/datasets/upload")
                        .file(new MockMultipartFile("file", "d.csv", "text/csv", "a,b\n1,2\n".getBytes(StandardCharsets.UTF_8))).param("name", "x"), session),
                withCsrf(MockMvcRequestBuilders.delete(BASE + "/datasets/sim-1"), session)};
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
        assertThat(fake.reads.get()).isEqualTo(READS.length);
    }

    @Test
    @DisplayName("T98 T117: changing needs AI:MANAGE: AI:READ alone gets 403 on all seven changes and nothing reaches the AI service; SYS_ADMIN gets 200")
    void changesNeedAiManage() throws Exception {
        Cookie agent = staffSession(FMC_005);
        grantToSupportAgent("AI:READ");
        for (MockHttpServletRequestBuilder request : writes(agent)) {
            mvc.perform(request).andExpect(status().isForbidden());
        }
        assertThat(fake.writes.get()).isZero();

        Cookie sysAdmin = staffSession(FMC_001);
        for (MockHttpServletRequestBuilder request : writes(sysAdmin)) {
            mvc.perform(request).andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200));
        }
        assertThat(fake.writes.get()).isEqualTo(7);
    }

    @Test
    @DisplayName("T85 T99: every change is logged with who did it and no ledger row appears; the uploaded file reaches the AI service byte for byte")
    void changesAreLoggedAndUploadsPass() throws Exception {
        Long ledgerBefore = admin().queryForObject("select count(*) from tblLedgerEntry", Long.class);
        Cookie sysAdmin = staffSession(FMC_001);

        for (MockHttpServletRequestBuilder request : writes(sysAdmin)) {
            mvc.perform(request).andExpect(status().isOk());
        }

        for (String method : new String[] {"trainModel", "activateVersion", "updateVersion", "deleteVersion", "simulateDataset", "uploadDataset", "deleteDataset"}) {
            assertThat(admin().queryForObject("select count(*) from tblSystemLog where ServiceName = 'AiModelService' and MethodName = ?", Long.class, method))
                    .as(method).isEqualTo(1L);
        }
        assertThat(fake.lastUpload).isEqualTo("a,b\n1,2\n".getBytes(StandardCharsets.UTF_8));
        assertThat(fake.lastUploadName).isEqualTo("x");
        assertThat(admin().queryForObject("select count(*) from tblLedgerEntry", Long.class)).isEqualTo(ledgerBefore);
    }

    @Test
    @DisplayName("a body with an unknown algorithm or a version name over 80 characters is a 400, and nothing reaches the AI service")
    void badBodiesAreRefused() throws Exception {
        Cookie sysAdmin = staffSession(FMC_001);

        mvc.perform(withCsrf(MockMvcRequestBuilders.post(BASE + "/train").contentType("application/json")
                .content("{\"datasetId\":\"builtin\",\"algorithm\":\"SVM\"}"), sysAdmin)).andExpect(status().isBadRequest());
        mvc.perform(withCsrf(MockMvcRequestBuilders.patch(BASE + "/versions/v001-logit").contentType("application/json")
                .content("{\"label\":\"" + "x".repeat(81) + "\",\"description\":\"\"}"), sysAdmin)).andExpect(status().isBadRequest());

        assertThat(fake.writes.get()).isZero();
    }
}
