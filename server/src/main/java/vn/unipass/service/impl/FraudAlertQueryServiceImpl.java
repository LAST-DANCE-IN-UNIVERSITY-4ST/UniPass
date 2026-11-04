package vn.unipass.service.impl;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.dto.response.PageResponse;
import vn.unipass.dto.response.fraud.FraudAlertResponse;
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
    FraudAlertMapper fraudAlertMapper;
    SystemLogService systemLogService;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<FraudAlertResponse> listNewestFirst(int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = size < 1 ? 20 : Math.min(size, MAX_PAGE_SIZE);
        log.info("[FraudAlertQueryService.listNewestFirst] page={} size={}", safePage, safeSize);
        Page<FraudAlertResponse> result = fraudAlertRepository
                .findAllByOrderByCreatedAtDesc(PageRequest.of(safePage, safeSize))
                .map(fraudAlertMapper::toResponse);
        systemLogService.log("FraudAlertQueryService", "listNewestFirst", "INFO",
                "page=" + safePage + " size=" + safeSize + " total=" + result.getTotalElements());
        return PageResponse.<FraudAlertResponse>builder()
                .page(result.getNumber())
                .size(result.getSize())
                .totalElements(result.getTotalElements())
                .totalPages(result.getTotalPages())
                .items(result.getContent())
                .build();
    }
}
