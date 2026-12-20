package vn.unipass.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Properties;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import vn.unipass.config.AuthProperties;
import vn.unipass.dto.response.wallet.WalletBalanceResponse;
import vn.unipass.entity.Passenger;
import vn.unipass.entity.UserAccount;
import vn.unipass.mail.SmtpOutboundMailClient;
import vn.unipass.repository.PassengerRepository;
import vn.unipass.repository.UserAccountRepository;
import vn.unipass.service.CurrentUserService;

class TopUpReceiptMailerTest {

    private static final UUID USER_ID = UUID.fromString("3e41df31-b287-4a46-9035-e62928bc1aec");

    private static AuthProperties properties() {
        return new AuthProperties(
                Duration.ofMinutes(30), Duration.ofHours(8), Duration.ofDays(30), true,
                Duration.ofMinutes(3), 5, Duration.ofSeconds(60), Duration.ofMinutes(15), 5,
                5, Duration.ofMinutes(15), Duration.ofHours(24),
                List.of("http://localhost:3000"), "no-reply@unipass.test");
    }

    private static WalletBalanceResponse posted() {
        return WalletBalanceResponse.builder()
                .transitAccountId(UUID.fromString("7296b638-0142-4b7b-a6bb-5aa757808df6"))
                .balanceVnd(150_000L)
                .openHoldVnd(0L)
                .postedAmountVnd(50_000L)
                .ledgerEntryId(1042L)
                .updatedAt(OffsetDateTime.of(2026, 11, 7, 7, 5, 1, 0, ZoneOffset.UTC))
                .build();
    }

    private TopUpReceiptMailer mailer(JavaMailSender mailSender, UserAccountRepository accounts, PassengerRepository passengers) {
        CurrentUserService currentUser = mock(CurrentUserService.class);
        when(currentUser.currentUserId()).thenReturn(USER_ID);
        return new TopUpReceiptMailer(new SmtpOutboundMailClient(mailSender), properties(), currentUser, accounts, passengers);
    }

    @Test
    @DisplayName("one receipt goes to the login email, from MAIL_FROM, and a send failure does not escape")
    void sendsOnceAndKeepsAFailedSendInsideTheMailer() throws Exception {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        when(mailSender.createMimeMessage()).thenReturn(new MimeMessage(Session.getInstance(new Properties())));
        UserAccountRepository accounts = mock(UserAccountRepository.class);
        UserAccount account = new UserAccount();
        account.setLoginIdentifier("lan@wallet.test");
        when(accounts.findById(USER_ID)).thenReturn(Optional.of(account));
        PassengerRepository passengers = mock(PassengerRepository.class);
        Passenger passenger = new Passenger();
        passenger.setFullName("Nguyễn Thị Lan");
        when(passengers.findByUserAccountId(USER_ID)).thenReturn(Optional.of(passenger));

        TopUpReceiptMailer.ReceiptDelivery sent = mailer(mailSender, accounts, passengers).deliver(posted());

        assertThat(sent.sent()).isTrue();
        assertThat(sent.email()).isEqualTo("lan@wallet.test");
        assertThat(sent.payerName()).isEqualTo("Nguyễn Thị Lan");
        ArgumentCaptor<MimeMessage> message = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mailSender).send(message.capture());
        assertThat(message.getValue().getAllRecipients()).extracting(Object::toString).containsExactly("lan@wallet.test");
        assertThat(message.getValue().getFrom()).extracting(Object::toString).containsExactly("no-reply@unipass.test");
        assertThat(message.getValue().getSubject()).isEqualTo("[UniPass] Biên lai nạp tiền thành công");

        doThrow(new MailSendException("down")).when(mailSender).send(any(MimeMessage.class));
        TopUpReceiptMailer.ReceiptDelivery failed = mailer(mailSender, accounts, passengers).deliver(posted());
        assertThat(failed.sent()).isFalse();
        assertThat(failed.email()).isEqualTo("lan@wallet.test");
    }

    @Test
    @DisplayName("no posted amount means no mail")
    void skipsMailWhenThePostedAmountIsMissing() {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        UserAccountRepository accounts = mock(UserAccountRepository.class);
        UserAccount account = new UserAccount();
        account.setLoginIdentifier("lan@wallet.test");
        when(accounts.findById(USER_ID)).thenReturn(Optional.of(account));
        PassengerRepository passengers = mock(PassengerRepository.class);
        when(passengers.findByUserAccountId(USER_ID)).thenReturn(Optional.empty());
        WalletBalanceResponse balanceOnly = posted();
        balanceOnly.setPostedAmountVnd(null);

        TopUpReceiptMailer.ReceiptDelivery delivery = mailer(mailSender, accounts, passengers).deliver(balanceOnly);

        assertThat(delivery.sent()).isFalse();
        verify(mailSender, never()).send(any(MimeMessage.class));
    }
}
