package vn.unipass.service.impl;

import java.nio.ByteBuffer;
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
import vn.unipass.dto.response.wallet.FareMediumLookup;
import vn.unipass.dto.response.wallet.FareMediumResponse;
import vn.unipass.dto.response.wallet.QrCodeResponse;
import vn.unipass.entity.FareMedium;
import vn.unipass.entity.TransitAccount;
import vn.unipass.entity.UserAccount;
import vn.unipass.enums.FareMediumStatus;
import vn.unipass.enums.MediumType;
import vn.unipass.enums.TransitAccountStatus;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.repository.FareMediumRepository;
import vn.unipass.repository.TransitAccountRepository;
import vn.unipass.security.AuthenticatedUser;
import vn.unipass.security.QrCodeSigner;
import vn.unipass.security.TokenHasher;
import vn.unipass.service.CurrentUserService;
import vn.unipass.service.FareMediumService;
import vn.unipass.service.SystemLogService;
import vn.unipass.service.calculator.QrCodeFormat;
import vn.unipass.service.calculator.QrFreshness;

@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class FareMediumServiceImpl implements FareMediumService {

    private static final int BLOCK_REASON_MAX = 200;

    FareMediumRepository fareMediumRepository;
    TransitAccountRepository transitAccountRepository;
    TokenHasher tokenHasher;
    QrCodeSigner qrCodeSigner;
    CurrentUserService currentUserService;
    SystemLogService systemLogService;
    Clock clock;

    // Attaches a new ACTIVE card; one APP_QR or NFC_CARD per account, CCCD_CHIP not counted. Source: srs-05 UP-WAL-02, UP-WAL-04.
    @Override
    @Transactional
    public FareMediumResponse activateCard(UUID transitAccountId, MediumType mediumType, String cardUid) {
        log.info("[FareMediumService.activateCard] Activating {} for account {}", mediumType, transitAccountId);
        if (mediumType == null) {
            throw new IllegalArgumentException("A medium type is required");
        }
        boolean needsUid = mediumType == MediumType.NFC_CARD || mediumType == MediumType.CCCD_CHIP;
        if (mediumType != MediumType.APP_QR && !needsUid) {
            throw new IllegalArgumentException("Medium type " + mediumType + " is not supported yet");
        }
        if (needsUid && (cardUid == null || cardUid.isBlank())) {
            throw new IllegalArgumentException("A " + mediumType + " needs the card UID");
        }
        requireActiveAccount(transitAccountId, "activateCard");
        if (mediumType.isCard() && fareMediumRepository.findActiveCard(transitAccountId).isPresent()) {
            throw refused("activateCard", ErrorCode.ACTIVE_CARD_ALREADY_EXISTS, "Account " + transitAccountId + " has an ACTIVE card already");
        }

        UUID id = UUID.randomUUID();
        String uid = needsUid ? cardUid.strip() : null;
        byte[] tokenHash = mediumType == MediumType.APP_QR ? tokenHasher.hash(uuidBytes(id)) : tokenHasher.hash(uid);
        if (needsUid && fareMediumRepository.existsByMediumTypeAndTokenHash(mediumType, tokenHash)) {
            throw refused("activateCard", ErrorCode.FARE_MEDIUM_ALREADY_BOUND, mediumType + " card already registered");
        }

        UUID actor = actor();
        FareMedium medium = FareMedium.builder()
                .fareMediumId(id)
                .transitAccountId(transitAccountId)
                .mediumType(mediumType)
                .tokenHash(tokenHash)
                .tokenLast4(last4(mediumType == MediumType.APP_QR ? id.toString() : uid))
                .keyRef(mediumType == MediumType.APP_QR ? qrCodeSigner.keyRef() : null)
                .status(FareMediumStatus.ACTIVE)
                .issuedAt(OffsetDateTime.now(clock))
                .createdBy(actor)
                .updatedBy(actor)
                .build();
        try {
            fareMediumRepository.saveAndFlush(medium);
        } catch (DataIntegrityViolationException exception) {
            // Two requests at once: the unique index of V07 lets one win (UNI-28 spec 1.1).
            throw refused("activateCard", mediumType.isCard() ? ErrorCode.ACTIVE_CARD_ALREADY_EXISTS : ErrorCode.FARE_MEDIUM_ALREADY_BOUND,
                    "Concurrent activation for account " + transitAccountId);
        }
        systemLogService.log("FareMediumService", "activateCard", "INFO", mediumType + " card " + id + " activated for account " + transitAccountId);
        return toResponse(medium);
    }

    // Takes an ACTIVE card out of use. Source: srs-05 UP-WAL-03; docs/database/05-account-wallet.md §4.3.
    @Override
    @Transactional
    public FareMediumResponse blockMedium(UUID fareMediumId, FareMediumStatus status, String reason) {
        log.info("[FareMediumService.blockMedium] Setting {} on card {}", status, fareMediumId);
        if (status != FareMediumStatus.BLOCKED && status != FareMediumStatus.LOST) {
            throw new IllegalArgumentException("A card is blocked as BLOCKED or LOST, not " + status);
        }
        String cleanReason = requireReason(reason);
        FareMedium medium = fareMediumRepository.findById(fareMediumId)
                .orElseThrow(() -> refused("blockMedium", ErrorCode.FARE_MEDIUM_NOT_FOUND, "No card " + fareMediumId));
        if (medium.getStatus() != FareMediumStatus.ACTIVE) {
            throw refused("blockMedium", ErrorCode.FARE_MEDIUM_NOT_ACTIVE, "Card " + fareMediumId + " is " + medium.getStatus());
        }
        block(medium, status, cleanReason);
        systemLogService.log("FareMediumService", "blockMedium", "INFO", "Card " + fareMediumId + " set to " + status);
        return toResponse(medium);
    }

    // Blocks the old card, then activates the new one, all or nothing. Source: srs-05 UP-WAL-03.
    @Override
    @Transactional
    public FareMediumResponse switchCard(UUID transitAccountId, MediumType newType, String cardUid, String reason) {
        log.info("[FareMediumService.switchCard] Switching account {} to {}", transitAccountId, newType);
        if (newType == null || !newType.isCard()) {
            throw new IllegalArgumentException("A card is switched to APP_QR or NFC_CARD, not " + newType);
        }
        requireActiveAccount(transitAccountId, "switchCard");
        Optional<FareMedium> current = fareMediumRepository.findActiveCard(transitAccountId);
        if (current.isPresent()) {
            block(current.get(), FareMediumStatus.BLOCKED, requireReason(reason));
        }
        return activateCard(transitAccountId, newType, cardUid);
    }

    // The QR a virtual card shows now. Source: docs/database/05-account-wallet.md §4.3 (refreshed every 30 seconds); UNI-28 Q8.
    @Override
    @Transactional(readOnly = true)
    public QrCodeResponse issueQr(UUID fareMediumId) {
        log.info("[FareMediumService.issueQr] Issuing a QR for card {}", fareMediumId);
        FareMedium medium = fareMediumRepository.findById(fareMediumId)
                .orElseThrow(() -> refused("issueQr", ErrorCode.FARE_MEDIUM_NOT_FOUND, "No card " + fareMediumId));
        if (medium.getMediumType() != MediumType.APP_QR) {
            throw new AppException(ErrorCode.FARE_MEDIUM_NOT_FOUND, "Thẻ này không có mã QR");
        }
        requireUsable(medium, "issueQr");

        OffsetDateTime now = OffsetDateTime.now(clock);
        long issuedAt = clock.instant().getEpochSecond();
        byte[] signature = qrCodeSigner.sign(QrCodeFormat.payload(fareMediumId, issuedAt));
        return QrCodeResponse.builder()
                .fareMediumId(fareMediumId)
                .qrCode(QrCodeFormat.build(fareMediumId, issuedAt, signature))
                .issuedAt(now)
                .expiresAt(now.plusSeconds(QrFreshness.VALID_SECONDS))
                .build();
    }

    // Which card and account a QR belongs to; the signature is checked before the age. Source: 03-giao-dien-module.md (FareMedium); UNI-28 Q7, D6.
    @Override
    @Transactional(readOnly = true)
    public FareMediumLookup findByQr(String qrCode) {
        log.info("[FareMediumService.findByQr] Looking up a QR");
        QrCodeFormat.Parts parts;
        try {
            parts = QrCodeFormat.parse(qrCode);
            if (!qrCodeSigner.verify(QrCodeFormat.payload(parts.fareMediumId(), parts.issuedAtEpochSeconds()), parts.signature())) {
                throw new AppException(ErrorCode.QR_CODE_INVALID);
            }
            QrFreshness.requireFresh(parts.issuedAtEpochSeconds(), clock.instant().getEpochSecond());
        } catch (AppException exception) {
            log.warn("[FareMediumService.findByQr] QR refused: {}", exception.getErrorCode());
            systemLogService.log("FareMediumService", "findByQr", "WARN", "QR refused: " + exception.getErrorCode());
            throw exception;
        }
        FareMedium medium = fareMediumRepository.findById(parts.fareMediumId())
                .orElseThrow(() -> refused("findByQr", ErrorCode.FARE_MEDIUM_NOT_FOUND, "QR points at no card"));
        if (medium.getMediumType() != MediumType.APP_QR) {
            throw refused("findByQr", ErrorCode.QR_CODE_INVALID, "QR points at a card that has no QR");
        }
        requireUsable(medium, "findByQr");
        return new FareMediumLookup(medium.getFareMediumId(), medium.getTransitAccountId(), medium.getMediumType());
    }

    @Override
    public String qrPublicKey() {
        return qrCodeSigner.publicKeyBase64();
    }

    // The card must be ACTIVE, attached to an account and not past ExpiresAt.
    private void requireUsable(FareMedium medium, String method) {
        boolean expired = medium.getExpiresAt() != null && !medium.getExpiresAt().isAfter(OffsetDateTime.now(clock));
        if (medium.getStatus() != FareMediumStatus.ACTIVE || medium.getTransitAccountId() == null || expired) {
            throw refused(method, ErrorCode.FARE_MEDIUM_NOT_ACTIVE, "Card " + medium.getFareMediumId() + " cannot be used");
        }
    }

    // Writes the block and flushes it, so a following INSERT of the new card meets a free unique index.
    private void block(FareMedium medium, FareMediumStatus status, String reason) {
        medium.setStatus(status);
        medium.setBlockedAt(OffsetDateTime.now(clock));
        medium.setBlockReason(reason);
        medium.setUpdatedBy(actor());
        fareMediumRepository.saveAndFlush(medium);
    }

    private String requireReason(String reason) {
        if (reason == null || reason.isBlank()) {
            throw new AppException(ErrorCode.BLOCK_REASON_REQUIRED);
        }
        String clean = reason.strip();
        if (clean.length() > BLOCK_REASON_MAX) {
            throw new IllegalArgumentException("A block reason is at most " + BLOCK_REASON_MAX + " characters");
        }
        return clean;
    }

    // The account must exist and be ACTIVE to get a card (UNI-28 Q4).
    private void requireActiveAccount(UUID transitAccountId, String method) {
        TransitAccount account = transitAccountRepository.findById(transitAccountId)
                .orElseThrow(() -> refused(method, ErrorCode.WALLET_NOT_FOUND, "No transit account " + transitAccountId));
        if (account.getStatus() != TransitAccountStatus.ACTIVE) {
            throw refused(method, ErrorCode.WALLET_NOT_ACTIVE, "Account " + transitAccountId + " is " + account.getStatus());
        }
    }

    // Logs a refusal without any QR text, UID or key, and returns the error to throw.
    private AppException refused(String method, ErrorCode code, String detail) {
        log.warn("[FareMediumService.{}] {}: {}", method, code, detail);
        systemLogService.log("FareMediumService", method, "WARN", code + ": " + detail);
        return new AppException(code);
    }

    // The logged-in user, or the SYSTEM account when module Đo calls without a session (UNI-28 D4).
    private UUID actor() {
        return currentUserService.currentUser().map(AuthenticatedUser::userAccountId).orElse(UserAccount.SYSTEM_ACCOUNT_ID);
    }

    private static byte[] uuidBytes(UUID id) {
        return ByteBuffer.allocate(16).putLong(id.getMostSignificantBits()).putLong(id.getLeastSignificantBits()).array();
    }

    private static String last4(String text) {
        return text.length() <= 4 ? text : text.substring(text.length() - 4);
    }

    private FareMediumResponse toResponse(FareMedium medium) {
        return FareMediumResponse.builder()
                .fareMediumId(medium.getFareMediumId())
                .transitAccountId(medium.getTransitAccountId())
                .mediumType(medium.getMediumType())
                .status(medium.getStatus())
                .tokenLast4(medium.getTokenLast4())
                .issuedAt(medium.getIssuedAt())
                .blockedAt(medium.getBlockedAt())
                .build();
    }
}
