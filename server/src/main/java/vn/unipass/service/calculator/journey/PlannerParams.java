package vn.unipass.service.calculator.journey;

/** Limits and speeds the planner reads (SPECS Q6, Q15, Q16). */
public record PlannerParams(int maxTransfers, int busKmh, int metroKmh, int busHeadwayMin, int metroHeadwayMin) {
}
