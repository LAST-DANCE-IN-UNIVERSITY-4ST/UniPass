package vn.unipass.service.impl;

import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.dto.request.notification.UpdateNotificationPreferenceRequest;
import vn.unipass.dto.response.notification.NotificationPreferenceResponse;
import vn.unipass.entity.NotificationPreference;
import vn.unipass.entity.Passenger;
import vn.unipass.enums.NotificationChannel;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.mapper.NotificationPreferenceMapper;
import vn.unipass.repository.NotificationPreferenceRepository;
import vn.unipass.repository.PassengerRepository;
import vn.unipass.service.CurrentUserService;
import vn.unipass.service.NotificationPreferenceService;
import vn.unipass.service.SystemLogService;
import vn.unipass.service.calculator.NotificationChannelPolicy;

/**
 * A passenger's channel settings. Only EMAIL can be changed; IN_APP always arrives; staff have no settings.
 * Source: docs/database/09-dispute-notification-report.md §4.6; .vibe/UNI-81/SPECS.md Q10.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class NotificationPreferenceServiceImpl implements NotificationPreferenceService {

    private static final String SERVICE = "NotificationPreferenceService";

    NotificationPreferenceRepository preferenceRepository;
    PassengerRepository passengerRepository;
    NotificationPreferenceMapper preferenceMapper;
    CurrentUserService currentUserService;
    SystemLogService systemLogService;

    // Returns the EMAIL setting, with the default (on, no quiet hours) when the passenger never saved one. Source: UNI-81 Q10 (1).
    @Override
    @Transactional(readOnly = true)
    public List<NotificationPreferenceResponse> list() {
        Passenger passenger = requirePassenger("list");
        log.info("[NotificationPreferenceService.list] passenger={}", passenger.getPassengerId());
        NotificationPreference email = preferenceRepository
                .findByPassengerIdAndChannel(passenger.getPassengerId(), NotificationChannel.EMAIL)
                .orElseGet(() -> defaultFor(passenger.getPassengerId(), NotificationChannel.EMAIL));
        return List.of(preferenceMapper.toResponse(email));
    }

    // Saves the EMAIL on/off flag and quiet hours; both times or neither. Source: UNI-81 Q10 (2), (3).
    @Override
    @Transactional
    public NotificationPreferenceResponse update(NotificationChannel channel, UpdateNotificationPreferenceRequest request) {
        Passenger passenger = requirePassenger("update");
        log.info("[NotificationPreferenceService.update] passenger={}, channel={}, enabled={}", passenger.getPassengerId(), channel, request.getEnabled());
        if (!NotificationChannelPolicy.isConfigurable(channel)) {
            log.warn("[NotificationPreferenceService.update] channel {} cannot be configured", channel);
            throw new AppException(ErrorCode.NOTIFICATION_CHANNEL_NOT_CONFIGURABLE);
        }
        if ((request.getQuietHoursStart() == null) != (request.getQuietHoursEnd() == null)) {
            log.warn("[NotificationPreferenceService.update] quiet hours need both a start and an end");
            throw new AppException(ErrorCode.INVALID_KEY);
        }
        NotificationPreference row = preferenceRepository.findByPassengerIdAndChannel(passenger.getPassengerId(), channel)
                .orElseGet(() -> defaultFor(passenger.getPassengerId(), channel));
        row.setEnabled(request.getEnabled());
        row.setQuietHoursStart(request.getQuietHoursStart());
        row.setQuietHoursEnd(request.getQuietHoursEnd());
        NotificationPreference saved = preferenceRepository.save(row);
        systemLogService.log(SERVICE, "update", "INFO", "Passenger " + passenger.getPassengerId() + " set " + channel + " enabled=" + saved.isEnabled());
        return preferenceMapper.toResponse(saved);
    }

    // The caller must log in as a passenger; staff get 403 (UNI-81 Q10 (4)).
    private Passenger requirePassenger(String method) {
        UUID accountId = currentUserService.currentUserId();
        return passengerRepository.findByUserAccountId(accountId).orElseThrow(() -> {
            log.warn("[NotificationPreferenceService.{}] account {} is not a passenger", method, accountId);
            return new AppException(ErrorCode.NOTIFICATION_PREFERENCE_FOR_PASSENGER_ONLY);
        });
    }

    // A channel the passenger never saved is on with no quiet hours (UNI-81 Q10 (1)).
    private static NotificationPreference defaultFor(UUID passengerId, NotificationChannel channel) {
        return NotificationPreference.builder().passengerId(passengerId).channel(channel).enabled(true).build();
    }
}
