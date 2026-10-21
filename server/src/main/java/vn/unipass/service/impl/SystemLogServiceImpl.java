package vn.unipass.service.impl;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.entity.SystemLog;
import vn.unipass.repository.SystemLogRepository;
import vn.unipass.service.SystemLogService;

@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class SystemLogServiceImpl implements SystemLogService {

    SystemLogRepository systemLogRepository;

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void log(String serviceName, String methodName, String logLevel, String message) {
        try {
            SystemLog logEntity = SystemLog.builder()
                    .serviceName(serviceName)
                    .methodName(methodName)
                    .logLevel(logLevel)
                    .message(message)
                    .build();
            systemLogRepository.save(logEntity);
        } catch (Exception e) {
            log.error("Failed to persist system log to tblSystemLog: {}", e.getMessage());
        }
    }
}
