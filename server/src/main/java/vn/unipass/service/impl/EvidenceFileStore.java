package vn.unipass.service.impl;

import java.io.IOException;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;
import vn.unipass.config.EvidenceProperties;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.service.EvidenceStorage;
import vn.unipass.service.calculator.EvidenceValidator;

/**
 * Checks and stores one evidence file, the same way for an operator's statement and for an approver's decision: type,
 * size, count, SHA-256 and the key in storage. The caller writes the tblStatementEvidence row.
 * Source: srs-08 UP-CLR-29; docs/database/08-revenue-clearing.md §4.14; .vibe/UNI-73/SPECS.md Q4, Q5, Q6.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class EvidenceFileStore {

    EvidenceStorage evidenceStorage;
    EvidenceProperties evidenceProperties;

    /** What was stored: the values of the row to write. */
    public record StoredFile(String fileName, String contentType, long sizeBytes, String storageKey, String sha256) {}

    // Validates the file against the limits, then stores it under keyPrefix (UP-CLR-29; UNI-73 Q4, Q5).
    public StoredFile validateAndStore(MultipartFile file, long currentCount, String keyPrefix) {
        return validateAndStore(file, currentCount, evidenceProperties.maxFilesPerStatement(), keyPrefix);
    }

    /** Same as {@link #validateAndStore(MultipartFile, long, String)} with an explicit per-batch file cap. */
    public StoredFile validateAndStore(MultipartFile file, long currentCount, int maxFiles, String keyPrefix) {
        if (file == null || file.isEmpty()) {
            throw new AppException(ErrorCode.EVIDENCE_FILE_EMPTY);
        }
        EvidenceValidator.validateContentType(file.getContentType(), file.getOriginalFilename());
        EvidenceValidator.validateSize(file.getSize(), evidenceProperties.maxFileSizeBytes());
        EvidenceValidator.validateCount(currentCount, maxFiles);

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            log.error("[EvidenceFileStore.validateAndStore] Error reading file bytes", e);
            throw new AppException(ErrorCode.UNCATEGORIZED_EXCEPTION);
        }
        String sha256 = EvidenceValidator.sha256(bytes);
        String storageKey = keyPrefix + UUID.randomUUID() + extensionOf(file.getOriginalFilename());
        try {
            evidenceStorage.store(storageKey, file.getInputStream(), file.getSize(), file.getContentType());
        } catch (IOException e) {
            log.error("[EvidenceFileStore.validateAndStore] Error storing file", e);
            throw new AppException(ErrorCode.UNCATEGORIZED_EXCEPTION);
        }
        return new StoredFile(sanitizeFilename(file.getOriginalFilename()), file.getContentType().toLowerCase(), file.getSize(),
                storageKey, sha256);
    }

    // The extension of the uploaded name, kept on the storage key (UP-CLR-29).
    private static String extensionOf(String fileName) {
        if (fileName == null || !fileName.contains(".")) {
            return "";
        }
        return fileName.substring(fileName.lastIndexOf('.'));
    }

    // The name shown to users, limited to safe characters (UP-CLR-29).
    private static String sanitizeFilename(String fileName) {
        if (fileName == null) {
            return "evidence";
        }
        return fileName.replaceAll("[^a-zA-Z0-9._-]", "_");
    }
}
