package vn.unipass.security;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.MailPreparationException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;
import vn.unipass.config.AuthProperties;
import vn.unipass.dto.response.wallet.WalletBalanceResponse;
import vn.unipass.repository.PassengerRepository;
import vn.unipass.repository.UserAccountRepository;
import vn.unipass.security.TopUpReceiptTemplate.ReceiptMail;
import vn.unipass.service.CurrentUserService;
import vn.unipass.util.MailDemoSink;

/**
 * Mails the top-up receipt after the money is already stored. A mail failure does not undo the top-up.
 * The caller skips this on an idempotent replay so the same key does not send a second mail.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TopUpReceiptMailer {

    public record ReceiptDelivery(String payerName, String email, boolean sent) {}

    private final JavaMailSender mailSender;
    private final AuthProperties authProperties;
    private final CurrentUserService currentUserService;
    private final UserAccountRepository userAccountRepository;
    private final PassengerRepository passengerRepository;
    private final MailDemoSink mailDemoSink;
    private final TopUpReceiptTemplate template = TopUpReceiptTemplate.fromClasspath();

    public ReceiptDelivery deliver(WalletBalanceResponse posted) {
        String payer = null;
        String email = null;
        try {
            UUID userId = currentUserService.currentUserId();
            email = userAccountRepository.findById(userId)
                    .map(account -> account.getLoginIdentifier())
                    .filter(value -> value != null && !value.isBlank())
                    .orElse(null);
            payer = passengerRepository.findByUserAccountId(userId)
                    .map(passenger -> passenger.getFullName())
                    .filter(value -> value != null && !value.isBlank())
                    .orElse(null);
            if (email == null || posted.getPostedAmountVnd() == null) {
                return new ReceiptDelivery(payer, email, false);
            }
            String code = posted.getLedgerEntryId() == null ? null : posted.getLedgerEntryId().toString();
            String account = posted.getTransitAccountId() == null ? null : posted.getTransitAccountId().toString();
            ReceiptMail mail = template.render(payer, posted.getPostedAmountVnd(), posted.getBalanceVnd(),
                    posted.getOpenHoldVnd(), code, posted.getUpdatedAt(), account);
            send(email, mail);
            log.info("[TopUpReceiptMailer.deliver] Top-up receipt mailed");
            return new ReceiptDelivery(payer, email, true);
        } catch (RuntimeException ex) {
            log.warn("[TopUpReceiptMailer.deliver] Receipt mail was not sent: {}", ex.getClass().getSimpleName());
            return new ReceiptDelivery(payer, email, false);
        }
    }

    private void send(String email, ReceiptMail mail) {
        String sinkNote = mailDemoSink.bodySuffix(email);
        MimeMessage message = mailSender.createMimeMessage();
        try {
            MimeMessageHelper helper = new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
            helper.setFrom(authProperties.mailFrom());
            helper.setTo(mailDemoSink.deliverTo(email));
            helper.setSubject(mailDemoSink.subjectPrefix(email) + mail.subject());
            helper.setText(mail.text() + sinkNote, mail.html() + sinkNote);
        } catch (MessagingException e) {
            throw new MailPreparationException("Cannot build the top-up receipt mail", e);
        }
        mailSender.send(message);
    }
}
