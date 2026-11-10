package vn.unipass.service.impl;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import vn.unipass.config.SupabaseProperties;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.service.EvidenceStorage;

/**
 * Supabase Storage implementation of EvidenceStorage.
 * Stores, retrieves, and deletes evidence files in a Supabase Storage bucket via REST API.
 * Source: docs/specs/kien/srs-08-bu-tru.md UP-CLR-29, Q94b; docs/database/08-revenue-clearing.md §4.14.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class SupabaseEvidenceStorage implements EvidenceStorage {

    SupabaseProperties supabaseProperties;
    HttpClient httpClient;

    @Override
    public String store(String key, InputStream inputStream, long sizeBytes, String contentType) {
        log.info("[SupabaseEvidenceStorage.store] Storing evidence key={}, sizeBytes={}, contentType={}",
                key, sizeBytes, contentType);
        try {
            byte[] bytes = inputStream.readAllBytes();
            String normalizedKey = normalizeKey(key);
            String url = String.format("%s/storage/v1/object/%s/%s",
                    supabaseProperties.url().replaceAll("/+$", ""),
                    supabaseProperties.bucket(),
                    normalizedKey);

            String mediaType = (contentType != null && !contentType.isBlank())
                    ? contentType
                    : "application/octet-stream";

            // CCCD photos can be multi-MB; 30s was timing out on slow links (HttpTimeoutException → 500).
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(120))
                    .header("apikey", supabaseProperties.key())
                    .header("Authorization", "Bearer " + supabaseProperties.key())
                    .header("Content-Type", mediaType)
                    .header("x-upsert", "true")
                    .POST(HttpRequest.BodyPublishers.ofByteArray(bytes))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            int statusCode = response.statusCode();
            if (statusCode >= 200 && statusCode < 300) {
                log.info("[SupabaseEvidenceStorage.store] Successfully stored {} in bucket {} (HTTP {})",
                        normalizedKey, supabaseProperties.bucket(), statusCode);
                return key;
            } else {
                log.error("[SupabaseEvidenceStorage.store] Failed to store {}: HTTP {} - {}",
                        normalizedKey, statusCode, response.body());
                throw new AppException(ErrorCode.EVIDENCE_STORAGE_UNAVAILABLE);
            }
        } catch (java.net.http.HttpTimeoutException e) {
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

    @Override
    public Resource loadAsResource(String key) {
        log.info("[SupabaseEvidenceStorage.loadAsResource] Loading evidence key={}", key);
        try {
            String normalizedKey = normalizeKey(key);
            String url = String.format("%s/storage/v1/object/authenticated/%s/%s",
                    supabaseProperties.url().replaceAll("/+$", ""),
                    supabaseProperties.bucket(),
                    normalizedKey);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(30))
                    .header("apikey", supabaseProperties.key())
                    .header("Authorization", "Bearer " + supabaseProperties.key())
                    .GET()
                    .build();

            HttpResponse<byte[]> response = httpClient.send(request, HttpResponse.BodyHandlers.ofByteArray());
            int statusCode = response.statusCode();
            if (statusCode == 404) {
                log.warn("[SupabaseEvidenceStorage.loadAsResource] Evidence file {} not found in Supabase (404)", normalizedKey);
                throw new AppException(ErrorCode.EVIDENCE_NOT_FOUND);
            }
            if (statusCode < 200 || statusCode >= 300) {
                log.error("[SupabaseEvidenceStorage.loadAsResource] Failed to download {}: HTTP {}", normalizedKey, statusCode);
                throw new AppException(ErrorCode.EVIDENCE_NOT_FOUND);
            }

            byte[] bytes = response.body();
            String filename = extractFilename(normalizedKey);
            log.info("[SupabaseEvidenceStorage.loadAsResource] Successfully loaded {} ({} bytes)", filename, bytes.length);
            return new ByteArrayResource(bytes) {
                @Override
                public String getFilename() {
                    return filename;
                }
            };
        } catch (IOException e) {
            log.error("[SupabaseEvidenceStorage.loadAsResource] I/O error downloading file {}", key, e);
            throw new AppException(ErrorCode.EVIDENCE_NOT_FOUND);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("[SupabaseEvidenceStorage.loadAsResource] Thread interrupted while downloading file {}", key, e);
            throw new AppException(ErrorCode.EVIDENCE_NOT_FOUND);
        }
    }

    @Override
    public void delete(String key) {
        log.info("[SupabaseEvidenceStorage.delete] Deleting evidence key={}", key);
        try {
            String normalizedKey = normalizeKey(key);
            String url = String.format("%s/storage/v1/object/%s/%s",
                    supabaseProperties.url().replaceAll("/+$", ""),
                    supabaseProperties.bucket(),
                    normalizedKey);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(30))
                    .header("apikey", supabaseProperties.key())
                    .header("Authorization", "Bearer " + supabaseProperties.key())
                    .DELETE()
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            int statusCode = response.statusCode();
            log.info("[SupabaseEvidenceStorage.delete] Delete {} from bucket {} returned HTTP {}",
                    normalizedKey, supabaseProperties.bucket(), statusCode);
        } catch (Exception e) {
            log.warn("[SupabaseEvidenceStorage.delete] Could not delete file {} from Supabase: {}", key, e.getMessage());
        }
    }

    @Override
    public boolean exists(String key) {
        log.info("[SupabaseEvidenceStorage.exists] Checking existence for key={}", key);
        try {
            String normalizedKey = normalizeKey(key);
            String url = String.format("%s/storage/v1/object/info/%s/%s",
                    supabaseProperties.url().replaceAll("/+$", ""),
                    supabaseProperties.bucket(),
                    normalizedKey);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(10))
                    .header("apikey", supabaseProperties.key())
                    .header("Authorization", "Bearer " + supabaseProperties.key())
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
