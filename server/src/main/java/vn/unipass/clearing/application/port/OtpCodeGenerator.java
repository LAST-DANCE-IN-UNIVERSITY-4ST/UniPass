package vn.unipass.clearing.application.port;

/** Produces a random six-digit code. Source: srs-01 UP-IAM-13. */
public interface OtpCodeGenerator {

    /** Returns six digits, leading zeros kept. Source: UP-IAM-13. */
    String next();
}
