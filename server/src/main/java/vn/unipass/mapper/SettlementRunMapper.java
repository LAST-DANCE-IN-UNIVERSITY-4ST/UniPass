package vn.unipass.mapper;

import java.time.OffsetDateTime;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import vn.unipass.dto.response.clearing.OperatorStatementResponse;
import vn.unipass.dto.response.clearing.SettlementApprovalResponse;
import vn.unipass.dto.response.clearing.SettlementLineResponse;
import vn.unipass.dto.response.clearing.SettlementRunSummaryResponse;
import vn.unipass.dto.response.clearing.StatementEvidenceResponse;
import vn.unipass.entity.OperatorStatement;
import vn.unipass.entity.Organization;
import vn.unipass.entity.SettlementApproval;
import vn.unipass.entity.SettlementLine;
import vn.unipass.entity.SettlementRun;
import vn.unipass.entity.StatementEvidence;
import vn.unipass.enums.OperatorStatementStatus;

@Mapper(componentModel = "spring", imports = OperatorStatementStatus.class)
public interface SettlementRunMapper {

    // Header and totals of a run (08 §4.8, UNI-66 Q11).
    SettlementRunSummaryResponse toSummary(SettlementRun run);

    // A statement with the code and name of its organization (08 §4.10, UNI-66 Q11 (b)).
    @Mapping(target = "operatorStatementId", source = "statement.operatorStatementId")
    @Mapping(target = "organizationId", source = "statement.organizationId")
    @Mapping(target = "organizationCode", source = "organization.organizationCode")
    @Mapping(target = "organizationName", source = "organization.organizationName")
    @Mapping(target = "status", source = "statement.status")
    @Mapping(target = "confirmDeadlineAt", source = "confirmDeadlineAt")
    @Mapping(target = "autoConfirmed",
            expression = "java(statement.getStatus() == OperatorStatementStatus.AUTO_CONFIRMED)")
    OperatorStatementResponse toStatement(OperatorStatement statement, Organization organization,
            OffsetDateTime confirmDeadlineAt);

    // One line of a run version (08 §4.9, UNI-66 Q11 (b)).
    SettlementLineResponse toLine(SettlementLine line);

    // One evidence file of a statement or of a decision (08 §4.14, UNI-73).
    StatementEvidenceResponse toEvidence(StatementEvidence evidence);

    // One approval log record of a run (08 §4.12, UNI-68). The files are added by the service (UNI-73).
    @Mapping(target = "evidenceFiles", ignore = true)
    SettlementApprovalResponse toApproval(SettlementApproval approval);
}
