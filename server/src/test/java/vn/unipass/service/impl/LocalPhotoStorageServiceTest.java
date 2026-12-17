package vn.unipass.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.Resource;
import org.springframework.mock.web.MockMultipartFile;
import vn.unipass.dto.response.storage.EvidenceUrlResponse;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.service.EvidenceStorage;

/**
 * Storing the photos of one submission at the same time. Source: .vibe/UNI-86/TEST.md U6, U7, U8; SPECS Q5 (A).
 */
class LocalPhotoStorageServiceTest {

    private static final byte[] JPEG_HEADER = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};

    private ExecutorService executor;
    private RecordingStorage storage;
    private LocalPhotoStorageService service;

    @BeforeEach
    void setUp() {
        executor = Executors.newVirtualThreadPerTaskExecutor();
        storage = new RecordingStorage();
        service = new LocalPhotoStorageService(storage, executor);
    }

    @AfterEach
    void tearDown() {
        executor.close();
    }

    private static MockMultipartFile jpeg(String marker) {
        byte[] tail = marker.getBytes(StandardCharsets.UTF_8);
        byte[] content = new byte[JPEG_HEADER.length + tail.length];
        System.arraycopy(JPEG_HEADER, 0, content, 0, JPEG_HEADER.length);
        System.arraycopy(tail, 0, content, JPEG_HEADER.length, tail.length);
        return new MockMultipartFile("photo", marker + ".jpg", "image/jpeg", content);
    }

    @Test
    @DisplayName("U6 two valid photos are stored at the same time and the keys come back in the input order (Q5)")
    void u6_photosAreStoredAtTheSameTime() {
        // Each store call waits for the other one to start; stored one after the other, the first call would wait out its limit and fail.
        storage.bothMustStartTogether = new CountDownLatch(2);

        List<String> keys = service.storeAll(List.of(jpeg("front"), jpeg("back")));

        assertThat(keys).hasSize(2);
        assertThat(storage.contentOf(keys.get(0))).endsWith("front");
        assertThat(storage.contentOf(keys.get(1))).endsWith("back");
    }

    @Test
    @DisplayName("U7 when one of three photos cannot be stored, nothing is left in the store: the two stored are removed and so is the key of the failed one (Q5)")
    void u7_storedPhotosAreRemovedWhenOneFails() {
        assertThatThrownBy(() -> service.storeAll(List.of(jpeg("one"), jpeg("FAIL"), jpeg("three"))))
                .isInstanceOf(AppException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.EVIDENCE_STORAGE_UNAVAILABLE);

        assertThat(storage.stored).isEmpty();
        assertThat(storage.deleted).hasSize(3);
    }

    @Test
    @DisplayName("U8 a photo with a wrong signature is refused before any photo is stored: INVALID_PHOTO_FORMAT (Q5)")
    void u8_wrongSignatureIsRefusedBeforeStoring() {
        MockMultipartFile notAJpeg = new MockMultipartFile("photo", "x.jpg", "image/jpeg", "plain text".getBytes(StandardCharsets.UTF_8));

        assertThatThrownBy(() -> service.storeAll(List.of(jpeg("front"), notAJpeg)))
                .isInstanceOf(AppException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.INVALID_PHOTO_FORMAT);

        assertThat(storage.storeCalls).isZero();
    }

    private static MockMultipartFile webp(String declaredType, byte[] header) {
        return new MockMultipartFile("photo", "x.webp", declaredType, header);
    }

    private static byte[] riff(String formType) {
        byte[] bytes = new byte[16];
        byte[] riff = "RIFF".getBytes(StandardCharsets.US_ASCII);
        byte[] tag = formType.getBytes(StandardCharsets.US_ASCII);
        System.arraycopy(riff, 0, bytes, 0, 4);
        System.arraycopy(tag, 0, bytes, 8, 4);
        return bytes;
    }

    @Test
    @DisplayName("UNI-97 Q52 a real WEBP (RIFF....WEBP) is stored under a .webp key")
    void webpIsStoredWithItsExtension() {
        List<String> keys = service.storeAll(List.of(webp("image/webp", riff("WEBP"))));

        assertThat(keys).hasSize(1);
        assertThat(keys.get(0)).endsWith(".webp");
    }

    @Test
    @DisplayName("UNI-97 Q52 a RIFF file that is not WEBP (a WAV) is refused: INVALID_PHOTO_FORMAT")
    void riffThatIsNotWebpIsRefused() {
        assertThatThrownBy(() -> service.storeAll(List.of(webp("image/webp", riff("WAVE")))))
                .isInstanceOf(AppException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.INVALID_PHOTO_FORMAT);
        assertThat(storage.storeCalls).isZero();
    }

    @Test
    @DisplayName("UNI-97 Q52 a file that claims image/webp but is too short to carry the header is refused")
    void shortWebpIsRefused() {
        assertThatThrownBy(() -> service.storeAll(List.of(webp("image/webp", "RIFF".getBytes(StandardCharsets.US_ASCII)))))
                .isInstanceOf(AppException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.INVALID_PHOTO_FORMAT);
    }

    /** An in-memory store that records what it was asked to do; a photo whose bytes contain FAIL cannot be stored. */
    private static class RecordingStorage implements EvidenceStorage {
        final Map<String, byte[]> stored = new ConcurrentHashMap<>();
        final List<String> deleted = new CopyOnWriteArrayList<>();
        volatile int storeCalls;
        volatile CountDownLatch bothMustStartTogether;

        @Override
        public String store(String key, InputStream inputStream, long sizeBytes, String contentType) {
            storeCalls++;
            CountDownLatch gate = bothMustStartTogether;
            if (gate != null) {
                gate.countDown();
                try {
                    if (!gate.await(5, TimeUnit.SECONDS)) {
                        throw new AppException(ErrorCode.EVIDENCE_STORAGE_UNAVAILABLE);
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new AppException(ErrorCode.EVIDENCE_STORAGE_UNAVAILABLE);
                }
            }
            try {
                byte[] bytes = inputStream.readAllBytes();
                if (new String(bytes, StandardCharsets.UTF_8).contains("FAIL")) {
                    throw new AppException(ErrorCode.EVIDENCE_STORAGE_UNAVAILABLE);
                }
                stored.put(key, bytes);
                return key;
            } catch (IOException e) {
                throw new AppException(ErrorCode.EVIDENCE_STORAGE_UNAVAILABLE);
            }
        }

        String contentOf(String key) {
            return new String(stored.get(key), StandardCharsets.UTF_8);
        }

        @Override
        public Resource loadAsResource(String key) {
            throw new UnsupportedOperationException();
        }

        @Override
        public EvidenceUrlResponse createSignedUrl(String key) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void delete(String key) {
            deleted.add(key);
            stored.remove(key);
        }

        @Override
        public boolean exists(String key) {
            return stored.containsKey(key);
        }
    }
}
