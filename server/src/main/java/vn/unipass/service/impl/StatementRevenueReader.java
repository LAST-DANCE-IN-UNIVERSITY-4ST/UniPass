package vn.unipass.service.impl;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import vn.unipass.domain.clearing.StatementRevenueBreakdown;
import vn.unipass.enums.RevenueClass;
import vn.unipass.repository.SettlementLineRepository;
import vn.unipass.service.calculator.StatementRevenueCalculator;

/**
 * Reads the revenue of every operator of one run version, split by ticket kind, for the statements the API returns.
 * Shared by SettlementRunService and OperatorStatementService. Source: .vibe/UNI-99-ui/SPECS.md §1B, Q4, Q5, Q7, Q9.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class StatementRevenueReader {

    SettlementLineRepository settlementLineRepository;

    /** Per operator of the run version; an operator with no line is absent from the map (callers read it through breakdownOf). */
    public Map<Integer, StatementRevenueBreakdown> ofRunVersion(UUID settlementRunId, Short runVersion) {
        log.info("[StatementRevenueReader.ofRunVersion] Reading revenue by ticket kind of run {} version {}", settlementRunId, runVersion);
        Map<Integer, List<StatementRevenueCalculator.Row>> rowsByOrganization = new HashMap<>();
        for (SettlementLineRepository.RevenueByUnitRow row : settlementLineRepository.sumRevenueByOrganization(settlementRunId, runVersion)) {
            rowsByOrganization.computeIfAbsent(row.getOrganizationId(), key -> new ArrayList<>())
                    .add(new StatementRevenueCalculator.Row(RevenueClass.valueOf(row.getRevenueClass()), row.getDurationUnit(),
                            row.getSumVnd()));
        }
        Map<Integer, StatementRevenueBreakdown> result = new HashMap<>();
        rowsByOrganization.forEach((organizationId, rows) -> result.put(organizationId, StatementRevenueCalculator.of(rows)));
        return result;
    }

    /** The breakdown of one operator, all zeros when it has no line (never null). */
    public static StatementRevenueBreakdown breakdownOf(Map<Integer, StatementRevenueBreakdown> byOrganization, Integer organizationId) {
        return byOrganization.getOrDefault(organizationId, StatementRevenueBreakdown.ZERO);
    }
}
