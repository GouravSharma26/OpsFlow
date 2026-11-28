package com.opsflow.notifications.application;

import com.opsflow.common.api.ApiException;
import com.opsflow.common.api.PagedResponse;
import com.opsflow.common.security.UserPrincipal;
import com.opsflow.notifications.api.NotificationResponse;
import com.opsflow.notifications.api.OutboxEventResponse;
import com.opsflow.notifications.domain.Notification;
import com.opsflow.notifications.domain.OutboxStatus;
import com.opsflow.notifications.infrastructure.NotificationRepository;
import com.opsflow.notifications.infrastructure.OutboxEventRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final OutboxEventRepository outboxEventRepository;
    private final Clock clock;

    public NotificationService(
            NotificationRepository notificationRepository,
            OutboxEventRepository outboxEventRepository,
            Clock clock
    ) {
        this.notificationRepository = notificationRepository;
        this.outboxEventRepository = outboxEventRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PagedResponse<NotificationResponse> listMine(int page, int size, UserPrincipal actor) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        return PagedResponse.from(
                notificationRepository.findAllByRecipientIdOrderByCreatedAtDesc(
                        actor.id(), PageRequest.of(safePage, safeSize))
                        .map(NotificationResponse::from)
        );
    }

    @Transactional
    public NotificationResponse markRead(UUID id, UserPrincipal actor) {
        Notification notification = notificationRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Not Found",
                        "Notification not found.", "NOTIFICATION_NOT_FOUND"));
        if (!notification.getRecipientId().equals(actor.id())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Forbidden",
                    "You can only mark your own notifications as read.", "FORBIDDEN");
        }
        notification.markRead(clock.instant());
        return NotificationResponse.from(notificationRepository.saveAndFlush(notification));
    }

    @Transactional
    public int markAllRead(UserPrincipal actor) {
        return notificationRepository.markAllReadForRecipient(actor.id(), clock.instant());
    }

    @Transactional(readOnly = true)
    public PagedResponse<OutboxEventResponse> listFailedOutbox(int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        return PagedResponse.from(
                outboxEventRepository.findAllByStatusOrderByCreatedAtDesc(
                        OutboxStatus.FAILED, PageRequest.of(safePage, safeSize))
                        .map(OutboxEventResponse::from)
        );
    }

    @Transactional
    public void createIdempotentNotification(
            UUID recipientId,
            String type,
            String title,
            String body,
            String resourceType,
            UUID resourceId,
            Instant now
    ) {
        if (resourceId != null
                && notificationRepository.existsByRecipientIdAndTypeAndResourceId(recipientId, type, resourceId)) {
            return;
        }
        notificationRepository.save(new Notification(
                UUID.randomUUID(),
                recipientId,
                type,
                title,
                body,
                resourceType,
                resourceId,
                now
        ));
    }
}
