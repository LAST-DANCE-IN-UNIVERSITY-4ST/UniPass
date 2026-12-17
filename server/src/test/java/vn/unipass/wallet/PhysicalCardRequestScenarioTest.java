package vn.unipass.wallet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.ResultActions;
import vn.unipass.dto.response.storage.EvidenceUrlResponse;
import vn.unipass.service.EvidenceStorage;
import vn.unipass.dto.request.card.SubmitPhysicalCardRequestRequest;
import vn.unipass.enums.CardDeliveryMethod;
import vn.unipass.enums.RequestedRiderClass;

/**
 * UNI-32 TEST.md T1 to T5, T14: the physical card request endpoint, public, no login (UP-SALE-06, 07).
 * Photos are stored through EvidenceStorage since UNI-86 (not under UPLOAD_DIR), so this class swaps in an in-memory storage: the
 * test reads the bytes back from it and never calls the real Cloudinary or Supabase configured in a developer's environment.
 */
@Import(PhysicalCardRequestScenarioTest.StorageBeans.class)
class PhysicalCardRequestScenarioTest extends TicketSalesScenarioSupport {

    private static final String API = "/api/v1/physical-card-requests";

    @Autowired
    private EvidenceStorage evidenceStorage;

    @TestConfiguration
    static class StorageBeans {

        @Bean
        @Primary
        EvidenceStorage inMemoryPhotoStorage() {
            return new EvidenceStorage() {
                private final Map<String, byte[]> files = new ConcurrentHashMap<>();

                @Override
                public String store(String key, InputStream inputStream, long sizeBytes, String contentType) {
                    try {
                        files.put(key, inputStream.readAllBytes());
                        return key;
                    } catch (IOException e) {
                        throw new IllegalStateException(e);
                    }
                }

                @Override
                public Resource loadAsResource(String key) {
                    return new ByteArrayResource(files.get(key));
                }

                @Override
                public EvidenceUrlResponse createSignedUrl(String key) {
                    return new EvidenceUrlResponse("https://storage.test/" + key, OffsetDateTime.now().plusSeconds(300));
                }

                @Override
                public void delete(String key) {
                    files.remove(key);
                }

                @Override
                public boolean exists(String key) {
                    return files.containsKey(key);
                }
            };
        }
    }

    // Real JPEG magic bytes (FF D8 FF) plus a readable tag, so LocalPhotoStorageService's content check passes.
    private static byte[] jpeg(String tag) {
        byte[] magic = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
        byte[] body = tag.getBytes();
        byte[] result = new byte[magic.length + body.length];
        System.arraycopy(magic, 0, result, 0, magic.length);
        System.arraycopy(body, 0, result, magic.length, body.length);
        return result;
    }

    private ResultActions submit(SubmitPhysicalCardRequestRequest data) throws Exception {
        return submit(data, new MockMultipartFile("photoFront", "front.jpg", "image/jpeg", jpeg("front")));
    }

    private ResultActions submit(SubmitPhysicalCardRequestRequest data, MockMultipartFile front) throws Exception {
        String token = UUID.randomUUID().toString();
        MockMultipartFile dataPart = new MockMultipartFile("data", "", "application/json", objectMapper.writeValueAsBytes(data));
        MockMultipartFile back = new MockMultipartFile("photoBack", "back.jpg", "image/jpeg", jpeg("back"));
        MockMultipartFile portrait = new MockMultipartFile("portrait", "portrait.jpg", "image/jpeg", jpeg("portrait"));
        return mvc.perform(multipart(API).file(dataPart).file(front).file(back).file(portrait)
                .cookie(new Cookie("XSRF-TOKEN", token)).header("X-XSRF-TOKEN", token));
    }

    private static SubmitPhysicalCardRequestRequest.SubmitPhysicalCardRequestRequestBuilder base() {
        return SubmitPhysicalCardRequestRequest.builder()
                .phoneNumber("0900000001")
                .idNumber("001099001234")
                .requestedClass(RequestedRiderClass.STANDARD);
    }

    private Map<String, Object> row(String physicalCardRequestId) {
        return admin().queryForMap("select * from tblPhysicalCardRequest where PhysicalCardRequestId = ?",
                UUID.fromString(physicalCardRequestId));
    }

    @Test
    @DisplayName("UNI-32 T1 submitting COURIER with an address is accepted at SUBMITTED, address stored (A2)")
    void t1_courierWithAddressAccepted() throws Exception {
        var request = base().deliveryMethod(CardDeliveryMethod.COURIER).deliveryAddress("12 Láng Hạ, Hà Nội").build();

        ResultActions result = submit(request);

        result.andExpect(status().isCreated()).andExpect(jsonPath("$.data.status").value("SUBMITTED"));
        String id = body(result).at("/data/physicalCardRequestId").asText();
        assertThat(row(id)).containsEntry("status", "SUBMITTED").containsEntry("deliveryaddress", "12 Láng Hạ, Hà Nội")
                .containsEntry("passengerentitlementid", null);
    }

    @Test
    @DisplayName("UNI-32 T2 submitting COURIER without an address is refused 400 DELIVERY_ADDRESS_REQUIRED, nothing written (A2, Q3(2))")
    void t2_courierWithoutAddressRefused() throws Exception {
        var request = base().deliveryMethod(CardDeliveryMethod.COURIER).build();
        long before = admin().queryForObject("select count(*) from tblPhysicalCardRequest", Long.class);

        submit(request).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value("Giao tận nơi phải có địa chỉ"));

        assertThat(admin().queryForObject("select count(*) from tblPhysicalCardRequest", Long.class)).isEqualTo(before);
    }

    @Test
    @DisplayName("UNI-32 T3 submitting PICKUP_KIM_MA without an address is accepted, DeliveryAddress stays NULL (A2)")
    void t3_pickupWithoutAddressAccepted() throws Exception {
        var request = base().deliveryMethod(CardDeliveryMethod.PICKUP_KIM_MA).build();

        ResultActions result = submit(request);

        result.andExpect(status().isCreated());
        String id = body(result).at("/data/physicalCardRequestId").asText();
        assertThat(row(id)).containsEntry("status", "SUBMITTED").containsEntry("deliveryaddress", null);
    }

    @Test
    @DisplayName("UNI-32 T4 the uploaded photo is stored through EvidenceStorage with the same bytes sent (A3, Q1; storage moved by UNI-86)")
    void t4_photosWrittenToDisk() throws Exception {
        var request = base().deliveryMethod(CardDeliveryMethod.PICKUP_KIM_MA).build();

        ResultActions result = submit(request);

        String id = body(result).at("/data/physicalCardRequestId").asText();
        Map<String, Object> stored = row(id);
        String frontKey = (String) stored.get("photofrontkey");
        assertThat(evidenceStorage.loadAsResource(frontKey).getContentAsByteArray()).isEqualTo(jpeg("front"));
    }

    @Test
    @DisplayName("UNI-32 T14 a photo part that is not really a JPEG/PNG is refused 400 INVALID_PHOTO_FORMAT, "
            + "and its file name cannot escape UPLOAD_DIR (review F1, F2)")
    void t14_nonImagePhotoRefused() throws Exception {
        var request = base().deliveryMethod(CardDeliveryMethod.PICKUP_KIM_MA).build();
        MockMultipartFile maliciousFront = new MockMultipartFile("photoFront", "../../../../tmp/evil.jpg", "image/jpeg",
                "not-a-real-jpeg".getBytes());

        submit(request, maliciousFront).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Ảnh phải là JPEG, PNG hoặc WEBP"));

        assertThat(Files.exists(Path.of("/tmp/evil.jpg"))).isFalse();
    }

    @Test
    @DisplayName("UNI-32 T5 the stored IdNumberHash is a 32-byte HMAC, not the CCCD number itself (A1)")
    void t5_idNumberIsHashedNotStored() throws Exception {
        var request = base().deliveryMethod(CardDeliveryMethod.PICKUP_KIM_MA).build();

        ResultActions result = submit(request);

        String id = body(result).at("/data/physicalCardRequestId").asText();
        byte[] hash = (byte[]) row(id).get("idnumberhash");
        assertThat(hash).hasSize(32);
        assertThat(new String(hash)).doesNotContain("001099001234");
    }
}
