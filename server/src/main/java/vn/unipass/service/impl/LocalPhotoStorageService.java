package vn.unipass.service.impl;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Arrays;
import java.util.Map;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.service.EvidenceStorage;
import vn.unipass.service.PhotoStorageService;

/**
 * Photo uploads (CCCD identity, physical-card request) via the same EvidenceStorage as minh chứng
 * (Supabase in runtime; in-memory in tests). Source: UNI-103 human follow-up (align with Q2 a); UNI-32 Q1.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class LocalPhotoStorageService implements PhotoStorageService {

    private static final String KEY_PREFIX = "photos/";
    private static final Map<String, byte[]> MAGIC_BYTES = Map.of(
            "image/jpeg", new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF},
            "image/png", new byte[] {(byte) 0x89, 0x50, 0x4E, 0x47});
    private static final Map<String, String> EXTENSIONS = Map.of("image/jpeg", ".jpg", "image/png", ".png");

    EvidenceStorage evidenceStorage;

    @Override
    public String store(MultipartFile file) {
        validateImage(file);
        String key = KEY_PREFIX + UUID.randomUUID() + EXTENSIONS.get(file.getContentType());
        try (InputStream in = file.getInputStream()) {
            evidenceStorage.store(key, in, file.getSize(), file.getContentType());
        } catch (IOException e) {
            throw new UncheckedIOException("Could not store photo key=" + key, e);
        }
        log.info("[PhotoStorageService.store] Wrote photo key={}, {} bytes (EvidenceStorage)", key, file.getSize());
        return key;
    }

    @Override
    public Resource loadAsResource(String key) {
        if (key == null || key.isBlank() || key.contains("..") || !key.startsWith(KEY_PREFIX)) {
            throw new AppException(ErrorCode.EVIDENCE_NOT_FOUND);
        }
        log.info("[PhotoStorageService.loadAsResource] Loading key={}", key);
        return evidenceStorage.loadAsResource(key);
    }

    private void validateImage(MultipartFile file) {
        byte[] signature = MAGIC_BYTES.get(file.getContentType());
        if (signature == null) {
            throw new AppException(ErrorCode.INVALID_PHOTO_FORMAT);
        }
        byte[] header;
        try (InputStream in = file.getInputStream()) {
            header = in.readNBytes(signature.length);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        if (!Arrays.equals(signature, header)) {
            throw new AppException(ErrorCode.INVALID_PHOTO_FORMAT);
        }
    }
}
