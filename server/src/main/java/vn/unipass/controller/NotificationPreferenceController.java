package vn.unipass.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.web.bind.annotation.*;
import vn.unipass.constant.ResponseMessage;
import vn.unipass.dto.request.notification.UpdateNotificationPreferenceRequest;
import vn.unipass.dto.response.ApiResponse;
import vn.unipass.dto.response.notification.NotificationPreferenceResponse;
import vn.unipass.enums.NotificationChannel;
import vn.unipass.service.NotificationPreferenceService;

@Tag(name = "Notification", description = "Chia & Duyệt: passenger channel settings for notifications (UNI-81 Q10, Q16).")
@RestController
@RequestMapping("/notifications/preferences")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class NotificationPreferenceController {

    NotificationPreferenceService preferenceService;

    @Operation(summary = "Get my notification settings",
            description = "Passenger only. Shows the EMAIL switch and quiet hours; a passenger who never saved a setting is on. Source: UNI-81 Q10.")
    @io.swagger.v3.oas.annotations.responses.ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Settings per configurable channel."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Not logged in."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Staff account (NOTIFICATION_PREFERENCE_FOR_PASSENGER_ONLY).")
    })
    @GetMapping
    public ApiResponse<List<NotificationPreferenceResponse>> list() {
        return ApiResponse.success(ResponseMessage.NOTIFICATION_PREFERENCE_LIST_SUCCESS, preferenceService.list());
    }

    @Operation(summary = "Change one notification channel",
            description = "Passenger only. Only EMAIL can be changed; IN_APP always arrives. Quiet hours need both times or neither. Source: UNI-81 Q10 (2), (3).")
    @io.swagger.v3.oas.annotations.responses.ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "The saved setting."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Only one quiet-hour time was given (INVALID_KEY)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Not logged in."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Staff account (NOTIFICATION_PREFERENCE_FOR_PASSENGER_ONLY)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "422", description = "Channel cannot be configured (NOTIFICATION_CHANNEL_NOT_CONFIGURABLE).")
    })
    @PatchMapping("/{channel}")
    public ApiResponse<NotificationPreferenceResponse> update(
            @Parameter(description = "Channel to change; only EMAIL is accepted.") @PathVariable NotificationChannel channel,
            @Valid @RequestBody UpdateNotificationPreferenceRequest request) {
        return ApiResponse.success(ResponseMessage.NOTIFICATION_PREFERENCE_UPDATE_SUCCESS, preferenceService.update(channel, request));
    }
}
