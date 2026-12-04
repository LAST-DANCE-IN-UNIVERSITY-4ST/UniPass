package vn.unipass.service.impl;

import com.cloudinary.Cloudinary;
import com.cloudinary.api.exceptions.NotFound;
import com.cloudinary.utils.ObjectUtils;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Clock;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import vn.unipass.config.CloudinaryProperties;
import vn.unipass.dto.response.storage.EvidenceUrlResponse;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.service.EvidenceStorage;

/**
 * Cloudinary implementation of EvidenceStorage, used when STORAGE_PROVIDER=cloudinary. Every file is stored with delivery type
 * "authenticated", so it opens only through a signed URL: JPEG and PNG as images, every other file (PDF, DOCX, XLSX, CSV) as raw.
 * The kind of file comes from the extension of the storage key, so no new column is needed.
 * Source: .vibe/UNI-86/PLAN.md §9; SPECS.md Q4, Q9, Q12, Q16, Q17 (A), Q18 (A).
 */
@Slf4j
@Service
@ConditionalOnProperty(name = "STORAGE_PROVIDER", havingValue = "cloudinary")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class CloudinaryEvidenceStorage implements EvidenceStorage {

    private static final String AUTHENTICATED = "authenticated";
    private static final Set<String> IMAGE_EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp");

    Cloudinary cloudinary;
    CloudinaryProperties properties;
    HttpClient httpClient;
    Clock clock;

    /** Where a key lives on Cloudinary: the kind of asset, its public id, and the format an image is delivered in. */
    record Asset(String resourceType, String publicId, String format) {}

    // Uploads one file as an authenticated asset; the whole file is read once because the SDK sends a byte array.
    @Override
    public String store(String key, InputStream inputStream, long sizeBytes, String contentType) {
        log.info("[CloudinaryEvidenceStorage.store] Storing key={}, sizeBytes={}, contentType={}", key, sizeBytes, contentType);
        Asset asset = assetOf(key);
        long startedAt = System.nanoTime();
        try {
            byte[] bytes = inputStream.readAllBytes();
            cloudinary.uploader().upload(bytes, ObjectUtils.asMap(
                    "public_id", asset.publicId(),
                    "resource_type", asset.resourceType(),
                    "type", AUTHENTICATED,
                    "overwrite", true));
            log.info("[CloudinaryEvidenceStorage.store] Stored {} as {} ({} bytes, {} ms)",
                    key, asset.resourceType(), bytes.length, elapsedMillis(startedAt));
            return key;
        } catch (IOException | RuntimeException e) {
            log.error("[CloudinaryEvidenceStorage.store] Could not store {} ({} ms)", key, elapsedMillis(startedAt), e);
            throw new AppException(ErrorCode.EVIDENCE_STORAGE_UNAVAILABLE);
        }
    }

    // Opens the file from its signed URL and hands back the bytes as a stream, so the browser starts receiving at once (UNI-86 Q4).
    @Override
    public Resource loadAsResource(String key) {
        log.info("[CloudinaryEvidenceStorage.loadAsResource] Loading key={}", key);
        long startedAt = System.nanoTime();
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(signedUrl(assetOf(key))))
                    .timeout(Duration.ofSeconds(properties.timeoutSeconds()))
                    .GET()
                    .build();
            HttpResponse<InputStream> response = httpClient.send(request, HttpResponse.BodyHandlers.ofInputStream());
            int statusCode = response.statusCode();
            if (statusCode == 404) {
                closeQuietly(response.body());
                log.warn("[CloudinaryEvidenceStorage.loadAsResource] {} not found (404)", key);
                throw new AppException(ErrorCode.EVIDENCE_NOT_FOUND);
            }
            if (statusCode < 200 || statusCode >= 300) {
                // x-cld-error says why Cloudinary refused, for example PDF delivery still blocked on the Free plan (PLAN §9 R7).
                String reason = response.headers().firstValue("x-cld-error").orElse("none");
                closeQuietly(response.body());
                log.error("[CloudinaryEvidenceStorage.loadAsResource] Failed to download {}: HTTP {} (x-cld-error: {})", key, statusCode, reason);
                throw new AppException(ErrorCode.EVIDENCE_STORAGE_UNAVAILABLE);
            }
            String filename = filenameOf(key);
            long length = response.headers().firstValueAsLong("content-length").orElse(-1L);
            if (length < 0) {
                byte[] bytes = response.body().readAllBytes();
                return new StreamedStorageResource(new ByteArrayInputStream(bytes), bytes.length, filename);
            }
            log.info("[CloudinaryEvidenceStorage.loadAsResource] Streaming {} ({} bytes, first byte after {} ms)",
                    filename, length, elapsedMillis(startedAt));
            return new StreamedStorageResource(response.body(), length, filename);
        } catch (AppException e) {
            throw e;
        } catch (IOException e) {
            log.error("[CloudinaryEvidenceStorage.loadAsResource] I/O or timeout downloading {}", key, e);
            throw new AppException(ErrorCode.EVIDENCE_STORAGE_UNAVAILABLE);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AppException(ErrorCode.EVIDENCE_STORAGE_UNAVAILABLE);
        } catch (RuntimeException e) {
            // Only the key and the kind of error are logged: the message of such an error may hold the signed URL (review F5).
            log.error("[CloudinaryEvidenceStorage.loadAsResource] Could not open {}: {}", key, e.getClass().getSimpleName());
            throw new AppException(ErrorCode.EVIDENCE_STORAGE_UNAVAILABLE);
        }
    }

    // A signed URL is made here with the account secret, no call to Cloudinary. On the Free plan it does not expire, so expiresAt
    // only tells the screen how long to reuse it (UNI-86 Q18). The URL is never logged.
    @Override
    public EvidenceUrlResponse createSignedUrl(String key) {
        log.info("[CloudinaryEvidenceStorage.createSignedUrl] Signing key={}", key);
        try {
            String url = signedUrl(assetOf(key));
            return new EvidenceUrlResponse(url, OffsetDateTime.now(clock).plusSeconds(properties.signedUrlTtlSeconds()));
        } catch (RuntimeException e) {
            log.error("[CloudinaryEvidenceStorage.createSignedUrl] Could not sign {}: {}", key, e.getClass().getSimpleName());
            throw new AppException(ErrorCode.EVIDENCE_STORAGE_UNAVAILABLE);
        }
    }

    // Removes the asset and its copies on the CDN; a failure is logged, not thrown (the database row is already gone).
    @Override
    public void delete(String key) {
        log.info("[CloudinaryEvidenceStorage.delete] Deleting key={}", key);
        Asset asset = assetOf(key);
        try {
            Map<?, ?> result = cloudinary.uploader().destroy(asset.publicId(), ObjectUtils.asMap(
                    "resource_type", asset.resourceType(),
                    "type", AUTHENTICATED,
                    "invalidate", true));
            log.info("[CloudinaryEvidenceStorage.delete] Delete {} answered {}", key, result == null ? null : result.get("result"));
        } catch (IOException | RuntimeException e) {
            log.warn("[CloudinaryEvidenceStorage.delete] Could not delete {}: {}", key, e.getMessage());
        }
    }

    @Override
    public boolean exists(String key) {
        log.info("[CloudinaryEvidenceStorage.exists] Checking key={}", key);
        Asset asset = assetOf(key);
        try {
            cloudinary.api().resource(asset.publicId(), ObjectUtils.asMap(
                    "resource_type", asset.resourceType(),
                    "type", AUTHENTICATED));
            return true;
        } catch (NotFound e) {
            return false;
        } catch (Exception e) {
            log.warn("[CloudinaryEvidenceStorage.exists] Check for {} failed: {}", key, e.getMessage());
            return false;
        }
    }

    // The signed delivery URL of an asset (an image carries its format, a raw file has it in the public id).
    private String signedUrl(Asset asset) {
        com.cloudinary.Url url = cloudinary.url()
                .resourceType(asset.resourceType())
                .type(AUTHENTICATED)
                .secure(true)
                .signed(true);
        if (asset.format() != null) {
            url = url.format(asset.format());
        }
        return url.generate(asset.publicId());
    }

    // JPEG and PNG are images; every other extension is a raw file (UNI-86 Q17).
    static Asset assetOf(String key) {
        String normalized = key == null ? "" : key.replaceAll("^/+", "").replaceAll("/{2,}", "/");
        int dot = normalized.lastIndexOf('.');
        int slash = normalized.lastIndexOf('/');
        String extension = dot > slash ? normalized.substring(dot + 1).toLowerCase(Locale.ROOT) : "";
        if (IMAGE_EXTENSIONS.contains(extension)) {
            String format = "jpeg".equals(extension) ? "jpg" : extension;
            return new Asset("image", normalized.substring(0, dot), format);
        }
        return new Asset("raw", normalized, null);
    }

    private static String filenameOf(String key) {
        if (key == null || key.isBlank()) {
            return "evidence";
        }
        int lastSlash = key.lastIndexOf('/');
        return lastSlash >= 0 ? key.substring(lastSlash + 1) : key;
    }

    private static long elapsedMillis(long startedAtNanos) {
        return (System.nanoTime() - startedAtNanos) / 1_000_000;
    }

    private static void closeQuietly(InputStream stream) {
        try {
            stream.close();
        } catch (IOException ignored) {
            // nothing left to release
        }
    }
}
