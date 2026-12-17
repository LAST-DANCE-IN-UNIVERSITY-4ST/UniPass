package vn.unipass.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import vn.unipass.enums.JourneyRankingMode;

/**
 * Settings of the journey recommendation (UNI-91): stop search radii, walking, speeds, headways, transfer limits and the
 * integer ranking weights. Every value comes from .env without a default (SPECS Q5, Q6, Q9, Q13, Q15, Q16, Q18). Distances use
 * GpsStopMatcher.haversineMetres (SPECS Q23, changed 16/11/2026).
 * Weights are in micro-minutes per minute, or per VND for the cost; priority and wallet factors are whole percents.
 */
@ConfigurationProperties(prefix = "unipass.journey")
public record JourneyProperties(
        int searchRadius1M,
        int searchRadius2M,
        int maxNearbyStops,
        int transferRadiusM,
        int farWalkM,
        int walkMPerMin,
        int busKmh,
        int metroKmh,
        int busHeadwayMin,
        int metroHeadwayMin,
        int maxTransfers,
        int maxCandidates,
        int maxResults,
        long lowWalletVnd,
        long weightInVehicle,
        long weightWait,
        long weightWalk,
        long weightTransfer,
        long weightCostPerVnd,
        int priorityFastestPct,
        int priorityBalancedPct,
        int prioritySaverPct,
        int lowWalletCostPct,
        JourneyRankingMode rankingMode,
        String resultSigningKey,
        int realRetentionMonths) {
}
