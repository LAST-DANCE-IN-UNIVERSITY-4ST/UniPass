package vn.unipass.clearing.application.port;

import java.time.Instant;
import vn.unipass.clearing.domain.model.FactorType;
import vn.unipass.clearing.domain.model.OtpPurpose;

/** Sends an OTP; the domain does not know the channel. Source: srs-01 UP-IAM-16. */
public interface OtpSender {

    /** Delivers the code meant for the destination. Source: UP-IAM-16, SPECS P16. */
    void send(OtpMessage message);

    /** One code to deliver. Source: UP-IAM-16. */
    record OtpMessage(FactorType factorType, String destination, String code, OtpPurpose purpose, Instant expiresAt) {
    }
}
