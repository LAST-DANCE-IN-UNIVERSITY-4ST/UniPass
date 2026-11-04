package vn.unipass.service.impl;

import java.time.LocalDate;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.entity.RouteVariantStop;
import vn.unipass.entity.Stop;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.repository.RouteOperatorRepository;
import vn.unipass.repository.RouteVariantStopRepository;
import vn.unipass.repository.StopRepository;
import vn.unipass.service.NetworkQuery;
import vn.unipass.service.SystemLogService;

/**
 * Real NetworkQuery of module Đo over seeded cumulative distances and operators.
 * Source: srs-02 UP-NET-02..05; UNI-58 Q2; UNI-59 SPECS 1.2–1.4.
 */
@Service
@Slf4j
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class NetworkQueryImpl implements NetworkQuery {

    RouteVariantStopRepository routeVariantStopRepository;
    StopRepository stopRepository;
    RouteOperatorRepository routeOperatorRepository;
    SystemLogService systemLogService;

    /** Cumulative distance difference; rejects reverse sequence (UNI-58 Q12 a). */
    @Override
    @Transactional(readOnly = true)
    public int distanceMetres(int routeVariantId, int fromSeqNo, int toSeqNo) {
        log.info("[NetworkQuery.distanceMetres] variant={}, from={}, to={}", routeVariantId, fromSeqNo, toSeqNo);
        if (toSeqNo < fromSeqNo) {
            log.warn("[NetworkQuery.distanceMetres] reverse seq from={} to={}", fromSeqNo, toSeqNo);
            throw new AppException(ErrorCode.INVALID_STOP_SEQUENCE);
        }
        int fromM = cumulative(routeVariantId, fromSeqNo);
        int toM = cumulative(routeVariantId, toSeqNo);
        int metres = toM - fromM;
        log.info("[NetworkQuery.distanceMetres] metres={}", metres);
        systemLogService.log("NetworkQuery", "distanceMetres", "INFO",
                "variant=" + routeVariantId + " " + fromSeqNo + "->" + toSeqNo + " m=" + metres);
        return metres;
    }

    /** Metres from boarding seq to the IsTerminal stop on the same variant. */
    @Override
    @Transactional(readOnly = true)
    public int distanceToTerminalMetres(int routeVariantId, int fromSeqNo) {
        log.info("[NetworkQuery.distanceToTerminalMetres] variant={}, from={}", routeVariantId, fromSeqNo);
        int fromM = cumulative(routeVariantId, fromSeqNo);
        RouteVariantStop terminal = routeVariantStopRepository
                .findByRouteVariantIdAndIsTerminalTrue(routeVariantId)
                .orElseThrow(() -> new AppException(ErrorCode.ROUTE_VARIANT_STOP_NOT_FOUND));
        int metres = terminal.getCumulativeDistanceM() - fromM;
        if (metres < 0) {
            throw new AppException(ErrorCode.INVALID_STOP_SEQUENCE);
        }
        log.info("[NetworkQuery.distanceToTerminalMetres] metres={}", metres);
        systemLogService.log("NetworkQuery", "distanceToTerminalMetres", "INFO",
                "variant=" + routeVariantId + " from=" + fromSeqNo + " m=" + metres);
        return metres;
    }

    /** ZoneCode of the stop row. */
    @Override
    @Transactional(readOnly = true)
    public String zoneCode(int stopId) {
        log.info("[NetworkQuery.zoneCode] stopId={}", stopId);
        Stop stop = stopRepository.findById(stopId)
                .orElseThrow(() -> new AppException(ErrorCode.STOP_NOT_FOUND));
        log.info("[NetworkQuery.zoneCode] zone={}", stop.getZoneCode());
        return stop.getZoneCode();
    }

    /** PRIMARY operator organization effective on the date. */
    @Override
    @Transactional(readOnly = true)
    public int operatorOrganizationId(int routeId, LocalDate onDate) {
        log.info("[NetworkQuery.operatorOrganizationId] routeId={}, onDate={}", routeId, onDate);
        int orgId = routeOperatorRepository.findPrimaryOnDate(routeId, onDate)
                .orElseThrow(() -> new AppException(ErrorCode.ROUTE_OPERATOR_NOT_FOUND))
                .getOrganizationId();
        log.info("[NetworkQuery.operatorOrganizationId] orgId={}", orgId);
        systemLogService.log("NetworkQuery", "operatorOrganizationId", "INFO",
                "route=" + routeId + " date=" + onDate + " org=" + orgId);
        return orgId;
    }

    private int cumulative(int routeVariantId, int seqNo) {
        return routeVariantStopRepository
                .findByRouteVariantIdAndSeqNo(routeVariantId, (short) seqNo)
                .orElseThrow(() -> new AppException(ErrorCode.ROUTE_VARIANT_STOP_NOT_FOUND))
                .getCumulativeDistanceM();
    }
}
