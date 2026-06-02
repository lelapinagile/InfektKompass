package com.salk.aris_backend.datamanagement.internal.service;

import com.salk.aris_backend.common.PaginationUtils;
import com.salk.aris_backend.datamanagement.internal.dto.CreateRequest.CommonPathogenCreateRequest;
import com.salk.aris_backend.datamanagement.api.request.CommonPathogensPageRequest;
import com.salk.aris_backend.datamanagement.api.response.CommonPathogenResponse;
import com.salk.aris_backend.datamanagement.internal.entity.CommonPathogen;
import com.salk.aris_backend.datamanagement.internal.mapper.CommonPathogenMapper;
import com.salk.aris_backend.datamanagement.internal.repository.CommonPathogenRepository;
import com.salk.aris_backend.datamanagement.internal.specification.CommonPathogenSpecification;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class CommonPathogenService {

    private final CommonPathogenRepository repository;
    private final CommonPathogenMapper mapper;

    public CommonPathogenService(
            CommonPathogenRepository repository,
            CommonPathogenMapper mapper
    ) {
        this.repository = repository;
        this.mapper = mapper;
    }

    // CREATE
    public CommonPathogen create(CommonPathogen cp) {
        return repository.save(cp);
    }

    public CommonPathogenResponse create(CommonPathogenCreateRequest request) {
        CommonPathogen cp = new CommonPathogen();
        cp.setName(request.getName());
        return mapper.toResponse(repository.save(cp));
    }

    // UPDATE
    public CommonPathogenResponse update(Long id, CommonPathogen updated) {
        CommonPathogen existing = repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("CommonPathogen not found: " + id));

        existing.setName(updated.getName());

        return mapper.toResponse(repository.save(existing));
    }

    // DELETE
    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw new EntityNotFoundException("CommonPathogen not found: " + id);
        }
        repository.deleteById(id);
    }

    // GET BY ID
    public CommonPathogenResponse getById(Long id) {
        return mapper.toResponse(findById(id));
    }
    public CommonPathogen findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("CommonPathogen not found: " + id));
    }
    public Optional<CommonPathogen> findByIdOptional(Long id) {
        return repository.findById(id);
    }

    // GET ALL
    public List<CommonPathogenResponse> getAll() {
        return repository.findAll()
                .stream().map(mapper::toResponse).toList();
    }

    public Page<CommonPathogen> createPage(CommonPathogensPageRequest request) {
        Pageable pageable = PaginationUtils.createPageable(request, "name");
        List<Specification<CommonPathogen>> specs = new ArrayList<>();

        if (request.getName() != null) {
            specs.add(CommonPathogenSpecification.nameContains(request.getName()));
        }

        Specification<CommonPathogen> spec = PaginationUtils.combineSpecifications(specs, request);
        return repository.findAll(spec, pageable);
    }

    public List<CommonPathogenResponse> getPagedList(CommonPathogensPageRequest request) {
        return createPage(request).getContent()
                .stream().map(mapper::toResponse).toList();
    }

    public Page<CommonPathogenResponse> getPage(CommonPathogensPageRequest request) {
        return createPage(request).map(mapper::toResponse);
    }

    public int getPageCount(CommonPathogensPageRequest request) {
        return createPage(request).getTotalPages();
    }


    public CommonPathogen save(CommonPathogen cp) {
        return repository.save(cp);
    }
}





