package vn.unipass.service.impl;

import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.config.MailProperties;
import vn.unipass.config.NotificationProperties;
import vn.unipass.domain.ledger.LedgerBusinessDate;
import vn.unipass.domain.notification.NextAttempt;
import vn.unipass.dto.response.refund.ConcessionRefundReceiptResponse;
import vn.unipass.entity.Notification;
import vn.unipass.entity.Passenger;
import vn.unipass.entity.UserAccount;
import vn.unipass.enums.NotificationStatus;
import vn.unipass.repository.NotificationRepository;
import vn.unipass.repository.PassengerRepository;
import vn.unipass.repository.UserAccountRepository;
import vn.unipass.security.NotificationMailTemplate;
import vn.unipass.security.RefundReceiptMailTemplate;
import vn.unipass.service.ConcessionRefundService;
import vn.unipass.service.NotificationDispatchService;
import vn.unipass.service.SystemLogService;
import vn.unipass.service.calculator.NotificationRetryPolicy;

/**
 * Takes the due EMAIL rows with a row lock, sends them to the login email of the owner, and retries failures: three
 * attempts, waits from NOTIFICATION_RETRY_DELAYS, then FAILED. Also purges rows past the retention.
 * Source: .vibe/UNI-81/SPECS.md B10, Q3 A, Q8 A, Q12; docs/database/09 §4.5.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class NotificationDispatchServiceImpl implements NotificationDispatchService {

    private static final String SERVICE = "NotificationDispatchService";
    private static final int BATCH_SIZE = 50;
    private static final int ERROR_MAX_LENGTH = 300;

    NotificationRepository notificationRepository;
    PassengerRepository passengerRepository;
    UserAccountRepository userAccountRepository;
    EmailNotificationSender emailSender;
    ConcessionRefundService concessionRefundService;
    MailProperties mailProperties;
    RefundReceiptMailTemplate refundMailTemplate = RefundReceiptMailTemplate.fromClasspath();
    NotificationMailTemplate notificationMailTemplate = NotificationMailTemplate.fromClasspath();
    SystemLogService systemLogService;
    NotificationProperties properties;
    Clock clock;

    // Sends each due EMAIL row; one failure never stops the others. Source: UNI-81 Q12.
    @Override
    @Transactional
    public int dispatchDue() {
        OffsetDateTime now = OffsetDateTime.now(clock);
        List<Notification> due = notificationRepository.claimDueEmails(now, BATCH_SIZE);
        if (due.isEmpty()) {
            return 0;
        }
        log.info("[NotificationDispatchService.dispatchDue] {} EMAIL rows due", due.size());
        for (Notification row : due) {
            sendOne(row, now);
        }
        return due.size();
    }

    // Deletes rows whose business date is before today minus the retention days. Source: UNI-81 B10, Q4 B.
    @Override
    @Transactional
    public int purgeExpired() {
        LocalDate cutoff = LedgerBusinessDate.of(clock.instant()).minusDays(properties.retentionDays());
        int removed = notificationRepository.deleteOlderThan(cutoff);
        log.info("[NotificationDispatchService.purgeExpired] cutoff={}, removed={}", cutoff, removed);
        if (removed > 0) {
            systemLogService.log(SERVICE, "purgeExpired", "INFO", "Removed " + removed + " notifications older than " + cutoff);
        }
        return removed;
    }

    // Marks the row SENT on success; on failure counts the attempt and either schedules the next one or sets FAILED.
    private void sendOne(Notification row, OffsetDateTime now) {
        row.setAttemptCount((short) (row.getAttemptCount() + 1));
        try {
            String to = emailOf(row).orElseThrow(() -> new IllegalStateException("Người nhận không có địa chỉ email"));
            String messageId = refundReceiptIdOf(row)
                    .map(receiptId -> sendRefundMail(to, receiptId))
                    .orElseGet(() -> sendNotificationMail(to, row));
            row.setStatus(NotificationStatus.SENT);
            row.setSentAt(now);
            row.setProviderMsgId(truncate(messageId, 80));
            row.setErrorMessage(null);
        } catch (RuntimeException e) {
            NextAttempt next = NotificationRetryPolicy.next(row.getAttemptCount(), now, properties.maxAttempts(), properties.retryDelays());
            row.setErrorMessage(truncate(e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage(), ERROR_MAX_LENGTH));
            if (next.failed()) {
                row.setStatus(NotificationStatus.FAILED);
                log.error("[NotificationDispatchService.sendOne] notification {} failed after {} attempts", row.getNotificationId(), row.getAttemptCount());
                systemLogService.log(SERVICE, "sendOne", "ERROR", "Notification " + row.getNotificationId() + " failed after "
                        + row.getAttemptCount() + " attempts");
            } else {
                row.setScheduledAt(next.nextAt());
                log.warn("[NotificationDispatchService.sendOne] notification {} attempt {} failed; retry at {}", row.getNotificationId(),
                        row.getAttemptCount(), next.nextAt());
            }
        }
    }

    // The refund bill id the notification carries in its JSON payload, when it is a refund notification. Source: UNI-90 SPECS 4b R8.
    private Optional<UUID> refundReceiptIdOf(Notification row) {
        if (row.getPayload() == null || !row.getPayload().contains("refundReceiptId")) {
            return Optional.empty();
        }
        try {
            com.fasterxml.jackson.databind.JsonNode id = new com.fasterxml.jackson.databind.ObjectMapper().readTree(row.getPayload()).get("refundReceiptId");
            return id == null || !id.isTextual() ? Optional.empty() : Optional.of(UUID.fromString(id.asText()));
        } catch (java.io.IOException | IllegalArgumentException e) {
            log.warn("[NotificationDispatchService.refundReceiptIdOf] payload of {} is not readable", row.getNotificationId());
            return Optional.empty();
        }
    }

    // Sends the refund bill as an HTML mail with a button to the bill page on WEB_BASE_URL. Source: UNI-90 SPECS 4b R8, UNI-98 Q2 A.
    private String sendRefundMail(String to, UUID receiptId) {
        ConcessionRefundReceiptResponse receipt = concessionRefundService.getReceiptForMail(receiptId);
        RefundReceiptMailTemplate.RefundMail mail = refundMailTemplate.render(receipt, mailProperties.pageUrl("/receipts/" + receiptId));
        return emailSender.sendHtml(to, mail.subject(), mail.html(), mail.text());
    }

    // Sends an ordinary notification as an HTML mail in the shared frame, with the button of its event when it has one. Source: UNI-98 B1–B4, Q1 A.
    private String sendNotificationMail(String to, Notification row) {
        NotificationMailTemplate.NotificationMail mail = notificationMailTemplate.render(row.getTitle(), row.getBody(), row.getPayload(),
                mailProperties.webBaseUrl());
        return emailSender.sendHtml(to, mail.subject(), mail.html(), mail.text());
    }

    // The login email of the owner: the staff account, or the account the passenger logs in with (UNI-81 Q8 A).
    private Optional<String> emailOf(Notification row) {
        UUID accountId = row.getUserAccountId() != null
                ? row.getUserAccountId()
                : passengerRepository.findById(row.getPassengerId()).map(Passenger::getUserAccountId).orElse(null);
        if (accountId == null) {
            return Optional.empty();
        }
        return userAccountRepository.findById(accountId).map(UserAccount::getLoginIdentifier);
    }

    private static String truncate(String value, int max) {
        if (value == null) {
            return null;
        }
        return value.length() <= max ? value : value.substring(0, max);
    }
}
