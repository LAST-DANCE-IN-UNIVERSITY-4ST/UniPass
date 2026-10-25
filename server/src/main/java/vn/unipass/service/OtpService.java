package vn.unipass.service;

import vn.unipass.domain.auth.OtpPurpose;
import vn.unipass.domain.auth.OtpState;
import vn.unipass.domain.auth.OtpVerification;
import vn.unipass.entity.MfaFactor;

/**
 * Issues, sends and checks the single pending code of an EMAIL_OTP factor.
 * Source: srs-01 UP-IAM-13, UP-IAM-16, UP-IAM-21, UP-IAM-22; docs/database/01-iam-rbac.md §4.5.
 */
public interface OtpService {

    OtpState.SendDecision issueAndSend(MfaFactor factor, OtpPurpose purpose);

    OtpVerification.Result verify(MfaFactor factor, String typedCode, OtpPurpose purpose);

    void consume(MfaFactor factor);
}
