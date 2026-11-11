package vn.unipass.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.web.bind.annotation.*;
import vn.unipass.constant.ResponseMessage;
import vn.unipass.dto.response.ApiResponse;
import vn.unipass.dto.response.PageResponse;
import vn.unipass.dto.response.notification.NotificationResponse;
import vn.unipass.dto.response.notification.UnreadCountResponse;
import vn.unipass.service.NotificationService;

@Tag(name = "Notification", description = "Chia & Duyệt: in-app inbox of the logged-in account (UNI-81 Q15, Q16).")
@RestController
@RequestMapping("/notifications")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class NotificationController {

    NotificationService notificationService;

    @Operation(summary = "List my in-app notifications",
            description = "Any logged-in account sees only its own notifications, newest first. unreadOnly keeps the unread ones. Source: UNI-81 Q15, Q16 (b).")
    @io.swagger.v3.oas.annotations.responses.ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "A page of notifications."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Not logged in.")
    })
    @GetMapping
    public ApiResponse<PageResponse<NotificationResponse>> list(
            @Parameter(description = "Zero-based page.") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Page size, at most 100.") @RequestParam(defaultValue = "20") int size,
            @Parameter(description = "True to return only unread notifications.") @RequestParam(defaultValue = "false") boolean unreadOnly) {
        return ApiResponse.success(ResponseMessage.NOTIFICATION_LIST_SUCCESS, notificationService.list(page, size, unreadOnly));
    }

    @Operation(summary = "Count my unread notifications",
            description = "Number shown on the bell. Source: UNI-81 Q16 (a).")
    @io.swagger.v3.oas.annotations.responses.ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Unread count."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Not logged in.")
    })
    @GetMapping("/unread-count")
    public ApiResponse<UnreadCountResponse> unreadCount() {
        return ApiResponse.success(ResponseMessage.NOTIFICATION_UNREAD_COUNT_SUCCESS, notificationService.unreadCount());
    }

    @Operation(summary = "Mark one notification read",
            description = "Only the owner can mark it; another person's id answers 404. Source: UNI-81 Q15.")
    @io.swagger.v3.oas.annotations.responses.ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "The notification, now READ."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Not logged in."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Not found (NOTIFICATION_NOT_FOUND).")
    })
    @PostMapping("/{notificationId}/read")
    public ApiResponse<NotificationResponse> markRead(
            @Parameter(description = "NotificationId.") @PathVariable Long notificationId) {
        return ApiResponse.success(ResponseMessage.NOTIFICATION_READ_SUCCESS, notificationService.markRead(notificationId));
    }

    @Operation(summary = "Mark all my notifications read",
            description = "Returns how many were unread. Source: UNI-81 Q15.")
    @io.swagger.v3.oas.annotations.responses.ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Number of notifications changed."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Not logged in.")
    })
    @PostMapping("/read-all")
    public ApiResponse<Integer> markAllRead() {
        return ApiResponse.success(ResponseMessage.NOTIFICATION_READ_ALL_SUCCESS, notificationService.markAllRead());
    }
}
