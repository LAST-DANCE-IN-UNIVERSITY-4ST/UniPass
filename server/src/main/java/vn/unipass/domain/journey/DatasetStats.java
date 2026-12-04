package vn.unipass.domain.journey;

import java.util.Map;

/** Size of a dataset or of a date range of it: queries, candidate rows and queries per entitlement code. Source: SPECS 1.53, 1.56. */
public record DatasetStats(int nQueries, int nRows, Map<String, Integer> entitlementCounts) {
}
