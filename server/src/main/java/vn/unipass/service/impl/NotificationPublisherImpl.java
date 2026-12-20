package vn.unipass.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import vn.unipass.config.NotificationProperties;
import vn.unipass.domain.ledger.LedgerBusinessDate;
import vn.unipass.domain.notification.NotificationEvent;
import vn.unipass.domain.notification.RenderedNotification;
import vn.unipass.entity.Notification;
import vn.unipass.entity.NotificationPreference;
import vn.unipass.entity.NotificationTemplate;
import vn.unipass.entity.Passenger;
import vn.unipass.enums.NotificationChannel;
import vn.unipass.enums.NotificationStatus;
import vn.unipass.enums.NotificationTemplateCode;
import vn.unipass.exception.AppException;
import vn.unipass.mail.DemoMailSink;
import vn.unipass.repository.NotificationPreferenceRepository;
import vn.unipass.repository.NotificationRepository;
import vn.unipass.repository.NotificationTemplateRepository;
import vn.unipass.repository.PassengerRepository;
import vn.unipass.service.NotificationPublisher;
import vn.unipass.service.NotificationRecipientResolver;
import vn.unipass.service.NotificationSignal;
import vn.unipass.service.SystemLogService;
import vn.unipass.service.calculator.NotificationChannelPolicy;
import vn.unipass.service.calculator.NotificationRenderer;
import vn.unipass.service.calculator.QuietHoursCalculator;

/**
 * Writes the notification rows of one event inside the caller's transaction, so a rolled-back business action leaves no
 * notification. IN_APP is SENT at once; EMAIL is PENDING until its send time. The Redis signal goes out after the commit.
 * Source: .vibe/UNI-81/SPECS.md B4, B7, B15, Q3 A, Q10, Q11, Q13.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class NotificationPublisherImpl implements NotificationPublisher {

    private static final String SERVICE = "NotificationPublisher";

    NotificationTemplateRepository templateRepository;
    NotificationRepository notificationRepository;
    NotificationPreferenceRepository preferenceRepository;
    PassengerRepository passengerRepository;
    NotificationSignal notificationSignal;
    NotificationRecipientResolver recipientResolver;
    SystemLogService systemLogService;
    NotificationProperties properties;
    ObjectMapper objectMapper;
    Clock clock;
    DemoMailSink demoMailSink;

    /** A rendered row waiting to be saved, with the template it came from. */
    private record Rendered(NotificationTemplate template, RenderedNotification text) {}

    // Renders every active template of the event, keeps the channels that are on, and saves one row per channel. Source: UNI-81 B4, B15, Q10, Q11.
    @Override
    @Transactional(propagation = Propagation.REQUIRED)
    public void publish(NotificationEvent event) {
        log.info("[NotificationPublisher.publish] code={}, passenger={}, account={}", event.code(), event.passengerId(), event.userAccountId());
        if ((event.passengerId() == null) == (event.userAccountId() == null)) {
            warn("publish", "Event " + event.code() + " must name exactly one recipient; nothing sent");
            return;
        }
        Optional<UUID> signalAccount;
        if (event.passengerId() != null) {
            Optional<Passenger> passenger = passengerRepository.findById(event.passengerId());
            if (passenger.isEmpty()) {
                warn("publish", "Event " + event.code() + " names passenger " + event.passengerId() + " who does not exist; nothing sent");
                return;
            }
            signalAccount = Optional.ofNullable(passenger.get().getUserAccountId());
        } else {
            signalAccount = Optional.of(event.userAccountId());
        }

        Map<NotificationChannel, NotificationPreference> preferences = preferencesOf(event);
        Optional<List<Rendered>> renderedOrCancelled = renderChannels(event, preferences);
        if (renderedOrCancelled.isEmpty() || renderedOrCancelled.get().isEmpty()) {
            return;
        }
        List<Rendered> rendered = renderedOrCancelled.get();

        OffsetDateTime now = OffsetDateTime.now(clock);
        LocalDate businessDate = LedgerBusinessDate.of(now.toInstant());
        boolean inAppSaved = false;
        for (Rendered row : rendered) {
            NotificationChannel channel = row.template().getChannel();
            boolean inApp = channel == NotificationChannel.IN_APP;
            notificationRepository.save(Notification.builder()
                    .businessDate(businessDate)
                    .createdAt(now)
                    .notificationTemplateId(row.template().getNotificationTemplateId())
                    .channel(channel)
                    .passengerId(event.passengerId())
                    .userAccountId(event.userAccountId())
                    .title(row.text().title())
                    .body(row.text().body())
                    .payload(payloadJson(event))
                    .status(inApp ? NotificationStatus.SENT : NotificationStatus.PENDING)
                    .scheduledAt(inApp ? null : emailSendTime(now, preferences.get(NotificationChannel.EMAIL)))
                    .sentAt(inApp ? now : null)
                    .attemptCount((short) 0)
                    .build());
            inAppSaved = inAppSaved || inApp;
        }
        log.info("[NotificationPublisher.publish] {} rows saved for {}", rendered.size(), event.code());
        if (inAppSaved) {
            signalAccount.ifPresent(this::signalAfterCommit);
        }
    }

    // A passenger's saved choices by channel; staff have none and receive every channel (UNI-81 Q10 (4)).
    private Map<NotificationChannel, NotificationPreference> preferencesOf(NotificationEvent event) {
        Map<NotificationChannel, NotificationPreference> byChannel = new EnumMap<>(NotificationChannel.class);
        if (event.passengerId() != null) {
            preferenceRepository.findByPassengerId(event.passengerId()).forEach(row -> byChannel.put(row.getChannel(), row));
        }
        return byChannel;
    }

    // Renders each active template whose channel is on; one unfilled variable cancels the whole event and is logged (UNI-81 Q11 (2)).
    private Optional<List<Rendered>> renderChannels(NotificationEvent event, Map<NotificationChannel, NotificationPreference> preferences) {
        List<NotificationTemplate> templates = templateRepository.findByTemplateCodeAndActiveTrue(event.code().name());
        if (templates.isEmpty()) {
            warn("publish", "No active template for " + event.code() + "; nothing sent");
            return Optional.of(List.of());
        }
        // Direct top-ups already have a receipt. Queue one demo ZaloPay email through the normal preference and retry rules.
        if (event.code() == NotificationTemplateCode.WALLET_TOPUP && demoMailSink.active()
                && event.text() != null && "ZaloPay".equals(event.text().get("method"))
                && templates.stream().noneMatch(t -> t.getChannel() == NotificationChannel.EMAIL)) {
            templates = new ArrayList<>(templates);
            templateRepository.findByTemplateCodeAndActiveTrue("WALLET_TOPUP_DEMO").stream()
                    .filter(t -> t.getChannel() == NotificationChannel.EMAIL)
                    .forEach(templates::add);
        }
        List<Rendered> rendered = new ArrayList<>();
        for (NotificationTemplate template : templates) {
            Optional<Boolean> stored = Optional.ofNullable(preferences.get(template.getChannel())).map(NotificationPreference::isEnabled);
            if (!NotificationChannelPolicy.isEnabled(template.getChannel(), stored)) {
                continue;
            }
            try {
                rendered.add(new Rendered(template, NotificationRenderer.render(template.getTitleTemplate(), template.getBodyTemplate(),
                        event.text(), event.money())));
            } catch (AppException e) {
                warn("publish", "Template " + event.code() + "/" + template.getChannel() + " cannot be rendered (" + e.getErrorCode()
                        + "); no notification created");
                return Optional.empty();
            }
        }
        return Optional.of(rendered);
    }

    // EMAIL goes out now, or at the end of the passenger's quiet hours (UNI-81 Q10 (2)).
    private OffsetDateTime emailSendTime(OffsetDateTime now, NotificationPreference emailPreference) {
        if (emailPreference == null) {
            return now;
        }
        LocalTime start = emailPreference.getQuietHoursStart();
        LocalTime end = emailPreference.getQuietHoursEnd();
        return QuietHoursCalculator.scheduleAt(now, start, end, ZoneId.of(properties.timezone()));
    }

    // One staff event per holder of the permission; with no holder nothing is sent and a warning is logged (UNI-81 Q7).
    @Override
    @Transactional(propagation = Propagation.REQUIRED)
    public void publishToPermissionHolders(String permissionCode, NotificationTemplateCode code, Map<String, String> text, Map<String, Object> payload) {
        List<UUID> holders = recipientResolver.permissionHolders(permissionCode);
        if (holders.isEmpty()) {
            warn("publishToPermissionHolders", "No active staff holds " + permissionCode + "; " + code + " not sent");
            return;
        }
        for (UUID holder : holders) {
            publish(NotificationEvent.forStaff(code, holder, text, payload));
        }
    }

    // The event code and ids as JSON for the web to build a deep link (09 §4.5 Payload).
    private String payloadJson(NotificationEvent event) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("code", event.code().name());
        if (event.payload() != null) {
            payload.putAll(event.payload());
        }
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException e) {
            warn("payloadJson", "Payload of " + event.code() + " cannot be written as JSON; saved without it");
            return null;
        }
    }

    // Sends the Redis signal once the business transaction has committed; with no transaction it sends at once.
    private void signalAfterCommit(UUID userAccountId) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    notificationSignal.send(userAccountId);
                }
            });
        } else {
            notificationSignal.send(userAccountId);
        }
    }

    private void warn(String method, String message) {
        log.warn("[NotificationPublisher.{}] {}", method, message);
        systemLogService.log(SERVICE, method, "WARN", message);
    }
}
