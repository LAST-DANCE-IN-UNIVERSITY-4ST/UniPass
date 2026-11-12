package vn.unipass.service;

import java.util.List;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

/**
 * Stores an uploaded photo outside the database (same EvidenceStorage / Supabase bucket as minh chứng) and returns the
 * storage key a tblXxx column can hold. Source: UNI-32 Q1; UNI-103 Q2 a (human: align CCCD with evidence).
 */
public interface PhotoStorageService {

    /** Writes the file's bytes and returns the key to read it back by. */
    String store(MultipartFile file);

    /**
     * Writes the photos of one submission at the same time and returns their keys in the same order. Every photo is checked
     * first; if one cannot be stored, the ones already stored are removed. Source: .vibe/UNI-86/SPECS.md Q5.
     */
    List<String> storeAll(List<MultipartFile> files);

    /** Loads a previously stored photo by key for staff review download. */
    Resource loadAsResource(String key);
}
