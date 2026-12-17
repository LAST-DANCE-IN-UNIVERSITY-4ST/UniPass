package vn.unipass.passenger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import vn.unipass.entity.Passenger;
import vn.unipass.entity.PassengerConsent;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.repository.PassengerConsentRepository;
import vn.unipass.repository.PassengerRepository;
import vn.unipass.service.SystemLogService;
import vn.unipass.service.impl.PassengerConsentServiceImpl;

/** UNI-97 Q81: the privacy-policy consent before a CCCD or entitlement upload (docs/database/03 §4.7). */
class PassengerConsentUnitTest {

    private final PassengerConsentRepository consents = mock(PassengerConsentRepository.class);
    private final PassengerRepository passengers = mock(PassengerRepository.class);
    private final SystemLogService systemLog = mock(SystemLogService.class);
    private final Clock clock = Clock.fixed(Instant.parse("2026-12-04T03:00:00Z"), ZoneOffset.UTC);
    private final PassengerConsentServiceImpl service = new PassengerConsentServiceImpl(consents, passengers, systemLog, clock);

    @Test
    @DisplayName("U1 an unticked box is refused 400 POLICY_CONSENT_REQUIRED")
    void unticked() {
        assertThatThrownBy(() -> service.requirePrivacyConsent(false, "2026.1"))
                .isInstanceOf(AppException.class)
                .extracting(e -> ((AppException) e).getErrorCode()).isEqualTo(ErrorCode.POLICY_CONSENT_REQUIRED);
        assertThatThrownBy(() -> service.requirePrivacyConsent(null, "2026.1")).isInstanceOf(AppException.class);
    }

    @Test
    @DisplayName("U2 a missing or malformed policy version is refused")
    void badVersion() {
        assertThatThrownBy(() -> service.requirePrivacyConsent(true, null)).isInstanceOf(AppException.class);
        assertThatThrownBy(() -> service.requirePrivacyConsent(true, " ")).isInstanceOf(AppException.class);
        assertThatThrownBy(() -> service.requirePrivacyConsent(true, "v1")).isInstanceOf(AppException.class);
    }

    @Test
    @DisplayName("U3 a ticked box with version 2026.1 passes")
    void accepted() {
        assertThatCode(() -> service.requirePrivacyConsent(true, "2026.1")).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("U4 recording writes PRIVACY, the version and the time to tblPassengerConsent")
    void records() {
        UUID user = UUID.randomUUID();
        UUID passengerId = UUID.randomUUID();
        Passenger passenger = mock(Passenger.class);
        when(passenger.getPassengerId()).thenReturn(passengerId);
        when(passengers.findByUserAccountId(user)).thenReturn(Optional.of(passenger));

        service.recordPrivacyConsent(user, "2026.1");

        ArgumentCaptor<PassengerConsent> saved = ArgumentCaptor.forClass(PassengerConsent.class);
        verify(consents).save(saved.capture());
        assertThat(saved.getValue().getPassengerId()).isEqualTo(passengerId);
        assertThat(saved.getValue().getConsentCode()).isEqualTo("PRIVACY");
        assertThat(saved.getValue().getConsentVersion()).isEqualTo("2026.1");
        assertThat(saved.getValue().getGrantedAt().toInstant()).isEqualTo(Instant.parse("2026-12-04T03:00:00Z"));
        verify(systemLog).log(any(), any(), any(), any());
    }
}
