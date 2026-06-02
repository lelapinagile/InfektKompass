package com.salk.aris_backend.datamanagement.internal.service;

import com.salk.aris_backend.common.PaginationUtils;
import com.salk.aris_backend.datamanagement.internal.dto.CreateRequest.CategoryRestrictorCreateRequest;
import com.salk.aris_backend.datamanagement.api.request.CategoryRestrictorsPageRequest;
import com.salk.aris_backend.datamanagement.api.response.CategoryRestrictorResponse;
import com.salk.aris_backend.datamanagement.internal.entity.antiinfectives.CategoryRestrictor;
import com.salk.aris_backend.datamanagement.internal.mapper.CategoryRestrictorMapper;
import com.salk.aris_backend.datamanagement.internal.repository.CategoryRestrictorRepository;
import com.salk.aris_backend.datamanagement.internal.specification.CategoryRestrictorsSpecification;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class CategoryRestrictorService {

    private final CategoryRestrictorRepository repository;
    private final CategoryRestrictorMapper mapper;

    public CategoryRestrictorService(
            CategoryRestrictorRepository repository,
            CategoryRestrictorMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    // ---------------- CREATE ----------------
    public CategoryRestrictorResponse create(CategoryRestrictor categoryRestrictor) {
        return mapper.toResponse(repository.save(categoryRestrictor));
    }
    public CategoryRestrictorResponse create(CategoryRestrictorCreateRequest request) {
        CategoryRestrictor cr = new CategoryRestrictor();
        cr.setName(request.getName());
        cr.setColor(request.getColor());
        cr.setDescription(request.getDescription());
        return mapper.toResponse(repository.save(cr));
    }

    // ---------------- UPDATE ----------------
    public CategoryRestrictorResponse update(Long id, CategoryRestrictorCreateRequest request) {
        CategoryRestrictor existing = repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("CategoryRestrictor not found with id: " + id));

        existing.setName(request.getName());
        existing.setColor(request.getColor());
        existing.setDescription(request.getDescription());

        return mapper.toResponse(repository.save(existing));
    }

    // ---------------- DELETE ----------------
    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw new EntityNotFoundException("CategoryRestrictor not found with id: " + id);
        }
        deleteCategory(id);
    }

    public void deleteCategory(Long id) {
        CategoryRestrictor category = repository.findById(id).orElseThrow();

        // Dissociate children so the FK becomes NULL
        category.getUnitDoses().forEach(unitDose -> unitDose.setCategoryRestrictor(null));
        category.getUnitDoses().clear();

        repository.delete(category);
    }

    // ---------------- GET ONE ----------------
    public CategoryRestrictorResponse getById(Long id) {
        return mapper.toResponse(repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("CategoryRestrictor not found with id: " + id)));
    }

    // ---------------- GET ALL ----------------
    public List<CategoryRestrictorResponse> getAll() {
        return repository.findAll()
                .stream().map(mapper::toResponse).toList();
    }

    public List<CategoryRestrictorResponse> getPagedList(CategoryRestrictorsPageRequest request) {
        return createPage(request).getContent()
                .stream().map(mapper::toResponse).toList();
    }

    public int getPageCount(CategoryRestrictorsPageRequest request) {
        return createPage(request).getTotalPages();
    }
    public Page<CategoryRestrictorResponse> getPage(CategoryRestrictorsPageRequest request) {
        return createPage(request).map(mapper::toResponse);
    }

    private Page<CategoryRestrictor> createPage(CategoryRestrictorsPageRequest request) {
        Pageable pageable = PaginationUtils.createPageable(request, "description");
        List<Specification<CategoryRestrictor>> specs = new ArrayList<>(2);

        if (request.getColor() != null && !request.getColor().isBlank()) {
            specs.add(CategoryRestrictorsSpecification.hasColor(request.getColor()));
        }
        if (request.getDescription() != null && !request.getDescription().isBlank()) {
            specs.add(CategoryRestrictorsSpecification.hasDescription(request.getDescription()));
        }
        if(request.getName() != null && !request.getName().isBlank()){
            specs.add(CategoryRestrictorsSpecification.hasName(request.getDescription()));
        }

        Specification<CategoryRestrictor> spec = PaginationUtils.combineSpecifications(specs, request);
        return repository.findAll(spec, pageable);
    }

    public CategoryRestrictor findById(Long id)
    {
        return repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("CategoryRestrictor not found"));
    }
}





