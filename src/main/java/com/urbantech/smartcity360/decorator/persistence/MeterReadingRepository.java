package com.urbantech.smartcity360.decorator.persistence;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MeterReadingRepository extends JpaRepository<MeterReading, Long> {

    List<MeterReading> findTop20ByMeterIdOrderByIdDesc(Long meterId);

    Optional<MeterReading> findFirstByMeterIdOrderByIdDesc(Long meterId);

    long countByMeterId(Long meterId);
}
