package vn.unipass.mapper;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import org.mapstruct.Context;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import vn.unipass.domain.clearing.StatementRevenueBreakdown;
import vn.unipass.domain.clearing.StatementRouteTotal;
import vn.unipass.dto.response.clearing.StatementRouteTotalResponse;
import vn.unipass.dto.response.clearing.OperatorStatementResponse;
import vn.unipass.dto.response.clearing.SettlementApprovalResponse;
import vn.unipass.dto.response.clearing.SettlementLineResponse;
import vn.unipass.dto.response.clearing.SettlementRunComparisonResponse;
import vn.unipass.dto.response.clearing.SettlementRunSummaryResponse;
import vn.unipass.dto.response.clearing.SettlementTaskResponse;
import vn.unipass.dto.response.clearing.StatementEvidenceResponse;
import vn.unipass.dto.response.clearing.StatementProgressResponse;
import vn.unipass.entity.OperatorStatement;
import vn.unipass.entity.Organization;
import vn.unipass.entity.Route;
import vn.unipass.entity.SettlementApproval;
import vn.unipass.entity.SettlementLine;
import vn.unipass.entity.SettlementRun;
import vn.unipass.entity.StatementEvidence;
import vn.unipass.enums.OperatorStatementStatus;
import vn.unipass.enums.SettlementTaskType;
import vn.unipass.service.calculator.SettlementVersionComparator.LineDelta;
import vn.unipass.service.calculator.SettlementVersionComparator.OrganizationDelta;

@Mapper(componentModel = "spring", imports = OperatorStatementStatus.class)
public interface SettlementRunMapper {

    // Header and totals of a run (08 §4.8, UNI-66 Q11). voidEnabled is set by the list service, not read from the run.
    @Mapping(target = "voidEnabled", ignore = true)
    SettlementRunSummaryResponse toSummary(SettlementRun run);

    // Header only, for an operator accountant: no network-wide totals, hash, maker or notes (UNI-73 B25, Q18).
    @Mapping(target = "totalGrossRevenueVnd", ignore = true)
    @Mapping(target = "totalSubsidyVnd", ignore = true)
    @Mapping(target = "totalCashCollectedVnd", ignore = true)
    @Mapping(target = "totalDeductionVnd", ignore = true)
    @Mapping(target = "totalNetPayableVnd", ignore = true)
    @Mapping(target = "inputDataHash", ignore = true)
    @Mapping(target = "calculatedBy", ignore = true)
    @Mapping(target = "notes", ignore = true)
    @Mapping(target = "voidEnabled", ignore = true)
    SettlementRunSummaryResponse toHeader(SettlementRun run);

    // A statement with the code and name of its organization (08 §4.10, UNI-66 Q11 (b)).
    @Mapping(target = "operatorStatementId", source = "statement.operatorStatementId")
    @Mapping(target = "organizationId", source = "statement.organizationId")
    @Mapping(target = "organizationCode", source = "organization.organizationCode")
    @Mapping(target = "organizationName", source = "organization.organizationName")
    @Mapping(target = "settlementRunId", source = "statement.settlementRunId")
    @Mapping(target = "status", source = "statement.status")
    @Mapping(target = "confirmDeadlineAt", source = "confirmDeadlineAt")
    @Mapping(target = "autoConfirmed",
            expression = "java(statement.getStatus() == OperatorStatementStatus.AUTO_CONFIRMED)")
    @Mapping(target = "singleRideRevenueVnd", source = "revenue.singleRideVnd")
    @Mapping(target = "dayPassRevenueVnd", source = "revenue.dayPassVnd")
    @Mapping(target = "weekPassRevenueVnd", source = "revenue.weekPassVnd")
    @Mapping(target = "monthPassRevenueVnd", source = "revenue.monthPassVnd")
    @Mapping(target = "freeRevenueVnd", source = "revenue.freeVnd")
    @Mapping(target = "totalRevenueVnd", source = "revenue.totalVnd")
    OperatorStatementResponse toStatement(OperatorStatement statement, Organization organization,
            OffsetDateTime confirmDeadlineAt, StatementRevenueBreakdown revenue);

    // The totals of one route of a statement (UNI-99-ui SPECS §1C.2, Q11).
    StatementRouteTotalResponse toRouteTotal(StatementRouteTotal total);

    // One line of a run version (08 §4.9, UNI-66 Q11 (b)).
    @Mapping(target = "organizationCode", ignore = true)
    @Mapping(target = "organizationName", ignore = true)
    @Mapping(target = "routeCode", ignore = true)
    @Mapping(target = "routeName", ignore = true)
    @Mapping(target = "ticketNo", ignore = true)
    @Mapping(target = "ticketName", ignore = true)
    @Mapping(target = "ticketProductCode", ignore = true)
    @Mapping(target = "passengerName", ignore = true)
    @Mapping(target = "passengerNames", ignore = true)
    @Mapping(target = "passengerCount", ignore = true)
    @Mapping(target = "aiBoardings", ignore = true)
    @Mapping(target = "totalDistanceM", ignore = true)
    @Mapping(target = "unitPriceModeText", ignore = true)
    SettlementLineResponse toLine(SettlementLine line);

    // One enriched line of a run version with ticket, route and passenger details (08 §4.9; UNI-69).
    @Mapping(target = "settlementLineId", source = "line.settlementLineId")
    @Mapping(target = "operatorStatementId", source = "line.operatorStatementId")
    @Mapping(target = "organizationId", source = "line.organizationId")
    @Mapping(target = "routeId", source = "line.routeId")
    @Mapping(target = "revenueClass", source = "line.revenueClass")
    @Mapping(target = "fundingSource", source = "line.fundingSource")
    @Mapping(target = "direction", source = "line.direction")
    @Mapping(target = "amountVnd", source = "line.amountVnd")
    @Mapping(target = "sourcePassAllocationId", source = "line.sourcePassAllocationId")
    @Mapping(target = "sourceRideBusinessDate", source = "line.sourceRideBusinessDate")
    @Mapping(target = "organizationCode", source = "organization.organizationCode")
    @Mapping(target = "organizationName", source = "organization.organizationName")
    @Mapping(target = "routeCode", source = "routeCode")
    @Mapping(target = "routeName", source = "routeName")
    @Mapping(target = "ticketNo", source = "ticketNo")
    @Mapping(target = "ticketName", source = "ticketName")
    @Mapping(target = "ticketProductCode", source = "ticketProductCode")
    @Mapping(target = "passengerName", source = "passengerName")
    @Mapping(target = "passengerNames", source = "passengerNames")
    @Mapping(target = "passengerCount", source = "passengerCount")
    @Mapping(target = "aiBoardings", source = "aiBoardings")
    @Mapping(target = "totalDistanceM", source = "totalDistanceM")
    @Mapping(target = "unitPriceModeText", source = "unitPriceModeText")
    SettlementLineResponse toLine(
            SettlementLine line,
            Organization organization,
            String routeCode,
            String routeName,
            String ticketNo,
            String ticketName,
            String ticketProductCode,
            String passengerName,
            List<String> passengerNames,
            Integer passengerCount,
            Integer aiBoardings,
            Long totalDistanceM,
            String unitPriceModeText);

    // One evidence file of a statement or of a decision (08 §4.14, UNI-73).
    StatementEvidenceResponse toEvidence(StatementEvidence evidence);

    // One approval log record of a run (08 §4.12, UNI-68). The files are added by the service (UNI-73).
    @Mapping(target = "evidenceFiles", ignore = true)
    @Mapping(target = "requiredRoleCode", ignore = true)
    SettlementApprovalResponse toApproval(SettlementApproval approval);

    // One statement's answer state in the run progress (08 §4.10, UNI-78 Q8).
    @Mapping(target = "organizationCode", source = "organization.organizationCode")
    @Mapping(target = "organizationName", source = "organization.organizationName")
    @Mapping(target = "status", source = "statement.status")
    @Mapping(target = "confirmedAt", source = "statement.confirmedAt")
    StatementProgressResponse.ProgressStatement toProgressStatement(OperatorStatement statement, Organization organization);

    // One approval decision in the run progress (08 §4.12, UNI-78 Q8).
    StatementProgressResponse.ProgressApproval toProgressApproval(SettlementApproval approval);

    // The current progress of a run; hasSubsidy and both lists are decided by the service (08 §4.8, UNI-78 Q8 to Q10).
    @Mapping(target = "runVersion", source = "run.runVersion")
    @Mapping(target = "runStatus", source = "run.status")
    @Mapping(target = "createdAt", source = "run.createdAt")
    @Mapping(target = "calculatedAt", source = "run.calculatedAt")
    StatementProgressResponse toProgress(SettlementRun run, boolean hasSubsidy,
            List<StatementProgressResponse.ProgressStatement> statements,
            List<StatementProgressResponse.ProgressApproval> approvals);

    // A task of the caller that concerns a whole run (UNI-73 B19). Statement fields and the auto-confirmed list stay empty.
    @Mapping(target = "settlementRunId", source = "run.settlementRunId")
    @Mapping(target = "runNo", source = "run.runNo")
    @Mapping(target = "periodStart", source = "run.periodStart")
    @Mapping(target = "runVersion", source = "run.runVersion")
    @Mapping(target = "runStatus", source = "run.status")
    @Mapping(target = "taskType", source = "taskType")
    @Mapping(target = "operatorStatementId", ignore = true)
    @Mapping(target = "statementNo", ignore = true)
    @Mapping(target = "confirmDeadlineAt", ignore = true)
    @Mapping(target = "autoConfirmedStatementNos", ignore = true)
    SettlementTaskResponse toTask(SettlementRun run, SettlementTaskType taskType);

    // A task of an operator's accountant: one statement to answer, with its deadline (UNI-73 B10, B19).
    @Mapping(target = "settlementRunId", source = "run.settlementRunId")
    @Mapping(target = "runNo", source = "run.runNo")
    @Mapping(target = "periodStart", source = "run.periodStart")
    @Mapping(target = "runVersion", source = "run.runVersion")
    @Mapping(target = "runStatus", source = "run.status")
    @Mapping(target = "taskType", source = "taskType")
    @Mapping(target = "operatorStatementId", source = "statement.operatorStatementId")
    @Mapping(target = "statementNo", source = "statement.statementNo")
    @Mapping(target = "confirmDeadlineAt", source = "confirmDeadlineAt")
    @Mapping(target = "autoConfirmedStatementNos", ignore = true)
    SettlementTaskResponse toStatementTask(SettlementRun run, OperatorStatement statement, OffsetDateTime confirmDeadlineAt,
            SettlementTaskType taskType);

    // The comparison of two versions of one run (UNI-73 B18); the organization entries come from the comparator.
    @Mapping(target = "settlementRunId", source = "run.settlementRunId")
    @Mapping(target = "runNo", source = "run.runNo")
    @Mapping(target = "fromVersion", source = "fromVersion")
    @Mapping(target = "toVersion", source = "toVersion")
    @Mapping(target = "organizations", source = "organizations")
    SettlementRunComparisonResponse toComparison(SettlementRun run, Short fromVersion, Short toVersion,
            List<SettlementRunComparisonResponse.OrganizationChange> organizations);

    // One organization of the comparison, with its code (UNI-73 B18).
    @Mapping(target = "organizationId", source = "delta.organizationId")
    @Mapping(target = "organizationCode", source = "organizationCode")
    @Mapping(target = "fromTotalVnd", source = "delta.fromTotalVnd")
    @Mapping(target = "toTotalVnd", source = "delta.toTotalVnd")
    @Mapping(target = "deltaVnd", source = "delta.deltaVnd")
    @Mapping(target = "lines", source = "delta.lines")
    SettlementRunComparisonResponse.OrganizationChange toOrganizationChange(OrganizationDelta delta, String organizationCode,
            @Context Map<Integer, Route> routes);

    // One route and revenue class of the comparison (UNI-73 B18).
    @Mapping(target = "routeCode",
            expression = "java(delta.routeId() == null || !routes.containsKey(delta.routeId()) ? null : routes.get(delta.routeId()).getRouteCode())")
    @Mapping(target = "routeName",
            expression = "java(delta.routeId() == null || !routes.containsKey(delta.routeId()) ? null : routes.get(delta.routeId()).getRouteName())")
    SettlementRunComparisonResponse.LineChange toLineChange(LineDelta delta, @Context Map<Integer, Route> routes);
}
