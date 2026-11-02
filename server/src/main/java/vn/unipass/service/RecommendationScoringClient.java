package vn.unipass.service;

/**
 * Reads, never writes, money: asks the FastAPI acceptance-probability model (ADR-0003 "Sửa đổi 2026-11-02") how likely
 * a passenger is to accept a ticket recommendation. The answer is informational only (stored for display), it never
 * decides whether a recommendation is written (UP-AI-02, UP-AI-04 — only the rule in TicketRecommendationCalculator does).
 */
public interface RecommendationScoringClient {

    /** Probability in [0, 1] that the passenger accepts a recommendation with this estimated saving and ride count. */
    double predictAcceptanceProbability(long estimatedSavingVnd, int ridesCount);
}
