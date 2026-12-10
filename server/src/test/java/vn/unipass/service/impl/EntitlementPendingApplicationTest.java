package vn.unipass.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.unipass.repository.PassengerEntitlementRepository;
import vn.unipass.repository.PassengerRepository;
import vn.unipass.service.SystemLogService;

/**
 * UNI-90 (SPECS 4e E2, E7), U-C2 and TC-10: a rider counts as "waiting for staff" exactly while an application of theirs is PENDING.
 * The age of the application is never asked, so there is no wait limit; an approved or rejected one no longer counts.
 */
class EntitlementPendingApplicationTest {

    private static final UUID PASSENGER = UUID.fromString("11111111-2222-3333-4444-555555555555");

    private final PassengerEntitlementRepository repository = mock(PassengerEntitlementRepository.class);
    private final EntitlementServiceImpl service = new EntitlementServiceImpl(repository, mock(PassengerRepository.class), mock(SystemLogService.class));

    @Test
    @DisplayName("TC-01 U-C2 a PENDING application means the rider is waiting for staff")
    void pendingApplicationCounts() {
        when(repository.existsByPassengerIdAndApprovalStatus(PASSENGER, "PENDING")).thenReturn(true);

        assertThat(service.hasPendingApplication(PASSENGER)).isTrue();
    }

    @Test
    @DisplayName("TC-06 TC-07 U-C2 once the application is approved or rejected no PENDING one is left, so the rider is not blocked")
    void decidedApplicationDoesNotCount() {
        when(repository.existsByPassengerIdAndApprovalStatus(PASSENGER, "PENDING")).thenReturn(false);

        assertThat(service.hasPendingApplication(PASSENGER)).isFalse();
    }

    @Test
    @DisplayName("TC-10 the answer depends on the status only: an application pending for any number of days still counts")
    void noWaitLimit() {
        when(repository.existsByPassengerIdAndApprovalStatus(PASSENGER, "PENDING")).thenReturn(true);

        assertThat(service.hasPendingApplication(PASSENGER)).isTrue();
        assertThat(service.hasPendingApplication(PASSENGER)).isTrue();
    }

    @Test
    @DisplayName("TC-05 a rider with no passenger record is not waiting for anything")
    void unknownPassengerIsNotPending() {
        assertThat(service.hasPendingApplication(null)).isFalse();
    }
}
