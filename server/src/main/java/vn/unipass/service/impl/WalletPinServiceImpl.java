package vn.unipass.service.impl;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.dto.request.wallet.SetWalletPinRequest;
import vn.unipass.dto.response.wallet.WalletPinStatusResponse;
import vn.unipass.entity.WalletPin;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.mapper.WalletPinMapper;
import vn.unipass.repository.TransitAccountRepository;
import vn.unipass.repository.WalletPinRepository;
import vn.unipass.service.AccountOwnership;
import vn.unipass.service.CurrentUserService;
import vn.unipass.service.SystemLogService;
import vn.unipass.service.WalletPinService;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Slf4j
public class WalletPinServiceImpl implements WalletPinService {

    /** Consecutive wrong PINs before a lockout (UNI-75 Q8, MoMo-style). */
    private static final int MAX_FAILED_ATTEMPTS = 5;
    /** How long a lockout lasts (UNI-75 Q8). */
    private static final long LOCKOUT_MINUTES = 15;

    WalletPinRepository walletPinRepository;
    TransitAccountRepository transitAccountRepository;
    AccountOwnership accountOwnership;
    CurrentUserService currentUserService;
    PasswordEncoder passwordEncoder;
    SystemLogService systemLogService;
    WalletPinMapper walletPinMapper;
    Clock clock;
    // Self-injected through the Spring proxy so recordFailedAttempt's own @Transactional(REQUIRES_NEW) actually takes
    // effect: a plain `this.recordFailedAttempt(...)` call would bypass the proxy and just join the caller's
    // transaction, which a wrong PIN then rolls back along with the counter it was meant to keep (UNI-75 Q8).
    // ObjectProvider defers the lookup past construction, so this bean does not depend on itself while being built.
    ObjectProvider<WalletPinServiceImpl> self;

    // Sets or changes the PIN; a PIN already set must be confirmed with the current one (UNI-75 Q8).
    @Override
    @Transactional
    public WalletPinStatusResponse setPin(UUID transitAccountId, SetWalletPinRequest request) {
        UUID userId = currentUserService.currentUserId();
        requireOwnedAccount(userId, transitAccountId, "setPin");
        log.info("[WalletPinService.setPin] account={}", transitAccountId);

        WalletPin pin = walletPinRepository.findById(transitAccountId).orElse(null);
        if (pin != null) {
            if (request.getCurrentPin() == null || !passwordEncoder.matches(request.getCurrentPin(), pin.getPinHash())) {
                log.warn("[WalletPinService.setPin] Wrong current PIN for account {}", transitAccountId);
                systemLogService.log("WalletPinService", "setPin", "WARN", "Wrong current PIN for account " + transitAccountId);
                throw new AppException(ErrorCode.CURRENT_PIN_INCORRECT);
            }
        } else {
            pin = WalletPin.builder().transitAccountId(transitAccountId).build();
        }
        pin.setPinHash(passwordEncoder.encode(request.getNewPin()));
        pin.setPinSetAt(OffsetDateTime.now(clock));
        pin.setFailedAttempts((short) 0);
        pin.setLockedUntil(null);
        walletPinRepository.save(pin);

        log.info("[WalletPinService.setPin] PIN set for account {}", transitAccountId);
        systemLogService.log("WalletPinService", "setPin", "INFO", "Wallet PIN set for account " + transitAccountId);
        return walletPinMapper.toResponse(pin);
    }

    // The owner's own PIN status (UNI-75 Q9).
    @Override
    @Transactional(readOnly = true)
    public WalletPinStatusResponse getStatus(UUID transitAccountId) {
        UUID userId = currentUserService.currentUserId();
        requireOwnedAccount(userId, transitAccountId, "getStatus");
        return walletPinRepository.findById(transitAccountId)
                .map(walletPinMapper::toResponse)
                .orElseGet(walletPinMapper::notSetResponse);
    }

    // Checked inside WalletServiceImpl.doTopUp, after ownership is already confirmed there (UNI-75 Q8).
    @Override
    @Transactional
    public void verifyPin(UUID transitAccountId, String pin) {
        WalletPin row = walletPinRepository.findById(transitAccountId)
                .orElseThrow(() -> {
                    log.warn("[WalletPinService.verifyPin] No PIN set for account {}", transitAccountId);
                    return new AppException(ErrorCode.WALLET_PIN_NOT_SET);
                });
        OffsetDateTime now = OffsetDateTime.now(clock);
        if (row.getLockedUntil() != null && now.isBefore(row.getLockedUntil())) {
            log.warn("[WalletPinService.verifyPin] Account {} is locked until {}", transitAccountId, row.getLockedUntil());
            throw new AppException(ErrorCode.WALLET_PIN_LOCKED);
        }

        if (!passwordEncoder.matches(pin, row.getPinHash())) {
            self.getObject().recordFailedAttempt(transitAccountId, now);
            throw new AppException(ErrorCode.WALLET_PIN_INCORRECT);
        }

        if (row.getFailedAttempts() != 0 || row.getLockedUntil() != null) {
            row.setFailedAttempts((short) 0);
            row.setLockedUntil(null);
            walletPinRepository.save(row);
        }
    }

    // Persists one more wrong attempt (or the lockout at the 5th) in its own transaction, independent of the caller's
    // — which is about to throw and roll back — so the counter is not lost the moment it is needed (UNI-75 Q8). Must
    // be public: only a call through the Spring proxy (self-injected above) actually opens a new transaction here.
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordFailedAttempt(UUID transitAccountId, OffsetDateTime now) {
        WalletPin row = walletPinRepository.findById(transitAccountId)
                .orElseThrow(() -> new IllegalStateException("Wallet PIN row disappeared mid-verification: " + transitAccountId));
        short attempts = (short) (row.getFailedAttempts() + 1);
        if (attempts >= MAX_FAILED_ATTEMPTS) {
            row.setFailedAttempts((short) 0);
            row.setLockedUntil(now.plusMinutes(LOCKOUT_MINUTES));
            log.warn("[WalletPinService.verifyPin] Account {} locked for {} minutes after {} wrong PINs", transitAccountId,
                    LOCKOUT_MINUTES, attempts);
            systemLogService.log("WalletPinService", "verifyPin", "WARN",
                    "Wallet PIN locked for account " + transitAccountId + " after " + attempts + " wrong attempts");
        } else {
            row.setFailedAttempts(attempts);
        }
        walletPinRepository.save(row);
    }

    // 404 when the account does not exist, then 403 when the caller is not its owner (same order as WalletServiceImpl).
    private void requireOwnedAccount(UUID userId, UUID transitAccountId, String method) {
        if (transitAccountRepository.findById(transitAccountId).isEmpty()) {
            log.warn("[WalletPinService.{}] No transit account {}", method, transitAccountId);
            throw new AppException(ErrorCode.WALLET_NOT_FOUND);
        }
        if (!accountOwnership.isOwner(userId, transitAccountId)) {
            log.warn("[WalletPinService.{}] User {} does not own account {}", method, userId, transitAccountId);
            systemLogService.log("WalletPinService", method, "WARN", "User " + userId + " is not the owner of account " + transitAccountId);
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
    }
}
