package vn.unipass.service.impl;

import java.time.Clock;
import java.time.OffsetDateTime;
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
import vn.unipass.dto.response.notification.NotificationResponse;
import vn.unipass.dto.response.notification.UnreadCountResponse;
import vn.unipass.entity.Notification;
import vn.unipass.enums.NotificationChannel;
import vn.unipass.enums.NotificationStatus;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.mapper.NotificationMapper;
import vn.unipass.repository.NotificationRepository;
import vn.unipass.service.CurrentUserService;
import vn.unipass.service.NotificationService;

/**
 * The caller's in-app inbox. Every read and write is scoped to the logged-in account, so another person's notification
 * is simply not found. Source: .vibe/UNI-81/SPECS.md Q15, Q16.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class NotificationServiceImpl implements NotificationService {

    private static final int MAX_PAGE_SIZE = 100;

    NotificationRepository notificationRepository;
    NotificationMapper notificationMapper;
    CurrentUserService currentUserService;
    Clock clock;

    // Lists the caller's in-app notifications, newest first; unreadOnly keeps the ones still SENT. Source: UNI-81 Q15, Q16 (b).
    @Override
    @Transactional(readOnly = true)
    public PageResponse<NotificationResponse> list(int page, int size, boolean unreadOnly) {
        UUID accountId = currentUserService.currentUserId();
        int pageSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        log.info("[NotificationService.list] account={}, page={}, size={}, unreadOnly={}", accountId, page, pageSize, unreadOnly);
        PageRequest pageable = PageRequest.of(Math.max(page, 0), pageSize);
        Page<Notification> rows = unreadOnly
                ? notificationRepository.findInboxByStatus(accountId, NotificationChannel.IN_APP, NotificationStatus.SENT, pageable)
                : notificationRepository.findInbox(accountId, NotificationChannel.IN_APP, pageable);
        return PageResponse.<NotificationResponse>builder()
                .page(rows.getNumber())
                .size(rows.getSize())
                .totalElements(rows.getTotalElements())
                .totalPages(rows.getTotalPages())
                .items(rows.getContent().stream().map(notificationMapper::toResponse).toList())
                .build();
    }

    // Counts the caller's unread in-app notifications for the bell. Source: UNI-81 Q16 (a).
    @Override
    @Transactional(readOnly = true)
    public UnreadCountResponse unreadCount() {
        UUID accountId = currentUserService.currentUserId();
        long unread = notificationRepository.countInboxByStatus(accountId, NotificationChannel.IN_APP, NotificationStatus.SENT);
        log.info("[NotificationService.unreadCount] account={}, unread={}", accountId, unread);
        return UnreadCountResponse.builder().unread(unread).build();
    }

    // Marks one notification read; an id of another person is 404 so its existence is not revealed. Source: UNI-81 Q15.
    @Override
    @Transactional
    public NotificationResponse markRead(Long notificationId) {
        UUID accountId = currentUserService.currentUserId();
        log.info("[NotificationService.markRead] account={}, notification={}", accountId, notificationId);
        Notification row = notificationRepository.findOwned(notificationId, accountId, NotificationChannel.IN_APP)
                .orElseThrow(() -> {
                    log.warn("[NotificationService.markRead] notification {} not found for account {}", notificationId, accountId);
                    return new AppException(ErrorCode.NOTIFICATION_NOT_FOUND);
                });
        if (row.getStatus() == NotificationStatus.SENT) {
            row.setStatus(NotificationStatus.READ);
            row.setReadAt(OffsetDateTime.now(clock));
        }
        return notificationMapper.toResponse(row);
    }

    // Marks all of the caller's unread in-app notifications read in one statement. Source: UNI-81 Q15.
    @Override
    @Transactional
    public int markAllRead() {
        UUID accountId = currentUserService.currentUserId();
        int changed = notificationRepository.markAllRead(accountId, NotificationChannel.IN_APP, NotificationStatus.SENT,
                NotificationStatus.READ, OffsetDateTime.now(clock));
        log.info("[NotificationService.markAllRead] account={}, marked={}", accountId, changed);
        return changed;
    }
}
