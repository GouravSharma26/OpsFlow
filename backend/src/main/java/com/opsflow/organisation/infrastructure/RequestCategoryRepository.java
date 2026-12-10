package com.opsflow.organisation.infrastructure;

import com.opsflow.organisation.domain.RequestCategory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RequestCategoryRepository extends JpaRepository<RequestCategory, UUID> {

    Optional<RequestCategory> findByCode(String code);

    List<RequestCategory> findAllByActiveTrueOrderByNameAsc();

    List<RequestCategory> findAllByOrderByNameAsc();
}
