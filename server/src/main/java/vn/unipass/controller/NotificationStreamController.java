package vn.unipass.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.service.CurrentUserService;

@Tag(name = "Notification", description = "Chia & Duyệt: live signal that the caller has a new notification (UNI-81 Q14).")
@RestController
@RequestMapping("/notifications")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class NotificationStreamController {

    NotificationStreamHub streamHub;
    CurrentUserService currentUserService;

    @Operation(summary = "Open the notification stream",
            description = "Server-sent events. Sends event 'notification' when the caller has a new notification, and a heartbeat comment so idle connections stay open. "
                    + "Uses the login session cookie; the stream ends when the session ends. Source: UNI-81 Q14.")
    @io.swagger.v3.oas.annotations.responses.ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "text/event-stream."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Not logged in.")
    })
    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(HttpServletRequest request, HttpServletResponse response) {
        // no-transform and no buffering keep a proxy (the Next.js rewrite, nginx) from holding events back (UNI-81 Q14).
        response.setHeader("Cache-Control", "no-cache, no-transform");
        response.setHeader("X-Accel-Buffering", "no");
        HttpSession session = request.getSession(false);
        if (session == null) {
            throw new AppException(ErrorCode.UNAUTHENTICATED);
        }
        return streamHub.subscribe(currentUserService.currentUserId(), session.getId());
    }
}
