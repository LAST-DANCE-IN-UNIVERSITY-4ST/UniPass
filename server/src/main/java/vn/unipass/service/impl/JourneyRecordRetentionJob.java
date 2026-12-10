package vn.unipass.service.impl;

import java.time.Clock;
import java.time.OffsetDateTime;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.config.JourneyProperties;
import vn.unipass.repository.JourneyChoiceRecordRepository;
import vn.unipass.service.SystemLogService;

/**
 * Background job that deletes the real journey queries older than the retention in calendar months (12 by default in .env). Uploaded and
 * simulated datasets are kept until an administrator deletes them. Source: .vibe/UNI-91 SPECS 1.58, Q60.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class JourneyRecordRetentionJob {

    JourneyProperties properties;
    JourneyChoiceRecordRepository journeyChoiceRecordRepository;
    SystemLogService systemLogService;
    Clock clock;

    // Runs every night: removes the real rows searched before the cut-off. Source: SPECS 1.58.
    @Scheduled(cron = "0 15 3 * * *", zone = "Asia/Ho_Chi_Minh")
    @Transactional
    public void run() {
        deleteExpired();
    }

    /** Deletes the rows of the real dataset searched more than the retention months ago; returns how many went. Source: SPECS 1.58. */
    public int deleteExpired() {
        OffsetDateTime cutoff = OffsetDateTime.now(clock).minusMonths(properties.realRetentionMonths());
        log.info("[JourneyRecordRetentionJob.deleteExpired] deleting real rows searched before {}", cutoff);
        int deleted = journeyChoiceRecordRepository.deleteSearchedBefore(JourneyChoiceServiceImpl.REAL_DATASET_ID, cutoff);
        if (deleted > 0) {
            systemLogService.log("JourneyRecordRetentionJob", "deleteExpired", "INFO",
                    "deleted " + deleted + " real journey rows searched before " + cutoff);
        }
        log.info("[JourneyRecordRetentionJob.deleteExpired] deleted {} rows", deleted);
        return deleted;
    }
}
