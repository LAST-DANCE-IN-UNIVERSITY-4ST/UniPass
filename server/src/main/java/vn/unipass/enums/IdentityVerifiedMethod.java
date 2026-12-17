package vn.unipass.enums;

/** How an identity document was verified. Source: docs/database/03 §4.2; UNI-103 Q9 a. */
public enum IdentityVerifiedMethod {
    EKYC_CHIP_NFC,
    /** The server read both card photos and the number matches what the passenger typed: approved with no staff (UNI-90). */
    EKYC_OCR,
    COUNTER_MANUAL
}
