package com.opsflow.notifications.api;

import com.opsflow.common.api.PagedResponse;
import com.opsflow.common.security.UserPrincipal;
import com.opsflow.notifications.application.NotificationService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping("/notifications")
    public PagedResponse<NotificationResponse> listMine(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal UserPrincipal actor
    ) {
        return notificationService.listMine(page, size, actor);
    }

    @PostMapping("/notifications/{id}/read")
    public NotificationResponse markRead(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal actor
    ) {
        return notificationService.markRead(id, actor);
    }

    @PostMapping("/notifications/read-all")
    public Map<String, Integer> markAllRead(@AuthenticationPrincipal UserPrincipal actor) {
        int updated = notificationService.markAllRead(actor);
        return Map.of("markedRead", updated);
    }

    @GetMapping("/outbox/failed")
    @PreAuthorize("hasRole('ADMIN')")
    public PagedResponse<OutboxEventResponse> listFailedOutbox(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return notificationService.listFailedOutbox(page, size);
    }
}
