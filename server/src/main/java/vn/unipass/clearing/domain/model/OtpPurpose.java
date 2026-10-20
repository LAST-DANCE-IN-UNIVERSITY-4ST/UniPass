package vn.unipass.clearing.domain.model;

/** What an OTP unlocks. It is bound into the hash so a code for one purpose fails for another. Source: SPECS P9, Q-A47. */
public enum OtpPurpose {
    LOGIN,
    PASSWORD_RESET,
    REGISTER,
    LINK_CONTACT
}
