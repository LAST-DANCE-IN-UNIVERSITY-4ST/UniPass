package vn.unipass.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import vn.unipass.config.NotificationProperties;
import vn.unipass.domain.notification.ApprovalRequirement;
import vn.unipass.domain.notification.ApproverCandidate;
import vn.unipass.domain.notification.NextAttempt;
import vn.unipass.domain.notification.RenderedNotification;
import vn.unipass.dto.response.notification.NotificationPreferenceResponse;
import vn.unipass.dto.response.notification.NotificationResponse;
import vn.unipass.entity.Notification;
import vn.unipass.entity.NotificationPreference;
import vn.unipass.entity.Passenger;
import vn.unipass.entity.UserAccount;
import vn.unipass.enums.NotificationChannel;
import vn.unipass.enums.NotificationStatus;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.mapper.NotificationMapper;
import vn.unipass.mapper.NotificationPreferenceMapper;
import vn.unipass.repository.NotificationRepository;
import vn.unipass.repository.PassengerRepository;
import vn.unipass.repository.UserAccountRepository;
import vn.unipass.service.SystemLogService;
import vn.unipass.service.calculator.ApproverEligibility;
import vn.unipass.service.calculator.NotificationChannelPolicy;
import vn.unipass.service.calculator.NotificationFormats;
import vn.unipass.service.calculator.NotificationRenderer;
import vn.unipass.service.calculator.NotificationRetryPolicy;
import vn.unipass.service.calculator.QuietHoursCalculator;
import vn.unipass.service.impl.EmailNotificationSender;
import vn.unipass.service.impl.NotificationDispatchServiceImpl;

/**
 * UNI-81 TEST.md unit behaviors U1 to U15, plus the dispatch cases T13 and T14 with the repositories and the mail sender replaced.
 * No Spring context, no database. Every expected value is written from the spec, not computed with the code under test.
 * Source: .vibe/UNI-81/SPECS.md Q10, Q11, Q12, Q15, Q22, Q28, Q29; docs/database/08-revenue-clearing.md §4.12; docs/database/09 §4.5, §4.6.
 */
class NotificationUnitTest {

    private static final ZoneId VIETNAM = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final ZoneOffset PLUS_7 = ZoneOffset.ofHours(7);

    private static OffsetDateTime vn(int day, int hour, int minute) {
        return OffsetDateTime.of(2026, 11, day, hour, minute, 0, 0, PLUS_7);
    }

    // ----------------------------------------------------------------------------------------------- renderer

    @Test
    @DisplayName("U1 a money placeholder is written with dots and the đ sign: 8595 gives 8.595đ, in the body and in the title (Q11 (3), Q29; figure 8,595)")
    void u1_moneyIsWrittenWithDotsAndSign() {
        RenderedNotification rendered = NotificationRenderer.render("Nạp ví thành công: +{{amount}}", "Ví của bạn vừa được nạp {{amount}}.",
                Map.of(), Map.of("amount", 8595L));

        assertThat(rendered.title()).isEqualTo("Nạp ví thành công: +8.595đ");
        assertThat(rendered.body()).isEqualTo("Ví của bạn vừa được nạp 8.595đ.");
        assertThat(NotificationRenderer.formatMoney(7000L)).isEqualTo("7.000đ");
        assertThat(NotificationRenderer.formatMoney(0L)).isEqualTo("0đ");
        assertThat(NotificationRenderer.formatMoney(1_234_567L)).isEqualTo("1.234.567đ");
        assertThat(NotificationRenderer.formatMoney(999L)).isEqualTo("999đ");
    }

    @Test
    @DisplayName("U2 a placeholder with no value is refused with NOTIFICATION_TEMPLATE_VARIABLE_MISSING, never written empty or left as {{amount}} (Q11 (2))")
    void u2_missingVariableIsRefused() {
        assertThatThrownBy(() -> NotificationRenderer.render("Tiêu đề", "Bạn vừa được nạp {{amount}}.", Map.of(), Map.of()))
                .isInstanceOfSatisfying(AppException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.NOTIFICATION_TEMPLATE_VARIABLE_MISSING));
        assertThatThrownBy(() -> NotificationRenderer.formatMoney(-1L))
                .isInstanceOfSatisfying(AppException.class, e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.INVALID_MONEY_AMOUNT));
        // a variable that is present but empty is a real value: the reason line of an approval is empty on purpose
        assertThat(NotificationRenderer.render("T", "Đã duyệt.{{reasonLine}}", Map.of("reasonLine", ""), Map.of()).body())
                .isEqualTo("Đã duyệt.");
    }

    // ----------------------------------------------------------------------------------------------- quiet hours

    @Test
    @DisplayName("U3 quiet hours 22:00 to 06:00 (Vietnam): 23:00 waits until 06:00 next day, 05:00 until 06:00 the same day, 12:00 is sent now (Q10 (2))")
    void u3_quietHoursAcrossMidnight() {
        LocalTime start = LocalTime.of(22, 0);
        LocalTime end = LocalTime.of(6, 0);

        assertThat(QuietHoursCalculator.scheduleAt(vn(11, 23, 0), start, end, VIETNAM)).isEqualTo(vn(12, 6, 0));
        assertThat(QuietHoursCalculator.scheduleAt(vn(12, 5, 0), start, end, VIETNAM)).isEqualTo(vn(12, 6, 0));
        assertThat(QuietHoursCalculator.scheduleAt(vn(11, 22, 0), start, end, VIETNAM)).isEqualTo(vn(12, 6, 0));
        assertThat(QuietHoursCalculator.scheduleAt(vn(11, 12, 0), start, end, VIETNAM)).isEqualTo(vn(11, 12, 0));
        // the end of the window is outside it
        assertThat(QuietHoursCalculator.scheduleAt(vn(12, 6, 0), start, end, VIETNAM)).isEqualTo(vn(12, 6, 0));
        // a moment given in another offset is judged in Vietnam time: 16:00 UTC is 23:00 in Vietnam
        assertThat(QuietHoursCalculator.scheduleAt(OffsetDateTime.of(2026, 11, 11, 16, 0, 0, 0, ZoneOffset.UTC), start, end, VIETNAM))
                .isEqualTo(vn(12, 6, 0));
    }

    @Test
    @DisplayName("U3 a window inside one day (13:00 to 14:00) holds 13:30 until 14:00 (Q10 (2))")
    void u3_quietHoursInsideOneDay() {
        assertThat(QuietHoursCalculator.scheduleAt(vn(11, 13, 30), LocalTime.of(13, 0), LocalTime.of(14, 0), VIETNAM)).isEqualTo(vn(11, 14, 0));
        assertThat(QuietHoursCalculator.scheduleAt(vn(11, 14, 0), LocalTime.of(13, 0), LocalTime.of(14, 0), VIETNAM)).isEqualTo(vn(11, 14, 0));
    }

    @Test
    @DisplayName("U4 no quiet hours (both empty, or start equal to end) means send now (09 §4.6: the two times are optional)")
    void u4_noQuietHoursSendsNow() {
        OffsetDateTime now = vn(11, 23, 0);

        assertThat(QuietHoursCalculator.scheduleAt(now, null, null, VIETNAM)).isEqualTo(now);
        assertThat(QuietHoursCalculator.scheduleAt(now, LocalTime.of(22, 0), null, VIETNAM)).isEqualTo(now);
        assertThat(QuietHoursCalculator.scheduleAt(now, LocalTime.of(22, 0), LocalTime.of(22, 0), VIETNAM)).isEqualTo(now);
    }

    // ----------------------------------------------------------------------------------------------- channel policy

    @Test
    @DisplayName("U5 a passenger without a row is on; EMAIL off is dropped; IN_APP cannot be switched off; only EMAIL is configurable (Q10 (1), (3))")
    void u5_channelPolicy() {
        assertThat(NotificationChannelPolicy.isEnabled(NotificationChannel.EMAIL, Optional.empty())).isTrue();
        assertThat(NotificationChannelPolicy.isEnabled(NotificationChannel.EMAIL, Optional.of(true))).isTrue();
        assertThat(NotificationChannelPolicy.isEnabled(NotificationChannel.EMAIL, Optional.of(false))).isFalse();
        assertThat(NotificationChannelPolicy.isEnabled(NotificationChannel.IN_APP, Optional.of(false))).isTrue();
        assertThat(NotificationChannelPolicy.isConfigurable(NotificationChannel.EMAIL)).isTrue();
        assertThat(NotificationChannelPolicy.isConfigurable(NotificationChannel.IN_APP)).isFalse();
        assertThat(NotificationChannelPolicy.isConfigurable(NotificationChannel.PUSH)).isFalse();
    }

    // ----------------------------------------------------------------------------------------------- retry policy

    @Test
    @DisplayName("U6 after the 1st failure wait 1 minute, after the 2nd wait 5 minutes, after the 3rd it is FAILED (Q12: 3 attempts, delays 1m then 5m)")
    void u6_retryPolicy() {
        OffsetDateTime now = vn(11, 10, 0);
        List<Duration> delays = List.of(Duration.ofMinutes(1), Duration.ofMinutes(5));

        NextAttempt first = NotificationRetryPolicy.next(1, now, 3, delays);
        NextAttempt second = NotificationRetryPolicy.next(2, now, 3, delays);
        NextAttempt third = NotificationRetryPolicy.next(3, now, 3, delays);

        assertThat(first.failed()).isFalse();
        assertThat(first.nextAt()).isEqualTo(vn(11, 10, 1));
        assertThat(second.failed()).isFalse();
        assertThat(second.nextAt()).isEqualTo(vn(11, 10, 5));
        assertThat(third.failed()).isTrue();
        // the last delay is reused when the limit is higher than the list
        assertThat(NotificationRetryPolicy.next(3, now, 5, delays).nextAt()).isEqualTo(vn(11, 10, 5));
        assertThat(NotificationRetryPolicy.next(4, now, 3, delays).failed()).isTrue();
    }

    // ----------------------------------------------------------------------------------------------- approvers

    private static ApproverCandidate grant(UUID user, String role, String orgType, OffsetDateTime from, OffsetDateTime to) {
        return new ApproverCandidate(user, role, orgType, from, to);
    }

    @Test
    @DisplayName("U7 only the accounts with the policy role in an organization of the policy type are picked; not the maker, not who decided, not an expired grant (08 §4.12 ràng buộc 1, 2, 5; Q7)")
    void u7_approverEligibility() {
        UUID ok = UUID.randomUUID();
        UUID wrongRole = UUID.randomUUID();
        UUID wrongType = UUID.randomUUID();
        UUID maker = UUID.randomUUID();
        UUID decided = UUID.randomUUID();
        UUID expired = UUID.randomUUID();
        OffsetDateTime past = OffsetDateTime.parse("2020-01-01T00:00:00+07:00");
        List<ApproverCandidate> candidates = List.of(
                grant(ok, "CLEARING_APPROVER", "OPERATIONS_CENTER", past, null),
                grant(wrongRole, "REGULATOR_APPROVER", "OPERATIONS_CENTER", past, null),
                grant(wrongType, "CLEARING_APPROVER", "OPERATOR", past, null),
                grant(maker, "CLEARING_APPROVER", "OPERATIONS_CENTER", past, null),
                grant(decided, "CLEARING_APPROVER", "OPERATIONS_CENTER", past, null),
                grant(expired, "CLEARING_APPROVER", "OPERATIONS_CENTER", past, OffsetDateTime.parse("2021-01-01T00:00:00+07:00")));

        List<UUID> picked = ApproverEligibility.select(candidates, List.of(new ApprovalRequirement("CLEARING_APPROVER", "OPERATIONS_CENTER")),
                maker, Set.of(decided), Instant.parse("2026-11-12T03:00:00Z"));

        assertThat(picked).containsExactly(ok);
        // a policy line with no organization type accepts any organization
        assertThat(ApproverEligibility.select(candidates, List.of(new ApprovalRequirement("CLEARING_APPROVER", null)), maker, Set.of(decided),
                Instant.parse("2026-11-12T03:00:00Z"))).containsExactlyInAnyOrder(ok, wrongType);
    }

    @Test
    @DisplayName("U14 step 2 with two policy lines (regulator and finance): the regulator who signed is left out and the finance holder is kept (srs-08 UP-CLR-27, 28)")
    void u14_stepTwoWithTwoLines() {
        UUID regulatorSigned = UUID.randomUUID();
        UUID financeHolder = UUID.randomUUID();
        UUID maker = UUID.randomUUID();
        OffsetDateTime past = OffsetDateTime.parse("2020-01-01T00:00:00+07:00");
        List<ApproverCandidate> candidates = List.of(
                grant(regulatorSigned, "REGULATOR_APPROVER", "REGULATOR", past, null),
                grant(financeHolder, "FINANCE_APPROVER", "FINANCE", past, null));

        List<UUID> picked = ApproverEligibility.select(candidates,
                List.of(new ApprovalRequirement("REGULATOR_APPROVER", "REGULATOR"), new ApprovalRequirement("FINANCE_APPROVER", "FINANCE")),
                maker, Set.of(regulatorSigned), Instant.parse("2026-11-12T03:00:00Z"));

        assertThat(picked).containsExactly(financeHolder);
    }

    @Test
    @DisplayName("U15 a grant in force counts once; an expired or a future grant does not (01-iam-rbac UP-IAM-09)")
    void u15_effectiveGrantsOnly() {
        UUID valid = UUID.randomUUID();
        UUID expired = UUID.randomUUID();
        UUID future = UUID.randomUUID();
        OffsetDateTime now = OffsetDateTime.parse("2026-11-12T10:00:00+07:00");
        List<ApproverCandidate> candidates = List.of(
                grant(valid, "R", "T", now.minusDays(10), null),
                grant(valid, "R2", "T", now.minusDays(5), now.plusDays(5)),
                grant(expired, "R", "T", now.minusDays(10), now.minusDays(1)),
                grant(future, "R", "T", now.plusDays(1), null));

        assertThat(ApproverEligibility.selectEffective(candidates, now.toInstant())).containsExactly(valid);
    }

    // ----------------------------------------------------------------------------------------------- formats

    @Test
    @DisplayName("U11 a distance in metres is written in kilometres with one decimal and a comma, by integer arithmetic: 6400 gives 6,4 (CLAUDE.md: distance is integer metres)")
    void u11_kilometres() {
        assertThat(NotificationFormats.kilometres(6400)).isEqualTo("6,4");
        assertThat(NotificationFormats.kilometres(6050)).isEqualTo("6,0");
        assertThat(NotificationFormats.kilometres(999)).isEqualTo("0,9");
        assertThat(NotificationFormats.kilometres(0)).isEqualTo("0,0");
        assertThat(NotificationFormats.kilometres(12_999)).isEqualTo("12,9");
    }

    @Test
    @DisplayName("U12 an ID number shows only its last four digits behind stars; an unknown number is written 'không rõ' (Q29)")
    void u12_maskedId() {
        assertThat(NotificationFormats.maskedId("1234")).isEqualTo("****1234");
        assertThat(NotificationFormats.maskedId(" 1234 ")).isEqualTo("****1234");
        assertThat(NotificationFormats.maskedId(null)).isEqualTo("không rõ");
        assertThat(NotificationFormats.maskedId("  ")).isEqualTo("không rõ");
    }

    @Test
    @DisplayName("U13 a moment is written in Vietnam time as HH:mm dd/MM/yyyy, a period as start – end (11-system-audit DEFAULT_TZ)")
    void u13_dateTimeAndPeriod() {
        assertThat(NotificationFormats.dateTime(OffsetDateTime.parse("2026-11-11T07:05:00Z"))).isEqualTo("14:05 11/11/2026");
        assertThat(NotificationFormats.dateTime(OffsetDateTime.parse("2026-11-11T23:30:00-05:00"))).isEqualTo("11:30 12/11/2026");
        assertThat(NotificationFormats.date(LocalDate.of(2026, 11, 1))).isEqualTo("01/11/2026");
        assertThat(NotificationFormats.period(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30))).isEqualTo("01/11/2026 – 30/11/2026");
    }

    // ----------------------------------------------------------------------------------------------- mappers

    @Test
    @DisplayName("U9 the inbox response carries id, channel, title, body, payload, status and the two times, and has no field for the provider id or the error text (Q15; 09 §4.5)")
    void u9_notificationMapper() {
        NotificationMapper mapper = Mappers.getMapper(NotificationMapper.class);
        OffsetDateTime created = vn(11, 14, 5);
        Notification row = Notification.builder().notificationId(42L).channel(NotificationChannel.IN_APP).title("Nạp ví thành công: +100.000đ")
                .body("Ví của bạn vừa được nạp 100.000đ.").payload("{\"code\":\"WALLET_TOPUP\"}").status(NotificationStatus.SENT)
                .createdAt(created).providerMsgId("<msg-1@mail>").errorMessage("smtp down").build();

        NotificationResponse response = mapper.toResponse(row);

        assertThat(response.getNotificationId()).isEqualTo(42L);
        assertThat(response.getChannel()).isEqualTo(NotificationChannel.IN_APP);
        assertThat(response.getTitle()).isEqualTo("Nạp ví thành công: +100.000đ");
        assertThat(response.getBody()).isEqualTo("Ví của bạn vừa được nạp 100.000đ.");
        assertThat(response.getPayload()).isEqualTo("{\"code\":\"WALLET_TOPUP\"}");
        assertThat(response.getStatus()).isEqualTo(NotificationStatus.SENT);
        assertThat(response.getCreatedAt()).isEqualTo(created);
        assertThat(response.getReadAt()).isNull();
        assertThat(Arrays.stream(NotificationResponse.class.getDeclaredFields()).map(Field::getName))
                .doesNotContain("providerMsgId", "errorMessage");
    }

    @Test
    @DisplayName("U10 the setting response carries channel, enabled and the two quiet-hour times (09 §4.6)")
    void u10_preferenceMapper() {
        NotificationPreferenceMapper mapper = Mappers.getMapper(NotificationPreferenceMapper.class);
        NotificationPreference row = NotificationPreference.builder().passengerId(UUID.randomUUID()).channel(NotificationChannel.EMAIL)
                .enabled(false).quietHoursStart(LocalTime.of(22, 0)).quietHoursEnd(LocalTime.of(6, 0)).build();

        NotificationPreferenceResponse response = mapper.toResponse(row);

        assertThat(response.getChannel()).isEqualTo(NotificationChannel.EMAIL);
        assertThat(response.isEnabled()).isFalse();
        assertThat(response.getQuietHoursStart()).isEqualTo(LocalTime.of(22, 0));
        assertThat(response.getQuietHoursEnd()).isEqualTo(LocalTime.of(6, 0));
    }

    // ----------------------------------------------------------------------------------------------- dispatch (T13, T14, U8)

    private static final NotificationProperties PROPERTIES = new NotificationProperties(90, Duration.ofSeconds(10), 3,
            List.of(Duration.ofMinutes(1), Duration.ofMinutes(5)), Duration.ofSeconds(25), "unipass.notification", "Asia/Ho_Chi_Minh");
    // 12 November 2026, 10:00 in Vietnam
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-11-12T03:00:00Z"), ZoneOffset.UTC);

    private static Notification pendingEmail(UUID passengerId, short attempts) {
        return Notification.builder().notificationId(7L).channel(NotificationChannel.EMAIL).passengerId(passengerId)
                .title("Nạp ví thành công: +100.000đ").body("Ví của bạn vừa được nạp 100.000đ.").status(NotificationStatus.PENDING)
                .attemptCount(attempts).build();
    }

    @Test
    @DisplayName("T13 an EMAIL that fails three times: PENDING with ScheduledAt +1 minute and AttemptCount 1, then +5 minutes and 2, then FAILED with the error text (Q12)")
    void t13_failedEmailIsRetriedThenFailed() {
        NotificationRepository notifications = mock(NotificationRepository.class);
        PassengerRepository passengers = mock(PassengerRepository.class);
        UserAccountRepository accounts = mock(UserAccountRepository.class);
        EmailNotificationSender sender = mock(EmailNotificationSender.class);
        UUID passengerId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        Passenger passenger = Passenger.builder().passengerId(passengerId).userAccountId(accountId).build();
        UserAccount account = UserAccount.builder().userAccountId(accountId).loginIdentifier("hanh.khach@example.test").build();
        when(passengers.findById(passengerId)).thenReturn(Optional.of(passenger));
        when(accounts.findById(accountId)).thenReturn(Optional.of(account));
        when(sender.sendHtml(anyString(), anyString(), anyString(), anyString())).thenThrow(new IllegalStateException("smtp down"));
        NotificationDispatchServiceImpl service = new NotificationDispatchServiceImpl(notifications, passengers, accounts, sender,
                mock(vn.unipass.service.ConcessionRefundService.class), new vn.unipass.config.MailProperties("https://unipass.test"),
                mock(SystemLogService.class), PROPERTIES, CLOCK);
        Notification row = pendingEmail(passengerId, (short) 0);
        when(notifications.claimDueEmails(any(OffsetDateTime.class), anyInt())).thenReturn(List.of(row));

        service.dispatchDue();
        assertThat(row.getStatus()).isEqualTo(NotificationStatus.PENDING);
        assertThat(row.getAttemptCount()).isEqualTo((short) 1);
        assertThat(row.getScheduledAt()).isEqualTo(OffsetDateTime.ofInstant(CLOCK.instant(), ZoneOffset.UTC).plusMinutes(1));

        service.dispatchDue();
        assertThat(row.getStatus()).isEqualTo(NotificationStatus.PENDING);
        assertThat(row.getAttemptCount()).isEqualTo((short) 2);
        assertThat(row.getScheduledAt()).isEqualTo(OffsetDateTime.ofInstant(CLOCK.instant(), ZoneOffset.UTC).plusMinutes(5));

        service.dispatchDue();
        assertThat(row.getStatus()).isEqualTo(NotificationStatus.FAILED);
        assertThat(row.getAttemptCount()).isEqualTo((short) 3);
        assertThat(row.getErrorMessage()).isEqualTo("smtp down");
    }

    @Test
    @DisplayName("T14 an EMAIL that goes out: SENT, SentAt set, sent to the login email of the owner (Q8 A), the title and body as stored")
    void t14_emailGoesToTheLoginEmail() {
        NotificationRepository notifications = mock(NotificationRepository.class);
        PassengerRepository passengers = mock(PassengerRepository.class);
        UserAccountRepository accounts = mock(UserAccountRepository.class);
        EmailNotificationSender sender = mock(EmailNotificationSender.class);
        UUID passengerId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        when(passengers.findById(passengerId)).thenReturn(Optional.of(Passenger.builder().passengerId(passengerId).userAccountId(accountId).build()));
        when(accounts.findById(accountId)).thenReturn(Optional.of(UserAccount.builder().userAccountId(accountId)
                .loginIdentifier("hanh.khach@example.test").build()));
        when(sender.sendHtml(eq("hanh.khach@example.test"), eq("[UniPass] Nạp ví thành công: +100.000đ"),
                contains("Ví của bạn vừa được nạp 100.000đ."), contains("Ví của bạn vừa được nạp 100.000đ.")))
                .thenReturn("<id-1@mail>"); // UNI-98 Q8: subject [UniPass] <Title>; the Body words are unchanged in the HTML and the text
        NotificationDispatchServiceImpl service = new NotificationDispatchServiceImpl(notifications, passengers, accounts, sender,
                mock(vn.unipass.service.ConcessionRefundService.class), new vn.unipass.config.MailProperties("https://unipass.test"),
                mock(SystemLogService.class), PROPERTIES, CLOCK);
        Notification row = pendingEmail(passengerId, (short) 0);
        when(notifications.claimDueEmails(any(OffsetDateTime.class), anyInt())).thenReturn(List.of(row));

        int handled = service.dispatchDue();

        assertThat(handled).isEqualTo(1);
        assertThat(row.getStatus()).isEqualTo(NotificationStatus.SENT);
        assertThat(row.getSentAt()).isNotNull();
        assertThat(row.getProviderMsgId()).isEqualTo("<id-1@mail>");
        assertThat(row.getAttemptCount()).isEqualTo((short) 1);
        assertThat(row.getErrorMessage()).isNull();
    }

    @Test
    @DisplayName("T14 a recipient with no login email is not mailed: the attempt counts and the row is retried, then FAILED (Q8 A, Q12)")
    void t14_recipientWithoutEmail() {
        NotificationRepository notifications = mock(NotificationRepository.class);
        PassengerRepository passengers = mock(PassengerRepository.class);
        EmailNotificationSender sender = mock(EmailNotificationSender.class);
        UUID passengerId = UUID.randomUUID();
        when(passengers.findById(passengerId)).thenReturn(Optional.of(Passenger.builder().passengerId(passengerId).build()));
        NotificationDispatchServiceImpl service = new NotificationDispatchServiceImpl(notifications, passengers, mock(UserAccountRepository.class),
                sender, mock(vn.unipass.service.ConcessionRefundService.class), new vn.unipass.config.MailProperties("https://unipass.test"),
                mock(SystemLogService.class), PROPERTIES, CLOCK);
        Notification row = pendingEmail(passengerId, (short) 2);
        when(notifications.claimDueEmails(any(OffsetDateTime.class), anyInt())).thenReturn(List.of(row));

        service.dispatchDue();

        verify(sender, never()).sendHtml(anyString(), anyString(), anyString(), anyString());
        assertThat(row.getStatus()).isEqualTo(NotificationStatus.FAILED);
        assertThat(row.getErrorMessage()).isEqualTo("Người nhận không có địa chỉ email");
    }

    @Test
    @DisplayName("U8 the purge removes rows whose business date is before today minus 90 days: 12/11/2026 gives 14/08/2026 (11-system-audit NOTIFICATION_RETENTION_DAYS = 90)")
    void u8_retentionCutoff() {
        NotificationRepository notifications = mock(NotificationRepository.class);
        when(notifications.deleteOlderThan(any(LocalDate.class))).thenReturn(3);
        NotificationDispatchServiceImpl service = new NotificationDispatchServiceImpl(notifications, mock(PassengerRepository.class),
                mock(UserAccountRepository.class), mock(EmailNotificationSender.class), mock(vn.unipass.service.ConcessionRefundService.class),
                new vn.unipass.config.MailProperties("https://unipass.test"), mock(SystemLogService.class), PROPERTIES, CLOCK);

        int removed = service.purgeExpired();

        assertThat(removed).isEqualTo(3);
        verify(notifications).deleteOlderThan(LocalDate.of(2026, 8, 14));
    }
}
