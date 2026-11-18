package vn.unipass.service.impl;

import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.dto.request.wallet.BlockFareMediumRequest;
import vn.unipass.dto.response.wallet.FareMediumResponse;
import vn.unipass.dto.response.wallet.QrCodeResponse;
import vn.unipass.entity.FareMedium;
import vn.unipass.entity.Passenger;
import vn.unipass.enums.FareMediumStatus;
import vn.unipass.enums.IdentityReviewStatus;
import vn.unipass.enums.MediumType;
import vn.unipass.enums.TransitAccountStatus;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.mapper.FareMediumMapper;
import vn.unipass.repository.FareMediumRepository;
import vn.unipass.repository.PassengerIdentityRepository;
import vn.unipass.repository.PassengerRepository;
import vn.unipass.repository.TransitAccountRepository;
import vn.unipass.service.AccountOwnership;
import vn.unipass.service.CurrentUserService;
import vn.unipass.service.FareMediumService;
import vn.unipass.service.PassengerFareMediumService;
import vn.unipass.service.SystemLogService;

@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class PassengerFareMediumServiceImpl implements PassengerFareMediumService {

    FareMediumService fareMediumService;
    FareMediumRepository fareMediumRepository;
    TransitAccountRepository transitAccountRepository;
    PassengerRepository passengerRepository;
    PassengerIdentityRepository passengerIdentityRepository;
    AccountOwnership accountOwnership;
    CurrentUserService currentUserService;
    SystemLogService systemLogService;
    FareMediumMapper fareMediumMapper;

    // The "Thẻ của tôi" list. Source: docs/specs/tuan-anh/00-module-thu.md mục 6; UNI-28 Q2, D2.
    @Override
    @Transactional(readOnly = true)
    public List<FareMediumResponse> listMine() {
        UUID userId = currentUserService.currentUserId();
        log.info("[PassengerFareMediumService.listMine] Listing cards of user {}", userId);
        return passengerRepository.findByUserAccountId(userId)
                .map(Passenger::getPassengerId)
                .flatMap(passengerId -> transitAccountRepository
                        .findFirstByPassengerIdAndStatusNotOrderByOpenedAtDesc(passengerId, TransitAccountStatus.CLOSED))
                .map(account -> fareMediumRepository.findByTransitAccountIdOrderByIssuedAtDesc(account.getTransitAccountId()).stream()
                        .map(fareMediumMapper::toResponse).toList())
                .orElse(List.of());
    }

    // Activates the virtual card of an account the caller owns, only after the citizen ID is verified. Source: srs-05 UP-WAL-02; UNI-28 Q3; UNI-90 (answer of 16/11/2026).
    @Override
    @Transactional
    public FareMediumResponse activateAppQr(UUID transitAccountId) {
        UUID userId = currentUserService.currentUserId();
        log.info("[PassengerFareMediumService.activateAppQr] User {} activates a virtual card on account {}", userId, transitAccountId);
        requireOwner(userId, transitAccountId, "activateAppQr");
        boolean verified = passengerRepository.findByUserAccountId(userId)
                .map(passenger -> passengerIdentityRepository.existsByPassengerIdAndReviewStatus(passenger.getPassengerId(), IdentityReviewStatus.APPROVED))
                .orElse(false);
        if (!verified) {
            log.warn("[PassengerFareMediumService.activateAppQr] User {} has no verified citizen ID", userId);
            throw new AppException(ErrorCode.IDENTITY_REQUIRED_FOR_CARD);
        }
        return fareMediumService.activateCard(transitAccountId, MediumType.APP_QR, null);
    }

    // Blocks or reports lost a card of the caller. Source: srs-05 UP-WAL-03; UNI-28 Q3, Q5.
    @Override
    @Transactional
    public FareMediumResponse block(UUID fareMediumId, BlockFareMediumRequest request) {
        UUID userId = currentUserService.currentUserId();
        log.info("[PassengerFareMediumService.block] User {} blocks card {}", userId, fareMediumId);
        requireOwnCard(userId, fareMediumId, "block");
        FareMediumStatus status = Boolean.TRUE.equals(request.getLost()) ? FareMediumStatus.LOST : FareMediumStatus.BLOCKED;
        return fareMediumService.blockMedium(fareMediumId, status, request.getReason());
    }

    // The QR the app draws now. Source: docs/database/05-account-wallet.md §4.3; UNI-28 Q2, Q8.
    @Override
    @Transactional(readOnly = true)
    public QrCodeResponse currentQr(UUID fareMediumId) {
        UUID userId = currentUserService.currentUserId();
        log.info("[PassengerFareMediumService.currentQr] User {} asks the QR of card {}", userId, fareMediumId);
        requireOwnCard(userId, fareMediumId, "currentQr");
        return fareMediumService.issueQr(fareMediumId);
    }

    // 404 for a card that does not exist, then 403 for one the caller does not own (UNI-28 D5).
    private void requireOwnCard(UUID userId, UUID fareMediumId, String method) {
        FareMedium medium = fareMediumRepository.findById(fareMediumId).orElseThrow(() -> {
            log.warn("[PassengerFareMediumService.{}] No card {}", method, fareMediumId);
            systemLogService.log("PassengerFareMediumService", method, "WARN", "No card " + fareMediumId);
            return new AppException(ErrorCode.FARE_MEDIUM_NOT_FOUND);
        });
        if (medium.getTransitAccountId() == null) {
            throw new AppException(ErrorCode.FARE_MEDIUM_NOT_ACTIVE);
        }
        requireOwner(userId, medium.getTransitAccountId(), method);
    }

    private void requireOwner(UUID userId, UUID transitAccountId, String method) {
        if (!transitAccountRepository.existsById(transitAccountId)) {
            throw new AppException(ErrorCode.WALLET_NOT_FOUND);
        }
        if (!accountOwnership.isOwner(userId, transitAccountId)) {
            log.warn("[PassengerFareMediumService.{}] User {} does not own account {}", method, userId, transitAccountId);
            systemLogService.log("PassengerFareMediumService", method, "WARN",
                    "User " + userId + " is not the owner of account " + transitAccountId);
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
    }

}
