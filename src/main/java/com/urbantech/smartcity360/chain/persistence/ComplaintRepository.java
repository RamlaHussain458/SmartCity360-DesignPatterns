package com.urbantech.smartcity360.chain.persistence;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

import com.urbantech.smartcity360.chain.pattern.ComplaintStatus;

public interface ComplaintRepository extends JpaRepository<ComplaintEntity, Long> {

    List<ComplaintEntity> findTop50ByOrderByIdDesc();

    long countByStatus(ComplaintStatus status);
}
