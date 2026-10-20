package vn.unipass.clearing.application.usecase;

import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.clearing.application.port.PasswordHasher;
import vn.unipass.clearing.application.port.ResetTokenService;
import vn.unipass.clearing.application.port.ResetTokenService.ResetClaims;
import vn.unipass.clearing.application.port.UserAccountStore;
import vn.unipass.clearing.domain.error.ResetTokenInvalid;
import vn.unipass.clearing.domain.model.AuditStamp;
import vn.unipass.clearing.domain.model.UserAccount;
import vn.unipass.clearing.domain.service.PasswordPolicy;

/** Forgot password, step 3: the reset token plus the new password. Source: SPECS §4.11 (B43, B44, Q-A52), srs-01 UP-IAM-13, Q-A12, N2. */
@Service
public class ResetPassword {

    private final UserAccountStore accounts;
    private final PasswordHasher passwords;
    private final ResetTokenService resetTokens;
    private final Clock clock;

    /** Wires the account store, password hasher, reset tokens and clock. Source: B43. */
    public ResetPassword(UserAccountStore accounts, PasswordHasher passwords, ResetTokenService resetTokens,
            Clock clock) {
        this.accounts = accounts;
        this.passwords = passwords;
        this.resetTokens = resetTokens;
        this.clock = clock;
    }

    /**
     * Checks the password rule first (a weak password leaves the token usable), then the token: a token whose
     * PasswordChangedAt no longer matches has been used. On success sets the password, unlocks, resets the count.
     * Source: UP-IAM-13, N2, B43, B44, Q-A52.
     */
    @Transactional
    public void reset(String resetToken, String newPassword) {
        PasswordPolicy.check(newPassword);
        ResetClaims claims = resetTokens.read(resetToken);
        UserAccount account = accounts.findById(claims.accountId()).orElseThrow(ResetTokenInvalid::new);
        long current = account.passwordChangedAt().map(Instant::toEpochMilli).orElse(0L);
        if (current != claims.passwordChangedAtMillis()) {
            throw new ResetTokenInvalid();
        }
        Instant now = clock.instant();
        account.changePassword(passwords.hash(newPassword), now);
        accounts.save(account, new AuditStamp(account.id(), now));
    }
}
