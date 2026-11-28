package com.opsflow.notifications.application;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Local/mock email adapter that logs sanitized delivery metadata without external dependencies.
 */
@Component
public class LoggingEmailSender implements EmailSender {

    private static final Logger log = LoggerFactory.getLogger(LoggingEmailSender.class);

    @Override
    public void send(UUID recipientId, String subject, String body) {
        log.info("Mock email dispatched to recipient={} subject={}", recipientId, subject);
    }
}
