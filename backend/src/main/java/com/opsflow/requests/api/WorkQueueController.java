package com.opsflow.requests.api;

import com.opsflow.common.api.PagedResponse;
import com.opsflow.common.security.UserPrincipal;
import com.opsflow.requests.application.ServiceRequestService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/work-queue")
public class WorkQueueController {

    private final ServiceRequestService requestService;

    public WorkQueueController(ServiceRequestService requestService) {
        this.requestService = requestService;
    }

    @GetMapping("/mine")
    @PreAuthorize("hasAnyRole('AGENT', 'MANAGER', 'ADMIN')")
    public PagedResponse<ServiceRequestResponse> myQueue(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt,desc") String sort,
            @AuthenticationPrincipal UserPrincipal actor
    ) {
        return requestService.listMyWorkQueue(page, size, sort, actor);
    }

    @GetMapping("/department")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    public PagedResponse<ServiceRequestResponse> departmentQueue(
            @RequestParam(required = false) UUID departmentId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt,desc") String sort,
            @AuthenticationPrincipal UserPrincipal actor
    ) {
        return requestService.listDepartmentWorkQueue(departmentId, page, size, sort, actor);
    }
}
