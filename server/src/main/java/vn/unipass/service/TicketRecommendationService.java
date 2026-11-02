package vn.unipass.service;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

public interface TicketRecommendationService {

    /**
     * Compares the account's real ride history in the 30-day window ending at asOf (UNI-37 Q2) against every active
     * ticket product, scaled to the same window (SPECS §2.5a), and writes one ACTIVE row to tblTicketRecommendation
     * only when a product is strictly cheaper (UP-AI-02). passengerId may be null (priority price is then never applied).
     * Never writes a balance, ledger entry, price, ticket or settlement row (UP-AI-04). Source: srs-10a-goi-y-ve.md.
     */
    Optional<UUID> generateRecommendation(UUID transitAccountId, UUID passengerId, LocalDate asOf);
}
