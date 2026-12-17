package vn.unipass.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Clock;
import java.time.Duration;
import java.time.OffsetDateTime;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import vn.unipass.config.SupabaseProperties;
import vn.unipass.dto.response.storage.EvidenceUrlResponse;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.service.EvidenceStorage;

/**
 * Supabase Storage implementation of EvidenceStorage.
 * Stores, streams, signs and deletes evidence files in a Supabase Storage bucket via REST API.
 * Source: docs/specs/kien/srs-08-bu-tru.md UP-CLR-29, Q94b; docs/database/08-revenue-clearing.md §4.14;
 * .vibe/UNI-86/SPECS.md Q4, Q5, Q9, Q12.
 */
@Slf4j
@Service
@ConditionalOnProperty(name = "STORAGE_PROVIDER", havingValue = "supabase", matchIfMissing = true)
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class SupabaseEvidenceStorage implements EvidenceStorage {

    private static final ObjectMapper JSON = new ObjectMapper();

    SupabaseProperties supabaseProperties;
    HttpClient httpClient;
    Clock clock;

    // Uploads one file as a stream with its known length (no copy in memory) and a browser cache lifetime (UNI-86 Q5, Q9).
    @Override
    public String store(String key, InputStream inputStream, long sizeBytes, String contentType) {
        log.info("[SupabaseEvidenceStorage.store] Storing evidence key={}, sizeBytes={}, contentType={}",
                key, sizeBytes, contentType);
        String normalizedKey = normalizeKey(key);
        String mediaType = (contentType != null && !contentType.isBlank()) ? contentType : "application/octet-stream";
        long startedAt = System.nanoTime();
        try {
            HttpRequest.BodyPublisher body = sizeBytes > 0
                    ? HttpRequest.BodyPublishers.fromPublisher(HttpRequest.BodyPublishers.ofInputStream(() -> inputStream), sizeBytes)
                    : HttpRequest.BodyPublishers.ofByteArray(inputStream.readAllBytes());
            HttpRequest request = authorized(objectUrl("object", normalizedKey), supabaseProperties.writeTimeoutSeconds())
                    .header("Content-Type", mediaType)
                    .header("cache-control", "max-age=" + supabaseProperties.signedUrlTtlSeconds())
                    .header("x-upsert", "true")
                    .POST(body)
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            int statusCode = response.statusCode();
            if (statusCode >= 200 && statusCode < 300) {
                // The time spent on the call to Supabase shows where an upload waits (UNI-86 Q1: measure before and after).
                log.info("[SupabaseEvidenceStorage.store] Successfully stored {} in bucket {} (HTTP {}, {} bytes, {} ms)",
                        normalizedKey, supabaseProperties.bucket(), statusCode, sizeBytes, elapsedMillis(startedAt));
                return key;
            }
            log.error("[SupabaseEvidenceStorage.store] Failed to store {}: HTTP {} - {}", normalizedKey, statusCode, response.body());
            throw new AppException(ErrorCode.EVIDENCE_STORAGE_UNAVAILABLE);
        } catch (HttpTimeoutException e) {
            log.error("[SupabaseEvidenceStorage.store] Timeout storing file {} ({} bytes)", key, sizeBytes, e);
            throw new AppException(ErrorCode.EVIDENCE_STORAGE_UNAVAILABLE);
        } catch (IOException e) {
            log.error("[SupabaseEvidenceStorage.store] I/O error storing file {}", key, e);
            throw new AppException(ErrorCode.EVIDENCE_STORAGE_UNAVAILABLE);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("[SupabaseEvidenceStorage.store] Thread interrupted while storing file {}", key, e);
            throw new AppException(ErrorCode.EVIDENCE_STORAGE_UNAVAILABLE);
        }
    }

    // Opens the file and hands back its bytes as a stream, so the browser starts receiving before the whole file is read (UNI-86 C1).
    @Override
    public Resource loadAsResource(String key) {
        log.info("[SupabaseEvidenceStorage.loadAsResource] Loading evidence key={}", key);
        String normalizedKey = normalizeKey(key);
        long startedAt = System.nanoTime();
        try {
            HttpRequest request = authorized(objectUrl("object/authenticated", normalizedKey), supabaseProperties.readTimeoutSeconds())
                    .GET()
                    .build();

            HttpResponse<InputStream> response = httpClient.send(request, HttpResponse.BodyHandlers.ofInputStream());
            int statusCode = response.statusCode();
            if (statusCode == 404) {
                closeQuietly(response.body());
                log.warn("[SupabaseEvidenceStorage.loadAsResource] Evidence file {} not found in Supabase (404)", normalizedKey);
                throw new AppException(ErrorCode.EVIDENCE_NOT_FOUND);
            }
            if (statusCode < 200 || statusCode >= 300) {
                closeQuietly(response.body());
                log.error("[SupabaseEvidenceStorage.loadAsResource] Failed to download {}: HTTP {}", normalizedKey, statusCode);
                throw new AppException(ErrorCode.EVIDENCE_STORAGE_UNAVAILABLE);
            }

            String filename = extractFilename(normalizedKey);
            long length = response.headers().firstValueAsLong("content-length").orElse(-1L);
            if (length < 0) {
                byte[] bytes = response.body().readAllBytes();
                log.info("[SupabaseEvidenceStorage.loadAsResource] Loaded {} ({} bytes, no length header)", filename, bytes.length);
                return new StreamedStorageResource(new ByteArrayInputStream(bytes), bytes.length, filename);
            }
            log.info("[SupabaseEvidenceStorage.loadAsResource] Streaming {} ({} bytes, first byte after {} ms)",
                    filename, length, elapsedMillis(startedAt));
            return new StreamedStorageResource(response.body(), length, filename);
        } catch (IOException e) {
            log.error("[SupabaseEvidenceStorage.loadAsResource] I/O or timeout downloading file {}", key, e);
            throw new AppException(ErrorCode.EVIDENCE_STORAGE_UNAVAILABLE);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("[SupabaseEvidenceStorage.loadAsResource] Thread interrupted while downloading file {}", key, e);
            throw new AppException(ErrorCode.EVIDENCE_STORAGE_UNAVAILABLE);
        }
    }

    // Asks Supabase for a URL the browser can open directly, valid for the configured seconds (UNI-86 Q12). The URL is never logged.
    @Override
    public EvidenceUrlResponse createSignedUrl(String key) {
        log.info("[SupabaseEvidenceStorage.createSignedUrl] Signing key={}", key);
        String normalizedKey = normalizeKey(key);
        int ttlSeconds = supabaseProperties.signedUrlTtlSeconds();
        long startedAt = System.nanoTime();
        try {
            HttpRequest request = authorized(objectUrl("object/sign", normalizedKey), supabaseProperties.readTimeoutSeconds())
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString("{\"expiresIn\":" + ttlSeconds + "}"))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            int statusCode = response.statusCode();
            String body = response.body() == null ? "" : response.body();
            if (statusCode == 404 || (statusCode == 400 && body.contains("not_found"))) {
                log.warn("[SupabaseEvidenceStorage.createSignedUrl] Evidence file {} not found in Supabase", normalizedKey);
                throw new AppException(ErrorCode.EVIDENCE_NOT_FOUND);
            }
            if (statusCode < 200 || statusCode >= 300) {
                log.error("[SupabaseEvidenceStorage.createSignedUrl] Failed to sign {}: HTTP {}", normalizedKey, statusCode);
                throw new AppException(ErrorCode.EVIDENCE_STORAGE_UNAVAILABLE);
            }
            JsonNode signed = JSON.readTree(body).path("signedURL");
            if (!signed.isTextual() || signed.asText().isBlank()) {
                log.error("[SupabaseEvidenceStorage.createSignedUrl] Supabase answered without signedURL for {}", normalizedKey);
                throw new AppException(ErrorCode.EVIDENCE_STORAGE_UNAVAILABLE);
            }
            String path = signed.asText();
            String url = path.startsWith("http") ? path : baseUrl() + "/storage/v1" + (path.startsWith("/") ? path : "/" + path);
            log.info("[SupabaseEvidenceStorage.createSignedUrl] Signed {} for {} seconds ({} ms)", normalizedKey, ttlSeconds,
                    elapsedMillis(startedAt));
            return new EvidenceUrlResponse(url, OffsetDateTime.now(clock).plusSeconds(ttlSeconds));
        } catch (IOException e) {
            log.error("[SupabaseEvidenceStorage.createSignedUrl] I/O or timeout signing file {}", key, e);
            throw new AppException(ErrorCode.EVIDENCE_STORAGE_UNAVAILABLE);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("[SupabaseEvidenceStorage.createSignedUrl] Thread interrupted while signing file {}", key, e);
            throw new AppException(ErrorCode.EVIDENCE_STORAGE_UNAVAILABLE);
        }
    }

    @Override
    public void delete(String key) {
        log.info("[SupabaseEvidenceStorage.delete] Deleting evidence key={}", key);
        try {
            String normalizedKey = normalizeKey(key);
            HttpRequest request = authorized(objectUrl("object", normalizedKey), supabaseProperties.readTimeoutSeconds())
                    .DELETE()
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            log.info("[SupabaseEvidenceStorage.delete] Delete {} from bucket {} returned HTTP {}",
                    normalizedKey, supabaseProperties.bucket(), response.statusCode());
        } catch (Exception e) {
            log.warn("[SupabaseEvidenceStorage.delete] Could not delete file {} from Supabase: {}", key, e.getMessage());
        }
    }

    @Override
    public boolean exists(String key) {
        log.info("[SupabaseEvidenceStorage.exists] Checking existence for key={}", key);
        try {
            String normalizedKey = normalizeKey(key);
            HttpRequest request = authorized(objectUrl("object/info", normalizedKey), supabaseProperties.readTimeoutSeconds())
                    .GET()
                    .build();

            HttpResponse<Void> response = httpClient.send(request, HttpResponse.BodyHandlers.discarding());
            boolean found = response.statusCode() == 200;
            log.info("[SupabaseEvidenceStorage.exists] Key {} exists={}", normalizedKey, found);
            return found;
        } catch (Exception e) {
            log.warn("[SupabaseEvidenceStorage.exists] Check exists for {} failed: {}", key, e.getMessage());
            return false;
        }
    }

    // A request to Supabase with the service key and the given wait limit.
    private HttpRequest.Builder authorized(String url, int timeoutSeconds) {
        return HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(timeoutSeconds))
                .header("apikey", supabaseProperties.key())
                .header("Authorization", "Bearer " + supabaseProperties.key());
    }

    private String objectUrl(String action, String normalizedKey) {
        return String.format("%s/storage/v1/%s/%s/%s", baseUrl(), action, supabaseProperties.bucket(), normalizedKey);
    }

    private String baseUrl() {
        return supabaseProperties.url().replaceAll("/+$", "");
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

    private String normalizeKey(String key) {
        if (key == null) {
            return "";
        }
        String normalized = key.replaceAll("^/+", "").replaceAll("/{2,}", "/");
        if (supabaseProperties.bucket() != null && !supabaseProperties.bucket().isBlank()
                && normalized.startsWith(supabaseProperties.bucket() + "/")) {
            normalized = normalized.substring(supabaseProperties.bucket().length() + 1);
        }
        return normalized;
    }

    private String extractFilename(String key) {
        if (key == null || key.isBlank()) {
            return "evidence";
        }
        int lastSlash = key.lastIndexOf('/');
        return (lastSlash >= 0) ? key.substring(lastSlash + 1) : key;
    }
}
