package vn.unipass.clearing.domain.model;

/** How far a passenger's identity has been checked. Source: docs/database/03-passenger-identity-entitlement.md §4.1, V05__passenger.sql. */
public enum VerificationLevel {
    NONE,
    PHONE_OTP,
    EKYC_ID,
    COUNTER_VERIFIED
}
