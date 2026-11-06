package vn.unipass.service;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

/**
 * Stores an uploaded photo outside the database (same EvidenceStorage / Supabase bucket as minh chứng) and returns the
 * storage key a tblXxx column can hold. Source: UNI-32 Q1; UNI-103 Q2 a (human: align CCCD with evidence).
 */
public interface PhotoStorageService {

    /** Writes the file's bytes and returns the key to read it back by. */
    String store(MultipartFile file);

    /** Loads a previously stored photo by key for staff review download. */
    Resource loadAsResource(String key);
}
