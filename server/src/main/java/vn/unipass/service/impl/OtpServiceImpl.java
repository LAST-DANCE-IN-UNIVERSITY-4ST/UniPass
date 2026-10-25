package vn.unipass.service.impl;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.config.AuthProperties;
import vn.unipass.domain.auth.OtpPurpose;
import vn.unipass.domain.auth.OtpSender;
import vn.unipass.domain.auth.OtpState;
import vn.unipass.domain.auth.OtpVerification;
import vn.unipass.entity.MfaFactor;
import vn.unipass.repository.MfaFactorRepository;
import vn.unipass.service.OtpService;
import vn.unipass.service.SystemLogService;

@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class OtpServiceImpl implements OtpService {

    // srs-01 UP-IAM-13: a random 6-digit code.
    private static final int CODE_BOUND = 1_000_000;

    MfaFactorRepository mfaFactorRepository;
    OtpSender otpSender;
    PasswordEncoder passwordEncoder;
    AuthProperties authProperties;
    SystemLogService systemLogService;
    Clock clock;
    SecureRandom random = new SecureRandom();

    // Sends a new 6-digit code that replaces any pending code, if the resend limits allow it.
    // Only the BCrypt hash is stored (UP-IAM-13, UP-IAM-22, 01 §4.5). The caller decides how to answer a refusal.
    @Override
    @Transactional
    public OtpState.SendDecision issueAndSend(MfaFactor factor, OtpPurpose purpose) {
        log.info("[OtpService.issueAndSend] Request {} code for user: {}", purpose, factor.getUserAccountId());
        Instant now = clock.instant();
        OtpState current = toState(factor);
        OtpState.SendDecision decision = current.checkSend(now, authProperties.otpRules());
        if (decision != OtpState.SendDecision.ALLOWED) {
            log.warn("[OtpService.issueAndSend] Send refused ({}) for user: {}", decision, factor.getUserAccountId());
            systemLogService.log("OtpService", "issueAndSend", "WARN",
                    "OTP send refused: " + decision + ", purpose=" + purpose + ", user=" + factor.getUserAccountId());
            return decision;
        }
        String code = String.format("%06d", random.nextInt(CODE_BOUND));
        apply(factor, current.issue(passwordEncoder.encode(code), purpose, now, authProperties.otpRules()));
        mfaFactorRepository.save(factor);
        otpSender.send(factor.getDestination(), code, purpose);
        log.info("[OtpService.issueAndSend] {} code sent for user: {}", purpose, factor.getUserAccountId());
        systemLogService.log("OtpService", "issueAndSend", "INFO",
                "OTP sent, purpose=" + purpose + ", user=" + factor.getUserAccountId());
        return decision;
    }

    // Checks a typed code for the expected purpose and stores the new failure count or the cancelled code (UP-IAM-13, UP-IAM-22).
    @Override
    @Transactional
    public OtpVerification.Result verify(MfaFactor factor, String typedCode, OtpPurpose purpose) {
        log.info("[OtpService.verify] Checking {} code for user: {}", purpose, factor.getUserAccountId());
        OtpVerification verification = toState(factor).verify(
                typedCode, purpose, clock.instant(), authProperties.otpRules(), passwordEncoder::matches);
        apply(factor, verification.state());
        mfaFactorRepository.save(factor);
        log.info("[OtpService.verify] Result {} for user: {}", verification.result(), factor.getUserAccountId());
        systemLogService.log("OtpService", "verify",
                verification.result() == OtpVerification.Result.ACCEPTED ? "INFO" : "WARN",
                "OTP check " + verification.result() + ", purpose=" + purpose + ", user=" + factor.getUserAccountId());
        return verification.result();
    }

    // Deletes the pending code after it has been used once (01 §4.5).
    @Override
    @Transactional
    public void consume(MfaFactor factor) {
        log.info("[OtpService.consume] Consuming code for user: {}", factor.getUserAccountId());
        apply(factor, toState(factor).consume());
        mfaFactorRepository.save(factor);
        log.info("[OtpService.consume] Code consumed for user: {}", factor.getUserAccountId());
    }

    private static OtpState toState(MfaFactor factor) {
        return new OtpState(
                factor.getOtpPurpose(),
                factor.getOtpHash(),
                toInstant(factor.getOtpExpiresAt()),
                factor.getOtpFailedCount(),
                toInstant(factor.getOtpSentAt()),
                factor.getOtpSendCount(),
                toInstant(factor.getOtpSendWindowStartAt()));
    }

    private static void apply(MfaFactor factor, OtpState state) {
        factor.setOtpPurpose(state.purpose());
        factor.setOtpHash(state.codeHash());
        factor.setOtpExpiresAt(toOffset(state.expiresAt()));
        factor.setOtpFailedCount((short) state.failedCount());
        factor.setOtpSentAt(toOffset(state.sentAt()));
        factor.setOtpSendCount((short) state.sendCount());
        factor.setOtpSendWindowStartAt(toOffset(state.sendWindowStartAt()));
    }

    private static Instant toInstant(OffsetDateTime value) {
        return value == null ? null : value.toInstant();
    }

    private static OffsetDateTime toOffset(Instant value) {
        return value == null ? null : value.atOffset(ZoneOffset.UTC);
    }
}
