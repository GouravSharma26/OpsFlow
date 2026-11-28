package com.opsflow.notifications.application;

import java.util.UUID;

public interface EmailSender {

    void send(UUID recipientId, String subject, String body);
}
