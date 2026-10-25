package vn.unipass.domain.auth;

/**
 * Port that delivers a one-time code. The domain does not know the channel.
 * Source: srs-01 UP-IAM-16.
 */
public interface OtpSender {

    // Delivers the 6-digit code for the given purpose to the factor's destination (UP-IAM-16).
    void send(String destination, String code, OtpPurpose purpose);
}
