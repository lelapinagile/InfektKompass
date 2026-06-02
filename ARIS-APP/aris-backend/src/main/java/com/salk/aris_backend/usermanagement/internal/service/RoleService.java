package com.salk.aris_backend.usermanagement.internal.service;

import com.salk.aris_backend.common.PaginationUtils;
import com.salk.aris_backend.usermanagement.api.RolePageRequest;
import com.salk.aris_backend.usermanagement.api.RoleResponse;
import com.salk.aris_backend.usermanagement.internal.entity.Role;
import com.salk.aris_backend.usermanagement.internal.mapper.RoleMapper;
import com.salk.aris_backend.usermanagement.internal.repository.RoleRepository;
import com.salk.aris_backend.usermanagement.internal.specification.RoleSpecification;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class RoleService {

    private final RoleRepository roleRepository;
    private final RoleMapper roleMapper;

    public RoleService(RoleRepository roleRepository, RoleMapper roleMapper) {
        this.roleRepository = roleRepository;
        this.roleMapper = roleMapper;
    }

    // ---------------- SEARCH & PAGINATION ----------------

    private Page<Role> getPage(RolePageRequest request) {
        Pageable pageable = PaginationUtils.createPageable(request, "roleId");
        List<Specification<Role>> specs = new ArrayList<>();

        if (request.getName() != null && !request.getName().isBlank()) {
            specs.add(RoleSpecification.hasName(request.getName()));
        }

        Specification<Role> spec = PaginationUtils.combineSpecifications(specs, request);
        return roleRepository.findAll(spec, pageable);
    }

    public List<RoleResponse> getPagedList(RolePageRequest request) {
        return getPage(request).getContent().stream()
                .map(roleMapper::toResponse).toList();
    }

    public Page<RoleResponse> getPageForController(RolePageRequest request) {
        return getPage(request).map(roleMapper::toResponse);
    }

    public int getPageCount(RolePageRequest request) {
        return getPage(request).getTotalPages();
    }

    // ---------------- CRUD OPERATIONS ----------------

    public Role createRole(Role role) {
        return roleRepository.save(role);
    }

    public Role updateRole(Role role) {
        if (role.getRoleId() == null) {
            throw new IllegalArgumentException("Role ID must not be null for update");
        }
        return roleRepository.save(role);
    }

    public List<Role> getAllRoles() {
        return roleRepository.findAll();
    }

    public Optional<Role> getRoleById(Long id) {
        return roleRepository.findById(id);
    }

    public void deleteRole(Long id) {
        roleRepository.deleteById(id);
    }

    public Optional<Role> getRoleByName(String name) {
        return roleRepository.findByName(name);
    }

    public Role findById(Long Id){
        return roleRepository.findById(Id)
                .orElseThrow(() -> new EntityNotFoundException("Role not found!"));
    }
}



