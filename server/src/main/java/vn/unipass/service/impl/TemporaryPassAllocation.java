package vn.unipass.service.impl;

import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.domain.clearing.PassAllocationWindow;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.repository.PassAllocationJdbcRepository;
import vn.unipass.service.CurrentUserService;
import vn.unipass.service.PassAllocation;

/**
 * Temporary PassAllocation written by module Chia & Duyệt, reading and marking tblPassAllocation directly. Tuấn Anh replaces
 * it with the real one in the allocation task and deletes this class and PassAllocationJdbcRepository.
 * Source: srs-08 §3.1 "Dữ liệu demo", Q81; docs/specs/kien/00-module-chia.md §4; UNI-66 Q1, Q2.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class TemporaryPassAllocation implements PassAllocation {

    PassAllocationJdbcRepository passAllocationJdbcRepository;
    CurrentUserService currentUserService;
    Clock clock;

    // Reads the windows of the period the run may take (UNI-66 Q1 (a)).
    @Override
    @Transactional(readOnly = true)
    public List<PassAllocationWindow> windowsForRun(UUID settlementRunId, LocalDate periodStart, LocalDate periodEnd) {
        log.info("[TemporaryPassAllocation.windowsForRun] Reading windows of run {} from {} to {}", settlementRunId,
                periodStart, periodEnd);
        List<PassAllocationWindow> windows = passAllocationJdbcRepository.findWindowsForRun(settlementRunId, periodStart, periodEnd);
        log.info("[TemporaryPassAllocation.windowsForRun] Run {} may take {} windows", settlementRunId, windows.size());
        return windows;
    }

    // Marks the windows the run took; all or nothing, in the run's transaction (srs-08 Q81, UNI-66 Q1 (d)).
    @Override
    @Transactional
    public void markIncluded(UUID settlementRunId, Collection<UUID> passAllocationIds) {
        log.info("[TemporaryPassAllocation.markIncluded] Marking {} windows for run {}", passAllocationIds.size(), settlementRunId);
        if (passAllocationIds.isEmpty()) {
            return;
        }
        int marked = passAllocationJdbcRepository.markIncluded(settlementRunId, passAllocationIds,
                currentUserService.currentUserId(), OffsetDateTime.now(clock));
        if (marked != passAllocationIds.size()) {
            log.warn("[TemporaryPassAllocation.markIncluded] Run {} marked {} of {} windows; an allocation changed meanwhile",
                    settlementRunId, marked, passAllocationIds.size());
            throw new AppException(ErrorCode.SETTLEMENT_ALLOCATION_CHANGED);
        }
        log.info("[TemporaryPassAllocation.markIncluded] Run {} marked {} windows", settlementRunId, marked);
    }

    // Gives the windows of a voided run back to CALCULATED so the next run of the month takes them (UNI-88 B4, Q8).
    @Override
    @Transactional
    public int releaseFromRun(UUID settlementRunId) {
        log.info("[TemporaryPassAllocation.releaseFromRun] Releasing the windows of run {}", settlementRunId);
        int released = passAllocationJdbcRepository.releaseFromRun(settlementRunId, currentUserService.currentUserId(),
                OffsetDateTime.now(clock));
        log.info("[TemporaryPassAllocation.releaseFromRun] Run {} released {} windows", settlementRunId, released);
        return released;
    }
}
