package com.urbantech.smartcity360.interpreter.persistence;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PolicyRepository extends JpaRepository<PolicyEntity, Long> {

    List<PolicyEntity> findAllByOrderByIdAsc();

    Optional<PolicyEntity> findByNameIgnoreCase(String name);
}
