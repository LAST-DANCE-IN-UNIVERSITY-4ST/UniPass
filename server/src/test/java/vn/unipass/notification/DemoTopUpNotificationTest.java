package vn.unipass.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import vn.unipass.config.NotificationProperties;
import vn.unipass.domain.notification.NotificationEvent;
import vn.unipass.entity.Notification;
import vn.unipass.entity.NotificationPreference;
import vn.unipass.entity.NotificationTemplate;
import vn.unipass.entity.Passenger;
import vn.unipass.enums.NotificationChannel;
import vn.unipass.enums.NotificationStatus;
import vn.unipass.enums.NotificationTemplateCode;
import vn.unipass.mail.DemoMailSink;
import vn.unipass.repository.NotificationPreferenceRepository;
import vn.unipass.repository.NotificationRepository;
import vn.unipass.repository.NotificationTemplateRepository;
import vn.unipass.repository.PassengerRepository;
import vn.unipass.service.NotificationRecipientResolver;
import vn.unipass.service.NotificationSignal;
import vn.unipass.service.SystemLogService;
import vn.unipass.service.impl.NotificationPublisherImpl;

class DemoTopUpNotificationTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-20T03:00:00Z"), ZoneOffset.UTC);
    private final UUID passenger = UUID.randomUUID();
    private final NotificationTemplateRepository templates = mock(NotificationTemplateRepository.class);
    private final NotificationPreferenceRepository preferences = mock(NotificationPreferenceRepository.class);
    private final DemoMailSink sink = mock(DemoMailSink.class);
    private final List<Notification> saved = new ArrayList<>();
    private NotificationPublisherImpl publisher;

    @BeforeEach
    void setUp() {
        NotificationRepository notifications = mock(NotificationRepository.class);
        PassengerRepository passengers = mock(PassengerRepository.class);
        NotificationProperties properties = mock(NotificationProperties.class);
        when(properties.timezone()).thenReturn("Asia/Ho_Chi_Minh");
        when(passengers.findById(passenger)).thenReturn(Optional.of(Passenger.builder().passengerId(passenger).build()));
        when(templates.findByTemplateCodeAndActiveTrue("WALLET_TOPUP"))
                .thenReturn(List.of(template(1, NotificationChannel.IN_APP)));
        when(templates.findByTemplateCodeAndActiveTrue("WALLET_TOPUP_DEMO"))
                .thenReturn(List.of(template(2, NotificationChannel.EMAIL)));
        when(notifications.save(any(Notification.class))).thenAnswer(call -> {
            Notification row = call.getArgument(0);
            saved.add(row);
            return row;
        });
        publisher = new NotificationPublisherImpl(templates, notifications, preferences, passengers,
                mock(NotificationSignal.class), mock(NotificationRecipientResolver.class), mock(SystemLogService.class),
                properties, new ObjectMapper(), CLOCK, sink);
    }

    private NotificationTemplate template(int id, NotificationChannel channel) {
        return NotificationTemplate.builder().notificationTemplateId(id).channel(channel).active(true)
                .titleTemplate("Nạp ví thành công: +{{amount}}")
                .bodyTemplate("Nạp qua {{method}} lúc {{paidAt}}. Số dư {{balance}}.").build();
    }

    private void publish(String method) {
        publisher.publish(NotificationEvent.forPassenger(NotificationTemplateCode.WALLET_TOPUP, passenger,
                Map.of("method", method, "paidAt", "10:00"), Map.of("amount", 100_000L, "balance", 120_000L), Map.of()));
    }

    @Test
    void demoQueuesOneEmailAlongsideTheInAppNotice() {
        when(sink.active()).thenReturn(true);
        publish("ZaloPay");

        assertThat(saved).extracting(Notification::getChannel).containsExactly(NotificationChannel.IN_APP, NotificationChannel.EMAIL);
        assertThat(saved.get(0).getStatus()).isEqualTo(NotificationStatus.SENT);
        Notification email = saved.get(1);
        assertThat(email.getNotificationTemplateId()).isEqualTo(2);
        assertThat(email.getPassengerId()).isEqualTo(passenger);
        assertThat(email.getStatus()).isEqualTo(NotificationStatus.PENDING);
        assertThat(email.getScheduledAt()).isEqualTo(OffsetDateTime.now(CLOCK));
        assertThat(email.getTitle()).contains("+100.000đ");
        assertThat(email.getBody()).contains("ZaloPay", "120.000đ");
        assertThat(email.getPayload()).contains("\"code\":\"WALLET_TOPUP\"");
    }

    @Test
    void nonDemoAndDirectPaymentsKeepTheirNormalBehavior() {
        publish("ZaloPay");
        when(sink.active()).thenReturn(true);
        publish("nạp trực tiếp");
        assertThat(saved).extracting(Notification::getChannel).containsExactly(NotificationChannel.IN_APP, NotificationChannel.IN_APP);
        verify(templates, never()).findByTemplateCodeAndActiveTrue("WALLET_TOPUP_DEMO");
    }

    @Test
    void disabledEmailLeavesOnlyTheInAppNotice() {
        when(sink.active()).thenReturn(true);
        when(preferences.findByPassengerId(passenger)).thenReturn(List.of(NotificationPreference.builder()
                .channel(NotificationChannel.EMAIL).enabled(false).build()));
        publish("ZaloPay");
        assertThat(saved).extracting(Notification::getChannel).containsExactly(NotificationChannel.IN_APP);
    }

    @Test
    void emailObeysQuietHours() {
        when(sink.active()).thenReturn(true);
        when(preferences.findByPassengerId(passenger)).thenReturn(List.of(NotificationPreference.builder()
                .channel(NotificationChannel.EMAIL).enabled(true).quietHoursStart(LocalTime.of(9, 0))
                .quietHoursEnd(LocalTime.of(11, 0)).build()));
        publish("ZaloPay");
        assertThat(saved.get(1).getScheduledAt()).isEqualTo(OffsetDateTime.now(CLOCK).plusHours(1));
    }

    @Test
    void anExistingEmailTemplatePreventsDuplicateDelivery() {
        when(sink.active()).thenReturn(true);
        when(templates.findByTemplateCodeAndActiveTrue("WALLET_TOPUP"))
                .thenReturn(List.of(template(1, NotificationChannel.IN_APP), template(3, NotificationChannel.EMAIL)));
        publish("ZaloPay");
        assertThat(saved).extracting(Notification::getNotificationTemplateId).containsExactly(1, 3);
        verify(templates, never()).findByTemplateCodeAndActiveTrue("WALLET_TOPUP_DEMO");
    }
}
