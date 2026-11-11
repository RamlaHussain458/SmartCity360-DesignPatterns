package com.urbantech.smartcity360.chain.persistence;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HandlerConfigRepository extends JpaRepository<HandlerConfigEntity, Long> {

    List<HandlerConfigEntity> findAllByOrderBySortOrderAsc();
}
