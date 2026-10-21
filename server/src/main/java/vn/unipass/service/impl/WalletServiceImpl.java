package vn.unipass.service.impl;

import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.dto.request.wallet.TopUpRequest;
import vn.unipass.dto.response.wallet.WalletBalanceResponse;
import vn.unipass.entity.AccountBalance;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.repository.AccountBalanceRepository;
import vn.unipass.service.SystemLogService;
import vn.unipass.service.WalletService;
import vn.unipass.util.MoneyUtils;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Slf4j
public class WalletServiceImpl implements WalletService {

    AccountBalanceRepository accountBalanceRepository;
    SystemLogService systemLogService;

    @Override
    @Transactional(readOnly = true)
    public WalletBalanceResponse getBalance(UUID transitAccountId) {
        log.info("[WalletService.getBalance] Querying balance for transitAccountId: {}", transitAccountId);
        AccountBalance balance = accountBalanceRepository.findById(transitAccountId)
                .orElseThrow(() -> {
                    log.warn("[WalletService.getBalance] Wallet not found for transitAccountId: {}", transitAccountId);
                    systemLogService.log("WalletService", "getBalance", "WARN", "Wallet not found: " + transitAccountId);
                    return new AppException(ErrorCode.WALLET_NOT_FOUND);
                });

        log.info("[WalletService.getBalance] Found balance: {} VND for transitAccountId: {}",
                balance.getBalanceVnd(), transitAccountId);
        systemLogService.log("WalletService", "getBalance", "INFO",
                "Retrieved balance: " + balance.getBalanceVnd() + " VND for account: " + transitAccountId);

        return toResponse(balance);
    }

    @Override
    @Transactional
    public WalletBalanceResponse topUp(UUID transitAccountId, TopUpRequest request) {
        log.info("[WalletService.topUp] Initiating top-up for account: {}, requested amount: {} VND",
                transitAccountId, request.getAmountVnd());
        long amount = MoneyUtils.requireValidVnd(request.getAmountVnd());

        AccountBalance balance = accountBalanceRepository.findById(transitAccountId)
                .orElseGet(() -> {
                    log.info("[WalletService.topUp] Creating initial balance record for account: {}", transitAccountId);
                    return AccountBalance.builder()
                            .transitAccountId(transitAccountId)
                            .balanceVnd(0L)
                            .overdraftLimitVnd(0L)
                            .updatedAt(OffsetDateTime.now())
                            .build();
                });

        long newBalance = balance.getBalanceVnd() + amount;
        balance.setBalanceVnd(newBalance);
        balance.setUpdatedAt(OffsetDateTime.now());
        AccountBalance saved = accountBalanceRepository.save(balance);

        log.info("[WalletService.topUp] Top-up successful for account: {}, added: {} VND, new balance: {} VND",
                transitAccountId, amount, newBalance);
        systemLogService.log("WalletService", "topUp", "INFO",
                "Top-up +" + amount + " VND for account: " + transitAccountId + ", newBalance=" + newBalance + " VND");

        return toResponse(saved);
    }

    private WalletBalanceResponse toResponse(AccountBalance balance) {
        return WalletBalanceResponse.builder()
                .transitAccountId(balance.getTransitAccountId())
                .balanceVnd(balance.getBalanceVnd())
                .overdraftLimitVnd(balance.getOverdraftLimitVnd())
                .updatedAt(balance.getUpdatedAt())
                .build();
    }
}
