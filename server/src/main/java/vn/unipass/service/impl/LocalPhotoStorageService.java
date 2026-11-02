package vn.unipass.service.impl;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Map;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import vn.unipass.config.PhysicalCardProperties;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.service.PhotoStorageService;

/**
 * Writes a photo under the local folder named by PHYSICAL_CARD_UPLOAD_DIR (UNI-32 Q1). Demo-grade, not a production
 * store. The key is always a random UUID plus a fixed extension chosen by the server from the validated image type —
 * never from the client's file name — so this public, no-login endpoint cannot write outside uploadDir (review F1).
 */
@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class LocalPhotoStorageService implements PhotoStorageService {

    private static final Map<String, byte[]> MAGIC_BYTES = Map.of(
            "image/jpeg", new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF},
            "image/png", new byte[] {(byte) 0x89, 0x50, 0x4E, 0x47});
    private static final Map<String, String> EXTENSIONS = Map.of("image/jpeg", ".jpg", "image/png", ".png");

    PhysicalCardProperties properties;

    @Override
    public String store(MultipartFile file) {
        validateImage(file);
        String key = UUID.randomUUID() + EXTENSIONS.get(file.getContentType());
        Path target = Path.of(properties.uploadDir()).resolve(key);
        try {
            Files.createDirectories(target.getParent());
            file.transferTo(target);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not write photo to " + target, e);
        }
        log.info("[PhotoStorageService.store] Wrote photo {}, {} bytes", key, file.getSize());
        return key;
    }

    // Only JPEG or PNG, confirmed by the first bytes of the file, not just the declared Content-Type (review F2).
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
