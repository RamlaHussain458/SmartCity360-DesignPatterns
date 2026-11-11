package com.urbantech.smartcity360.composite.persistence;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ZoneRepository extends JpaRepository<ZoneEntity, Long> {

    List<ZoneEntity> findAllByOrderByIdAsc();
}
