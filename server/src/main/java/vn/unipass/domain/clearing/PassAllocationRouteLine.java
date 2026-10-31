package vn.unipass.domain.clearing;

/**
 * One route share of an allocation window, as module Thu wrote it: a (boardings), b (metres) and the amount after the
 * largest-remainder rounding. The run reads it and never recomputes it. Source: docs/database/08-revenue-clearing.md §4.4;
 * docs/specs/architecture/03-giao-dien-module.md (PassAllocation).
 */
public record PassAllocationRouteLine(int routeId, int organizationId, short modeId, int boardingsCount, long totalDistanceM,
        long allocatedAmountVnd) {
}
