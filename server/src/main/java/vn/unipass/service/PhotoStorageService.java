package vn.unipass.service;

import org.springframework.web.multipart.MultipartFile;

/**
 * Stores an uploaded photo somewhere outside the database and returns the key a tblXxx table can hold, the same shape as
 * tblStatementEvidence.StorageKey (docs/database/08-revenue-clearing.md §4.14). Source: UNI-32 Q1.
 */
public interface PhotoStorageService {

    /** Writes the file's bytes and returns the key to read it back by. */
    String store(MultipartFile file);
}
