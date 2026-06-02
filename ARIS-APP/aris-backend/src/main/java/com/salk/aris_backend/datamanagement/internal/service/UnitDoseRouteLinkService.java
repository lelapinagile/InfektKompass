package com.salk.aris_backend.datamanagement.internal.service;

import com.salk.aris_backend.datamanagement.internal.entity.antiinfectives.Route;
import com.salk.aris_backend.datamanagement.internal.entity.antiinfectives.UnitDoseRouteLink;
import com.salk.aris_backend.datamanagement.internal.entity.antiinfectives.UnitDose;
import com.salk.aris_backend.datamanagement.internal.repository.UnitDoseRouteLinkRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class UnitDoseRouteLinkService {

    private final UnitDoseRouteLinkRepository linkRepository;
    private final UnitDoseService unitDoseService;
    private final RouteService routeService;

    public UnitDoseRouteLinkService(UnitDoseRouteLinkRepository linkRepository,
                                    UnitDoseService unitDoseService,
                                    RouteService routeService) {
        this.linkRepository = linkRepository;
        this.unitDoseService = unitDoseService;
        this.routeService = routeService;
    }

    public UnitDoseRouteLink createLink(Long unitDoseId, Long routeId) {
        // Explicit check before creation
        if (linkRepository.existsByUnitDoseIdAndRouteId(unitDoseId, routeId)) {
            throw new IllegalArgumentException("Relationship already exists.");
        }

        UnitDose unitDose = unitDoseService.findById(unitDoseId);
        Route route = routeService.findById(routeId);

        UnitDoseRouteLink link = new UnitDoseRouteLink(unitDose, route);
        return linkRepository.save(link);
    }

    public void deleteLinkById(Long id) {
        if (!linkRepository.existsById(id)) {
            throw new EntityNotFoundException("Link not found");
        }
        linkRepository.deleteById(id);
    }

    /**
     * Retrieves a specific link by its primary key ID.
     */
    public UnitDoseRouteLink getLinkById(Long id) {
        return linkRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("UnitDoseRouteLink not found with id: " + id));
    }

    /**
     * Retrieves all links.
     */
    public List<UnitDoseRouteLink> getAllLinks() {
        return linkRepository.findAll();
    }

    /**
     * Checks if a link exists between a specific UnitDose and Route.
     */
    public boolean existsLink(Long unitDoseId, Long routeId) {
        return linkRepository.existsByUnitDoseIdAndRouteId(unitDoseId, routeId);
    }

    /**
     * Deletes a link by the pair of foreign keys (UnitDose ID and Route ID).
     * Useful when the client knows the relationship but not the specific link ID.
     */
    public void deleteLinkByPair(Long unitDoseId, Long routeId) {
        if (!existsLink(unitDoseId, routeId)) {
            throw new EntityNotFoundException("Link not found for UnitDose " + unitDoseId + " and Route " + routeId);
        }
        linkRepository.deleteByUnitDoseIdAndRouteId(unitDoseId, routeId);
    }
}

