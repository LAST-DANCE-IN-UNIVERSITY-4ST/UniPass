package vn.unipass.clearing.adapter.mail;

import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import vn.unipass.clearing.application.port.OtpSender;
import vn.unipass.clearing.domain.model.FactorType;

/** The OtpSender the use cases get: SMS_OTP goes to the SMS adapter, every other factor to the email adapter. Source: SPECS Q-A33, srs-01 UP-IAM-16. */
@Component
@Primary
public class RoutingOtpSender implements OtpSender {

    private final MailOtpSender email;
    private final MailSmsOtpSender sms;

    /** Wires the two channel adapters. Source: Q-A33. */
    public RoutingOtpSender(MailOtpSender email, MailSmsOtpSender sms) {
        this.email = email;
        this.sms = sms;
    }

    /** Picks the channel by factor type. Source: Q-A33. */
    @Override
    public void send(OtpMessage message) {
        if (message.factorType() == FactorType.SMS_OTP) {
            sms.send(message);
        } else {
            email.send(message);
        }
    }
}
