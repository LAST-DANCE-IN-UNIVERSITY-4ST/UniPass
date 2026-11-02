package vn.unipass.service.impl;

import java.util.List;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.dto.response.fraud.FraudAlertResponse;
import vn.unipass.mapper.FraudAlertMapper;
import vn.unipass.repository.FraudAlertRepository;
import vn.unipass.service.FraudAlertQueryService;
import vn.unipass.service.SystemLogService;

@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class FraudAlertQueryServiceImpl implements FraudAlertQueryService {

    FraudAlertRepository fraudAlertRepository;
    FraudAlertMapper fraudAlertMapper;
    SystemLogService systemLogService;

    @Override
    @Transactional(readOnly = true)
    public List<FraudAlertResponse> listNewestFirst() {
        log.info("[FraudAlertQueryService.listNewestFirst]");
        List<FraudAlertResponse> rows = fraudAlertRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(fraudAlertMapper::toResponse)
                .toList();
        systemLogService.log("FraudAlertQueryService", "listNewestFirst", "INFO", "count=" + rows.size());
        return rows;
    }
}
