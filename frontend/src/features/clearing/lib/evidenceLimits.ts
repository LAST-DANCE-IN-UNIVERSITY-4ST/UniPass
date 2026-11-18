/**
 * Limits of the evidence files the person may attach, in one place for every upload screen. They are the figures the server
 * enforces: `EVIDENCE_MAX_FILES_PER_STATEMENT` and `EVIDENCE_MAX_FILE_SIZE_BYTES` in `.env` (srs-08 UP-CLR-29: 5 files, 5 MB).
 * If the server values change, change them here too: the screen only stops a wrong choice early, the server still checks.
 */
export const EVIDENCE_MAX_FILES = 5
export const EVIDENCE_MAX_BYTES = 5 * 1024 * 1024
export const EVIDENCE_MAX_MB = EVIDENCE_MAX_BYTES / (1024 * 1024)
