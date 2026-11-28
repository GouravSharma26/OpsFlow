package com.opsflow.requests.infrastructure;

import com.opsflow.common.security.UserPrincipal;
import com.opsflow.identity.domain.UserRole;
import com.opsflow.requests.domain.RequestPriority;
import com.opsflow.requests.domain.RequestStatus;
import com.opsflow.requests.domain.ServiceRequest;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public final class ServiceRequestSpecifications {

    private ServiceRequestSpecifications() {
    }

    public static Specification<ServiceRequest> scopedToActor(UserPrincipal actor) {
        return (root, query, cb) -> {
            if (actor.role() == UserRole.ADMIN) {
                return cb.conjunction();
            }
            if (actor.role() == UserRole.REQUESTER) {
                return cb.equal(root.get("requesterId"), actor.id());
            }

            Predicate ownRequest = cb.equal(root.get("requesterId"), actor.id());
            Predicate notDraft = cb.notEqual(root.get("status"), RequestStatus.DRAFT);

            if (actor.role() == UserRole.AGENT) {
                Predicate assignedToMe = cb.and(cb.equal(root.get("assigneeId"), actor.id()), notDraft);
                if (actor.departmentId() != null) {
                    Predicate sameDept = cb.and(cb.equal(root.get("departmentId"), actor.departmentId()), notDraft);
                    return cb.or(ownRequest, assignedToMe, sameDept);
                }
                return cb.or(ownRequest, assignedToMe);
            }

            // MANAGER
            if (actor.departmentId() != null) {
                Predicate sameDept = cb.and(cb.equal(root.get("departmentId"), actor.departmentId()), notDraft);
                return cb.or(ownRequest, sameDept);
            }
            return ownRequest;
        };
    }

    public static Specification<ServiceRequest> withFilters(
            RequestStatus status,
            RequestPriority priority,
            UUID categoryId,
            UUID assigneeId,
            UUID departmentId,
            String search
    ) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (priority != null) {
                predicates.add(cb.equal(root.get("priority"), priority));
            }
            if (categoryId != null) {
                predicates.add(cb.equal(root.get("categoryId"), categoryId));
            }
            if (assigneeId != null) {
                predicates.add(cb.equal(root.get("assigneeId"), assigneeId));
            }
            if (departmentId != null) {
                predicates.add(cb.equal(root.get("departmentId"), departmentId));
            }
            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")), pattern),
                        cb.like(cb.lower(root.get("requestKey")), pattern)
                ));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}
