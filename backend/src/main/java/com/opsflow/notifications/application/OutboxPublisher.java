package com.opsflow.notifications.application;

import com.opsflow.notifications.domain.OutboxEvent;
import com.opsflow.notifications.domain.OutboxStatus;
import com.opsflow.notifications.infrastructure.OutboxEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
public class OutboxPublisher {

    private static final Logger log = LoggerFactory.getLogger(OutboxPublisher.class);
    private static final int MAX_ATTEMPTS = 5;

    private final OutboxEventRepository outboxEventRepository;
    private final NotificationService notificationService;
    private final EmailSender emailSender;
    private final TransactionTemplate transactionTemplate;
    private final TransactionTemplate requiresNewTemplate;
    private final Clock clock;

    public OutboxPublisher(
            OutboxEventRepository outboxEventRepository,
            NotificationService notificationService,
            EmailSender emailSender,
            PlatformTransactionManager transactionManager,
            Clock clock
    ) {
        this.outboxEventRepository = outboxEventRepository;
        this.notificationService = notificationService;
        this.emailSender = emailSender;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
        this.requiresNewTemplate = new TransactionTemplate(transactionManager);
        this.requiresNewTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.clock = clock;
    }

    @Scheduled(fixedDelayString = "${app.outbox.poll-interval-ms:10000}")
    public int publishPending() {
        Instant now = clock.instant();
        List<OutboxEvent> batch = outboxEventRepository
                .findAllByStatusAndAvailableAtLessThanEqualOrderByCreatedAtAsc(
                        OutboxStatus.PENDING, now, PageRequest.of(0, 50));

        int deliveredCount = 0;
        for (OutboxEvent event : batch) {
            Boolean delivered = transactionTemplate.execute(status -> processSingleEvent(event.getId()));
            if (Boolean.TRUE.equals(delivered)) {
                deliveredCount++;
            }
        }
        return deliveredCount;
    }

    private boolean processSingleEvent(UUID eventId) {
        OutboxEvent event = outboxEventRepository.findById(eventId).orElse(null);
        if (event == null || event.getStatus() != OutboxStatus.PENDING) {
            return false;
        }
        Instant now = clock.instant();
        event.markProcessing();
        outboxEventRepository.saveAndFlush(event);

        try {
            requiresNewTemplate.executeWithoutResult(status -> deliverEvent(event, now));
            event.markDelivered(now);
            outboxEventRepository.saveAndFlush(event);
            return true;
        } catch (RuntimeException ex) {
            String errorCode = ex.getClass().getSimpleName();
            Duration backoff = Duration.ofSeconds((long) Math.pow(2, event.getAttemptCount()) * 30L);
            event.recordFailure(errorCode, now.plus(backoff), now, MAX_ATTEMPTS);
            outboxEventRepository.saveAndFlush(event);
            log.warn("Outbox delivery failed for eventId={} type={} attempt={} errorCode={}",
                    event.getId(), event.getEventType(), event.getAttemptCount(), errorCode);
            return false;
        }
    }

    private void deliverEvent(OutboxEvent event, Instant now) {
        Map<String, Object> payload = event.getPayload();
        String requesterRaw = payload.get("requesterId") instanceof String s ? s : null;
        String requestKey = payload.get("requestKey") instanceof String s ? s : "Request";
        if (requesterRaw == null || requesterRaw.isBlank()) {
            return;
        }
        UUID recipientId = UUID.fromString(requesterRaw);

        String title;
        String body;
        if ("APPROVAL_DECIDED".equals(event.getEventType())) {
            String decision = String.valueOf(payload.getOrDefault("decision", "UPDATED"));
            title = requestKey + " approval " + decision.toLowerCase();
            body = "Approval stage for " + requestKey + " was " + decision + ".";
        } else if ("SLA_ESCALATED".equals(event.getEventType())) {
            title = requestKey + " SLA escalated";
            body = "Request " + requestKey + " has exceeded its SLA resolution deadline.";
        } else {
            title = requestKey + " update";
            body = "Event " + event.getEventType() + " occurred for " + requestKey + ".";
        }

        notificationService.createIdempotentNotification(
                recipientId,
                event.getEventType(),
                title,
                body,
                event.getAggregateType(),
                event.getAggregateId(),
                now
        );
        emailSender.send(recipientId, title, body);
    }
}
