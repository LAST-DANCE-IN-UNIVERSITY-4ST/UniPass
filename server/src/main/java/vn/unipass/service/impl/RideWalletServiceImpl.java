package vn.unipass.service.impl;

import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.domain.ledger.LedgerBusinessDate;
import vn.unipass.domain.ledger.LedgerEntryRecord;
import vn.unipass.domain.ledger.LedgerSource;
import vn.unipass.dto.request.fare.FareQuoteRequest;
import vn.unipass.dto.request.wallet.ChargeFareCommand;
import vn.unipass.dto.request.wallet.HoldFareCommand;
import vn.unipass.dto.request.wallet.ReleaseFareCommand;
import vn.unipass.dto.response.fare.FareQuoteResponse;
import vn.unipass.dto.response.wallet.FareChargeResult;
import vn.unipass.dto.response.wallet.FareHoldResult;
import vn.unipass.dto.response.wallet.FareReleaseResult;
import vn.unipass.dto.response.wallet.InsufficientBalanceData;
import vn.unipass.entity.TransitAccount;
import vn.unipass.enums.LedgerDirection;
import vn.unipass.enums.LedgerEntryType;
import vn.unipass.enums.PaymentClass;
import vn.unipass.enums.TransitAccountStatus;
import vn.unipass.enums.TransportMode;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.repository.AccountBalanceJdbcRepository;
import vn.unipass.repository.LedgerEntryJdbcRepository;
import vn.unipass.repository.TransitAccountRepository;
import vn.unipass.service.FareService;
import vn.unipass.service.LedgerService;
import vn.unipass.service.NetworkQuery;
import vn.unipass.service.RideWalletService;
import vn.unipass.service.SystemLogService;
import vn.unipass.service.calculator.RideFareCalculator;

@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class RideWalletServiceImpl implements RideWalletService {

    FareService fareService;
    ObjectProvider<NetworkQuery> networkQueryProvider;
    LedgerService ledgerService;
    LedgerEntryJdbcRepository ledgerEntryRepository;
    AccountBalanceJdbcRepository accountBalanceRepository;
    TransitAccountRepository transitAccountRepository;
    SystemLogService systemLogService;
    Clock clock;

    // Holds the bus fare through the end of the route. Source: srs-05 UP-WAL-05; docs/database/05-account-wallet.md §6.1.
    @Override
    @Transactional
    public FareHoldResult holdFare(HoldFareCommand command) {
        log.info("[RideWalletService.holdFare] Hold for ride {} on account {}", command.rideId(), command.transitAccountId());
        requireActiveAccount(command.transitAccountId(), "holdFare");
        int distance = networkQuery().distanceToTerminalMetres(command.routeVariantId(), command.boardingSeqNo());
        FareQuoteResponse quote = quote(command.transportMode(), distance, command.onDate());

        Posted posted = postOnce(command.transitAccountId(), LedgerEntryType.FARE_HOLD, quote.getFareVnd(),
                command.rideId(), command.rideBusinessDate(), "holdFare");
        return new FareHoldResult(posted.line().ledgerEntryId(), posted.line().amountVnd(), quote.getFareRuleId(),
                posted.balanceVnd(), posted.replayed());
    }

    // Gives back hold minus the real fare under the rule the hold used. Source: srs-05 UP-WAL-06; 07-afc-events-rides.md B.5.
    @Override
    @Transactional
    public FareReleaseResult releaseFare(ReleaseFareCommand command) {
        log.info("[RideWalletService.releaseFare] Release for ride {}", command.rideId());
        LedgerEntryRecord hold = ledgerEntryRepository
                .findActiveByRide(command.rideId(), command.rideBusinessDate(), LedgerEntryType.FARE_HOLD)
                .orElseThrow(() -> {
                    log.warn("[RideWalletService.releaseFare] No hold for ride {}", command.rideId());
                    systemLogService.log("RideWalletService", "releaseFare", "WARN", "No hold for ride " + command.rideId());
                    return new AppException(ErrorCode.FARE_HOLD_NOT_FOUND);
                });
        UUID account = hold.transitAccountId();
        long actual = 0L;
        if (!command.waiveWhole()) {
            int distance = networkQuery().distanceMetres(command.routeVariantId(), command.boardingSeqNo(), command.alightingSeqNo());
            actual = fareService.quoteByFareRuleId(command.fareRuleId(), distance).getFareVnd();
        }
        long release = RideFareCalculator.releaseAmount(hold.amountVnd(), actual);

        long balance = accountBalanceRepository.lock(account);
        Optional<LedgerEntryRecord> existing = ledgerEntryRepository
                .findActiveByRide(command.rideId(), command.rideBusinessDate(), LedgerEntryType.FARE_RELEASE);
        if (existing.isPresent()) {
            RideFareCalculator.requireSameAmount(existing.get().amountVnd(), release);
            log.info("[RideWalletService.releaseFare] Ride {} was released already, nothing written", command.rideId());
            return new FareReleaseResult(release, existing.get().ledgerEntryId(), balance, true);
        }
        if (release == 0) {
            log.info("[RideWalletService.releaseFare] Ride {} used the whole hold, no release line", command.rideId());
            return new FareReleaseResult(0, null, balance, false);
        }
        LedgerEntryRecord line = ledgerService.post(account, LedgerEntryType.FARE_RELEASE, LedgerDirection.CR, release,
                LedgerSource.ofRide(command.rideId(), command.rideBusinessDate()));
        systemLogService.log("RideWalletService", "releaseFare", "INFO", "Release +" + release + " VND for ride "
                + command.rideId() + ", account " + account + ", ledgerEntryId=" + line.ledgerEntryId());
        return new FareReleaseResult(release, line.ledgerEntryId(), line.balanceAfterVnd(), false);
    }

    // Charges the known metro fare once. Source: srs-05 UP-WAL-07; docs/database/05-account-wallet.md §6.1.
    @Override
    @Transactional
    public FareChargeResult chargeFare(ChargeFareCommand command) {
        log.info("[RideWalletService.chargeFare] Charge for ride {} on account {}", command.rideId(), command.transitAccountId());
        requireActiveAccount(command.transitAccountId(), "chargeFare");
        int distance = networkQuery().distanceMetres(command.routeVariantId(), command.fromSeqNo(), command.toSeqNo());
        FareQuoteResponse quote = quote(TransportMode.METRO, distance, command.onDate());

        Posted posted = postOnce(command.transitAccountId(), LedgerEntryType.FARE_CHARGE, quote.getFareVnd(),
                command.rideId(), command.rideBusinessDate(), "chargeFare");
        return new FareChargeResult(posted.line().ledgerEntryId(), posted.line().amountVnd(), quote.getFareRuleId(),
                posted.balanceVnd(), posted.replayed());
    }

    // The one write of a DR line for a ride: lock the balance, answer a repeat with the old line, refuse a short balance, else post.
    private Posted postOnce(UUID account, LedgerEntryType type, long amountVnd, long rideId, LocalDate rideDate, String method) {
        accountBalanceRepository.ensureRow(account, OffsetDateTime.now(clock));
        long balance = accountBalanceRepository.lock(account);

        Optional<LedgerEntryRecord> existing = ledgerEntryRepository.findActiveByRide(rideId, rideDate, type);
        if (existing.isPresent()) {
            LedgerEntryRecord line = existing.get();
            if (!line.transitAccountId().equals(account)) {
                throw new AppException(ErrorCode.IDEMPOTENCY_CONFLICT);
            }
            RideFareCalculator.requireSameAmount(line.amountVnd(), amountVnd);
            log.info("[RideWalletService.{}] Ride {} has the {} line already, nothing written", method, rideId, type);
            return new Posted(line, balance, true);
        }
        if (!RideFareCalculator.covers(balance, amountVnd)) {
            log.warn("[RideWalletService.{}] Balance {} VND does not cover {} VND for ride {}", method, balance, amountVnd, rideId);
            systemLogService.log("RideWalletService", method, "WARN", "Balance " + balance + " VND does not cover "
                    + amountVnd + " VND for ride " + rideId + ", account " + account);
            long shortfall = amountVnd - balance;
            throw new AppException(
                    ErrorCode.INSUFFICIENT_BALANCE,
                    ErrorCode.INSUFFICIENT_BALANCE.getMessage(),
                    InsufficientBalanceData.builder()
                            .balanceVnd(balance)
                            .requiredAmountVnd(amountVnd)
                            .shortfallVnd(shortfall)
                            .build());
        }

        LedgerEntryRecord line = ledgerService.post(account, type, LedgerDirection.DR, amountVnd,
                LedgerSource.ofRide(rideId, rideDate));
        systemLogService.log("RideWalletService", method, "INFO", type + " -" + amountVnd + " VND for ride " + rideId
                + ", account " + account + ", ledgerEntryId=" + line.ledgerEntryId());
        return new Posted(line, line.balanceAfterVnd(), false);
    }

    // The account must exist and be ACTIVE to be held or charged (UNI-26 Q7 a, UNI-27 Q9).
    private void requireActiveAccount(UUID transitAccountId, String method) {
        TransitAccount account = transitAccountRepository.findById(transitAccountId)
                .orElseThrow(() -> new AppException(ErrorCode.WALLET_NOT_FOUND));
        if (account.getStatus() != TransitAccountStatus.ACTIVE) {
            log.warn("[RideWalletService.{}] Account {} is {}", method, transitAccountId, account.getStatus());
            systemLogService.log("RideWalletService", method, "WARN", "Account " + transitAccountId + " is " + account.getStatus());
            throw new AppException(ErrorCode.WALLET_NOT_ACTIVE);
        }
    }

    // Electronic fare of one mode for a distance, from the one fare formula in FareService (03-giao-dien-module.md §3).
    private FareQuoteResponse quote(TransportMode mode, int distanceMetres, LocalDate onDate) {
        LocalDate day = onDate != null ? onDate : LedgerBusinessDate.of(clock.instant());
        return fareService.calculateFare(FareQuoteRequest.builder()
                .transportMode(mode)
                .paymentClass(PaymentClass.ELECTRONIC)
                .distanceMetres(distanceMetres)
                .onDate(day)
                .build());
    }

    // The real NetworkQuery of module Đo when it exists, else the default that refuses (UNI-27 D1).
    private NetworkQuery networkQuery() {
        return networkQueryProvider.getIfAvailable(NotConnectedNetworkQuery::new);
    }

    private record Posted(LedgerEntryRecord line, long balanceVnd, boolean replayed) {}
}
