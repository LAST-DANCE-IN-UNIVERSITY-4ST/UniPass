package vn.unipass.service.impl;

import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.dto.response.PageResponse;
import vn.unipass.dto.response.fraud.FraudAlertDetailResponse;
import vn.unipass.dto.response.fraud.FraudAlertResponse;
import vn.unipass.entity.FraudAlert;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.mapper.FraudAlertMapper;
import vn.unipass.repository.FraudAlertRepository;
import vn.unipass.service.FraudAlertQueryService;
import vn.unipass.service.SystemLogService;

/** Staff-paged fraud alert list. Source: UNI-100 Q2 a; docs/database/10-ai.md. */
@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class FraudAlertQueryServiceImpl implements FraudAlertQueryService {

    private static final int MAX_PAGE_SIZE = 100;

    FraudAlertRepository fraudAlertRepository;
    FraudAlertEvidenceReader evidenceReader;
    FraudAlertMapper fraudAlertMapper;
    FraudAlertScope fraudAlertScope;
    SystemLogService systemLogService;

    // Newest first, no filter: the original UNI-100 list. Source: UNI-100 Q2 a.
    @Override
    @Transactional(readOnly = true)
    public PageResponse<FraudAlertResponse> listNewestFirst(int page, int size) {
        return list(null, page, size);
    }

    // Newest first, optionally one status. Source: srs-10b UP-AI-01; SPECS Q22 (a).
    @Override
    @Transactional(readOnly = true)
    public PageResponse<FraudAlertResponse> list(String status, int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = size < 1 ? 20 : Math.min(size, MAX_PAGE_SIZE);
        log.info("[FraudAlertQueryService.list] status={} page={} size={}", status, safePage, safeSize);
        PageRequest pageRequest = PageRequest.of(safePage, safeSize);
        FraudAlertScope.Viewer viewer = fraudAlertScope.viewer();
        boolean noStatus = status == null || status.isBlank();
        Page<FraudAlert> found;
        if (viewer.seesAll()) {
            found = noStatus ? fraudAlertRepository.findAllByOrderByCreatedAtDesc(pageRequest)
                    : fraudAlertRepository.findByStatusOrderByCreatedAtDesc(status, pageRequest);
        } else if (viewer.organizationId() == null) {
            found = Page.empty(pageRequest);
        } else {
            found = noStatus ? fraudAlertRepository.findByOrganizationIdOrderByCreatedAtDesc(viewer.organizationId(), pageRequest)
                    : fraudAlertRepository.findByOrganizationIdAndStatusOrderByCreatedAtDesc(viewer.organizationId(), status, pageRequest);
        }
        Page<FraudAlertResponse> result = found.map(fraudAlertMapper::toResponse);
        systemLogService.log("FraudAlertQueryService", "list", "INFO",
                "status=" + status + " page=" + safePage + " size=" + safeSize + " total=" + result.getTotalElements());
        return PageResponse.<FraudAlertResponse>builder()
                .page(result.getNumber())
                .size(result.getSize())
                .totalElements(result.getTotalElements())
                .totalPages(result.getTotalPages())
                .items(result.getContent())
                .build();
    }

    // One alert with its evidence rides. Source: docs/database/10-ai.md §4.3, §4.4.
    @Override
    @Transactional(readOnly = true)
    public FraudAlertDetailResponse detail(UUID alertId) {
        log.info("[FraudAlertQueryService.detail] alert={}", alertId);
        FraudAlert alert = fraudAlertRepository.findById(alertId)
                .orElseThrow(() -> new AppException(ErrorCode.FRAUD_ALERT_NOT_FOUND));
        fraudAlertScope.requireCanSee(alert, fraudAlertScope.viewer());
        FraudAlertDetailResponse response = fraudAlertMapper.toDetailResponse(alert);
        response.setOrganizationName(evidenceReader.organizationName(alert.getOrganizationId()));
        response.setMediumType(evidenceReader.mediumType(alert.getFareMediumId()));
        response.setRides(evidenceReader.rides(alertId));
        response.setTaps(evidenceReader.taps(alert.getFareMediumId(), alert.getCreatedAt()));
        return response;
    }
}
