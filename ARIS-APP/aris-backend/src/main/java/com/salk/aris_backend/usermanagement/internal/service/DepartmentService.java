package com.salk.aris_backend.usermanagement.internal.service;

import com.salk.aris_backend.common.PaginationUtils;
import com.salk.aris_backend.usermanagement.api.DepartmentCreateRequest;
import com.salk.aris_backend.usermanagement.api.DepartmentPageRequest;
import com.salk.aris_backend.usermanagement.api.DepartmentResponse;
import com.salk.aris_backend.usermanagement.api.DepartmentTreeResponse;
import com.salk.aris_backend.usermanagement.internal.entity.Department;
import com.salk.aris_backend.usermanagement.internal.mapper.DepartmentMapper;
import com.salk.aris_backend.usermanagement.internal.repository.DepartmentRepository;
import com.salk.aris_backend.usermanagement.internal.specification.DepartmentSpecification;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@Transactional
public class DepartmentService {

    private final DepartmentRepository departmentRepository;
    private final DepartmentMapper departmentMapper;

    public DepartmentService(DepartmentRepository departmentRepository,
                             DepartmentMapper departmentMapper) {
        this.departmentRepository = departmentRepository;
        this.departmentMapper = departmentMapper;
    }

    // ---------------- CRUD ----------------

    public Department createDepartment(DepartmentCreateRequest request) {
        if (departmentRepository.existsByName(request.getName())) {
            throw new IllegalArgumentException("Department name already exists: " + request.getName());
        }

        Department department = new Department();
        department.setName(request.getName());
        department.setComment(request.getComment());

        if (request.getParentDepartmentId() != null) {
            Department parent = departmentRepository.findById(request.getParentDepartmentId())
                    .orElseThrow(() -> new EntityNotFoundException("Parent department not found: " + request.getParentDepartmentId()));
            department.setParentDepartment(parent);
        }

        return departmentRepository.save(department);
    }

    public Department updateDepartment(Long id, DepartmentCreateRequest request) {
        Department department = departmentRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Department not found: " + id));

        department.setName(request.getName());
        department.setComment(request.getComment());

        if (request.getParentDepartmentId() != null) {
            // Prevent self-reference and circular dependency
            verifyNoDepartmentCycle(id, request.getParentDepartmentId());
            Department parent = departmentRepository.findById(request.getParentDepartmentId())
                    .orElseThrow(() -> new EntityNotFoundException("Parent department not found: " + request.getParentDepartmentId()));
            department.setParentDepartment(parent);
        } else {
            department.setParentDepartment(null);
        }

        return departmentRepository.save(department);
    }

    public List<Department> getAllDepartments() {
        return departmentRepository.findAll();
    }

    public List<Department> getAllRootDepartments() {
        return departmentRepository.findAllRoots();
    }

    public Optional<Department> getDepartmentById(Long id) {
        return departmentRepository.findById(id);
    }

    public void deleteDepartment(Long id) {
        departmentRepository.deleteById(id);
    }

    // ---------------- SEARCH & PAGINATION ----------------

    private Page<Department> getPage(DepartmentPageRequest request) {
        Pageable pageable = PaginationUtils.createPageable(request, "departmentId");
        List<Specification<Department>> specs = new ArrayList<>();

        if (request.getName() != null && !request.getName().isBlank()) {
            specs.add(DepartmentSpecification.nameContains(request.getName()));
        }
        if (request.getParentId() != null) {
            specs.add(DepartmentSpecification.hasParent(request.getParentId()));
        }
        if (Boolean.TRUE.equals(request.getIsRoot())) {
            specs.add(DepartmentSpecification.isRoot());
        }

        Specification<Department> spec = PaginationUtils.combineSpecifications(specs, request);
        return departmentRepository.findAll(spec, pageable);
    }

    public List<DepartmentResponse> getPagedList(DepartmentPageRequest request) {
        return getPage(request).getContent().stream()
                .map(departmentMapper::toResponse).toList();
    }

    public Page<DepartmentResponse> getPageForController(DepartmentPageRequest request) {
        return getPage(request).map(departmentMapper::toResponse);
    }

    public int getPageCount(DepartmentPageRequest request) {
        return getPage(request).getTotalPages();
    }

    // ---------------- HIERARCHY LOGIC ----------------

    /**
     * Prevents circular dependencies.
     * Throws if potentialParentId equals childId, or if potentialParentId is already a
     * descendant of childId (which would create a cycle).
     */
    public void verifyNoDepartmentCycle(Long childId, Long potentialParentId) {
        if (childId == null || potentialParentId == null) return;

        if (childId.equals(potentialParentId)) {
            throw new IllegalArgumentException("A department cannot be its own parent.");
        }

        // Prevent circular hierarchy
        if (departmentRepository.isAncestor(childId, potentialParentId)) {
            throw new IllegalArgumentException(
                    "Circular dependency detected: department " + potentialParentId +
                    " is already a descendant of department " + childId + ".");
        }
    }

    public void assignParentToChild(Long childId, Long parentId) {
        verifyNoDepartmentCycle(childId, parentId);

        Department parent = departmentRepository.findById(parentId)
                .orElseThrow(() -> new EntityNotFoundException("Parent department not found: " + parentId));
        Department child = departmentRepository.findById(childId)
                .orElseThrow(() -> new EntityNotFoundException("Child department not found: " + childId));

        child.setParentDepartment(parent);
        departmentRepository.save(child);
    }

    public Department removeChildFromParent(Long childId) {
        Department child = departmentRepository.findById(childId)
                .orElseThrow(() -> new EntityNotFoundException("Department not found: " + childId));

        if (child.getParentDepartment() == null) {
            throw new IllegalStateException("Department is already a root department.");
        }

        child.setParentDepartment(null);
        return departmentRepository.save(child);
    }

    /** Returns direct children of a parent, using a repository query (no lazy-loading). */
    public List<Department> getDepartmentsOfParent(Long parentId) {
        if (!departmentRepository.existsById(parentId)) {
            throw new EntityNotFoundException("Parent department not found: " + parentId);
        }
        return departmentRepository.findByParentDepartment_DepartmentId(parentId);
    }

    public Long getParentIdFromDepartment(Long departmentId) {
        Department child = departmentRepository.findById(departmentId)
                .orElseThrow(() -> new EntityNotFoundException("Department not found: " + departmentId));
        return child.getParentDepartment() != null ? child.getParentDepartment().getDepartmentId() : null;
    }

    public List<Department> getSiblingsOfDepartment(Long departmentId) {
        Department child = departmentRepository.findById(departmentId)
                .orElseThrow(() -> new EntityNotFoundException("Department not found: " + departmentId));

        if (child.getParentDepartment() == null) {
            throw new IllegalStateException("Department has no parent – root departments have no siblings.");
        }

        Long parentId = child.getParentDepartment().getDepartmentId();
        return departmentRepository.findByParentDepartment_DepartmentId(parentId)
                .stream()
                .filter(d -> !d.getDepartmentId().equals(departmentId))
                .toList();
    }

    /**
     * Returns the full subtree rooted at the given department as a nested tree structure.
     * Uses a single recursive CTE query to fetch all descendants, then assembles the tree in memory.
     */
    public DepartmentTreeResponse getTree(Long rootId) {
        List<Department> allNodes = departmentRepository.findAllDescendants(rootId);

        if (allNodes.isEmpty()) {
            throw new EntityNotFoundException("Department not found: " + rootId);
        }

        Map<Long, DepartmentTreeResponse> dtoMap = new HashMap<>();
        for (Department node : allNodes) {
            DepartmentTreeResponse dto = new DepartmentTreeResponse();
            dto.setDepartmentId(node.getDepartmentId());
            dto.setName(node.getName());
            dto.setComment(node.getComment());
            dto.setParentDepartmentId(
                    node.getParentDepartment() != null ? node.getParentDepartment().getDepartmentId() : null);
            dto.setChildren(new ArrayList<>());
            dtoMap.put(node.getDepartmentId(), dto);
        }

        DepartmentTreeResponse root = null;
        for (Department node : allNodes) {
            DepartmentTreeResponse currentDto = dtoMap.get(node.getDepartmentId());
            if (node.getDepartmentId().equals(rootId)) {
                root = currentDto;
            } else if (node.getParentDepartment() != null) {
                DepartmentTreeResponse parentDto = dtoMap.get(node.getParentDepartment().getDepartmentId());
                if (parentDto != null) {
                    parentDto.getChildren().add(currentDto);
                }
            }
        }

        return root;
    }
}
