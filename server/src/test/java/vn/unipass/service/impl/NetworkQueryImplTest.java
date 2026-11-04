package vn.unipass.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import vn.unipass.entity.RouteOperator;
import vn.unipass.entity.RouteVariantStop;
import vn.unipass.entity.Stop;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.repository.RouteOperatorRepository;
import vn.unipass.repository.RouteVariantStopRepository;
import vn.unipass.repository.StopRepository;
import vn.unipass.service.SystemLogService;

/**
 * UNI-59 unit behaviors U1–U5: NetworkQueryImpl with repository fakes (no Spring).
 * Oracles: SPECS Q4 / Q5 / UNI-58 Q12.
 */
@ExtendWith(MockitoExtension.class)
class NetworkQueryImplTest {

    private static final int VARIANT = 101;
    private static final int ROUTE = 7;
    private static final int STOP_VD1 = 42;
    private static final int ORG_TRANSERCO = 4;

    @Mock
    RouteVariantStopRepository routeVariantStopRepository;

    @Mock
    StopRepository stopRepository;

    @Mock
    RouteOperatorRepository routeOperatorRepository;

    @Mock
    SystemLogService systemLogService;

    @InjectMocks
    NetworkQueryImpl networkQuery;

    @Test
    @DisplayName("U1 distanceMetres bus S01→S02 returns 6000 (Q4)")
    void u1_distanceSixKm() {
        when(routeVariantStopRepository.findByRouteVariantIdAndSeqNo(VARIANT, (short) 1))
                .thenReturn(Optional.of(link(1, 0)));
        when(routeVariantStopRepository.findByRouteVariantIdAndSeqNo(VARIANT, (short) 2))
                .thenReturn(Optional.of(link(2, 6000)));

        assertThat(networkQuery.distanceMetres(VARIANT, 1, 2)).isEqualTo(6000);
        verify(systemLogService).log(eq("NetworkQuery"), eq("distanceMetres"), eq("INFO"), any());
    }

    @Test
    @DisplayName("U2 distanceToTerminalMetres from S01 returns 15000 (Q4 / UNI-27)")
    void u2_distanceToTerminal() {
        when(routeVariantStopRepository.findByRouteVariantIdAndSeqNo(VARIANT, (short) 1))
                .thenReturn(Optional.of(link(1, 0)));
        when(routeVariantStopRepository.findByRouteVariantIdAndIsTerminalTrue(VARIANT))
                .thenReturn(Optional.of(link(3, 15000)));

        assertThat(networkQuery.distanceToTerminalMetres(VARIANT, 1)).isEqualTo(15000);
    }

    @Test
    @DisplayName("U3 reverse seq throws INVALID_STOP_SEQUENCE (UNI-58 Q12)")
    void u3_reverseSeq() {
        assertThatThrownBy(() -> networkQuery.distanceMetres(VARIANT, 3, 1))
                .isInstanceOf(AppException.class)
                .extracting(ex -> ((AppException) ex).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_STOP_SEQUENCE);
    }

    @Test
    @DisplayName("U4 zoneCode of VD1 stop is RING1 (Q4)")
    void u4_zoneRing1() {
        Stop stop = Stop.builder().stopId(STOP_VD1).zoneCode("RING1").build();
        when(stopRepository.findById(STOP_VD1)).thenReturn(Optional.of(stop));

        assertThat(networkQuery.zoneCode(STOP_VD1)).isEqualTo("RING1");
    }

    @Test
    @DisplayName("U5 operatorOrganizationId returns Transerco org on date (Q5)")
    void u5_operatorTranserco() {
        LocalDate onDate = LocalDate.parse("2026-11-02");
        RouteOperator op = RouteOperator.builder()
                .routeId(ROUTE)
                .organizationId(ORG_TRANSERCO)
                .validFrom(onDate)
                .operatorRole("PRIMARY")
                .build();
        when(routeOperatorRepository.findPrimaryOnDate(ROUTE, onDate)).thenReturn(Optional.of(op));

        assertThat(networkQuery.operatorOrganizationId(ROUTE, onDate)).isEqualTo(ORG_TRANSERCO);
    }

    private static RouteVariantStop link(int seq, int metres) {
        return RouteVariantStop.builder()
                .routeVariantId(VARIANT)
                .seqNo((short) seq)
                .stopId(seq)
                .cumulativeDistanceM(metres)
                .isTerminal(seq == 3)
                .build();
    }
}
