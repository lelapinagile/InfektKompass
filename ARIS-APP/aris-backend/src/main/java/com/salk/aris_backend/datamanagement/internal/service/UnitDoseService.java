package com.salk.aris_backend.datamanagement.internal.service;

import com.salk.aris_backend.common.PaginationUtils;
import com.salk.aris_backend.datamanagement.internal.dto.CreateRequest.UnitDoseCreateRequest;
import com.salk.aris_backend.datamanagement.api.request.UnitDosesPageRequest;
import com.salk.aris_backend.datamanagement.api.response.UnitDoseResponse;
import com.salk.aris_backend.datamanagement.internal.entity.*;
import com.salk.aris_backend.datamanagement.internal.entity.antiinfectives.*;
import com.salk.aris_backend.datamanagement.internal.mapper.UnitDoseMapper;
import com.salk.aris_backend.datamanagement.internal.repository.UnitDoseRepository;
import com.salk.aris_backend.datamanagement.internal.specification.UnitDosesSpecification;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@Transactional
public class UnitDoseService {

    private final UnitDoseRepository unitDoseRepository;
    private final AntiInfectiveService antiInfectiveService;
    private final RouteService routeService;
    private final CategoryRestrictorService categoryRestrictorService;
    private final UnitDoseMapper mapper;

    public UnitDoseService(
            UnitDoseRepository unitDoseRepository,
            @Lazy AntiInfectiveService antiInfectiveService,
            RouteService routeService,
            CategoryRestrictorService categoryRestrictorService,
            UnitDoseMapper mapper
    ) {
        this.unitDoseRepository = unitDoseRepository;
        this.antiInfectiveService = antiInfectiveService;
        this.routeService = routeService;
        this.categoryRestrictorService = categoryRestrictorService;
        this.mapper = mapper;
    }

    public UnitDoseResponse create(UnitDoseCreateRequest request) {
        UnitDose dose = convertDTO(request);
        return mapper.toResponse(unitDoseRepository.save(dose));
    }

    public UnitDose createNoMap(UnitDoseCreateRequest request) {
        UnitDose dose = convertDTO(request);
        return unitDoseRepository.save(dose);
    }

    public UnitDose convertDTO(UnitDoseCreateRequest request){
        UnitDose dose = new UnitDose();
        dose.setName(request.getName());
        dose.setAdultDose(request.getAdultDose());
        dose.setHighDose(request.getHighDose());
        dose.setComment(request.getComment());

        AntiInfective ai = antiInfectiveService.findById(request.getAntiInfectivesId());
        dose.setAntiInfective(ai);

        if (request.getCategoryRestrictorId() != null) {
            CategoryRestrictor cr = categoryRestrictorService.findById(request.getCategoryRestrictorId());
            dose.setCategoryRestrictor(cr);
        }

        if (request.getRouteIds() != null) {
            for (Long routeId : request.getRouteIds()) {
                Route route = routeService.findById(routeId);
                dose.addRoute(route);
            }
        }

        return dose;
    }

    public UnitDoseResponse getById(Long id) {
        return mapper.toResponse(unitDoseRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("UnitDose not found with id: " + id)));
    }

    public Page<UnitDose> createPage(UnitDosesPageRequest request) {
        Pageable pageable = PaginationUtils.createPageable(request, "name");
        List<Specification<UnitDose>> specs = new ArrayList<>(7);

        if (isNotBlank(request.getName())) specs.add(UnitDosesSpecification.hasName(request.getName()));
        if (isNotBlank(request.getAdultDose())) specs.add(UnitDosesSpecification.hasAdultDose(request.getAdultDose()));
        if (isNotBlank(request.getHighDose())) specs.add(UnitDosesSpecification.hasHighDose(request.getHighDose()));
        if (isNotBlank(request.getComment())) specs.add(UnitDosesSpecification.hasComment(request.getComment()));
        if (isNotBlank(request.getRoute())) specs.add(UnitDosesSpecification.hasRoute(request.getRoute()));
        if ((request.getCategoryRestrictorId() != null)) specs.add(UnitDosesSpecification.hasCategoryRestrictorId(request.getCategoryRestrictorId()));
        if (isNotBlank(request.getActiveIngredient())) specs.add(UnitDosesSpecification.hasActiveIngredient(request.getActiveIngredient()));
        if (request.getAntiInfectiveId() != null) specs.add(UnitDosesSpecification.hasAntiInfectiveId(request.getAntiInfectiveId()));

        Specification<UnitDose> spec = PaginationUtils.combineSpecifications(specs, request);
        return unitDoseRepository.findAll(spec, pageable);
    }

    public List<UnitDoseResponse> getPagedList(UnitDosesPageRequest request) {
        return createPage(request).getContent().stream().map(mapper::toResponse).toList();
    }

    public Page<UnitDoseResponse> getPage(UnitDosesPageRequest request) {
        return createPage(request).map(mapper::toResponse);
    }

    public int getPageCount(UnitDosesPageRequest request) {
        return createPage(request).getTotalPages();
    }

    private boolean isNotBlank(String str) {
        return str != null && !str.isBlank();
    }

    public UnitDoseResponse update(Long id, UnitDoseCreateRequest request) {
        UnitDose existing = findById(id);

        existing.setName(request.getName());
        existing.setAdultDose(request.getAdultDose());
        existing.setHighDose(request.getHighDose());
        existing.setComment(request.getComment());

        if (!existing.getAntiInfective().getId().equals(request.getAntiInfectivesId())) {
            AntiInfective ai = antiInfectiveService.findById(request.getAntiInfectivesId());
            existing.setAntiInfective(ai);
        }

        // Update Category Restrictor
        if (request.getCategoryRestrictorId() != null) {
            CategoryRestrictor cr = categoryRestrictorService.findById(request.getCategoryRestrictorId());
            existing.setCategoryRestrictor(cr);
        } else {
            existing.setCategoryRestrictor(null);
        }

        existing.getRouteLinks().clear();
        if (request.getRouteIds() != null) {
            for (Long routeId : request.getRouteIds()) {
                Route route = routeService.findById(routeId);
                existing.addRoute(route);
            }
        }

        return mapper.toResponse(unitDoseRepository.save(existing));
    }

    public void delete(Long id) {
        if (!unitDoseRepository.existsById(id)) {
            throw new EntityNotFoundException("UnitDose not found with id: " + id);
        }
        unitDoseRepository.deleteById(id);
    }

    public UnitDose findById(Long id){
        return unitDoseRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Unit Dose not found!"));
    }
}




