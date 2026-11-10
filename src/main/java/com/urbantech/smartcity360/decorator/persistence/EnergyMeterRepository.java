package com.urbantech.smartcity360.decorator.persistence;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EnergyMeterRepository extends JpaRepository<EnergyMeter, Long> {

    List<EnergyMeter> findAllByOrderByCodeAsc();

    boolean existsByCodeIgnoreCase(String code);

    long countByStatus(MeterStatus status);
}
