package vn.unipass.dto.response.storage;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;

/**
 * A short-lived URL the browser opens straight on the file store, handed out only after the API checked the caller may see
 * the file. Source: .vibe/UNI-86/SPECS.md Q4, Q12.
 */
public record EvidenceUrlResponse(
        @Schema(description = "Signed URL of the file on the storage service. Valid until expiresAt.",
                example = "https://project.supabase.co/storage/v1/object/sign/evidence/statements/a.pdf?token=...")
        String url,
        @Schema(description = "When the signed URL stops working (ISO-8601 with offset).", example = "2026-11-12T10:05:00+07:00")
        OffsetDateTime expiresAt) {}
