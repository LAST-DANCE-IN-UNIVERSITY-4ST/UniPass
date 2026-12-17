package vn.unipass.service.impl;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.dto.response.wallet.TransitAccountResponse;
import vn.unipass.entity.Passenger;
import vn.unipass.entity.TransitAccount;
import vn.unipass.enums.TransitAccountStatus;
import vn.unipass.enums.TransitAccountType;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.mapper.TransitAccountMapper;
import vn.unipass.repository.PassengerRepository;
import vn.unipass.repository.TransitAccountRepository;
import vn.unipass.service.CurrentUserService;
import vn.unipass.service.PassengerAccountService;
import vn.unipass.service.SystemLogService;

// The "my transit account" lookup every passenger screen needs (UNI-38 Q1, Q6). Source: 05-account-wallet.md §4.1.
@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class PassengerAccountServiceImpl implements PassengerAccountService {

    CurrentUserService currentUserService;
    PassengerRepository passengerRepository;
    TransitAccountRepository transitAccountRepository;
    TransitAccountMapper transitAccountMapper;
    SystemLogService systemLogService;
    Clock clock;

    @Override
    @Transactional
    public TransitAccountResponse findMine() {
        UUID userId = currentUserService.currentUserId();
        log.info("[PassengerAccountService.findMine] user={}", userId);
        UUID passengerId = passengerRepository.findByUserAccountId(userId)
                .map(Passenger::getPassengerId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));

        return transitAccountRepository.findFirstByPassengerIdAndStatusNotOrderByOpenedAtDesc(passengerId, TransitAccountStatus.CLOSED)
                .map(transitAccountMapper::toResponse)
                .orElseGet(() -> openAccount(passengerId, userId));
    }

    // Looks the caller's open account up without opening one; anyone who is not a logged-in passenger gets empty (UNI-91 Q17, Q19).
    @Override
    @Transactional(readOnly = true)
    public Optional<UUID> findMyOpenAccountId() {
        log.info("[PassengerAccountService.findMyOpenAccountId] read only");
        return currentUserService.currentUser()
                .flatMap(user -> passengerRepository.findByUserAccountId(user.userAccountId()))
                .flatMap(passenger -> transitAccountRepository.findFirstByPassengerIdAndStatusNotOrderByOpenedAtDesc(
                        passenger.getPassengerId(), TransitAccountStatus.CLOSED))
                .map(TransitAccount::getTransitAccountId);
    }

    // Opens the passenger's first account. A concurrent call racing on UX_tblTransitAccount_Open reads back the winner.
    private TransitAccountResponse openAccount(UUID passengerId, UUID userId) {
        TransitAccount account = TransitAccount.builder()
                .passengerId(passengerId)
                .accountType(TransitAccountType.STORED_VALUE)
                .status(TransitAccountStatus.ACTIVE)
                .openedAt(OffsetDateTime.now(clock))
                .createdBy(userId)
                .updatedBy(userId)
                .build();
        try {
            // Flushed now, not deferred to commit (auto-review round 1 Đ1): the UX_tblTransitAccount_Open violation of a
            // concurrent call must surface here, inside this try, the same pattern as FareMediumServiceImpl.
            transitAccountRepository.saveAndFlush(account);
        } catch (DataIntegrityViolationException e) {
            log.info("[PassengerAccountService.openAccount] passenger {} already has an open account, reading it back", passengerId);
            return transitAccountRepository.findFirstByPassengerIdAndStatusNotOrderByOpenedAtDesc(passengerId, TransitAccountStatus.CLOSED)
                    .map(transitAccountMapper::toResponse)
                    .orElseThrow(() -> e);
        }
        systemLogService.log("PassengerAccountService", "openAccount", "INFO",
                "Opened transit account " + account.getTransitAccountId() + " for passenger " + passengerId);
        log.info("[PassengerAccountService.openAccount] opened {} for passenger {}", account.getTransitAccountId(), passengerId);
        return transitAccountMapper.toResponse(account);
    }
}
