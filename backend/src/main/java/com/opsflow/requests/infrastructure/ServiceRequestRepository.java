package com.opsflow.requests.infrastructure;

import com.opsflow.requests.domain.ServiceRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;
import java.util.UUID;

public interface ServiceRequestRepository extends JpaRepository<ServiceRequest, UUID>,
        JpaSpecificationExecutor<ServiceRequest> {

    Optional<ServiceRequest> findByRequestKey(String requestKey);
}
