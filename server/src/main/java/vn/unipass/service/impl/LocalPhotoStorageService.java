package vn.unipass.service.impl;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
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
 * (Supabase in runtime; in-memory in tests). Source: UNI-103 human follow-up (align with Q2 a); UNI-32 Q1;
 * .vibe/UNI-86/SPECS.md Q5 (photos of one submission are stored at the same time).
 */
@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class LocalPhotoStorageService implements PhotoStorageService {

    private static final String KEY_PREFIX = "photos/";
    private static final Map<String, byte[]> MAGIC_BYTES = Map.of(
            "image/jpeg", new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF},
            "image/png", new byte[] {(byte) 0x89, 0x50, 0x4E, 0x47},
            "image/webp", new byte[] {'R', 'I', 'F', 'F'});
    private static final Map<String, String> EXTENSIONS = Map.of("image/jpeg", ".jpg", "image/png", ".png", "image/webp", ".webp");
    private static final int WEBP_HEADER_LENGTH = 12;

    EvidenceStorage evidenceStorage;
    ExecutorService storageExecutor;

    @Override
    public String store(MultipartFile file) {
        validateImage(file);
        return write(file);
    }

    // Checks every photo first, then writes them at the same time; on a failure removes the ones already written (UNI-86 Q5).
    @Override
    public List<String> storeAll(List<MultipartFile> files) {
        files.forEach(this::validateImage);
        List<CompletableFuture<String>> writes = files.stream()
                .map(file -> CompletableFuture.supplyAsync(() -> write(file), storageExecutor))
                .toList();
        List<String> stored = new ArrayList<>();
        AppException failure = null;
        for (CompletableFuture<String> write : writes) {
            try {
                stored.add(write.join());
            } catch (CompletionException e) {
                failure = failure != null ? failure : asAppException(e.getCause());
            }
        }
        if (failure != null) {
            log.warn("[PhotoStorageService.storeAll] One photo failed, removing {} stored photo(s)", stored.size());
            stored.forEach(evidenceStorage::delete);
            throw failure;
        }
        log.info("[PhotoStorageService.storeAll] Wrote {} photos at the same time", stored.size());
        return stored;
    }

    @Override
    public Resource loadAsResource(String key) {
        if (key == null || key.isBlank() || key.contains("..") || !key.startsWith(KEY_PREFIX)) {
            throw new AppException(ErrorCode.EVIDENCE_NOT_FOUND);
        }
        log.info("[PhotoStorageService.loadAsResource] Loading key={}", key);
        return evidenceStorage.loadAsResource(key);
    }

    // Writes one already-checked photo under a new key.
    private String write(MultipartFile file) {
        String key = KEY_PREFIX + UUID.randomUUID() + EXTENSIONS.get(file.getContentType());
        try (InputStream in = file.getInputStream()) {
            evidenceStorage.store(key, in, file.getSize(), file.getContentType());
        } catch (IOException e) {
            throw new UncheckedIOException("Could not store photo key=" + key, e);
        } catch (RuntimeException e) {
            // The store may have kept part of the photo before it failed or timed out; it is removed so no ID photo is left behind
            // (review F6).
            evidenceStorage.delete(key);
            throw e;
        }
        log.info("[PhotoStorageService.store] Wrote photo key={}, {} bytes (EvidenceStorage)", key, file.getSize());
        return key;
    }

    private static AppException asAppException(Throwable cause) {
        if (cause instanceof AppException appException) {
            return appException;
        }
        log.error("[PhotoStorageService.storeAll] Unexpected failure while storing a photo", cause);
        return new AppException(ErrorCode.EVIDENCE_STORAGE_UNAVAILABLE);
    }

    private void validateImage(MultipartFile file) {
        byte[] signature = MAGIC_BYTES.get(file.getContentType());
        if (signature == null) {
            throw new AppException(ErrorCode.INVALID_PHOTO_FORMAT);
        }
        boolean webp = "image/webp".equals(file.getContentType());
        byte[] header;
        try (InputStream in = file.getInputStream()) {
            header = in.readNBytes(webp ? WEBP_HEADER_LENGTH : signature.length);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        if (header.length < signature.length || !Arrays.equals(signature, Arrays.copyOf(header, signature.length))) {
            throw new AppException(ErrorCode.INVALID_PHOTO_FORMAT);
        }
        // A WEBP file is RIFF at 0..3 and the tag WEBP at 8..11; RIFF alone is also WAV or AVI.
        if (webp && !(header.length == WEBP_HEADER_LENGTH && header[8] == 'W' && header[9] == 'E' && header[10] == 'B' && header[11] == 'P')) {
            throw new AppException(ErrorCode.INVALID_PHOTO_FORMAT);
        }
    }
}
