package com.salk.aris_backend.datamanagement.internal.service;

import com.salk.aris_backend.common.PaginationUtils;
import com.salk.aris_backend.datamanagement.internal.dto.CreateRequest.AntiInfectiveFullCreateRequest;
import com.salk.aris_backend.datamanagement.api.request.AntiInfectivesPageRequest;
import com.salk.aris_backend.datamanagement.internal.dto.CreateRequest.UnitDoseCreateRequest;
import com.salk.aris_backend.datamanagement.api.response.AntiInfectiveResponse;
import com.salk.aris_backend.datamanagement.internal.entity.*;
import com.salk.aris_backend.datamanagement.internal.entity.antiinfectives.*;
import com.salk.aris_backend.datamanagement.internal.mapper.AntiInfectiveMapper;
import com.salk.aris_backend.datamanagement.internal.repository.AntiInfectiveRepository;
import com.salk.aris_backend.datamanagement.internal.specification.AntiInfectivesSpecification;
import jakarta.persistence.EntityNotFoundException;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional
public class AntiInfectiveService {

    private final AntiInfectiveRepository repository;
    private final UnitDoseService unitDoseService;
    private final CategoryRestrictorService categoryRestrictorService;
    private final AntiInfectiveMapper mapper;

    public AntiInfectiveService(AntiInfectiveRepository repository,
                                UnitDoseService unitDoseService,
                                CategoryRestrictorService categoryRestrictorService,
                                AntiInfectiveMapper mapper) {
        this.repository = repository;
        this.unitDoseService = unitDoseService;
        this.categoryRestrictorService = categoryRestrictorService;
        this.mapper = mapper;
    }

    public AntiInfectiveResponse create(AntiInfective antiInfective) {
        if (antiInfective.getUnitDoses() != null) {
            antiInfective.getUnitDoses().clear();
        }
        return mapper.toResponse(repository.save(antiInfective));
    }

    public AntiInfectiveResponse createFull(AntiInfectiveFullCreateRequest request) {
        AntiInfective ai = new AntiInfective();
        ai.setActiveIngredient(request.getActiveIngredient());

        AntiInfective savedParent = repository.save(ai);

        if (request.getUnitDoses() != null) {
            for (UnitDoseCreateRequest doseDto : request.getUnitDoses()) {
                doseDto.setAntiInfectivesId(savedParent.getId());
                UnitDose createdDose = unitDoseService.createNoMap(doseDto);
                savedParent.getUnitDoses().add(createdDose);
            }
        }
        return mapper.toResponse(savedParent);
    }

    public AntiInfectiveResponse getById(Long id) {
        return mapper.toResponse(repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("AntiInfective not found with id: " + id)));
    }

    public AntiInfectiveResponse updateAntiInfectives(Long id, AntiInfective updated) {
        return mapper.toResponse(repository.findById(id).map(existing -> {
            existing.setActiveIngredient(updated.getActiveIngredient());
            return repository.save(existing);
        }).orElseThrow(() -> new EntityNotFoundException("AntiInfective not found with id: " + id)));
    }

    @Transactional
    public AntiInfectiveResponse updateFull(Long id, AntiInfectiveFullCreateRequest request) {
        AntiInfective existing = repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Not found"));

        existing.setActiveIngredient(request.getActiveIngredient());

        Map<Long, UnitDose> existingDoseMap = existing.getUnitDoses().stream()
                .collect(Collectors.toMap(UnitDose::getId, d -> d));

        Set<UnitDose> updatedDoses = new HashSet<>();

        if (request.getUnitDoses() != null) {
            for (UnitDoseCreateRequest doseReq : request.getUnitDoses()) {
                UnitDose doseEntity;

                if (doseReq.getId() != null && existingDoseMap.containsKey(doseReq.getId())) {
                    doseEntity = existingDoseMap.get(doseReq.getId());
                } else {
                    doseEntity = new UnitDose();
                    doseEntity.setAntiInfective(existing);
                }

                doseEntity.setName(doseReq.getName());
                doseEntity.setAdultDose(doseReq.getAdultDose());
                doseEntity.setHighDose(doseReq.getHighDose());
                doseEntity.setComment(doseReq.getComment());

                // Set Category Restrictor for this UnitDose
                if (doseReq.getCategoryRestrictorId() != null) {
                    CategoryRestrictor cr = categoryRestrictorService.findById(doseReq.getCategoryRestrictorId());
                    doseEntity.setCategoryRestrictor(cr);
                } else {
                    doseEntity.setCategoryRestrictor(null);
                }

                // Synchronize Routes
                doseEntity.getRouteLinks().clear();
                if (doseReq.getRouteIds() != null) {
                    for (Long routeId : doseReq.getRouteIds()) {
                        UnitDoseRouteLink link = new UnitDoseRouteLink();
                        link.setUnitDoses(doseEntity);
                        Route route = new Route();
                        route.setId(routeId);
                        link.setRoute(route);
                        doseEntity.getRouteLinks().add(link);
                    }
                }
                updatedDoses.add(doseEntity);
            }
        }

        existing.getUnitDoses().clear();
        existing.getUnitDoses().addAll(updatedDoses);

        return mapper.toResponse(repository.save(existing));
    }

    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw new EntityNotFoundException("AntiInfective not found with id: " + id);
        }
        repository.deleteById(id);
    }

    private Page<AntiInfective> createPage(AntiInfectivesPageRequest request) {
        Pageable pageable = PaginationUtils.createPageable(request, "activeIngredient");
        List<Specification<AntiInfective>> specs = new ArrayList<>(3);

        if (request.getActiveIngredient() != null && !request.getActiveIngredient().isBlank()) {
            specs.add(AntiInfectivesSpecification.hasActiveIngredient(request.getActiveIngredient()));
        }
        if (request.getRoute() != null && !request.getRoute().isBlank()) {
            specs.add(AntiInfectivesSpecification.hasRoute(request.getRoute()));
        }
        if (request.getCategoryRestrictorId() != null) {
            specs.add(AntiInfectivesSpecification.hasCategoryRestrictorId(request.getCategoryRestrictorId()));
        }
        if (request.getUnitDose() != null && !request.getUnitDose().isBlank()) {
            specs.add(AntiInfectivesSpecification.hasUnitDose(request.getUnitDose()));
        }

        Specification<AntiInfective> spec = PaginationUtils.combineSpecifications(specs, request);
        return repository.findAll(spec, pageable);
    }

    public Page<AntiInfectiveResponse> getPage(AntiInfectivesPageRequest request){
        return createPage(request).map(mapper::toResponse);
    }
    public List<AntiInfectiveResponse> getPagedList(AntiInfectivesPageRequest request) {
        return createPage(request).getContent().stream().map(mapper::toResponse).toList();
    }

    public int getPageCount(AntiInfectivesPageRequest request) {
        return createPage(request).getTotalPages();
    }

    public List<AntiInfectiveResponse> getAllAntiInfectives() {
        return repository.findAll().stream().map(mapper::toResponse).toList();
    }

    public AntiInfective findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("AntiInfective not found with id: " + id));
    }
}




