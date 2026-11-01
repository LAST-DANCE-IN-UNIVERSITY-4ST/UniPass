package vn.unipass.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import vn.unipass.dto.response.clearing.OperatorStatementResponse;
import vn.unipass.dto.response.clearing.SettlementApprovalResponse;
import vn.unipass.dto.response.clearing.SettlementLineResponse;
import vn.unipass.dto.response.clearing.SettlementRunSummaryResponse;
import vn.unipass.entity.Organization;
import vn.unipass.entity.OperatorStatement;
import vn.unipass.entity.SettlementApproval;
import vn.unipass.entity.SettlementLine;
import vn.unipass.entity.SettlementRun;

@Mapper(componentModel = "spring")
public interface SettlementRunMapper {

    // Header and totals of a run (08 §4.8, UNI-66 Q11).
    SettlementRunSummaryResponse toSummary(SettlementRun run);

    // A statement with the code and name of its organization (08 §4.10, UNI-66 Q11 (b)).
    @Mapping(target = "operatorStatementId", source = "statement.operatorStatementId")
    @Mapping(target = "organizationId", source = "statement.organizationId")
    @Mapping(target = "organizationCode", source = "organization.organizationCode")
    @Mapping(target = "organizationName", source = "organization.organizationName")
    @Mapping(target = "status", source = "statement.status")
    OperatorStatementResponse toStatement(OperatorStatement statement, Organization organization);

    // One line of a run version (08 §4.9, UNI-66 Q11 (b)).
    SettlementLineResponse toLine(SettlementLine line);

    // One approval log record of a run (08 §4.12, UNI-68).
    SettlementApprovalResponse toApproval(SettlementApproval approval);
}
