package com.salk.aris_backend.usermanagement.internal.service;

import com.salk.aris_backend.common.PaginationUtils;
import com.salk.aris_backend.usermanagement.api.PermissionPageRequest;
import com.salk.aris_backend.usermanagement.internal.entity.Permission;
import com.salk.aris_backend.usermanagement.internal.repository.PermissionRepository;
import com.salk.aris_backend.usermanagement.internal.specification.PermissionSpecification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class PermissionService {

    private final PermissionRepository permissionRepository;

    public PermissionService(PermissionRepository permissionRepository) {
        this.permissionRepository = permissionRepository;
    }

    // ---------------- SEARCH & PAGINATION ----------------

    private Page<Permission> getPage(PermissionPageRequest request) {
        Pageable pageable = PaginationUtils.createPageable(request, "permissionId");
        List<Specification<Permission>> specs = new ArrayList<>();

        if (request.getName() != null && !request.getName().isBlank()) {
            specs.add(PermissionSpecification.hasNameLike(request.getName()));
        }

        Specification<Permission> spec = PaginationUtils.combineSpecifications(specs, request);
        return permissionRepository.findAll(spec, pageable);
    }

    public List<Permission> getPagedList(PermissionPageRequest request) {
        return getPage(request).getContent();
    }

    public Page<Permission> getPageForController(PermissionPageRequest request) {
        return getPage(request);
    }

    public int getPageCount(PermissionPageRequest request) {
        return getPage(request).getTotalPages();
    }

    // ---------------- CRUD OPERATIONS ----------------

    public Permission savePermission(Permission permission) {
        return permissionRepository.save(permission);
    }

    public List<Permission> getAllPermissions() {
        return permissionRepository.findAll();
    }

    public Optional<Permission> findById(Long id) {
        return permissionRepository.findById(id);
    }

    public Optional<Permission> findByName(String name){
        return permissionRepository.findByName(name);
    }


    public Permission save(Permission permission) {
        return permissionRepository.save(permission);
    }

    public void delete(Long id) {
        permissionRepository.deleteById(id);
    }
}


