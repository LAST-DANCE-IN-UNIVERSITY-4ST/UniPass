package vn.unipass.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.cloudinary.Cloudinary;
import com.cloudinary.Uploader;
import com.cloudinary.utils.ObjectUtils;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.springframework.core.io.Resource;
import vn.unipass.config.CloudinaryProperties;
import vn.unipass.dto.response.storage.EvidenceUrlResponse;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;

/**
 * The Cloudinary file store: where each kind of file goes, the signed URL, and the errors. Source: .vibe/UNI-86/TEST.md U11 to U15;
 * SPECS Q9, Q12 (300 seconds), Q17 (A), Q18 (A).
 */
class CloudinaryEvidenceStorageTest {

    private Cloudinary cloudinary;
    private Uploader uploader;
    private SupabaseEvidenceStorageTest.FakeHttpClient httpClient;
    private CloudinaryEvidenceStorage storage;

    @BeforeEach
    void setUp() {
        // A real client only builds the signed URLs (no network); the mock stands in for the upload calls.
        Cloudinary real = new Cloudinary(ObjectUtils.asMap("cloud_name", "demo", "api_key", "key", "api_secret", "secret", "secure", true));
        cloudinary = mock(Cloudinary.class);
        uploader = mock(Uploader.class);
        when(cloudinary.uploader()).thenReturn(uploader);
        when(cloudinary.url()).thenAnswer(invocation -> real.url());
        httpClient = new SupabaseEvidenceStorageTest.FakeHttpClient();
        CloudinaryProperties properties = new CloudinaryProperties("demo", "key", "secret", 300, 30);
        Clock clock = Clock.fixed(Instant.parse("2026-11-12T03:00:00Z"), ZoneOffset.UTC);
        storage = new CloudinaryEvidenceStorage(cloudinary, properties, httpClient, clock);
    }

    @ParameterizedTest(name = "U11 {0}")
    @CsvSource({
            "evidence/r1/a.jpg, image, evidence/r1/a",
            "photos/b.png,      image, photos/b",
            "evidence/r1/c.pdf, raw,   evidence/r1/c.pdf"
    })
    @DisplayName("U11 JPEG and PNG are stored as images without the extension in the public id, other files as raw with it; all authenticated (Q17)")
    void u11_kindOfAssetFollowsTheExtension(String key, String resourceType, String publicId) throws IOException {
        storage.store(key, new ByteArrayInputStream(new byte[] {1, 2, 3}), 3, "application/octet-stream");

        ArgumentCaptor<Map<String, Object>> options = ArgumentCaptor.forClass(Map.class);
        verify(uploader).upload(any(), options.capture());
        assertThat(options.getValue())
                .containsEntry("resource_type", resourceType)
                .containsEntry("public_id", publicId)
                .containsEntry("type", "authenticated");
    }

    @Test
    @DisplayName("U12 signed URL of an image and of a PDF are on res.cloudinary.com, authenticated and signed; it expires 300 seconds after the fixed time (Q12, Q18)")
    void u12_signedUrlIsAuthenticatedAndSigned() {
        EvidenceUrlResponse image = storage.createSignedUrl("evidence/r1/a.jpg");
        EvidenceUrlResponse pdf = storage.createSignedUrl("evidence/r1/c.pdf");

        // The SDK puts a version segment before the path and an analytics query after it, so the path is checked inside the URL.
        assertThat(image.url()).startsWith("https://res.cloudinary.com/demo/image/authenticated/s--").contains("/evidence/r1/a.jpg");
        assertThat(pdf.url()).startsWith("https://res.cloudinary.com/demo/raw/authenticated/s--").contains("/evidence/r1/c.pdf");
        assertThat(image.expiresAt().toInstant()).isEqualTo(Instant.parse("2026-11-12T03:05:00Z"));
    }

    @Test
    @DisplayName("U13 an upload that fails in the SDK is EVIDENCE_STORAGE_UNAVAILABLE (Q9)")
    void u13_uploadFailureIsStorageUnavailable() throws IOException {
        when(uploader.upload(any(), anyMap())).thenThrow(new IOException("connection reset"));

        assertThatThrownBy(() -> storage.store("evidence/r1/a.jpg", new ByteArrayInputStream(new byte[] {1}), 1, "image/jpeg"))
                .isInstanceOf(AppException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.EVIDENCE_STORAGE_UNAVAILABLE);
    }

    @ParameterizedTest(name = "U14 {0}")
    @CsvSource({
            "evidence/r1/a.jpg, evidence/r1/a,       image",
            "evidence/r1/c.pdf, evidence/r1/c.pdf,   raw"
    })
    @DisplayName("U14 delete removes the right kind of asset, authenticated, and clears the CDN copy; an SDK failure is not thrown")
    void u14_deleteUsesTheRightAssetAndInvalidates(String key, String publicId, String resourceType) throws IOException {
        when(uploader.destroy(eq(publicId), anyMap())).thenThrow(new IOException("boom"));

        storage.delete(key);

        ArgumentCaptor<Map<String, Object>> options = ArgumentCaptor.forClass(Map.class);
        verify(uploader).destroy(eq(publicId), options.capture());
        assertThat(options.getValue())
                .containsEntry("resource_type", resourceType)
                .containsEntry("type", "authenticated")
                .containsEntry("invalidate", true);
    }

    @Test
    @DisplayName("U15 loadAsResource streams a 200 with its length, answers 404 as EVIDENCE_NOT_FOUND and a refusal as EVIDENCE_STORAGE_UNAVAILABLE (Q4, Q18)")
    void u15_loadStreamsAndMapsErrors() throws Exception {
        byte[] bytes = "downloaded file bytes".getBytes(StandardCharsets.UTF_8);
        httpClient.nextStatusCode = 200;
        httpClient.nextBody = new ByteArrayInputStream(bytes);
        httpClient.nextHeaders = Map.of("content-length", List.of(String.valueOf(bytes.length)));

        Resource resource = storage.loadAsResource("evidence/r1/c.pdf");

        assertThat(resource.contentLength()).isEqualTo(bytes.length);
        assertThat(resource.getInputStream().readAllBytes()).isEqualTo(bytes);

        httpClient.nextStatusCode = 404;
        httpClient.nextBody = new ByteArrayInputStream(new byte[0]);
        assertThatThrownBy(() -> storage.loadAsResource("evidence/r1/c.pdf"))
                .isInstanceOf(AppException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.EVIDENCE_NOT_FOUND);

        httpClient.nextStatusCode = 401;
        httpClient.nextBody = new ByteArrayInputStream(new byte[0]);
        httpClient.nextHeaders = Map.of("x-cld-error", List.of("deny or ACL failure"));
        assertThatThrownBy(() -> storage.loadAsResource("evidence/r1/c.pdf"))
                .isInstanceOf(AppException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.EVIDENCE_STORAGE_UNAVAILABLE);
    }
}
