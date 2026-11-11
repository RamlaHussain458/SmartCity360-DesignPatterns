package com.urbantech.smartcity360.flyweight.persistence;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface StreetLightRepository extends JpaRepository<StreetLightEntity, Long> {

    @Query("select l from StreetLightEntity l where (:model is null or l.model = :model) "
            + "and (:powered is null or l.powered = :powered)")
    Page<StreetLightEntity> search(@Param("model") String model, @Param("powered") Boolean powered, Pageable pageable);

    long countByPowered(boolean powered);

    @Query("select l.model, count(l) from StreetLightEntity l group by l.model")
    List<Object[]> countByModel();

    @Modifying(clearAutomatically = true)
    @Query("update StreetLightEntity l set l.powered = :powered")
    int setAllPowered(@Param("powered") boolean powered);
}
