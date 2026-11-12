package vn.unipass.service;

import java.util.UUID;
import org.springframework.web.multipart.MultipartFile;
import vn.unipass.dto.request.clearing.ConfirmStatementRequest;
import vn.unipass.dto.request.clearing.DisputeStatementRequest;
import vn.unipass.dto.response.clearing.DownloadedEvidence;
import vn.unipass.dto.response.storage.EvidenceUrlResponse;
import vn.unipass.dto.response.clearing.StatementDetailResponse;
import vn.unipass.dto.response.clearing.StatementEvidenceResponse;

public interface OperatorStatementService {

    StatementDetailResponse getStatement(UUID operatorStatementId);

    StatementDetailResponse confirmStatement(UUID operatorStatementId, ConfirmStatementRequest request);

    StatementDetailResponse disputeStatement(UUID operatorStatementId, DisputeStatementRequest request);

    StatementEvidenceResponse uploadEvidence(UUID operatorStatementId, MultipartFile file);

    DownloadedEvidence downloadEvidence(UUID operatorStatementId, Long evidenceId);

    /** Signed URL to open a statement evidence file directly on the file store; same access rule as the download. UNI-86 Q12. */
    EvidenceUrlResponse evidenceUrl(UUID operatorStatementId, Long evidenceId);

    void deleteEvidence(UUID operatorStatementId, Long evidenceId);

    /**
     * Confirms by the system every DRAFT statement of a CALCULATED run's current version whose confirm window has closed.
     * Returns how many were confirmed. Source: QT §7 bước 3; UNI-73 B4.
     */
    int autoConfirmOverdueStatements();
}

