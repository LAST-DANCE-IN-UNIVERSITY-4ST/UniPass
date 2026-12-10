package vn.unipass.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ByteArrayResource;
import vn.unipass.dto.response.clearing.DownloadedEvidence;
import vn.unipass.entity.PassengerEntitlement;
import vn.unipass.entity.PassengerIdentity;
import vn.unipass.enums.IdentityReviewStatus;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.repository.EntitlementEvidenceRepository;
import vn.unipass.repository.PassengerEntitlementRepository;
import vn.unipass.repository.PassengerIdentityRepository;
import vn.unipass.repository.PassengerRepository;
import vn.unipass.service.EvidenceStorage;
import vn.unipass.service.PhotoStorageService;
import vn.unipass.service.SystemLogService;

/**
 * UNI-97 TEST.md T-ID1..T-ID3: staff see the citizen ID photo of an application only while it waits for staff, the card must be
 * approved or still pending (not rejected), and every download is logged. Source: .vibe/UNI-97/SPECS.md §4.18 Q133, Q135.
 */
class PassengerFacePhotoIdDownloadTest {

    private static final UUID ENTITLEMENT = UUID.randomUUID();
    private static final UUID PASSENGER = UUID.randomUUID();
    private static final UUID REVIEWER = UUID.randomUUID();
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-10T03:00:00Z"), ZoneOffset.UTC);

    private PassengerEntitlement application;
    private PassengerIdentity identity;
    private PhotoStorageService photos;
    private SystemLogService systemLog;
    private PassengerFacePhotoServiceImpl service;

    @BeforeEach
    void setUp() {
        PassengerEntitlementRepository entitlements = mock(PassengerEntitlementRepository.class);
        PassengerIdentityRepository identities = mock(PassengerIdentityRepository.class);
        photos = mock(PhotoStorageService.class);
        systemLog = mock(SystemLogService.class);
        application = PassengerEntitlement.builder().passengerEntitlementId(ENTITLEMENT).passengerId(PASSENGER).approvalStatus("PENDING").build();
        identity = PassengerIdentity.builder().passengerIdentityId(9L).passengerId(PASSENGER).reviewStatus(IdentityReviewStatus.PENDING)
                .photoStorageKey("front.png").photoBackStorageKey("back.jpg").build();
        when(entitlements.findById(ENTITLEMENT)).thenReturn(Optional.of(application));
        when(identities.findByPassengerIdOrderByCreatedAtDesc(PASSENGER)).thenReturn(List.of(identity));
        when(photos.loadAsResource(anyString())).thenReturn(new ByteArrayResource(new byte[] {1, 2, 3}));
        service = new PassengerFacePhotoServiceImpl(mock(PassengerRepository.class), mock(EntitlementEvidenceRepository.class), entitlements,
                identities, null, mock(EvidenceStorage.class), photos, systemLog, CLOCK);
    }

    @Test
    @DisplayName("T-ID1 a pending application: the pending citizen ID photo is served with the right type, and the download is logged with the reviewer")
    void pendingApplicationServesThePendingCard() {
        DownloadedEvidence front = service.downloadIdPhoto(ENTITLEMENT, "front", REVIEWER);

        assertThat(front.contentType()).isEqualTo("image/png");
        assertThat(service.downloadIdPhoto(ENTITLEMENT, "back", REVIEWER).contentType()).isEqualTo("image/jpeg");
        // One line per download: front and back were both opened.
        verify(systemLog, org.mockito.Mockito.times(2)).log(eq("PassengerFacePhotoService"), eq("downloadIdPhoto"), eq("INFO"),
                org.mockito.ArgumentMatchers.contains("reviewer=" + REVIEWER));
    }

    @Test
    @DisplayName("T-ID2 an application that is no longer pending: 404 EVIDENCE_NOT_FOUND, nothing is read or logged")
    void decidedApplicationIsRefused() {
        application.setApprovalStatus("APPROVED");

        assertThatThrownBy(() -> service.downloadIdPhoto(ENTITLEMENT, "front", REVIEWER))
                .isInstanceOfSatisfying(AppException.class, e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.EVIDENCE_NOT_FOUND));
        verify(photos, never()).loadAsResource(anyString());
        verify(systemLog, never()).log(anyString(), anyString(), anyString(), anyString());
    }

    @Test
    @DisplayName("T-ID3 a rejected citizen ID is never served")
    void rejectedCardIsRefused() {
        identity.setReviewStatus(IdentityReviewStatus.REJECTED);

        assertThatThrownBy(() -> service.downloadIdPhoto(ENTITLEMENT, "front", REVIEWER))
                .isInstanceOfSatisfying(AppException.class, e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.EVIDENCE_NOT_FOUND));
    }
}
