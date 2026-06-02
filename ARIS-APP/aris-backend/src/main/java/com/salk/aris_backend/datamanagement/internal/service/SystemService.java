package com.salk.aris_backend.datamanagement.internal.service;

import com.salk.aris_backend.common.PaginationUtils;
import com.salk.aris_backend.datamanagement.internal.dto.CreateRequest.SystemCreateRequest;
import com.salk.aris_backend.datamanagement.api.request.SystemPageRequest;
import com.salk.aris_backend.datamanagement.api.response.SystemResponse;
import com.salk.aris_backend.datamanagement.internal.entity.System;
import com.salk.aris_backend.datamanagement.internal.mapper.SystemMapper;
import com.salk.aris_backend.datamanagement.internal.repository.SystemRepository;
import com.salk.aris_backend.datamanagement.internal.specification.SystemSpecification;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@Transactional
public class SystemService {

    private final SystemRepository systemRepository;
    private final SystemMapper mapper;

    public SystemService(
            SystemRepository systemRepository,
            SystemMapper mapper
    ) {
        this.systemRepository = systemRepository;
        this.mapper = mapper;
    }

    public System createSystem(System system) {
        return systemRepository.save(system);
    }

    public System updateSystem(Long id, System updatedSystem) {
        System existing = findById(id);
        existing.setName(updatedSystem.getName());
        existing.setComment(updatedSystem.getComment());
        return systemRepository.save(existing);
    }

    public void deleteSystem(Long id) {
        if (!systemRepository.existsById(id)) {
            throw new EntityNotFoundException("System not found with id: " + id);
        }
        systemRepository.deleteById(id);
    }

    public SystemResponse getSystemById(Long id) {
        return mapper.toResponse(systemRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("System not found with id: " + id)));
    }

    public List<SystemResponse> getAllSystems() {
        return systemRepository.findAll().stream().map(mapper::toResponse).toList();
    }

    public SystemResponse createSystemFromDTO(SystemCreateRequest request) {
        System system = new System();
        system.setName(request.name());
        system.setComment(request.comment());

        return mapper.toResponse(systemRepository.save(system));
    }

    public SystemResponse updateSystemFromDTO(Long id, SystemCreateRequest updatedSystem) {
        System existing = findById(id);
        existing.setName(updatedSystem.name());
        existing.setComment(updatedSystem.comment());
        return mapper.toResponse(systemRepository.save(existing));
    }

    public Page<System> createPage(SystemPageRequest request) {
        Pageable pageable = PaginationUtils.createPageable(request, "name");
        List<Specification<System>> specs = new ArrayList<>(2);

        if (request.getName() != null && !request.getName().isBlank()) {
            specs.add(SystemSpecification.nameContains(request.getName()));
        }
        if (request.getComment() != null && !request.getComment().isBlank()) {
            specs.add(SystemSpecification.commentContains(request.getComment()));
        }

        Specification<System> spec = PaginationUtils.combineSpecifications(specs, request);
        return systemRepository.findAll(spec, pageable);
    }

    public List<SystemResponse> getPagedList(SystemPageRequest request) {
        return createPage(request).getContent().stream().map(mapper::toResponse).toList();
    }

    public Page<SystemResponse> getPage(SystemPageRequest request) {
        return createPage(request).map(mapper::toResponse);
    }

    public int getPageCount(SystemPageRequest request) {
        return createPage(request).getTotalPages();
    }

    public System findById(Long id) {
        return systemRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("System not found with id: " + id));
    }
}




