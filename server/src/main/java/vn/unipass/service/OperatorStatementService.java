package vn.unipass.service;

import java.util.UUID;
import org.springframework.web.multipart.MultipartFile;
import vn.unipass.dto.request.clearing.ConfirmStatementRequest;
import vn.unipass.dto.request.clearing.DisputeStatementRequest;
import vn.unipass.dto.response.clearing.DownloadedEvidence;
import vn.unipass.dto.response.clearing.StatementDetailResponse;
import vn.unipass.dto.response.clearing.StatementEvidenceResponse;

public interface OperatorStatementService {

    StatementDetailResponse getStatement(UUID operatorStatementId);

    StatementDetailResponse confirmStatement(UUID operatorStatementId, ConfirmStatementRequest request);

    StatementDetailResponse disputeStatement(UUID operatorStatementId, DisputeStatementRequest request);

    StatementEvidenceResponse uploadEvidence(UUID operatorStatementId, MultipartFile file);

    DownloadedEvidence downloadEvidence(UUID operatorStatementId, Long evidenceId);

    void deleteEvidence(UUID operatorStatementId, Long evidenceId);
}

