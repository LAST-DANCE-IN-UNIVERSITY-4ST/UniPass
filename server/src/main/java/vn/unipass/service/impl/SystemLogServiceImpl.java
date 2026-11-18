package vn.unipass.service.impl;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.entity.SystemLog;
import vn.unipass.logging.ActorDebugLabel;
import vn.unipass.logging.DebugLogGuard;
import vn.unipass.repository.SystemLogRepository;
import vn.unipass.service.SystemLogService;

@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class SystemLogServiceImpl implements SystemLogService {

    SystemLogRepository systemLogRepository;
    ActorDebugLabel actorDebugLabel;

    static final int MAX_MESSAGE = 100_000;

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void log(String serviceName, String methodName, String logLevel, String message) {
        if (DebugLogGuard.writing()) {
            return;
        }
        DebugLogGuard.setWriting(true);
        try {
            String text = actorDebugLabel.line() + "\n" + (message == null ? "" : message);
            if (text.length() > MAX_MESSAGE) {
                text = text.substring(0, MAX_MESSAGE) + "\n… đã cắt vì quá dài";
            }
            SystemLog logEntity = SystemLog.builder()
                    .serviceName(serviceName)
                    .methodName(methodName)
                    .logLevel(logLevel)
                    .message(text)
                    .build();
            systemLogRepository.save(logEntity);
        } catch (Exception e) {
            log.error("Failed to persist system log to tblSystemLog: {}", e.getMessage());
        } finally {
            DebugLogGuard.setWriting(false);
        }
    }
}
