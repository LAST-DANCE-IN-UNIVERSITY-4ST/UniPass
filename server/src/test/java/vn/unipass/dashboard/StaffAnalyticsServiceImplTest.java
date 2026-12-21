package vn.unipass.dashboard;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import vn.unipass.config.RideProperties;
import vn.unipass.domain.ride.StaffAnalyticsFilter;
import vn.unipass.domain.ride.StaffExceptionColumnFilter;
import vn.unipass.dto.response.PageResponse;
import vn.unipass.dto.response.dashboard.StaffJourneyResponse;
import vn.unipass.entity.Organization;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.repository.OrganizationRepository;
import vn.unipass.repository.StaffAnalyticsJdbcRepository;
import vn.unipass.repository.StaffAnalyticsJdbcRepository.IntermodalCounts;
import vn.unipass.repository.StaffAnalyticsJdbcRepository.RidePage;
import vn.unipass.repository.StaffAnalyticsJdbcRepository.RideRow;
import vn.unipass.service.CurrentUserService;
import vn.unipass.service.SystemLogService;
import vn.unipass.service.impl.StaffAnalyticsServiceImpl;

/**
 * UNI-89 TEST.md U30 to U35: the rules of the staff analytics service that need no database: the period, the operator's own
 * mode, the masked passenger and the journey status. "Now" is 13 November 2026, 12:00 Vietnam time (05:00 UTC), and a ride
 * open for more than the 12 hours of the test setting is overdue.
 */
class StaffAnalyticsServiceImplTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-11-13T05:00:00Z"), ZoneOffset.UTC);
    private static final ZoneOffset VN = ZoneOffset.ofHours(7);

    StaffAnalyticsJdbcRepository repository = mock(StaffAnalyticsJdbcRepository.class);
    OrganizationRepository organizations = mock(OrganizationRepository.class);
    CurrentUserService currentUser = mock(CurrentUserService.class);
    StaffAnalyticsServiceImpl service;

    @BeforeEach
    void setUp() {
        when(repository.intermodalCounts(any(), any(), anyInt())).thenReturn(new IntermodalCounts(0, 0));
        service = new StaffAnalyticsServiceImpl(repository, organizations, currentUser, mock(SystemLogService.class),
                new RideProperties(12, 60, 30), CLOCK);
    }

    private void staffOf(String organizationType, String organizationCode) {
        Organization organization = mock(Organization.class);
        when(organization.getOrganizationType()).thenReturn(organizationType);
        when(organization.getOrganizationCode()).thenReturn(organizationCode);
        when(currentUser.currentOrganizationId()).thenReturn(7);
        when(organizations.findById(7)).thenReturn(Optional.of(organization));
    }

    private static RideRow ride(UUID passenger, String status, OffsetDateTime boardedAt) {
        return new RideRow(5L, LocalDate.of(2026, 11, 13), passenger, (short) 1, "BUS_01", "Tuyến 01", "Ga A", "Ga B", boardedAt, null,
                null, null, null, null, "STORED_VALUE", status, null, null, null, null);
    }

    @Test
    @DisplayName("UNI-89 U30 from after to is INVALID_KEY")
    void u30_invalidPeriod() {
        assertThatThrownBy(() -> service.overview(LocalDate.of(2026, 11, 13), LocalDate.of(2026, 11, 1), null, null, null))
                .isInstanceOfSatisfying(AppException.class, ex -> assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.INVALID_KEY));
    }

    @Test
    @DisplayName("UNI-89 U31 staff of a bus operator ask for METRO and still get bus only: the operator's own mode wins (Q23)")
    void u31_operatorIsLockedToItsMode() {
        staffOf("BUS_OPERATOR", "TRANSERCO");

        var response = service.overview(null, null, "METRO", List.of(), null);

        ArgumentCaptor<StaffAnalyticsFilter> filter = ArgumentCaptor.forClass(StaffAnalyticsFilter.class);
        verify(repository).trend(filter.capture(), eq(true));
        assertThat(filter.getValue().modeId()).isEqualTo((short) 1);
        assertThat(response.scopeCode()).isEqualTo("BUS");
        assertThat(response.modeFilterAllowed()).isFalse();
    }

    @Test
    @DisplayName("UNI-89 U32 staff of the Fare Management Center see both modes and may filter")
    void u32_fmcMayFilter() {
        when(currentUser.currentOrganizationId()).thenReturn(null);

        var response = service.overview(null, null, "METRO", List.of(), null);

        ArgumentCaptor<StaffAnalyticsFilter> filter = ArgumentCaptor.forClass(StaffAnalyticsFilter.class);
        verify(repository).heatmap(filter.capture());
        assertThat(filter.getValue().modeId()).isEqualTo((short) 2);
        assertThat(response.modeFilterAllowed()).isTrue();
    }

    @Test
    @DisplayName("UNI-89 U33 a future day is cut back to today in Vietnam time, and the default period is today")
    void u33_periodNeverEndsAfterToday() {
        when(currentUser.currentOrganizationId()).thenReturn(null);

        var response = service.overview(LocalDate.of(2026, 11, 10), LocalDate.of(2026, 12, 31), null, null, null);

        assertThat(response.to()).isEqualTo(LocalDate.of(2026, 11, 13));
        assertThat(service.overview(null, null, null, null, null).from()).isEqualTo(LocalDate.of(2026, 11, 13));
    }

    @Test
    @DisplayName("UNI-89 U34 the passenger is shown as UP- and four dots and the last four characters of the id, nothing else (Q23)")
    void u34_passengerIsMasked() {
        when(currentUser.currentOrganizationId()).thenReturn(null);
        UUID passenger = UUID.fromString("00000000-0000-0000-0000-00000000a1b2");
        when(repository.rides(any(), isNull(), any(), isNull(), any(), any(), anyInt(), anyInt()))
                .thenReturn(new RidePage(List.of(ride(passenger, "COMPLETED", OffsetDateTime.now(CLOCK))), 1L));

        PageResponse<StaffJourneyResponse> page = service.journeys(null, null, null, null, null, null, null, null, null, 0, 10);

        assertThat(page.getItems().get(0).passengerMask()).isEqualTo("UP-••••A1B2");
    }

    @Test
    @DisplayName("UNI-89 U35 an open ride older than 12 hours is OVERDUE, a newer one IN_PROGRESS, EXIT_INFERRED is INFERRED")
    void u35_journeyStatus() {
        when(currentUser.currentOrganizationId()).thenReturn(null);
        OffsetDateTime now = OffsetDateTime.now(CLOCK);
        when(repository.rides(any(), isNull(), any(), isNull(), any(), any(), anyInt(), anyInt())).thenReturn(new RidePage(List.of(
                ride(null, "OPEN", now.minusHours(13)), ride(null, "OPEN", now.minusHours(2)), ride(null, "EXIT_INFERRED", now.minusHours(20))), 3L));

        List<StaffJourneyResponse> items = service.journeys(null, null, null, null, null, null, null, null, null, 0, 10).getItems();

        assertThat(items).extracting(StaffJourneyResponse::journeyStatus).containsExactly("OVERDUE", "IN_PROGRESS", "INFERRED");
    }

    @Test
    @DisplayName("UNI-89 a ride outside the staff member's mode is RIDE_NOT_FOUND (404)")
    void rideOutsideScopeIsNotFound() {
        staffOf("METRO_OPERATOR", "METRO");
        when(repository.rideById(5L, (short) 2)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.journey(5L))
                .isInstanceOfSatisfying(AppException.class, ex -> assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.RIDE_NOT_FOUND));
    }
    @Test
    @DisplayName("UNI-89 U36 an unknown status, tap type or result is INVALID_KEY, a blank one means no filter")
    void u36_unknownFilterValuesAreRefused() {
        when(currentUser.currentOrganizationId()).thenReturn(null);

        assertThatThrownBy(() -> service.journeys(null, null, null, null, null, "DONE", null, null, null, 0, 10))
                .isInstanceOfSatisfying(AppException.class, ex -> assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.INVALID_KEY));
        assertThatThrownBy(() -> service.taps(null, null, null, null, null, null, java.util.List.of("SIDEWAYS"), null, 0, 10))
                .isInstanceOfSatisfying(AppException.class, ex -> assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.INVALID_KEY));
        when(repository.rides(any(), isNull(), any(), isNull(), any(), any(), anyInt(), anyInt()))
                .thenReturn(new RidePage(List.of(), 0L));
        assertThat(service.journeys(null, null, null, null, null, " ", null, null, null, 0, 10).getItems()).isEmpty();
    }

    @Test
    @DisplayName("UNI-89 U37 a period longer than 90 days is cut to the last 90 days ending on the last day asked")
    void u37_periodIsCutToNinetyDays() {
        when(currentUser.currentOrganizationId()).thenReturn(null);

        var response = service.overview(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 11, 13), null, null, null);

        assertThat(response.to()).isEqualTo(LocalDate.of(2026, 11, 13));
        assertThat(response.from()).isEqualTo(LocalDate.of(2026, 8, 16));
    }

    @Test
    @DisplayName("UNI-89 U38 fraud alerts are read for the whole network without a filter, never for operator staff or with a filter")
    void u38_fraudAlertsOnlyForTheWholeNetwork() {
        when(currentUser.currentOrganizationId()).thenReturn(null);
        when(repository.countExceptions(any(), any(), eq(true), any())).thenReturn(0L);
        when(repository.exceptions(any(), any(), eq(true), any(), any(), any(), anyInt(), anyInt())).thenReturn(List.of());

        service.exceptions(null, null, null, null, null, null, null, null, null, null, null, null, null, null, 0, 10);
        verify(repository).countExceptions(any(), any(), eq(true), any());

        when(repository.countExceptions(any(), any(), eq(false), any())).thenReturn(0L);
        when(repository.exceptions(any(), any(), eq(false), any(), any(), any(), anyInt(), anyInt())).thenReturn(List.of());
        service.exceptions(null, null, null, List.of(3), null, null, null, null, null, null, null, null, null, null, 0, 10);
        service.exceptions(null, null, "BUS", null, null, null, null, null, null, null, null, null, null, null, 0, 10);

        staffOf("BUS_OPERATOR", "TRANSERCO");
        service.exceptions(null, null, null, null, null, null, null, null, null, null, null, null, null, null, 0, 10);
        verify(repository, org.mockito.Mockito.times(1)).countExceptions(any(), any(), eq(true), any());
        verify(repository, org.mockito.Mockito.times(3)).countExceptions(any(), any(), eq(false), any());
    }

    @Test
    void exceptionSummaryReturnsAllFourKindsFromOneGroupedQuery() {
        when(currentUser.currentOrganizationId()).thenReturn(null);
        when(repository.countExceptionsByKind(any(), eq(StaffExceptionColumnFilter.empty()), eq(true), any()))
                .thenReturn(Map.of("TAP_DENIED", 3L, "FRAUD_ALERT", 2L));

        var counts = service.exceptionSummary(null, null, null, null, null, null, null, null, null, null, null);

        assertThat(counts).containsExactlyInAnyOrderEntriesOf(Map.of(
                "TAP_DENIED", 3L, "RIDE_OVERDUE", 0L, "RIDE_EXIT_INFERRED", 0L, "FRAUD_ALERT", 2L));
        verify(repository).countExceptionsByKind(any(), any(), eq(true), any());
        verifyNoMoreInteractions(repository);
    }

    @Test
    void exceptionSummaryKeepsOperatorModeAndColumnFiltersAndExcludesFraud() {
        staffOf("BUS_OPERATOR", "TRANSERCO");
        LocalDate day = LocalDate.of(2026, 11, 12);
        var columns = new StaffExceptionColumnFilter(List.of(), List.of("BUS_01"), List.of("Ga A"),
                List.of("DENIED_BALANCE"), List.of(day), day, day);

        service.exceptionSummary(day, day, "METRO", null, null, columns.routeCodes(), columns.stopNames(),
                columns.details(), columns.businessDates(), day, day);

        verify(repository).countExceptionsByKind(
                new StaffAnalyticsFilter(day, day, (short) 1, List.of(), List.of(), List.of()),
                columns, false, OffsetDateTime.now(CLOCK).minusHours(12));
    }

    @Test
    void exceptionSummaryRejectsOccurrenceRangeOutsideDashboardPeriod() {
        LocalDate day = LocalDate.of(2026, 11, 12);

        assertThatThrownBy(() -> service.exceptionSummary(day, day, null, null, null, null, null, null, null, day.minusDays(1), day))
                .isInstanceOfSatisfying(AppException.class, ex -> assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.INVALID_KEY));
    }
}
