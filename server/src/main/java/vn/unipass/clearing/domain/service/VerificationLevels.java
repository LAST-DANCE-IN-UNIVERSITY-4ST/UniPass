package vn.unipass.clearing.domain.service;

import vn.unipass.clearing.domain.model.VerificationLevel;

/** Starting verification level of a new passenger profile. Source: SPECS Q-A37, docs/database/03-passenger-identity-entitlement.md §4.1. */
public final class VerificationLevels {

    private VerificationLevels() {
    }

    /** A verified phone (SMS OTP) gives PHONE_OTP; an email alone gives NONE, since 03 §4.1 has no email level. Source: Q-A37, U27. */
    public static VerificationLevel forNewProfile(boolean phoneVerified) {
        return phoneVerified ? VerificationLevel.PHONE_OTP : VerificationLevel.NONE;
    }
}
