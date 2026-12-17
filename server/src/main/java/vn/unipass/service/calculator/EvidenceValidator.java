package vn.unipass.service.calculator;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;
import java.util.Set;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;

/**
 * Pure validator for evidence files on a statement or a decision: content types, sizes, counts, and SHA-256 hashing.
 * Source: docs/database/08-revenue-clearing.md §4.14; srs-08 UP-CLR-29, Q94c; UNI-73 Q5.
 */
public final class EvidenceValidator {

    // Extension -> the content types a browser may send for it. CSV also arrives as application/vnd.ms-excel.
    public static final Map<String, Set<String>> ALLOWED_TYPES_BY_EXTENSION = Map.of(
            ".pdf", Set.of("application/pdf"),
            ".docx", Set.of("application/vnd.openxmlformats-officedocument.wordprocessingml.document"),
            ".xlsx", Set.of("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),
            ".csv", Set.of("text/csv", "application/vnd.ms-excel"),
            ".png", Set.of("image/png"),
            ".jpg", Set.of("image/jpeg"),
            ".jpeg", Set.of("image/jpeg"),
            ".webp", Set.of("image/webp"));

    private EvidenceValidator() {}

    /**
     * Validates that the file extension is PDF, DOCX, XLSX, CSV, PNG or JPG and the content type matches it. Refuses
     * macro files (.xlsm), old Office files and anything else. Source: QT §13.1 mục 4; UNI-73 Q5.
     */
    public static void validateContentType(String contentType, String fileName) {
        if (contentType == null || fileName == null) {
            throw new AppException(ErrorCode.EVIDENCE_FILE_TYPE_UNSUPPORTED);
        }
        String lowerName = fileName.toLowerCase();
        int dot = lowerName.lastIndexOf('.');
        Set<String> allowed = dot < 0 ? null : ALLOWED_TYPES_BY_EXTENSION.get(lowerName.substring(dot));
        if (allowed == null || !allowed.contains(contentType.toLowerCase())) {
            throw new AppException(ErrorCode.EVIDENCE_FILE_TYPE_UNSUPPORTED);
        }
    }

    /**
     * Validates that file size is > 0 and does not exceed the configured limit (5 MB default).
     */
    public static void validateSize(long sizeBytes, long maxSizeBytes) {
        if (sizeBytes <= 0) {
            throw new AppException(ErrorCode.EVIDENCE_FILE_EMPTY);
        }
        if (sizeBytes > maxSizeBytes) {
            throw new AppException(ErrorCode.EVIDENCE_FILE_SIZE_EXCEEDED);
        }
    }

    /**
     * Validates that current file count is below the limit (5 files default).
     */
    public static void validateCount(long currentCount, int maxFiles) {
        if (currentCount >= maxFiles) {
            throw new AppException(ErrorCode.EVIDENCE_FILE_COUNT_EXCEEDED);
        }
    }

    /**
     * Computes the SHA-256 digest of byte content and returns 64 lower-case hex characters.
     */
    public static String sha256(byte[] content) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(content);
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is part of every Java runtime", e);
        }
    }

    /**
     * Converts distance in metres to kilometres with 1 decimal place (UP-CLR-19).
     */
    public static double metresToKm(long metres) {
        return BigDecimal.valueOf(metres)
                .divide(BigDecimal.valueOf(1000), 1, RoundingMode.HALF_UP)
                .doubleValue();
    }
}

