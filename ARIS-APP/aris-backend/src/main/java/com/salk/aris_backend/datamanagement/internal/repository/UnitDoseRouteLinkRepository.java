package com.salk.aris_backend.datamanagement.internal.repository;

import com.salk.aris_backend.datamanagement.internal.entity.antiinfectives.UnitDoseRouteLink;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UnitDoseRouteLinkRepository extends JpaRepository<UnitDoseRouteLink, Long> {

    // Check existence by the foreign keys
    boolean existsByUnitDoseIdAndRouteId(Long unitDosesId, Long routeId);

    // Delete by the foreign keys
    void deleteByUnitDoseIdAndRouteId(Long unitDosesId, Long routeId);
}

