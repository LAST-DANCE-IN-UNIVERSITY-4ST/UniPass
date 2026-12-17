package vn.unipass.service;

import java.io.InputStream;
import org.springframework.core.io.Resource;
import vn.unipass.dto.response.storage.EvidenceUrlResponse;

/**
 * Storage interface for statement dispute evidence files. Files live on disk (or cloud object storage)
 * while tblStatementEvidence keeps keys and hashes (08 §4.14; srs-08 Q94b).
 */
public interface EvidenceStorage {

    String store(String key, InputStream inputStream, long sizeBytes, String contentType);

    Resource loadAsResource(String key);

    /** Signed URL for the browser to open the file directly; the caller's permission is checked before this is called. UNI-86 Q12. */
    EvidenceUrlResponse createSignedUrl(String key);

    void delete(String key);

    boolean exists(String key);
}
