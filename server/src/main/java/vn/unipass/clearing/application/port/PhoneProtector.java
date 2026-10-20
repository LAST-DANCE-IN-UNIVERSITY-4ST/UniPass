package vn.unipass.clearing.application.port;

/** Column encryption and lookup hash of a phone number. Source: SPECS Q-A35, docs/database/03-passenger-identity-entitlement.md §4.1, srs-03 UP-PAX-07. */
public interface PhoneProtector {

    /** Encrypts the E.164 number for PhoneNumberEnc. Source: Q-A35. */
    byte[] encrypt(String phoneE164);

    /** Decrypts PhoneNumberEnc back to the E.164 number. Source: Q-A35. */
    String decrypt(byte[] encrypted);

    /** Keyed hash of the E.164 number for PhoneHash, equal for equal numbers. Source: Q-A35, 03 §4.1. */
    byte[] hash(String phoneE164);
}
