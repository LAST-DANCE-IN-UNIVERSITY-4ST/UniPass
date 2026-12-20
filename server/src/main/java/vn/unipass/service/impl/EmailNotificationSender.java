package vn.unipass.service.impl;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import vn.unipass.config.AuthProperties;
import vn.unipass.mail.OutboundMailClient;

/**
 * Sends one notification as an HTML mail with a plain-text alternative through the configured transport.
 * Source: .vibe/UNI-81/SPECS.md B9, Q8 A; .vibe/UNI-98/SPECS.md B1, B7, Q1 A (every notification mail uses the shared frame);
 * docs/agent/orchestrator.md (spring-boot-starter-mail approved).
 */
@Slf4j
@Component
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class EmailNotificationSender {

    OutboundMailClient mailSender;
    AuthProperties authProperties;

    // Mails an HTML body with a plain-text alternative; returns the message id for ProviderMsgId. Source: UNI-90 SPECS 4b R8, UNI-98 B7.
    public String sendHtml(String destination, String subject, String html, String text) {
        String id = mailSender.send(authProperties.mailFrom(), destination, subject, html, text);
        log.info("[EmailNotificationSender.sendHtml] html notification mailed");
        return id;
    }
}
