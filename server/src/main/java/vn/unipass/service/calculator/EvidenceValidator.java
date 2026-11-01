package vn.unipass.service.calculator;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Set;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;

/**
 * Pure validator for statement dispute evidence files: content types, sizes, counts, and SHA-256 hashing.
 * Source: docs/database/08-revenue-clearing.md §4.14; srs-08 UP-CLR-29, Q94c.
 */
public final class EvidenceValidator {

    public static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "application/pdf",
            "image/png",
            "image/jpeg"
    );

    public static final Set<String> ALLOWED_EXTENSIONS = Set.of(
            ".pdf",
            ".png",
            ".jpg",
            ".jpeg"
    );

    private EvidenceValidator() {}

    /**
     * Validates that the content type and file extension are PDF, PNG, or JPEG. Refuses Word (.docx), etc.
     */
    public static void validateContentType(String contentType, String fileName) {
        if (contentType == null || !ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase())) {
            throw new AppException(ErrorCode.EVIDENCE_FILE_TYPE_UNSUPPORTED);
        }
        if (fileName != null) {
            String lower = fileName.toLowerCase();
            boolean validExt = ALLOWED_EXTENSIONS.stream().anyMatch(lower::endsWith);
            if (!validExt) {
                throw new AppException(ErrorCode.EVIDENCE_FILE_TYPE_UNSUPPORTED);
            }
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

